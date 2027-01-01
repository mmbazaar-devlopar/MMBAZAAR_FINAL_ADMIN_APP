-- Own PIM creative asset approval and rights evidence lifecycle.
-- Uses the existing private media store, malware scan gate and append-only PIM media history.

alter table public.own_product_media
  add column if not exists created_by uuid references auth.users(id) on delete restrict default auth.uid(),
  add column if not exists updated_by uuid references auth.users(id) on delete restrict default auth.uid(),
  add column if not exists rights_review_status text not null default 'draft'
    check(rights_review_status in ('draft','submitted','approved','rejected')),
  add column if not exists rights_review_version integer not null default 1 check(rights_review_version>0),
  add column if not exists rights_submitted_by uuid references auth.users(id) on delete restrict,
  add column if not exists rights_submitted_at timestamptz,
  add column if not exists rights_reviewed_by uuid references auth.users(id) on delete restrict,
  add column if not exists rights_reviewed_at timestamptz,
  add column if not exists rights_review_reason text not null default ''
    check(length(rights_review_reason)<=500);

create index if not exists own_product_media_rights_review_idx
  on public.own_product_media(product_id,rights_review_status,updated_at desc,id);

create or replace function private.reset_own_product_media_rights_review()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  if row(new.media_type,new.source_url,new.alt_text,new.source_name,new.usage_rights,
      new.rights_reference,new.rights_expires_at,new.is_active)
     is distinct from
     row(old.media_type,old.source_url,old.alt_text,old.source_name,old.usage_rights,
      old.rights_reference,old.rights_expires_at,old.is_active) then
    new.rights_review_status:='draft';
    new.rights_review_version:=old.rights_review_version+1;
    new.rights_submitted_by:=null;
    new.rights_submitted_at:=null;
    new.rights_reviewed_by:=null;
    new.rights_reviewed_at:=null;
    new.rights_review_reason:='';
    new.updated_by:=auth.uid();
  end if;
  return new;
end $$;

drop trigger if exists own_product_media_rights_review_reset on public.own_product_media;
create trigger own_product_media_rights_review_reset
  before update on public.own_product_media
  for each row execute function private.reset_own_product_media_rights_review();

create or replace function private.invalidate_own_product_media_rights_after_asset_change()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $
begin
  if tg_op='INSERT' or row(old.sha256,old.archived_at)
      is distinct from row(new.sha256,new.archived_at) then
    update public.own_product_media set
      rights_review_status='draft',
      rights_review_version=rights_review_version+1,
      rights_submitted_by=null,rights_submitted_at=null,
      rights_reviewed_by=null,rights_reviewed_at=null,rights_review_reason='',
      updated_by=auth.uid(),updated_at=now()
    where id=new.media_id;
  end if;
  return new;
end $;

drop trigger if exists own_product_media_asset_rights_invalidate on public.own_product_media_assets;
create trigger own_product_media_asset_rights_invalidate
  after insert or update of sha256,archived_at on public.own_product_media_assets
  for each row execute function private.invalidate_own_product_media_rights_after_asset_change();

-- Service-role media operations have no end-user auth.uid(). Keep the existing
-- append-only media history writable by trusted system callbacks without NULL actors.
create or replace function private.own_pim_history_trigger()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $
declare v_actor uuid;
begin
  if tg_table_name='own_product_attribute_definitions' then
    insert into public.own_product_attribute_definition_history(attribute_id,before_state,after_state,version)
    values(new.id,case when tg_op='INSERT' then null else to_jsonb(old) end,to_jsonb(new),new.version);
  else
    v_actor:=coalesce(auth.uid(),new.updated_by,new.created_by,
      case when tg_op='INSERT' then null else old.updated_by end,
      case when tg_op='INSERT' then null else old.created_by end,
      '00000000-0000-0000-0000-000000000000'::uuid);
    insert into public.own_product_media_history(
      media_id,product_id,before_state,after_state,version,actor_id
    ) values(
      new.id,new.product_id,case when tg_op='INSERT' then null else to_jsonb(old) end,
      to_jsonb(new),new.version,v_actor
    );
  end if;
  return new;
end $;

