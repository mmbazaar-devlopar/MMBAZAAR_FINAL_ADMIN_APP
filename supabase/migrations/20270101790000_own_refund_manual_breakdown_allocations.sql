-- Explicit, operator-reviewed refund breakdown. No amount is inferred from the order total.
alter table own_business.customer_refund_approval_requests
 add column if not exists delivery_refund_amount numeric(14,2) not null default 0 check(delivery_refund_amount>=0),
 add column if not exists fee_refund_amount numeric(14,2) not null default 0 check(fee_refund_amount>=0),
 add column if not exists other_adjustment_amount numeric(14,2) not null default 0,
 add column if not exists allocation_reason text not null default '';

create or replace function private.prevent_own_customer_refund_approval_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $
declare v_allowed boolean:=false;
begin
 if tg_op='DELETE' then
   raise exception 'Own refund approval history is immutable' using errcode='55000';
 end if;
 if new.id is distinct from old.id or new.request_id is distinct from old.request_id
   or new.request_fingerprint is distinct from old.request_fingerprint
   or new.order_id is distinct from old.order_id or new.return_id is distinct from old.return_id
   or new.collection_id is distinct from old.collection_id or new.amount is distinct from old.amount
   or new.method is distinct from old.method or new.payment_channel is distinct from old.payment_channel
   or new.reason is distinct from old.reason or new.requested_by is distinct from old.requested_by
   or new.delivery_refund_amount is distinct from old.delivery_refund_amount
   or new.fee_refund_amount is distinct from old.fee_refund_amount
   or new.other_adjustment_amount is distinct from old.other_adjustment_amount
   or new.allocation_reason is distinct from old.allocation_reason
   or new.created_at is distinct from old.created_at then
   raise exception 'Own refund approval request details are immutable' using errcode='55000';
 end if;
 if old.status='pending' and new.status in ('approved','rejected','cancelled') then
   v_allowed:=new.version=old.version+1;
   if new.status in ('approved','rejected') then
     v_allowed:=v_allowed and new.approved_by is not null and new.approved_by<>old.requested_by
       and new.decided_at is not null and length(btrim(new.decision_reason)) between 3 and 2000;
   end if;
 elsif old.status='approved' and new.status='executed' then
   v_allowed:=new.version=old.version+1 and new.approved_by=old.approved_by
     and new.executed_refund_id is not null and new.decided_at is not distinct from old.decided_at;
 end if;
 if not v_allowed then
   raise exception 'Invalid Own refund approval transition' using errcode='55000';
 end if;
 return new;
end $;

create table if not exists own_business.customer_refund_approval_item_allocations (
 id uuid primary key default gen_random_uuid(),
 approval_request_id uuid not null references own_business.customer_refund_approval_requests(id) on delete restrict,
 return_item_id uuid not null references own_business.customer_return_items(id) on delete restrict,
 accepted_quantity_snapshot integer not null check(accepted_quantity_snapshot>0),
 item_refund_amount numeric(14,2) not null check(item_refund_amount>=0),
 discount_deduction numeric(14,2) not null check(discount_deduction>=0 and discount_deduction<=item_refund_amount),
 reason text not null check(length(btrim(reason)) between 3 and 500),
 created_at timestamptz not null default now(),
 unique(approval_request_id,return_item_id)
);
create index if not exists own_customer_refund_approval_allocations_idx
 on own_business.customer_refund_approval_item_allocations(approval_request_id,return_item_id);
alter table own_business.customer_refund_approval_item_allocations enable row level security;
revoke all on own_business.customer_refund_approval_item_allocations from public,anon,authenticated;
drop trigger if exists own_customer_refund_approval_allocations_immutable
 on own_business.customer_refund_approval_item_allocations;
create trigger own_customer_refund_approval_allocations_immutable
 before update or delete on own_business.customer_refund_approval_item_allocations
 for each row execute function private.prevent_own_customer_return_mutation();

