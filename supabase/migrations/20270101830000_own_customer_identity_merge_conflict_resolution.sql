-- Conflict-aware Own customer merge resolution with alias continuity and immutable audit events.
alter table own_business.customer_identity_merge_requests
 add column if not exists resolution jsonb not null default '{}'::jsonb,
 add column if not exists version bigint not null default 1,
 add column if not exists merged_by uuid references auth.users(id),
 add column if not exists merged_at timestamptz;

create table if not exists own_business.customer_identity_merge_events (
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null references own_business.customer_identity_merge_requests(id) on delete restrict,
 event_type text not null check(event_type in ('submitted','approved_and_merged','rejected')),
 actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
 reason text not null,
 payload jsonb not null default '{}'::jsonb check(jsonb_typeof(payload)='object'),
 created_at timestamptz not null default now()
);
alter table own_business.customer_identity_merge_events enable row level security;
revoke all on own_business.customer_identity_merge_events from public,anon,authenticated;
drop trigger if exists own_customer_identity_merge_events_immutable on own_business.customer_identity_merge_events;
create trigger own_customer_identity_merge_events_immutable
 before update or delete on own_business.customer_identity_merge_events
 for each row execute function private.prevent_own_customer_return_mutation();

create or replace function private.prevent_own_customer_merge_request_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 if tg_op='DELETE' then raise exception 'Customer merge requests are immutable audit records' using errcode='55000'; end if;
 if new.id is distinct from old.id or new.source_customer_key is distinct from old.source_customer_key
   or new.target_customer_key is distinct from old.target_customer_key or new.reason is distinct from old.reason
   or new.requested_by is distinct from old.requested_by or new.created_at is distinct from old.created_at then
   raise exception 'Customer merge request identity is immutable' using errcode='55000';
 end if;
 if old.status<>'submitted' or new.status not in ('approved','rejected') or new.version<>old.version+1
   or new.reviewed_by is null or new.reviewed_at is null or length(btrim(new.review_reason))<4 then
   raise exception 'Invalid customer merge review transition' using errcode='55000';
 end if;
 if new.status='approved' and (new.merged_by is null or new.merged_at is null) then
   raise exception 'Approved customer merge must have execution evidence' using errcode='55000';
 end if;
 return new;
end $$;
drop trigger if exists own_customer_merge_request_transition_guard
 on own_business.customer_identity_merge_requests;
create trigger own_customer_merge_request_transition_guard
 before update or delete on own_business.customer_identity_merge_requests
 for each row execute function private.prevent_own_customer_merge_request_mutation();

drop trigger if exists own_customer_identity_alias_immutable on own_business.customer_identity_aliases;
create trigger own_customer_identity_alias_immutable
 before update or delete on own_business.customer_identity_aliases
 for each row execute function private.prevent_own_customer_return_mutation();

create or replace function private.own_customer_merge_conflicts(p_source_key text,p_target_key text)
returns jsonb language sql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
 select jsonb_strip_nulls(jsonb_build_object(
   'email_conflict',case when nullif(btrim(s.email),'') is not null and nullif(btrim(t.email),'') is not null
     and lower(s.email)<>lower(t.email) then jsonb_build_object('source',s.email,'target',t.email) end,
   'display_name_conflict',case when nullif(btrim(s.display_name),'') is not null and nullif(btrim(t.display_name),'') is not null
     and lower(s.display_name)<>lower(t.display_name) then jsonb_build_object('source',s.display_name,'target',t.display_name) end,
   'default_address_conflict',case when sd.id is not null and td.id is not null
     then jsonb_build_object('source_address_id',sd.id,'target_address_id',td.id) end
 ))
 from own_business.customer_profiles s
 join own_business.customer_profiles t on t.customer_key=p_target_key
 left join lateral (
   select a.id from own_business.customer_addresses a
   where a.customer_key=p_source_key and a.status='active' and a.is_default
   order by a.created_at desc,a.id limit 1
 ) sd on true
 left join lateral (
   select a.id from own_business.customer_addresses a
   where a.customer_key=p_target_key and a.status='active' and a.is_default
   order by a.created_at desc,a.id limit 1
 ) td on true
 where s.customer_key=p_source_key
