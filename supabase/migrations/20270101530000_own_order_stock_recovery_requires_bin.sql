-- Every accepted Own order stock recovery must be assigned to an explicit active Bin.
alter table own_business.order_stock_recovery_receipts
  add column if not exists bin_assignment_fingerprint text
  check (bin_assignment_fingerprint is null or bin_assignment_fingerprint ~ '^[0-9a-f]{32}$');

create table if not exists own_business.order_stock_recovery_bin_batches (
  receipt_id uuid primary key references own_business.order_stock_recovery_receipts(id) on delete restrict,
  request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
  actor_id uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now()
);
create table if not exists own_business.order_stock_recovery_bin_assignments (
  id uuid primary key default gen_random_uuid(),
  receipt_id uuid not null references own_business.order_stock_recovery_receipts(id) on delete restrict,
  recovery_item_id uuid not null unique references own_business.order_stock_recovery_items(id) on delete restrict,
  consumption_link_id uuid not null references own_business.order_stock_consumption_links(id) on delete restrict,
  product_id text not null references own_business.products(id) on delete restrict,
  bin_id uuid not null references own_business.warehouse_locations(id) on delete restrict,
  quantity integer not null check(quantity>0),
  inventory_adjustment_id uuid not null references own_business.inventory_adjustments(id) on delete restrict,
  actor_id uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now()
);
create index if not exists own_order_recovery_bin_assignments_receipt_idx
  on own_business.order_stock_recovery_bin_assignments(receipt_id,created_at);
alter table own_business.order_stock_recovery_bin_batches enable row level security;
alter table own_business.order_stock_recovery_bin_assignments enable row level security;
revoke all on own_business.order_stock_recovery_bin_batches,
  own_business.order_stock_recovery_bin_assignments from public,anon,authenticated;

create or replace function private.prevent_own_recovery_bin_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin
 raise exception 'Own recovery bin assignment records are immutable' using errcode='55000';
end $$;
revoke all on function private.prevent_own_recovery_bin_mutation() from public,anon,authenticated;
drop trigger if exists own_recovery_bin_batches_immutable on own_business.order_stock_recovery_bin_batches;
create trigger own_recovery_bin_batches_immutable before update or delete
on own_business.order_stock_recovery_bin_batches for each row
execute function private.prevent_own_recovery_bin_mutation();
drop trigger if exists own_recovery_bin_assignments_immutable on own_business.order_stock_recovery_bin_assignments;
create trigger own_recovery_bin_assignments_immutable before update or delete
on own_business.order_stock_recovery_bin_assignments for each row
execute function private.prevent_own_recovery_bin_mutation();

create or replace function private.guard_own_recovery_item_bin_assignment()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_item own_business.order_stock_recovery_items%rowtype; v_assignment own_business.order_stock_recovery_bin_assignments%rowtype;
begin
 select * into v_item from own_business.order_stock_recovery_items where id=new.id;
 if not found then return null; end if;
 if v_item.accepted_quantity>0 then
   select * into v_assignment from own_business.order_stock_recovery_bin_assignments
   where recovery_item_id=v_item.id;
   if not found or v_assignment.quantity<>v_item.accepted_quantity
      or v_assignment.product_id<>v_item.product_id then
     raise exception 'Every accepted recovery quantity requires a matching immutable Bin assignment'
       using errcode='23514';
   end if;
   if not exists(
     select 1 from own_business.warehouse_locations l
     join own_business.warehouses w on w.id=l.warehouse_id
     where l.id=v_assignment.bin_id and l.location_type='bin'
       and l.status='active' and w.status='active'
   ) then
     raise exception 'Accepted recovery stock must be assigned to an active Bin in an active warehouse'
       using errcode='23514';
   end if;
 elsif exists(select 1 from own_business.order_stock_recovery_bin_assignments where recovery_item_id=v_item.id) then
   raise exception 'Rejected-only recovery line cannot have a Bin assignment' using errcode='23514';
 end if;
 return null;