create or replace function private.admin_request_own_customer_refund_approval_v2(
 p_request_id uuid,p_order_id text,p_return_id uuid,p_collection_id uuid,
 p_amount numeric,p_method text,p_payment_channel text,p_reason text,
 p_allocations jsonb,p_delivery_refund_amount numeric,p_fee_refund_amount numeric,
 p_other_adjustment_amount numeric,p_allocation_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_existing own_business.customer_refund_approval_requests%rowtype;
 v_collection own_business.customer_collections%rowtype;
 v_approval own_business.customer_refund_approval_requests%rowtype;
 v_amount numeric(14,2):=round(coalesce(p_amount,0),2);
 v_delivery numeric(14,2):=round(coalesce(p_delivery_refund_amount,0),2);
 v_fee numeric(14,2):=round(coalesce(p_fee_refund_amount,0),2);
 v_other numeric(14,2):=round(coalesce(p_other_adjustment_amount,0),2);
 v_method text:=btrim(coalesce(p_method,''));
 v_channel text:=lower(btrim(coalesce(p_payment_channel,'')));
 v_reason text:=btrim(coalesce(p_reason,''));
 v_allocation_reason text:=btrim(coalesce(p_allocation_reason,''));
 v_allocations jsonb;
 v_calculated numeric(14,2);
 v_fingerprint text;
 v_refunded numeric(14,2);
 v_reserved numeric(14,2);
 v_allocation record;
 v_qc integer;
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if p_request_id is null or nullif(btrim(coalesce(p_order_id,'')),'') is null
   or p_return_id is null or p_collection_id is null or p_amount is null or p_amount<=0
   or p_amount<>round(p_amount,2) or length(v_method) not between 1 and 50
   or v_channel not in ('cash','cod_cash','cod_courier','bank','mobile_wallet','card','other')
   or length(v_reason) not between 1 and 2000
   or p_allocations is null or jsonb_typeof(p_allocations)<>'array'
   or jsonb_array_length(p_allocations) not between 1 and 100
   or v_delivery<0 or v_fee<0 or p_other_adjustment_amount is null
   or length(v_allocation_reason) not between 3 and 2000 then
   raise exception 'Refund approval breakdown is invalid' using errcode='22023';
 end if;
 if exists(select 1 from jsonb_array_elements(p_allocations) x
   where jsonb_typeof(x)<>'object' or nullif(btrim(x->>'return_item_id'),'') is null
     or coalesce(x->>'accepted_quantity','') !~ '^[1-9][0-9]{0,3}$'
     or coalesce(x->>'item_refund_amount','') !~ '^[0-9]+(\.[0-9]{1,2})?$'
     or coalesce(x->>'discount_deduction','') !~ '^[0-9]+(\.[0-9]{1,2})?$'
     or (x->>'discount_deduction')::numeric>(x->>'item_refund_amount')::numeric
     or length(btrim(coalesce(x->>'reason',''))) not between 3 and 500) then
   raise exception 'Each accepted return item requires a valid item refund, discount deduction and reason' using errcode='22023';
 end if;
 if (select count(*) from jsonb_array_elements(p_allocations))<>
   (select count(distinct x->>'return_item_id') from jsonb_array_elements(p_allocations) x) then
   raise exception 'Duplicate refund item allocations are not allowed' using errcode='22023';
 end if;
 select jsonb_agg(jsonb_build_object(
   'return_item_id',(x->>'return_item_id')::uuid,
   'accepted_quantity',(x->>'accepted_quantity')::integer,
   'item_refund_amount',(x->>'item_refund_amount')::numeric,
   'discount_deduction',(x->>'discount_deduction')::numeric,
   'reason',btrim(x->>'reason')
 ) order by x->>'return_item_id')
 into v_allocations from jsonb_array_elements(p_allocations) x;
 select coalesce(sum((x->>'item_refund_amount')::numeric-(x->>'discount_deduction')::numeric),0)
   +v_delivery+v_fee+v_other
 into v_calculated from jsonb_array_elements(v_allocations) x;
 if v_calculated<=0 or v_calculated<>v_amount then
   raise exception 'Refund total must exactly equal item net refunds plus delivery, fee and other adjustments' using errcode='23514';
 end if;

 perform pg_advisory_xact_lock(hashtextextended('own:refund-approval-v2:'||p_request_id::text,0));
 select * into v_existing from own_business.customer_refund_approval_requests where request_id=p_request_id;
 v_fingerprint:=md5(jsonb_build_object(
   'order_id',p_order_id,'return_id',p_return_id,'collection_id',p_collection_id,
   'amount',v_amount,'method',v_method,'payment_channel',v_channel,'reason',v_reason,
   'allocations',v_allocations,'delivery_refund_amount',v_delivery,
   'fee_refund_amount',v_fee,'other_adjustment_amount',v_other,
   'allocation_reason',v_allocation_reason
 )::text);
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Refund approval request ID reused with different breakdown' using errcode='23505';
   end if;
   return jsonb_build_object('approval_request_id',v_existing.id,'status',v_existing.status,
     'version',v_existing.version,'idempotent_replay',true);
 end if;

 perform 1 from own_business.orders o
 join own_business.order_lifecycle l on l.order_id=o.id
 join own_business.order_shipments s on s.order_id=o.id
 where o.id=p_order_id and l.current_status='delivered'
   and s.status='delivered' and s.delivery_proof_reference<>''
 for update of o,l,s;
 if not found then raise exception 'Refund approval requires a delivered Own order with POD' using errcode='22023'; end if;

 if not exists(
   select 1 from own_business.customer_returns r
   where r.id=p_return_id and r.order_id=p_order_id
 ) then raise exception 'Own customer return not found' using errcode='P0002'; end if;
 select count(*)::integer into v_qc
 from own_business.customer_return_items ri
 join own_business.customer_return_qc qc on qc.return_item_id=ri.id
 where ri.return_id=p_return_id and qc.accepted_quantity>0;
 if v_qc=0 or exists(
   select 1 from own_business.customer_return_items ri
   left join own_business.customer_return_qc qc on qc.return_item_id=ri.id
   where ri.return_id=p_return_id and qc.id is null
 ) then
   raise exception 'Refund approval requires completed return QC with accepted quantity' using errcode='23514';
 end if;
 if (select count(*) from jsonb_array_elements(v_allocations))<>v_qc or exists(
   select 1 from jsonb_array_elements(v_allocations) x
   left join own_business.customer_return_items ri on ri.id=(x->>'return_item_id')::uuid
   left join own_business.customer_return_qc qc on qc.return_item_id=ri.id
   where ri.id is null or ri.return_id<>p_return_id
     or qc.accepted_quantity<>(x->>'accepted_quantity')::integer or qc.accepted_quantity<=0
 ) then
   raise exception 'Refund item allocation must cover every QC-accepted return item using its exact accepted quantity' using errcode='23514';
 end if;

 select * into v_collection from own_business.customer_collections
 where id=p_collection_id and order_id=p_order_id for update;
 if not found then raise exception 'Actual Own customer collection not found' using errcode='P0002'; end if;
 select coalesce(sum(rf.amount),0) into v_refunded
 from own_business.customer_refunds rf where rf.collection_id=p_collection_id;
 select coalesce(sum(ar.amount),0) into v_reserved
 from own_business.customer_refund_approval_requests ar
 where ar.collection_id=p_collection_id and ar.status in ('pending','approved');
 if v_amount>v_collection.amount-v_refunded-v_reserved then
   raise exception 'Refund approval exceeds unrefunded and unreserved collection balance' using errcode='23514';
 end if;

 insert into own_business.customer_refund_approval_requests(
   request_id,request_fingerprint,order_id,return_id,collection_id,amount,
   method,payment_channel,reason,requested_by,delivery_refund_amount,
   fee_refund_amount,other_adjustment_amount,allocation_reason
 ) values(
   p_request_id,v_fingerprint,p_order_id,p_return_id,p_collection_id,v_amount,
   v_method,v_channel,v_reason,auth.uid(),v_delivery,v_fee,v_other,v_allocation_reason
 ) returning * into v_approval;

 insert into own_business.customer_refund_approval_item_allocations(
   approval_request_id,return_item_id,accepted_quantity_snapshot,
   item_refund_amount,discount_deduction,reason
 )
 select v_approval.id,(x->>'return_item_id')::uuid,(x->>'accepted_quantity')::integer,
   (x->>'item_refund_amount')::numeric,(x->>'discount_deduction')::numeric,btrim(x->>'reason')
 from jsonb_array_elements(v_allocations) x;

 insert into own_business.customer_refund_approval_events(
   action_request_id,approval_request_id,order_id,event_type,actor_id,reason,payload
 ) values(
   p_request_id,v_approval.id,p_order_id,'request_created',auth.uid(),v_reason,
   jsonb_build_object('amount',v_amount,'collection_id',p_collection_id,'return_id',p_return_id,
     'method',v_method,'payment_channel',v_channel,'item_allocations',v_allocations,
     'delivery_refund_amount',v_delivery,'fee_refund_amount',v_fee,
     'other_adjustment_amount',v_other,'allocation_reason',v_allocation_reason)
 );
 return jsonb_build_object('approval_request_id',v_approval.id,'status',v_approval.status,
   'version',v_approval.version,'idempotent_replay',false);
end $$;

-- Replace the approval list projection with the immutable item allocation breakdown.
create or replace function private.admin_list_own_customer_refund_approvals(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_rows jsonb;
 v_total integer;
 v_limit constant integer:=100;
 v_event_limit constant integer:=30;
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then raise exception 'Own order not found' using errcode='P0002'; end if;
 select count(*)::integer into v_total from own_business.customer_refund_approval_requests a where a.order_id=p_order_id;
 select coalesce(jsonb_agg(page.row_json order by page.created_at desc,page.approval_id desc),'[]'::jsonb)
 into v_rows
 from (
   select a.id as approval_id,a.created_at,
     jsonb_build_object(
       'approval_request_id',a.id,'request_id',a.request_id,'return_id',a.return_id,
       'collection_id',a.collection_id,'amount',a.amount,'method',a.method,
       'payment_channel',a.payment_channel,'reason',a.reason,'requested_by',a.requested_by,
       'status',a.status,'approved_by',a.approved_by,'decision_reason',a.decision_reason,
       'decided_at',a.decided_at,'executed_refund_id',a.executed_refund_id,
       'version',a.version,'created_at',a.created_at,
       'delivery_refund_amount',a.delivery_refund_amount,'fee_refund_amount',a.fee_refund_amount,
       'other_adjustment_amount',a.other_adjustment_amount,'allocation_reason',a.allocation_reason,
       'item_allocations',coalesce((
         select jsonb_agg(jsonb_build_object(
           'return_item_id',ia.return_item_id,'accepted_quantity',ia.accepted_quantity_snapshot,
           'item_refund_amount',ia.item_refund_amount,'discount_deduction',ia.discount_deduction,
           'reason',ia.reason) order by ia.return_item_id)
         from own_business.customer_refund_approval_item_allocations ia
         where ia.approval_request_id=a.id
       ),'[]'::jsonb),
       'events',coalesce((
         select jsonb_agg(jsonb_build_object(
           'event_id',e.id,'event_type',e.event_type,'actor_id',e.actor_id,
           'reason',e.reason,'created_at',e.created_at)
           order by e.created_at desc,e.id desc)
         from (select e.* from own_business.customer_refund_approval_events e
           where e.approval_request_id=a.id order by e.created_at desc,e.id desc limit v_event_limit) e
       ),'[]'::jsonb),
       'event_total_count',(select count(*)::integer from own_business.customer_refund_approval_events e where e.approval_request_id=a.id),
       'event_history_truncated',(select count(*)>v_event_limit from own_business.customer_refund_approval_events e where e.approval_request_id=a.id)
     ) as row_json
   from own_business.customer_refund_approval_requests a
   where a.order_id=p_order_id order by a.created_at desc,a.id desc limit v_limit
 ) page;
 return jsonb_build_object('approvals',v_rows,'total_count',v_total,'page_limit',v_limit,'has_more',v_total>v_limit);
end $$;

revoke all on function private.admin_request_own_customer_refund_approval(uuid,text,uuid,uuid,numeric,text,text,text)
 from public,anon,authenticated;
revoke all on function public.admin_request_own_customer_refund_approval(uuid,text,uuid,uuid,numeric,text,text,text)
 from public,anon,authenticated;
revoke all on function private.admin_request_own_customer_refund_approval_v2(uuid,text,uuid,uuid,numeric,text,text,text,jsonb,numeric,numeric,numeric,text)
 from public,anon,authenticated;
grant execute on function private.admin_request_own_customer_refund_approval_v2(uuid,text,uuid,uuid,numeric,text,text,text,jsonb,numeric,numeric,numeric,text)
 to authenticated;
create or replace function public.admin_request_own_customer_refund_approval_v2(
 p_request_id uuid,p_order_id text,p_return_id uuid,p_collection_id uuid,
 p_amount numeric,p_method text,p_payment_channel text,p_reason text,
 p_allocations jsonb,p_delivery_refund_amount numeric,p_fee_refund_amount numeric,
 p_other_adjustment_amount numeric,p_allocation_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_request_own_customer_refund_approval_v2(
 $1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13
) $$;
revoke all on function public.admin_request_own_customer_refund_approval_v2(uuid,text,uuid,uuid,numeric,text,text,text,jsonb,numeric,numeric,numeric,text)
 from public,anon;
grant execute on function public.admin_request_own_customer_refund_approval_v2(uuid,text,uuid,uuid,numeric,text,text,text,jsonb,numeric,numeric,numeric,text)
 to authenticated;

comment on table own_business.customer_refund_approval_item_allocations is
'Explicit finance-entered per-return-item refund and discount allocation snapshots, immutable after approval request creation.';
