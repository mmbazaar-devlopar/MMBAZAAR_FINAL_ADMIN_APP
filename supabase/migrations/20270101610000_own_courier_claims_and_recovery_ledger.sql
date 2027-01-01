-- Own courier lost/damaged parcel claims with private order evidence and immutable decisions.
create table if not exists own_business.courier_claims (
 id uuid primary key default gen_random_uuid(),
 claim_code text not null unique default ('OCC-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,10))),
 order_id text not null references own_business.orders(id) on delete restrict,
 shipment_id uuid not null references own_business.order_shipments(id) on delete restrict,
 courier_id uuid not null references own_business.couriers(id) on delete restrict,
 claim_type text not null check(claim_type in ('lost_parcel','damaged_parcel')),
 status text not null default 'submitted' check(status in ('submitted','under_review','approved','rejected','partially_recovered','recovered')),
 requested_amount numeric(14,2) not null check(requested_amount>0),
 approved_amount numeric(14,2),
 recovered_amount numeric(14,2) not null default 0 check(recovered_amount>=0),
 currency_code text not null check(currency_code ~ '^[A-Z]{3}$'),
 reason text not null check(length(btrim(reason)) between 3 and 2000),
 decision_note text not null default '' check(length(decision_note)<=2000),
 version bigint not null default 1 check(version>0),
 submitted_by uuid not null references auth.users(id) on delete restrict,
 updated_by uuid not null references auth.users(id) on delete restrict,
 submitted_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 check(approved_amount is null or (approved_amount>=0 and approved_amount<=requested_amount)),
 check(recovered_amount<=coalesce(approved_amount,0)),
 check(status not in ('approved','partially_recovered','recovered') or approved_amount is not null)
);
create index if not exists own_courier_claims_order_idx
 on own_business.courier_claims(order_id,submitted_at desc,id desc);
create index if not exists own_courier_claims_courier_idx
 on own_business.courier_claims(courier_id,status,submitted_at desc);
alter table own_business.courier_claims enable row level security;
revoke all on own_business.courier_claims from public,anon,authenticated;

create table if not exists own_business.courier_claim_attachments (
 id uuid primary key default gen_random_uuid(),
 claim_id uuid not null references own_business.courier_claims(id) on delete restrict,
 attachment_id uuid not null references own_business.order_attachments(id) on delete restrict,
 order_id text not null references own_business.orders(id) on delete restrict,
 linked_by uuid not null references auth.users(id) on delete restrict,
 linked_at timestamptz not null default now(),
 unique(claim_id,attachment_id)
);
create index if not exists own_courier_claim_attachments_claim_idx
 on own_business.courier_claim_attachments(claim_id,linked_at);
alter table own_business.courier_claim_attachments enable row level security;
revoke all on own_business.courier_claim_attachments from public,anon,authenticated;

create table if not exists private.own_courier_claim_events (
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null unique,
 request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
 claim_id uuid not null references own_business.courier_claims(id) on delete restrict,
 event_type text not null check(event_type in (
   'claim_submitted','claim_under_review','claim_approved','claim_rejected',
   'recovery_recorded','claim_recovered'
 )),
 previous_snapshot jsonb,
 next_snapshot jsonb not null check(jsonb_typeof(next_snapshot)='object'),
 reason text not null check(length(btrim(reason)) between 1 and 2000),
 actor_id uuid not null references auth.users(id) on delete restrict,
 created_at timestamptz not null default now()
);
create index if not exists own_courier_claim_events_claim_idx
 on private.own_courier_claim_events(claim_id,created_at desc,id desc);
alter table private.own_courier_claim_events enable row level security;
revoke all on private.own_courier_claim_events from public,anon,authenticated;

create or replace function private.prevent_own_courier_claim_event_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Courier claim decision history is immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_courier_claim_event_mutation() from public,anon,authenticated;
drop trigger if exists own_courier_claim_events_immutable on private.own_courier_claim_events;
create trigger own_courier_claim_events_immutable before update or delete
on private.own_courier_claim_events for each row execute function private.prevent_own_courier_claim_event_mutation();

drop trigger if exists own_courier_claim_attachments_immutable on own_business.courier_claim_attachments;
create trigger own_courier_claim_attachments_immutable before update or delete
on own_business.courier_claim_attachments for each row
execute function private.prevent_own_courier_claim_event_mutation();

create or replace function private.own_courier_claim_snapshot(p_row own_business.courier_claims)
returns jsonb language sql immutable set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select jsonb_build_object(
 'id',(p_row).id,'claim_code',(p_row).claim_code,'order_id',(p_row).order_id,
 'shipment_id',(p_row).shipment_id,'courier_id',(p_row).courier_id,'claim_type',(p_row).claim_type,
 'status',(p_row).status,'requested_amount',(p_row).requested_amount,
 'approved_amount',(p_row).approved_amount,'recovered_amount',(p_row).recovered_amount,
 'currency_code',(p_row).currency_code,'reason',(p_row).reason,
 'decision_note',(p_row).decision_note,'version',(p_row).version,
 'submitted_at',(p_row).submitted_at,'updated_at',(p_row).updated_at
) $$;
revoke all on function private.own_courier_claim_snapshot(own_business.courier_claims) from public,anon,authenticated;

create or replace function private.admin_create_own_courier_claim(
 p_request_id uuid,p_order_id text,p_shipment_id uuid,p_claim_type text,
 p_requested_amount numeric,p_currency_code text,p_reason text,p_evidence_attachment_ids uuid[]
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_shipment own_business.order_shipments%rowtype; v_claim own_business.courier_claims%rowtype;
 v_snapshot jsonb; v_fingerprint text; v_existing private.own_courier_claim_events%rowtype;
 v_reason text:=btrim(coalesce(p_reason,'')); v_currency text:=upper(btrim(coalesce(p_currency_code,'')));
 v_attachment_id uuid; v_event_id uuid;
begin
 if not private.can_manage_orders() then raise exception 'Own courier claim submission permission required' using errcode='42501'; end if;
 if p_request_id is null or nullif(btrim(coalesce(p_order_id,'')),'') is null or p_shipment_id is null or
   p_claim_type not in ('lost_parcel','damaged_parcel') or p_requested_amount is null or
   p_requested_amount<=0 or p_requested_amount<>round(p_requested_amount,2) or
   v_currency !~ '^[A-Z]{3}$' or length(v_reason) not between 3 and 2000 or
   p_evidence_attachment_ids is null or cardinality(p_evidence_attachment_ids) not between 1 and 10 then
   raise exception 'Courier claim details and evidence are required' using errcode='22023';
 end if;
 if cardinality(p_evidence_attachment_ids)<>(select count(distinct x) from unnest(p_evidence_attachment_ids) x) then
   raise exception 'Duplicate courier claim evidence attachment' using errcode='22023';
 end if;
 select * into v_shipment from own_business.order_shipments
 where id=p_shipment_id and order_id=p_order_id and carrier_type='courier'
   and courier_id is not null and status in ('dispatched','delivered','returned_to_origin')
 for share;
 if not found then raise exception 'Claim requires a courier shipment linked to this Own order' using errcode='23514'; end if;
 if v_currency<>upper(coalesce(v_shipment.courier_coverage_snapshot->>'currency_code','')) then
   raise exception 'Claim currency must match the saved courier shipment coverage currency' using errcode='23514';
 end if;
 if exists(select 1 from unnest(p_evidence_attachment_ids) x
   left join own_business.order_attachments a on a.id=x and a.order_id=p_order_id and a.status='available'
   where a.id is null) then
   raise exception 'Every claim evidence attachment must be available and belong to this Own order' using errcode='42501';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_order_id,p_shipment_id::text,p_claim_type,p_requested_amount::text,
   v_currency,v_reason,(select string_agg(x::text,',' order by x::text) from unnest(p_evidence_attachment_ids) x),auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:courier_claim_request:'||p_request_id::text,0));
 select * into v_existing from private.own_courier_claim_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Courier claim request ID reused with different details' using errcode='23505';
   end if;
   return jsonb_build_object('claim',v_existing.next_snapshot,'event_id',v_existing.id,'idempotent_replay',true);
 end if;
 insert into own_business.courier_claims(
   order_id,shipment_id,courier_id,claim_type,requested_amount,currency_code,reason,submitted_by,updated_by
 ) values(p_order_id,p_shipment_id,v_shipment.courier_id,p_claim_type,p_requested_amount,v_currency,v_reason,auth.uid(),auth.uid())
 returning * into v_claim;
 v_snapshot:=private.own_courier_claim_snapshot(v_claim);
 insert into private.own_courier_claim_events(
   request_id,request_fingerprint,claim_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
 ) values(p_request_id,v_fingerprint,v_claim.id,'claim_submitted',null,v_snapshot,v_reason,auth.uid())
 returning id into v_event_id;
 foreach v_attachment_id in array p_evidence_attachment_ids loop
   insert into own_business.courier_claim_attachments(claim_id,attachment_id,order_id,linked_by)
   values(v_claim.id,v_attachment_id,p_order_id,auth.uid());
 end loop;
 return jsonb_build_object('claim',v_snapshot,'event_id',v_event_id,'idempotent_replay',false);
end $$;

create or replace function private.admin_transition_own_courier_claim(
 p_request_id uuid,p_claim_id uuid,p_expected_version bigint,p_target_status text,
 p_approved_amount numeric,p_decision_note text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_claim own_business.courier_claims%rowtype; v_existing private.own_courier_claim_events%rowtype;
 v_previous jsonb; v_next jsonb; v_reason text:=btrim(coalesce(p_decision_note,''));
 v_fingerprint text; v_event_type text;
begin
 if not private.can_manage_orders() then raise exception 'Courier claim management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_claim_id is null or p_expected_version is null or p_expected_version<1 or
   p_target_status not in ('under_review','approved','rejected') or length(v_reason) not between 3 and 2000 then
   raise exception 'Courier claim decision is invalid' using errcode='22023';
 end if;
 if p_target_status in ('approved','rejected') and not private.can_manage_finance() then
   raise exception 'Finance permission required for courier claim decisions' using errcode='42501';
 end if;
 if p_target_status='approved' and (p_approved_amount is null or p_approved_amount<=0 or p_approved_amount<>round(p_approved_amount,2)) then
   raise exception 'Approved claim amount must be positive with two decimal places' using errcode='22023';
 end if;
 if p_target_status<>'approved' and p_approved_amount is not null then
   raise exception 'Approved amount is only accepted for an approval decision' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_claim_id::text,p_expected_version::text,p_target_status,
   coalesce(p_approved_amount::text,''),v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:courier_claim_request:'||p_request_id::text,0));
 select * into v_existing from private.own_courier_claim_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Claim request ID reused with different details' using errcode='23505'; end if;
   return jsonb_build_object('claim',v_existing.next_snapshot,'event_id',v_existing.id,'idempotent_replay',true);
 end if;
 select * into v_claim from own_business.courier_claims where id=p_claim_id for update;
 if not found then raise exception 'Own courier claim not found' using errcode='P0002'; end if;
 if v_claim.version<>p_expected_version then raise exception 'Courier claim changed; reload before decision' using errcode='40001'; end if;
 if (p_target_status='under_review' and v_claim.status<>'submitted') or
    (p_target_status in ('approved','rejected') and v_claim.status<>'under_review') then
   raise exception 'Courier claim status transition is not allowed' using errcode='23514';
 end if;
 if p_target_status='approved' and p_approved_amount>v_claim.requested_amount then
   raise exception 'Approved amount cannot exceed requested claim amount' using errcode='23514';
 end if;
 v_previous:=private.own_courier_claim_snapshot(v_claim);
 update own_business.courier_claims set status=p_target_status,
   approved_amount=case when p_target_status='approved' then p_approved_amount
     when p_target_status='rejected' then 0 else approved_amount end,
   decision_note=v_reason,version=version+1,updated_by=auth.uid(),updated_at=now()
 where id=p_claim_id returning * into v_claim;
 v_next:=private.own_courier_claim_snapshot(v_claim);
 v_event_type:=case when p_target_status='under_review' then 'claim_under_review'
   when p_target_status='approved' then 'claim_approved' else 'claim_rejected' end;
 insert into private.own_courier_claim_events(
   request_id,request_fingerprint,claim_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
 ) values(p_request_id,v_fingerprint,p_claim_id,v_event_type,v_previous,v_next,v_reason,auth.uid())
 returning id into v_existing.id;
 return jsonb_build_object('claim',v_next,'event_id',v_existing.id,'idempotent_replay',false);
end $$;

create or replace function private.admin_record_own_courier_claim_recovery(
 p_request_id uuid,p_claim_id uuid,p_expected_version bigint,p_recovered_amount numeric,p_reference text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_claim own_business.courier_claims%rowtype; v_existing private.own_courier_claim_events%rowtype;
 v_previous jsonb; v_next jsonb; v_reference text:=btrim(coalesce(p_reference,''));
 v_reason text:=btrim(coalesce(p_reason,'')); v_fingerprint text; v_event_type text;
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required to record courier claim recovery' using errcode='42501'; end if;
 if p_request_id is null or p_claim_id is null or p_expected_version is null or p_expected_version<1 or
   p_recovered_amount is null or p_recovered_amount<=0 or p_recovered_amount<>round(p_recovered_amount,2) or
   length(v_reference) not between 1 and 200 or length(v_reason) not between 3 and 2000 then
   raise exception 'Courier claim recovery details are invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_claim_id::text,p_expected_version::text,p_recovered_amount::text,v_reference,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:courier_claim_request:'||p_request_id::text,0));
 select * into v_existing from private.own_courier_claim_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Claim recovery request ID reused with different details' using errcode='23505'; end if;
   return jsonb_build_object('claim',v_existing.next_snapshot,'event_id',v_existing.id,'idempotent_replay',true);
 end if;
 select * into v_claim from own_business.courier_claims where id=p_claim_id for update;
 if not found then raise exception 'Own courier claim not found' using errcode='P0002'; end if;
 if v_claim.version<>p_expected_version then raise exception 'Courier claim changed; reload before recovery' using errcode='40001'; end if;
 if v_claim.status not in ('approved','partially_recovered') or
   p_recovered_amount>(v_claim.approved_amount-v_claim.recovered_amount) then
   raise exception 'Recovery must be within the approved outstanding claim amount' using errcode='23514';
 end if;
 v_previous:=private.own_courier_claim_snapshot(v_claim);
 update own_business.courier_claims set
   recovered_amount=recovered_amount+p_recovered_amount,
   status=case when recovered_amount+p_recovered_amount>=approved_amount then 'recovered' else 'partially_recovered' end,
   decision_note=case when decision_note='' then v_reason else decision_note||E'\n'||v_reason end,
   version=version+1,updated_by=auth.uid(),updated_at=now()
 where id=p_claim_id returning * into v_claim;
 v_next:=private.own_courier_claim_snapshot(v_claim);
 v_event_type:=case when v_claim.status='recovered' then 'claim_recovered' else 'recovery_recorded' end;
 insert into private.own_courier_claim_events(
   request_id,request_fingerprint,claim_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
 ) values(p_request_id,v_fingerprint,p_claim_id,v_event_type,v_previous,v_next,
   v_reason||' | Reference: '||v_reference,auth.uid()) returning id into v_existing.id;
 return jsonb_build_object('claim',v_next,'event_id',v_existing.id,'idempotent_replay',false);
end $$;

create or replace function private.admin_get_own_order_shipment(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then
   raise exception 'Own Business order not found' using errcode='P0002';
 end if;
 select jsonb_build_object(
  'shipment',(select jsonb_build_object(
    'shipment_id',s.id,'order_id',s.order_id,'carrier_type',s.carrier_type,'carrier_name',s.carrier_name,
    'carrier_contact',s.carrier_contact,'tracking_reference',s.tracking_reference,'tracking_url',s.tracking_url,
    'dispatch_note',s.dispatch_note,'dispatch_evidence_reference',s.dispatch_evidence_reference,
    'status',s.status,'version',s.version,'dispatched_at',s.dispatched_at,'delivered_at',s.delivered_at,
    'delivery_proof_reference',s.delivery_proof_reference,'delivery_proof_attachment_id',s.delivery_proof_attachment_id,
    'received_by',s.received_by,'returned_at',s.returned_at,
    'courier_id',s.courier_id,'courier_coverage_id',s.courier_coverage_id,
    'courier_snapshot',s.courier_snapshot,'courier_coverage_snapshot',s.courier_coverage_snapshot
  ) from own_business.order_shipments s where s.order_id=p_order_id),
  'events',coalesce((select jsonb_agg(jsonb_build_object(
    'event_id',e.id,'event_type',e.event_type,'actor_id',e.actor_id,'reason',e.reason,
    'payload',e.payload,'created_at',e.created_at) order by e.created_at desc,e.id desc)
    from own_business.order_shipment_events e where e.order_id=p_order_id),'[]'::jsonb),
  'attempts',coalesce((select jsonb_agg(jsonb_build_object(
    'attempt_id',a.id,'attempt_number',a.attempt_number,'outcome',a.outcome,
    'recipient_name',a.recipient_name,'receiver_phone',a.receiver_phone,
    'evidence_reference',a.evidence_reference,'evidence_attachment_id',a.evidence_attachment_id,
    'note',a.note,'reason',a.reason,'actor_id',a.attempted_by,'attempted_at',a.attempted_at)
    order by a.attempted_at desc,a.attempt_number desc)
    from own_business.order_delivery_attempts a where a.order_id=p_order_id),'[]'::jsonb),
  'tracking_events',coalesce((select jsonb_agg(jsonb_build_object(
    'event_id',t.id,'source',t.source,'provider_event_id',t.provider_event_id,
    'event_type',t.event_type,'event_location',t.event_location,'description',t.description,
    'occurred_at',t.occurred_at,'recorded_at',t.recorded_at)
    order by t.occurred_at desc,t.id desc)
    from own_business.order_shipment_tracking_events t where t.order_id=p_order_id),'[]'::jsonb),
  'courier_claims',coalesce((select jsonb_agg(jsonb_build_object(
    'claim',private.own_courier_claim_snapshot(c),
    'evidence',coalesce((select jsonb_agg(jsonb_build_object(
      'attachment_id',a.id,'file_name',a.file_name,'mime_type',a.mime_type,'byte_size',a.byte_size,
      'sha256',a.sha256,'uploaded_at',a.uploaded_at)
      order by a.uploaded_at,a.id)
      from own_business.courier_claim_attachments ca
      join own_business.order_attachments a on a.id=ca.attachment_id
      where ca.claim_id=c.id),'[]'::jsonb),
    'events',coalesce((select jsonb_agg(jsonb_build_object(
      'event_id',e.id,'event_type',e.event_type,'reason',e.reason,'actor_id',e.actor_id,'created_at',e.created_at)
      order by e.created_at,e.id) from private.own_courier_claim_events e where e.claim_id=c.id),'[]'::jsonb)
  ) order by c.submitted_at desc,c.id desc)
  from own_business.courier_claims c where c.order_id=p_order_id),'[]'::jsonb)
 ) into v_result;
 return v_result;
end $$;

revoke all on function private.admin_create_own_courier_claim(uuid,text,uuid,text,numeric,text,text,uuid[]),
 private.admin_transition_own_courier_claim(uuid,uuid,bigint,text,numeric,text),
 private.admin_record_own_courier_claim_recovery(uuid,uuid,bigint,numeric,text,text)
from public,anon,authenticated;
grant execute on function private.admin_create_own_courier_claim(uuid,text,uuid,text,numeric,text,text,uuid[]),
 private.admin_transition_own_courier_claim(uuid,uuid,bigint,text,numeric,text),
 private.admin_record_own_courier_claim_recovery(uuid,uuid,bigint,numeric,text,text)
to authenticated;

create or replace function public.admin_create_own_courier_claim(
 p_request_id uuid,p_order_id text,p_shipment_id uuid,p_claim_type text,
 p_requested_amount numeric,p_currency_code text,p_reason text,p_evidence_attachment_ids uuid[]
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_create_own_courier_claim($1,$2,$3,$4,$5,$6,$7,$8) $$;
create or replace function public.admin_transition_own_courier_claim(
 p_request_id uuid,p_claim_id uuid,p_expected_version bigint,p_target_status text,
 p_approved_amount numeric,p_decision_note text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_transition_own_courier_claim($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_record_own_courier_claim_recovery(
 p_request_id uuid,p_claim_id uuid,p_expected_version bigint,p_recovered_amount numeric,p_reference text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_record_own_courier_claim_recovery($1,$2,$3,$4,$5,$6) $$;

revoke all on function public.admin_create_own_courier_claim(uuid,text,uuid,text,numeric,text,text,uuid[]),
 public.admin_transition_own_courier_claim(uuid,uuid,bigint,text,numeric,text),
 public.admin_record_own_courier_claim_recovery(uuid,uuid,bigint,numeric,text,text)
from public,anon;
grant execute on function public.admin_create_own_courier_claim(uuid,text,uuid,text,numeric,text,text,uuid[]),
 public.admin_transition_own_courier_claim(uuid,uuid,bigint,text,numeric,text),
 public.admin_record_own_courier_claim_recovery(uuid,uuid,bigint,numeric,text,text)
to authenticated;

comment on table own_business.courier_claims is
'Own courier lost/damaged parcel claim lifecycle. Recovery means confirmed receipt, not a payout or external transfer.';
comment on table private.own_courier_claim_events is
'Append-only Own courier claim submission, review, decision and recovery history with request idempotency and before/after snapshots.';