end $$;
revoke all on function private.guard_own_recovery_item_bin_assignment() from public,anon,authenticated;
drop trigger if exists own_recovery_item_bin_assignment_required on own_business.order_stock_recovery_items;
create constraint trigger own_recovery_item_bin_assignment_required
after insert on own_business.order_stock_recovery_items
deferrable initially deferred
for each row execute function private.guard_own_recovery_item_bin_assignment();

create or replace function private.admin_receive_own_order_stock_recovery_with_bins(
 p_order_id text,p_idempotency_key uuid,p_source text,p_reason text,p_evidence_reference text,p_items jsonb
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_actor uuid:=auth.uid(); v_result jsonb; v_receipt_id uuid;
 v_existing_fingerprint text; v_bin_fingerprint text; v_bin_payload jsonb;
 v_item record; v_stock integer; v_total integer; v_bin_before integer;
 v_assignment_id uuid; v_event_id uuid; v_event_fingerprint text; v_event_reason text;
begin
 if v_actor is null or not private.can_manage_orders() or not private.can_manage_products() then
   raise exception 'Order and product management permissions required' using errcode='42501';
 end if;
 if p_items is null or jsonb_typeof(p_items)<>'array' or jsonb_array_length(p_items) not between 1 and 100 then
   raise exception 'Recovery items are required' using errcode='22023';
 end if;
 if exists(
   select 1 from jsonb_array_elements(p_items) item
   where (coalesce((item->>'accepted_quantity')::integer,0)>0 and
          nullif(btrim(item->>'bin_id'),'') is null)
      or (coalesce((item->>'accepted_quantity')::integer,0)=0 and
          nullif(btrim(item->>'bin_id'),'') is not null)
 ) then
   raise exception 'Every accepted recovery line needs one explicit Bin; rejected-only lines must not specify a Bin'
     using errcode='22023';
 end if;
 if exists(
   select 1 from jsonb_array_elements(p_items) item
   where nullif(btrim(item->>'bin_id'),'') is not null
     and (item->>'bin_id') !~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
 ) then raise exception 'Recovery Bin ID is invalid' using errcode='22023'; end if;

 select jsonb_agg(jsonb_build_object(
   'consumption_link_id',btrim(item->>'consumption_link_id'),
   'accepted_quantity',(item->>'accepted_quantity')::integer,
   'bin_id',case when nullif(btrim(item->>'bin_id'),'') is null then null else (item->>'bin_id')::uuid end
 ) order by item->>'consumption_link_id')
 into v_bin_payload from jsonb_array_elements(p_items) item;
 v_bin_fingerprint:=md5(v_bin_payload::text);

 select id,bin_assignment_fingerprint into v_receipt_id,v_existing_fingerprint
 from own_business.order_stock_recovery_receipts
 where created_by=v_actor and idempotency_key=p_idempotency_key;
 -- The canonical recovery routine validates the original payload and performs aggregate stock/QC updates.
 if p_source='customer_return' then
   v_result:=private.admin_receive_own_customer_return_stock_recovery(
     p_order_id,p_idempotency_key,p_reason,p_evidence_reference,p_items
   );
 else
   v_result:=private.admin_receive_own_order_stock_recovery(
     p_order_id,p_idempotency_key,p_source,p_reason,p_evidence_reference,p_items
   );
 end if;
 if v_receipt_id is null then
   select id,bin_assignment_fingerprint into v_receipt_id,v_existing_fingerprint
   from own_business.order_stock_recovery_receipts
   where created_by=v_actor and idempotency_key=p_idempotency_key;
 end if;
 if v_receipt_id is null then raise exception 'Stock recovery receipt was not created' using errcode='P0002'; end if;
 if v_existing_fingerprint is not null then
   if v_existing_fingerprint<>v_bin_fingerprint then
     raise exception 'Recovery idempotency key was reused with different Bin assignments' using errcode='23505';
   end if;
   return v_result;
 end if;

 insert into own_business.order_stock_recovery_bin_batches(receipt_id,request_fingerprint,actor_id)
 values(v_receipt_id,v_bin_fingerprint,v_actor);

 for v_item in
   select ri.id as recovery_item_id,ri.consumption_link_id,ri.product_id,ri.accepted_quantity,
     ri.inventory_adjustment_id,(input.item->>'bin_id')::uuid as bin_id
   from jsonb_array_elements(p_items) input(item)
   join own_business.order_stock_recovery_items ri
     on ri.consumption_link_id=(input.item->>'consumption_link_id')::uuid
    and ri.receipt_id=v_receipt_id
   where ri.accepted_quantity>0
   order by ri.product_id,ri.id
 loop
   select coalesce(stock,0) into v_stock
   from own_business.products where id=v_item.product_id and supplier_id='own' for update;
   if not found then raise exception 'Own recovery product not found' using errcode='P0002'; end if;
   perform 1 from own_business.warehouse_locations l
   join own_business.warehouses w on w.id=l.warehouse_id
   where l.id=v_item.bin_id and l.location_type='bin'
     and l.status='active' and w.status='active'
   for share of l,w;
   if not found then
     raise exception 'Select an active Bin in an active Own warehouse for every accepted recovery line'
       using errcode='55000';
   end if;
   v_total:=private.own_bin_stock_allocated_total(v_item.product_id);
   v_bin_before:=private.own_bin_stock_balance(v_item.bin_id,v_item.product_id);
   insert into own_business.order_stock_recovery_bin_assignments(
     receipt_id,recovery_item_id,consumption_link_id,product_id,bin_id,quantity,
     inventory_adjustment_id,actor_id
   ) values(
     v_receipt_id,v_item.recovery_item_id,v_item.consumption_link_id,v_item.product_id,
     v_item.bin_id,v_item.accepted_quantity,v_item.inventory_adjustment_id,v_actor
   ) returning id into v_assignment_id;
   v_event_fingerprint:=md5(concat_ws('|','order_recovery',v_receipt_id::text,
     v_item.recovery_item_id::text,v_item.bin_id::text,v_item.accepted_quantity::text,v_actor::text));
   v_event_reason:='Own order stock recovery receipt '||v_receipt_id::text;
   insert into private.own_warehouse_bin_stock_events(
     request_id,request_fingerprint,event_type,product_id,to_bin_id,quantity,
     aggregate_stock_snapshot,allocated_total_before,allocated_total_after,
     to_bin_balance_before,to_bin_balance_after,reason,actor_id,source_order_id
   ) values(
     v_item.recovery_item_id,v_event_fingerprint,'allocation',v_item.product_id,v_item.bin_id,
     v_item.accepted_quantity,v_stock,v_total,v_total+v_item.accepted_quantity,
     v_bin_before,v_bin_before+v_item.accepted_quantity,v_event_reason,v_actor,p_order_id
   ) returning id into v_event_id;
 end loop;

 if exists(
   select 1 from own_business.order_stock_recovery_items ri
   where ri.receipt_id=v_receipt_id and ri.accepted_quantity>0
     and not exists(select 1 from own_business.order_stock_recovery_bin_assignments a
       where a.recovery_item_id=ri.id)
 ) then raise exception 'Accepted recovery line is missing its Bin assignment' using errcode='23514'; end if;

 update own_business.order_stock_recovery_receipts
 set bin_assignment_fingerprint=v_bin_fingerprint
 where id=v_receipt_id and bin_assignment_fingerprint is null;

 return v_result;
end $$;

create or replace function private.admin_receive_own_customer_return_stock_recovery_with_bins(
 p_order_id text,p_idempotency_key uuid,p_reason text,p_evidence_reference text,p_items jsonb
) returns jsonb language sql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_receive_own_order_stock_recovery_with_bins(
 $1,$2,'customer_return',$3,$4,$5
) $$;

-- Expose the chosen Bin on recovery history without changing the original QC item record.
create or replace function private.admin_get_own_order_stock_recovery(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() or not private.can_manage_products() then
   raise exception 'Order and product management permissions required' using errcode='42501';
 end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then
   raise exception 'Own Business order not found' using errcode='P0002';
 end if;
 select jsonb_build_object(
   'order_id',p_order_id,
   'consumptions',coalesce((
     select jsonb_agg(jsonb_build_object(
       'consumption_link_id',l.id,'reservation_id',l.reservation_id,'order_item_id',l.order_item_id,
       'product_id',l.product_id,'product_title',oi.product_title_snapshot,
       'consumed_quantity',l.consumed_quantity,'recovered_quantity',l.recovered_quantity,
       'outstanding_quantity',l.consumed_quantity-l.recovered_quantity,
       'unit_cost_snapshot',l.unit_cost_snapshot
     ) order by oi.item_index)
     from own_business.order_stock_consumption_links l
     join own_business.order_items oi on oi.id=l.order_item_id
     where l.order_id=p_order_id
   ),'[]'::jsonb),
   'receipts',coalesce((
     select jsonb_agg(jsonb_build_object(
       'receipt_id',r.id,'source',r.source,'reason',r.reason,
       'evidence_reference',r.evidence_reference,'created_by',r.created_by,'created_at',r.created_at,
       'items',coalesce((
         select jsonb_agg(jsonb_build_object(
           'product_id',ri.product_id,'consumption_link_id',ri.consumption_link_id,
           'outstanding_before',ri.outstanding_before,'received_quantity',ri.received_quantity,
           'accepted_quantity',ri.accepted_quantity,'rejected_quantity',ri.rejected_quantity,
           'condition',ri.condition,'note',ri.note,'inventory_adjustment_id',ri.inventory_adjustment_id,
           'bin_id',(select a.bin_id from own_business.order_stock_recovery_bin_assignments a
             where a.recovery_item_id=ri.id),
           'qc_at',ri.qc_at
         ) order by ri.product_id)
         from own_business.order_stock_recovery_items ri where ri.receipt_id=r.id
       ),'[]'::jsonb)
     ) order by r.created_at desc)
     from own_business.order_stock_recovery_receipts r where r.order_id=p_order_id
   ),'[]'::jsonb)
 ) into v_result;
 return v_result;
end $$;

-- The original recovery records remain immutable. Bin assignment is the only append-only companion record.
create or replace function public.admin_receive_own_order_stock_recovery(
 p_order_id text,p_idempotency_key uuid,p_source text,p_reason text,p_evidence_reference text,p_items jsonb
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_receive_own_order_stock_recovery_with_bins(
 $1,$2,$3,$4,$5,$6
) $$;
create or replace function public.admin_receive_own_customer_return_stock_recovery(
 p_order_id text,p_idempotency_key uuid,p_reason text,p_evidence_reference text,p_items jsonb
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_receive_own_customer_return_stock_recovery_with_bins(
 $1,$2,$3,$4,$5
) $$;

revoke all on function private.admin_receive_own_order_stock_recovery(text,uuid,text,text,text,jsonb),
 private.admin_receive_own_customer_return_stock_recovery(text,uuid,text,text,jsonb)
 from public,anon,authenticated;
revoke all on function private.admin_receive_own_order_stock_recovery_with_bins(text,uuid,text,text,text,jsonb),
 private.admin_receive_own_customer_return_stock_recovery_with_bins(text,uuid,text,text,jsonb)
 from public,anon,authenticated;
grant execute on function private.admin_receive_own_order_stock_recovery_with_bins(text,uuid,text,text,text,jsonb),
 private.admin_receive_own_customer_return_stock_recovery_with_bins(text,uuid,text,text,jsonb)
 to authenticated;
revoke all on function public.admin_receive_own_order_stock_recovery(text,uuid,text,text,text,jsonb),
 public.admin_receive_own_customer_return_stock_recovery(text,uuid,text,text,jsonb)
 from public,anon;
grant execute on function public.admin_receive_own_order_stock_recovery(text,uuid,text,text,text,jsonb),
 public.admin_receive_own_customer_return_stock_recovery(text,uuid,text,text,jsonb)
 to authenticated;

comment on table own_business.order_stock_recovery_bin_assignments is
'Immutable explicit bin destination for each QC-accepted Own order recovery item. The paired bin allocation event and aggregate inventory adjustment are committed in the same transaction.';
