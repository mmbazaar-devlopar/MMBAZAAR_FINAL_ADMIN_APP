-- Finance-only, bounded, PII-safe Own refund approval CSV projection.
-- No customer name, phone, email, address, raw actor IDs or free-text reasons are exported.
create table if not exists own_business.customer_refund_export_events (
 id uuid primary key default gen_random_uuid(),
 actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
 order_id text not null references own_business.orders(id) on delete restrict,
 from_at timestamptz,
 to_at timestamptz,
 row_count integer not null check(row_count>=0),
 truncated boolean not null default false,
 reason text not null check(length(btrim(reason)) between 3 and 500),
 created_at timestamptz not null default now()
);
alter table own_business.customer_refund_export_events enable row level security;
revoke all on own_business.customer_refund_export_events from public,anon,authenticated;
drop trigger if exists own_customer_refund_export_events_immutable on own_business.customer_refund_export_events;
create trigger own_customer_refund_export_events_immutable
 before update or delete on own_business.customer_refund_export_events
 for each row execute function private.prevent_own_customer_return_mutation();

create or replace function private.admin_export_own_refund_approval_audit(
 p_order_id text,p_from timestamptz,p_to timestamptz,p_limit integer,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_rows jsonb;
 v_total integer;
 v_count integer;
 v_truncated boolean;
 v_export_id uuid;
begin
 if not private.can_manage_finance() then
   raise exception 'Finance permission required for refund audit export' using errcode='42501';
 end if;
 if nullif(btrim(coalesce(p_order_id,'')),'') is null or
   not exists(select 1 from own_business.orders where id=p_order_id) then
   raise exception 'Own order not found' using errcode='P0002';
 end if;
 if p_limit<1 or p_limit>1000 or length(btrim(coalesce(p_reason,''))) not between 3 and 500
   or (p_from is not null and p_to is not null and p_from>p_to) then
   raise exception 'Refund audit export filter or limit is invalid' using errcode='22023';
 end if;

 with filtered as (
   select a.id as approval_id,a.order_id,a.return_id,a.collection_id,a.amount,
     a.method,a.payment_channel,a.status,a.created_at,a.decided_at,
     a.delivery_refund_amount,a.fee_refund_amount,a.other_adjustment_amount,
     substr(md5(a.requested_by::text||a.order_id),1,12) as requester_ref,
     case when a.approved_by is null then '' else substr(md5(a.approved_by::text||a.order_id),1,12) end as approver_ref,
     md5(coalesce(a.reason,'')) as reason_hash,
     md5(coalesce(a.decision_reason,'')) as decision_reason_hash,
     md5(coalesce(a.allocation_reason,'')) as allocation_reason_hash,
     ia.return_item_id,ia.accepted_quantity_snapshot,ia.item_refund_amount,
     ia.discount_deduction,md5(coalesce(ia.reason,'')) as item_reason_hash,
     coalesce((
       select jsonb_agg(jsonb_build_object(
         'event_type',e.event_type,'created_at',e.created_at,
         'actor_ref',substr(md5(e.actor_id::text||a.order_id),1,12)
       ) order by e.created_at desc,e.id desc)
       from (
         select e.* from own_business.customer_refund_approval_events e
         where e.approval_request_id=a.id
         order by e.created_at desc,e.id desc limit 30
       ) e
     ),'[]'::jsonb) as recent_events
   from own_business.customer_refund_approval_requests a
   left join own_business.customer_refund_approval_item_allocations ia on ia.approval_request_id=a.id
   where a.order_id=p_order_id
     and (p_from is null or a.created_at>=p_from)
     and (p_to is null or a.created_at<=p_to)
   order by a.created_at desc,a.id desc,ia.return_item_id
   limit p_limit+1
 )
 select count(*)::integer,
   coalesce(jsonb_agg(jsonb_build_object(
     'approval_id',approval_id,'order_id',order_id,'return_id',return_id,
     'collection_id',collection_id,'amount',amount,'method',method,
     'payment_channel',payment_channel,'status',status,'created_at',created_at,
     'decided_at',decided_at,'requester_ref',requester_ref,'approver_ref',approver_ref,
     'reason_hash',reason_hash,'decision_reason_hash',decision_reason_hash,
     'delivery_refund_amount',delivery_refund_amount,'fee_refund_amount',fee_refund_amount,
     'other_adjustment_amount',other_adjustment_amount,'allocation_reason_hash',allocation_reason_hash,
     'return_item_id',return_item_id,'accepted_quantity',accepted_quantity_snapshot,
     'item_refund_amount',item_refund_amount,'discount_deduction',discount_deduction,
     'item_reason_hash',item_reason_hash,'recent_events',recent_events
   ) order by created_at desc,approval_id desc,return_item_id)
   filter(where rn<=p_limit),'[]'::jsonb)
 into v_total,v_rows
 from (
   select filtered.*,row_number() over(order by created_at desc,approval_id desc,return_item_id) rn
   from filtered
 ) q;
 v_count:=least(v_total,p_limit);
 v_truncated:=v_total>p_limit;
 insert into own_business.customer_refund_export_events(
   actor_id,order_id,from_at,to_at,row_count,truncated,reason
 ) values(auth.uid(),p_order_id,p_from,p_to,v_count,v_truncated,btrim(p_reason))
 returning id into v_export_id;
 return jsonb_build_object(
   'export_id',v_export_id,'rows',v_rows,'row_count',v_count,
   'truncated',v_truncated,'pii_included',false,
   'columns',jsonb_build_array(
     'approval_id','order_id','return_id','collection_id','amount','method','payment_channel',
     'status','created_at','decided_at','requester_ref','approver_ref','reason_hash',
     'decision_reason_hash','delivery_refund_amount','fee_refund_amount','other_adjustment_amount',
     'allocation_reason_hash','return_item_id','accepted_quantity','item_refund_amount',
     'discount_deduction','item_reason_hash','recent_events'
   )
 );
end $$;

revoke all on function private.admin_export_own_refund_approval_audit(text,timestamptz,timestamptz,integer,text)
 from public,anon,authenticated;
grant execute on function private.admin_export_own_refund_approval_audit(text,timestamptz,timestamptz,integer,text)
 to authenticated;
create or replace function public.admin_export_own_refund_approval_audit(
 p_order_id text,p_from timestamptz,p_to timestamptz,p_limit integer,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_export_own_refund_approval_audit($1,$2,$3,$4,$5) $$;
revoke all on function public.admin_export_own_refund_approval_audit(text,timestamptz,timestamptz,integer,text)
 from public,anon;
grant execute on function public.admin_export_own_refund_approval_audit(text,timestamptz,timestamptz,integer,text)
 to authenticated;

comment on table own_business.customer_refund_export_events is
'Immutable audit log of finance-only PII-safe Own refund approval exports. Raw customer PII, actor IDs and free-text reasons are never exported.';
