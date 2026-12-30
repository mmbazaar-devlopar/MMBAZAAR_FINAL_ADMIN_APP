-- Controlled evidence archive lifecycle. This migration deliberately does not
-- assign a legal retention duration or delete evidence objects automatically.
alter table public.reseller_payout_evidence
  add column if not exists archived_at timestamptz,
  add column if not exists archived_by uuid references auth.users(id),
  add column if not exists archive_reason text not null default '';

alter table public.reseller_payout_evidence
  add constraint reseller_payout_evidence_archive_state check (
    (archived_at is null and archived_by is null and archive_reason='')
    or (archived_at is not null and archived_by is not null and length(btrim(archive_reason))>=10)
  );

create index if not exists reseller_payout_evidence_archive_created_idx
  on public.reseller_payout_evidence(archived_at,created_at desc);

alter table public.reseller_payout_evidence_events
  drop constraint if exists reseller_payout_evidence_events_event_type_check;
alter table public.reseller_payout_evidence_events
  add constraint reseller_payout_evidence_events_event_type_check
  check (event_type in ('submitted','accepted','rejected','archived','restored'));

create or replace function public.admin_archive_reseller_payout_evidence(
  p_evidence_id uuid,p_expected_status text,p_reason text
) returns uuid
language plpgsql security definer
set search_path='pg_catalog','public','private','pg_temp'
as $$
declare v_row public.reseller_payout_evidence%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'finance access required' using errcode='42501'; end if;
  if length(btrim(coalesce(p_reason,'')))<10 then
    raise exception 'archive reason must contain at least 10 characters' using errcode='22023';
  end if;
  select * into v_row from public.reseller_payout_evidence where id=p_evidence_id for update;
  if not found then raise exception 'evidence not found' using errcode='P0002'; end if;
  if v_row.status<>p_expected_status or v_row.status='submitted' then
    raise exception 'only reviewed evidence can be archived; refresh before retry' using errcode='40001';
  end if;
  if v_row.archived_at is not null then raise exception 'evidence is already archived' using errcode='23505'; end if;
  update public.reseller_payout_evidence
  set archived_at=now(),archived_by=(select auth.uid()),archive_reason=btrim(p_reason),updated_at=now()
  where id=p_evidence_id;
  insert into public.reseller_payout_evidence_events(
    evidence_id,event_type,previous_status,new_status,note,actor_id
  ) values(p_evidence_id,'archived',v_row.status,v_row.status,btrim(p_reason),(select auth.uid()));
  return p_evidence_id;
end $$;

create or replace function public.admin_restore_reseller_payout_evidence(
  p_evidence_id uuid,p_reason text
) returns uuid
language plpgsql security definer
set search_path='pg_catalog','public','private','pg_temp'
as $$
declare v_row public.reseller_payout_evidence%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'finance access required' using errcode='42501'; end if;
  if length(btrim(coalesce(p_reason,'')))<10 then
    raise exception 'restore reason must contain at least 10 characters' using errcode='22023';
  end if;
  select * into v_row from public.reseller_payout_evidence where id=p_evidence_id for update;
  if not found then raise exception 'evidence not found' using errcode='P0002'; end if;
  if v_row.archived_at is null then raise exception 'evidence is not archived' using errcode='23505'; end if;
  update public.reseller_payout_evidence
  set archived_at=null,archived_by=null,archive_reason='',updated_at=now()
  where id=p_evidence_id;
  insert into public.reseller_payout_evidence_events(
    evidence_id,event_type,previous_status,new_status,note,actor_id
  ) values(p_evidence_id,'restored',v_row.status,v_row.status,btrim(p_reason),(select auth.uid()));
  return p_evidence_id;
end $$;

create or replace function public.admin_get_reseller_payout_evidence()
returns jsonb language plpgsql stable security definer
set search_path=''
as $$
declare v_rows jsonb; v_count bigint;
begin
  if not private.can_manage_finance() then raise exception 'finance access required' using errcode='42501'; end if;
  select count(*) into v_count from public.reseller_payout_evidence;
  select coalesce(jsonb_agg(to_jsonb(q) order by q.created_at desc,q.id desc),'[]'::jsonb)
  into v_rows from (
    select e.id,e.payout_id,e.reseller_id,e.evidence_type,e.reference_value,e.description,
      e.storage_object_path,e.status,e.submitted_by,e.reviewed_by,e.reviewed_at,
      e.review_note,e.created_at,e.archived_at,e.archived_by,e.archive_reason,
      coalesce(nullif(r.business_name,''),r.contact_phone,'রিসেলার') reseller_name,
      coalesce((select jsonb_agg(to_jsonb(ev) order by ev.created_at,ev.id)
        from public.reseller_payout_evidence_events ev where ev.evidence_id=e.id),'[]'::jsonb) events
    from public.reseller_payout_evidence e
    join public.reseller_profiles r on r.user_id=e.reseller_id
    order by (e.archived_at is not null),e.created_at desc,e.id desc limit 500
  ) q;
  return jsonb_build_object('evidence',v_rows,'record_count',v_count,'truncated',v_count>500,'generated_at',now());
end $$;

revoke all on function public.admin_archive_reseller_payout_evidence(uuid,text,text) from public,anon;
revoke all on function public.admin_restore_reseller_payout_evidence(uuid,text) from public,anon;
grant execute on function public.admin_archive_reseller_payout_evidence(uuid,text,text) to authenticated;
grant execute on function public.admin_restore_reseller_payout_evidence(uuid,text) to authenticated;

comment on column public.reseller_payout_evidence.archived_at is
'Manual evidence archive marker. Storage objects and financial records are retained; no automatic deletion is performed.';