$$;

create or replace function private.admin_request_own_customer_merge(
 p_source_customer_key text,p_target_customer_key text,p_reason text
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_source text; v_target text; v_id uuid:=gen_random_uuid(); v_conflicts jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if length(btrim(coalesce(p_reason,'')))<10 then raise exception 'Customer merge reason must contain at least 10 characters' using errcode='22023'; end if;
 if not private.own_customer_key_exists(p_source_customer_key) or not private.own_customer_key_exists(p_target_customer_key) then
   raise exception 'Both customer identities must exist in Own order history' using errcode='P0002';
 end if;
 perform pg_advisory_xact_lock(hashtextextended('own:customer-merge:'||least(p_source_customer_key,p_target_customer_key),0));
 perform pg_advisory_xact_lock(hashtextextended('own:customer-merge:'||greatest(p_source_customer_key,p_target_customer_key),0));
 v_source:=private.resolve_own_customer_key(p_source_customer_key);
 v_target:=private.resolve_own_customer_key(p_target_customer_key);
 if v_source=v_target then raise exception 'Customer identities already resolve to the same canonical customer' using errcode='22023'; end if;
 insert into own_business.customer_profiles(customer_key,created_by,updated_by)
 values(v_source,auth.uid(),auth.uid()) on conflict(customer_key) do nothing;
 insert into own_business.customer_profiles(customer_key,created_by,updated_by)
 values(v_target,auth.uid(),auth.uid()) on conflict(customer_key) do nothing;
 v_conflicts:=private.own_customer_merge_conflicts(v_source,v_target);
 insert into own_business.customer_identity_merge_requests(
   id,source_customer_key,target_customer_key,conflict_snapshot,reason,requested_by
 ) values(v_id,v_source,v_target,v_conflicts,left(p_reason,2000),auth.uid());
 insert into own_business.customer_identity_merge_events(request_id,event_type,actor_id,reason,payload)
 values(v_id,'submitted',auth.uid(),left(p_reason,2000),
   jsonb_build_object('source_customer_key',v_source,'target_customer_key',v_target,'conflicts',v_conflicts));
 return v_id;
end $$;

create or replace function private.admin_review_own_customer_merge_v2(
 p_request_id uuid,p_expected_version bigint,p_approve boolean,p_reason text,p_resolution jsonb
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_request own_business.customer_identity_merge_requests%rowtype;
 v_conflicts jsonb;
 v_source own_business.customer_profiles%rowtype;
 v_target own_business.customer_profiles%rowtype;
 v_resolution jsonb:=coalesce(p_resolution,'{}'::jsonb);
 v_display text;
 v_email text;
 v_email_status text;
 v_default_id uuid;
 v_target_has_default boolean;
 v_merged_at timestamptz:=now();
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if length(btrim(coalesce(p_reason,'')))<4 or jsonb_typeof(v_resolution)<>'object' then
   raise exception 'Merge review reason and resolution object are required' using errcode='22023';
 end if;
 select * into v_request from own_business.customer_identity_merge_requests
 where id=p_request_id and status='submitted' for update;
 if not found then raise exception 'Customer merge request is not pending' using errcode='55000'; end if;
 if p_expected_version is null or p_expected_version<>v_request.version then
   raise exception 'Customer merge request version is stale; refresh the merge queue' using errcode='40001';
 end if;
 if v_request.requested_by=auth.uid() then raise exception 'Requester cannot approve their own customer merge' using errcode='42501'; end if;

 if p_approve then
   perform pg_advisory_xact_lock(hashtextextended(
     'own:customer-merge:'||least(v_request.source_customer_key,v_request.target_customer_key),0));
   perform pg_advisory_xact_lock(hashtextextended(
     'own:customer-merge:'||greatest(v_request.source_customer_key,v_request.target_customer_key),0));
   if private.resolve_own_customer_key(v_request.source_customer_key)<>v_request.source_customer_key
     or private.resolve_own_customer_key(v_request.target_customer_key)<>v_request.target_customer_key then
     raise exception 'Customer identity changed while merge request was pending' using errcode='40001';
   end if;
   select * into v_source from own_business.customer_profiles where customer_key=v_request.source_customer_key for update;
   select * into v_target from own_business.customer_profiles where customer_key=v_request.target_customer_key for update;
   if not found then raise exception 'Customer profile missing during merge review' using errcode='P0002'; end if;
   v_conflicts:=private.own_customer_merge_conflicts(v_request.source_customer_key,v_request.target_customer_key);

   if v_conflicts ? 'email_conflict' then
     if coalesce(v_resolution->>'email','') not in ('source','target') then
       raise exception 'Choose source or target email to resolve the merge conflict' using errcode='22023';
     end if;
     v_email:=case when v_resolution->>'email'='source' then v_source.email else v_target.email end;
   else
     v_email:=coalesce(nullif(v_target.email,''),v_source.email);
   end if;
   if v_conflicts ? 'display_name_conflict' then
     if coalesce(v_resolution->>'display_name','') not in ('source','target') then
       raise exception 'Choose source or target display name to resolve the merge conflict' using errcode='22023';
     end if;
     v_display:=case when v_resolution->>'display_name'='source' then v_source.display_name else v_target.display_name end;
   else
     v_display:=coalesce(nullif(v_target.display_name,''),v_source.display_name);
   end if;
   if v_conflicts ? 'email_conflict' then
     v_email_status:=case when v_resolution->>'email'='source'
       then v_source.email_verification_status else v_target.email_verification_status end;
   elsif nullif(v_target.email,'') is not null then
     v_email_status:=v_target.email_verification_status;
   else
     v_email_status:=v_source.email_verification_status;
   end if;

   if v_conflicts ? 'default_address_conflict' then
     begin v_default_id:=(v_resolution->>'default_address_id')::uuid;
     exception when others then raise exception 'Choose one valid default address ID' using errcode='22023'; end;
     if v_default_id not in (
       (v_conflicts->'default_address_conflict'->>'source_address_id')::uuid,
       (v_conflicts->'default_address_conflict'->>'target_address_id')::uuid
     ) then raise exception 'Default address resolution must select one of the conflicting source/target addresses' using errcode='22023'; end if;
   end if;

   update own_business.customer_profiles t set
     display_name=v_display,email=v_email,
     notes=case when nullif(t.notes,'') is null then v_source.notes
       when nullif(v_source.notes,'') is null then t.notes
       else left(t.notes||E'\n[Merged profile notes]\n'||v_source.notes,4000) end,
     -- Phone verification remains bound to the canonical target identity; it is never upgraded by merge.
     phone_verification_status=t.phone_verification_status,
     -- Email verification follows the exact email selected by the conflict resolution.
     email_verification_status=v_email_status,
     updated_by=auth.uid(),updated_at=v_merged_at
   where t.customer_key=v_request.target_customer_key;

   if v_default_id is not null then
     update own_business.customer_addresses set is_default=false,updated_by=auth.uid(),updated_at=v_merged_at
     where customer_key in (v_request.source_customer_key,v_request.target_customer_key)
       and status='active' and is_default;
   end if;
   update own_business.customer_addresses set customer_key=v_request.target_customer_key,
     updated_by=auth.uid(),updated_at=v_merged_at
   where customer_key=v_request.source_customer_key;
   if v_default_id is not null then
     update own_business.customer_addresses set is_default=(id=v_default_id),
       updated_by=auth.uid(),updated_at=v_merged_at
     where customer_key=v_request.target_customer_key and status='active';
   end if;

   update own_business.support_tickets set customer_key=v_request.target_customer_key,updated_at=v_merged_at
     where customer_key=v_request.source_customer_key;
   update own_business.customer_feedback set customer_key=v_request.target_customer_key
     where customer_key=v_request.source_customer_key;
   update own_business.customer_privacy_requests set customer_key=v_request.target_customer_key
     where customer_key=v_request.source_customer_key;
   insert into own_business.customer_identity_aliases(source_customer_key,canonical_customer_key,merged_by,merge_reason)
   values(v_request.source_customer_key,v_request.target_customer_key,auth.uid(),left(p_reason,2000));
   update own_business.customer_profiles set merged_into=v_request.target_customer_key,
     updated_by=auth.uid(),updated_at=v_merged_at where customer_key=v_request.source_customer_key;

   insert into own_business.customer_crm_audit(customer_key,entity_type,entity_id,action,actor_id,details)
   values(v_request.source_customer_key,'customer_merge',p_request_id::text,'merged_into',auth.uid(),
     jsonb_build_object('canonical_customer_key',v_request.target_customer_key,'reason',p_reason,'resolution',v_resolution));
   insert into own_business.customer_crm_audit(customer_key,entity_type,entity_id,action,actor_id,details)
   values(v_request.target_customer_key,'customer_merge',p_request_id::text,'merged_from',auth.uid(),
     jsonb_build_object('source_customer_key',v_request.source_customer_key,'reason',p_reason,'resolution',v_resolution));
 end if;

 update own_business.customer_identity_merge_requests set
   status=case when p_approve then 'approved' else 'rejected' end,
   conflict_snapshot=case when p_approve then v_conflicts else conflict_snapshot end,
   resolution=case when p_approve then v_resolution else '{}'::jsonb end,
   reviewed_by=auth.uid(),reviewed_at=v_merged_at,review_reason=left(p_reason,2000),
   merged_by=case when p_approve then auth.uid() else null end,
   merged_at=case when p_approve then v_merged_at else null end,
   version=version+1
 where id=p_request_id;
 insert into own_business.customer_identity_merge_events(request_id,event_type,actor_id,reason,payload)
 values(p_request_id,case when p_approve then 'approved_and_merged' else 'rejected' end,
   auth.uid(),left(p_reason,2000),jsonb_build_object(
     'source_customer_key',v_request.source_customer_key,'target_customer_key',v_request.target_customer_key,
     'conflicts',v_conflicts,'resolution',v_resolution,'previous_version',v_request.version,
     'next_version',v_request.version+1
   ));
 return to_jsonb((select r from own_business.customer_identity_merge_requests r where r.id=p_request_id));
end $$;

revoke all on function private.admin_review_own_customer_merge(uuid,boolean,text)
 from public,anon,authenticated;
revoke all on function public.admin_review_own_customer_merge(uuid,boolean,text)
 from public,anon,authenticated;
revoke all on function private.admin_review_own_customer_merge_v2(uuid,bigint,boolean,text,jsonb)
 from public,anon,authenticated;
grant execute on function private.admin_review_own_customer_merge_v2(uuid,bigint,boolean,text,jsonb)
 to authenticated;
create or replace function public.admin_review_own_customer_merge_v2(
 p_request_id uuid,p_expected_version bigint,p_approve boolean,p_reason text,p_resolution jsonb
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $ select private.admin_review_own_customer_merge_v2($1,$2,$3,$4,$5) $;
revoke all on function public.admin_review_own_customer_merge_v2(uuid,bigint,boolean,text,jsonb)
 from public,anon;
grant execute on function public.admin_review_own_customer_merge_v2(uuid,bigint,boolean,text,jsonb)
 to authenticated;

comment on table own_business.customer_identity_merge_events is
'Append-only customer identity merge submission, conflict resolution and merge/rejection audit.';