create or replace function private.admin_transition_own_product_media_rights(
  p_media_id text,p_expected_version integer,p_action text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_media public.own_product_media%rowtype;
  v_action text:=lower(btrim(coalesce(p_action,'')));
  v_reason text:=btrim(coalesce(p_reason,''));
  v_next text;
begin
  select * into v_media from public.own_product_media where id=p_media_id for update;
  if not found or not private.own_pim_product_allowed(v_media.product_id) then
    raise exception 'Own PIM media permission denied' using errcode='42501';
  end if;
  if p_expected_version is null or p_expected_version<>v_media.rights_review_version then
    raise exception 'Media rights review version is stale; reload the media record' using errcode='40001';
  end if;
  if length(v_reason) not between 4 and 500 then
    raise exception 'A review reason between 4 and 500 characters is required' using errcode='22023';
  end if;

  case v_action
    when 'submit' then
      if v_media.rights_review_status not in ('draft','rejected') then
        raise exception 'Only draft or rejected media rights records can be submitted' using errcode='23514';
      end if;
      if not v_media.is_active or v_media.usage_rights='unknown' then
        raise exception 'Active media with a declared usage-rights basis is required' using errcode='22023';
      end if;
      if v_media.rights_expires_at is not null and v_media.rights_expires_at<current_date then
        raise exception 'Usage rights have expired; renew the evidence before submission' using errcode='22023';
      end if;
      if v_media.usage_rights in ('licensed','permission_granted','public_domain')
        and nullif(btrim(coalesce(v_media.rights_reference,'')),'') is null then
        raise exception 'License, permission or public-domain evidence reference is required' using errcode='22023';
      end if;
      v_next:='submitted';

    when 'approve' then
      if not private.can_manage_finance() then
        raise exception 'Finance-authorized media rights reviewer required' using errcode='42501';
      end if;
      if v_media.rights_review_status<>'submitted' then
        raise exception 'Only submitted creative assets can be approved' using errcode='23514';
      end if;
      if v_media.rights_submitted_by=auth.uid()
        or coalesce(v_media.created_by=auth.uid(),false) then
        raise exception 'The asset creator or submitter cannot approve their own rights record' using errcode='42501';
      end if;
      if not v_media.is_active or v_media.usage_rights='unknown'
        or (v_media.rights_expires_at is not null and v_media.rights_expires_at<current_date)
        or (v_media.usage_rights in ('licensed','permission_granted','public_domain')
          and nullif(btrim(coalesce(v_media.rights_reference,'')),'') is null) then
        raise exception 'Rights evidence is incomplete or expired' using errcode='22023';
      end if;
      if exists(select 1 from public.own_product_media_assets a
        where a.media_id=v_media.id and a.archived_at is null and a.scan_status<>'clean') then
        raise exception 'All attached private binary assets must pass the security scan before approval' using errcode='55000';
      end if;
      v_next:='approved';

    when 'reject' then
      if not private.can_manage_finance() then
        raise exception 'Finance-authorized media rights reviewer required' using errcode='42501';
      end if;
      if v_media.rights_review_status<>'submitted' then
        raise exception 'Only submitted creative assets can be rejected' using errcode='23514';
      end if;
      if v_media.rights_submitted_by=auth.uid()
        or coalesce(v_media.created_by=auth.uid(),false) then
        raise exception 'The asset creator or submitter cannot review their own rights record' using errcode='42501';
      end if;
      v_next:='rejected';

    else
      raise exception 'Unsupported media rights review action' using errcode='22023';
  end case;

  update public.own_product_media set
    rights_review_status=v_next,
    rights_review_version=rights_review_version+1,
    rights_submitted_by=case when v_action='submit' then auth.uid() else rights_submitted_by end,
    rights_submitted_at=case when v_action='submit' then now() else rights_submitted_at end,
    rights_reviewed_by=case when v_action in ('approve','reject') then auth.uid() else null end,
    rights_reviewed_at=case when v_action in ('approve','reject') then now() else null end,
    rights_review_reason=case when v_action in ('approve','reject') then v_reason else '' end,
    updated_by=auth.uid(),updated_at=now()
  where id=v_media.id
  returning * into v_media;

  return to_jsonb(v_media);
end $$;

create or replace function public.admin_transition_own_product_media_rights(
 p_media_id text,p_expected_version integer,p_action text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_transition_own_product_media_rights($1,$2,$3,$4) $$;

revoke all on function private.reset_own_product_media_rights_review(),
  private.invalidate_own_product_media_rights_after_asset_change(),
  private.admin_transition_own_product_media_rights(text,integer,text,text),
  public.admin_transition_own_product_media_rights(text,integer,text,text)
from public,anon;
grant execute on function private.admin_transition_own_product_media_rights(text,integer,text,text),
  public.admin_transition_own_product_media_rights(text,integer,text,text)
to authenticated;

comment on column public.own_product_media.rights_review_status is
'Creative asset approval state. Metadata changes reset the state to draft and invalidate previous approval.';
comment on column public.own_product_media.rights_review_reason is
'Reason recorded by the independent reviewer; prior values are retained in own_product_media_history.';
