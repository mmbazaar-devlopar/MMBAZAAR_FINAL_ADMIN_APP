-- Order stock consumption is now paired with an explicit bin release in the same transaction.
alter table private.own_warehouse_bin_stock_events
  add column if not exists source_order_id text
  references own_business.orders(id) on delete restrict;
create index if not exists own_bin_stock_events_source_order_idx
  on private.own_warehouse_bin_stock_events(source_order_id,product_id,created_at desc)
  where source_order_id is not null;

create or replace function private.admin_consume_own_order_stock_with_bins(
 p_order_id text,p_bin_assignments jsonb
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_assignments jsonb;
 v_item record;
 v_assignment record;
 v_stock integer;
 v_unit_cost numeric(12,2);
 v_stock_after integer;
 v_total integer;
 v_bin_before integer;
 v_assignment_count integer;
 v_reserved_count integer;
 v_adjustment_id uuid;
 v_event_id uuid;
 v_event_fingerprint text;
 v_event_reason text;
begin
 if not private.can_manage_orders() or not private.can_manage_products() then
   raise exception 'Order and product management permissions required' using errcode='42501';
 end if;
 if nullif(btrim(coalesce(p_order_id,'')),'') is null or
    p_bin_assignments is null or jsonb_typeof(p_bin_assignments)<>'array' or
    jsonb_array_length(p_bin_assignments) not between 1 and 100 then
   raise exception 'Order stock consumption requires explicit bin assignments' using errcode='22023';
 end if;

 perform 1 from own_business.orders where id=p_order_id for update;
 if not found then raise exception 'Own Business order not found' using errcode='P0002'; end if;

 -- Safe replay only when the previous transaction already wrote every bin release.
 if not exists(select 1 from own_business.order_stock_reservations
   where order_id=p_order_id and status='active') and
   exists(select 1 from own_business.order_stock_reservations
   where order_id=p_order_id and status='consumed') then
   if exists(
     select 1
     from (
       select product_id,sum(quantity)::integer as consumed_quantity
       from own_business.order_stock_reservations
       where order_id=p_order_id and status='consumed'
       group by product_id
     ) c
     left join (
       select product_id,sum(quantity)::integer as released_quantity
       from private.own_warehouse_bin_stock_events
       where source_order_id=p_order_id and event_type='release'
       group by product_id
     ) b using(product_id)
     where coalesce(b.released_quantity,0)<>c.consumed_quantity
   ) then
     raise exception 'Previously consumed order stock has no complete bin ledger; manual reconciliation is required'
       using errcode='55000';
   end if;
   return jsonb_build_object('order_id',p_order_id,'status','consumed','idempotent_replay',true);
 end if;

 if not exists(select 1 from own_business.order_stock_reservations
   where order_id=p_order_id and status='active' and expires_at>now()) or
   exists(select 1 from own_business.order_stock_reservations
   where order_id=p_order_id and status='active' and expires_at<=now()) then
   raise exception 'A complete, unexpired stock reservation is required' using errcode='22023';
 end if;

 if exists(
   select 1 from jsonb_array_elements(p_bin_assignments) item
   where jsonb_typeof(item)<>'object'
     or nullif(btrim(item->>'product_id'),'') is null
     or nullif(btrim(item->>'bin_id'),'') is null
     or coalesce(item->>'quantity','') !~ '^[1-9][0-9]{0,8}$'
 ) then
   raise exception 'Every bin assignment needs a product, active bin and positive quantity' using errcode='22023';
 end if;

 select jsonb_agg(jsonb_build_object(
   'product_id',a.product_id,'bin_id',a.bin_id,'quantity',a.quantity
 ) order by a.product_id,a.bin_id)
 into v_assignments
 from (
   select btrim(item->>'product_id') as product_id,
     (item->>'bin_id')::uuid as bin_id,
     sum((item->>'quantity')::integer)::integer as quantity
   from jsonb_array_elements(p_bin_assignments) item
   group by btrim(item->>'product_id'),(item->>'bin_id')::uuid
 ) a;
 select jsonb_array_length(v_assignments) into v_assignment_count;

 if exists(
   with expected as (
     select product_id,sum(quantity)::integer quantity
     from own_business.order_stock_reservations
     where order_id=p_order_id and status='active' and expires_at>now()
     group by product_id
   ), provided as (
     select item->>'product_id' product_id,sum((item->>'quantity')::integer)::integer quantity
     from jsonb_array_elements(v_assignments) item group by item->>'product_id'
   )
   select 1 from expected e full join provided p using(product_id)
   where coalesce(e.quantity,0)<>coalesce(p.quantity,0)
 ) then
   raise exception 'Bin assignments must exactly cover every reserved product quantity' using errcode='22023';
 end if;

 -- Lock all affected products first, then all bins/warehouses in deterministic order.
 perform 1
 from own_business.products p
 join (select distinct r.product_id from own_business.order_stock_reservations r
       where r.order_id=p_order_id and r.status='active') x on x.product_id=p.id
 order by p.id for update of p;

 perform 1
 from own_business.warehouse_locations l
 join own_business.warehouses w on w.id=l.warehouse_id
 join (select distinct (item->>'bin_id')::uuid bin_id from jsonb_array_elements(v_assignments) item) a
   on a.bin_id=l.id
 where l.location_type='bin' and l.status='active' and w.status='active'
 order by l.id for share of l,w;

 if (select count(*) from own_business.warehouse_locations l
     join own_business.warehouses w on w.id=l.warehouse_id
     join (select distinct (item->>'bin_id')::uuid bin_id from jsonb_array_elements(v_assignments) item) a
       on a.bin_id=l.id
     where l.location_type='bin' and l.status='active' and w.status='active')
    <> (select count(distinct (item->>'bin_id')::uuid) from jsonb_array_elements(v_assignments) item) then
   raise exception 'Every assigned Bin and its Warehouse must be active' using errcode='55000';
 end if;

 for v_item in
   select r.product_id,sum(r.quantity)::integer as quantity
   from own_business.order_stock_reservations r
   where r.order_id=p_order_id and r.status='active' and r.expires_at>now()
   group by r.product_id order by r.product_id
 loop
   select coalesce(p.stock,0),coalesce(p.purchase_price,0)
   into v_stock,v_unit_cost
   from own_business.products p
   where p.id=v_item.product_id and p.supplier_id='own'
   for update;
   if not found or v_stock<v_item.quantity then
     raise exception 'Reserved Own stock is no longer available' using errcode='22023';
   end if;
   v_total:=private.own_bin_stock_allocated_total(v_item.product_id);
   if v_total>v_stock then
     raise exception 'Bin allocation exceeds aggregate stock; release the discrepancy before dispatch' using errcode='55000';
   end if;
   if (select coalesce(sum((item->>'quantity')::integer),0)
       from jsonb_array_elements(v_assignments) item
       where item->>'product_id'=v_item.product_id)<>v_item.quantity then
     raise exception 'Bin assignments do not match reserved product quantity' using errcode='22023';
   end if;

   for v_assignment in
     select (item->>'bin_id')::uuid as bin_id,(item->>'quantity')::integer as quantity
     from jsonb_array_elements(v_assignments) item
     where item->>'product_id'=v_item.product_id
     order by (item->>'bin_id')::uuid
   loop
     v_bin_before:=private.own_bin_stock_balance(v_assignment.bin_id,v_item.product_id);
     if v_bin_before<v_assignment.quantity then
       raise exception 'Selected Bin does not contain enough allocated stock for this order' using errcode='22023';
     end if;
   end loop;

   v_stock_after:=v_stock-v_item.quantity;
   update own_business.products set stock=v_stock_after,updated_at=now()
   where id=v_item.product_id;

   insert into own_business.inventory_adjustments(
     product_id,quantity_delta,unit_cost_snapshot,stock_before,stock_after,reason,created_by
   ) values(
     v_item.product_id,-v_item.quantity,v_unit_cost,v_stock,v_stock_after,
     'Own order stock consumed: '||p_order_id,auth.uid()
   ) returning id into v_adjustment_id;

   update own_business.order_stock_reservations
   set status='consumed',updated_at=now()
   where order_id=p_order_id and product_id=v_item.product_id
     and status='active' and expires_at>now();

   insert into own_business.order_stock_reservation_events(
     reservation_id,order_id,event_type,quantity,actor_id,reason
   )
   select r.id,p_order_id,'consumed',r.quantity,auth.uid(),
     'Own Business stock deducted; adjustment '||v_adjustment_id
   from own_business.order_stock_reservations r
   where r.order_id=p_order_id and r.product_id=v_item.product_id
     and r.status='consumed'
     and not exists(select 1 from own_business.order_stock_reservation_events e
       where e.reservation_id=r.id and e.event_type='consumed');

   for v_assignment in
     select (item->>'bin_id')::uuid as bin_id,(item->>'quantity')::integer as quantity
     from jsonb_array_elements(v_assignments) item
     where item->>'product_id'=v_item.product_id
     order by (item->>'bin_id')::uuid
   loop
     v_total:=private.own_bin_stock_allocated_total(v_item.product_id);
     v_bin_before:=private.own_bin_stock_balance(v_assignment.bin_id,v_item.product_id);
     v_event_reason:='Own order stock consumption: '||p_order_id;
     v_event_fingerprint:=md5(concat_ws('|','order_consume',p_order_id,v_item.product_id,
       v_assignment.bin_id::text,v_assignment.quantity::text,auth.uid()::text));
     insert into private.own_warehouse_bin_stock_events(
       request_id,request_fingerprint,event_type,product_id,from_bin_id,quantity,
       aggregate_stock_snapshot,allocated_total_before,allocated_total_after,
       from_bin_balance_before,from_bin_balance_after,reason,actor_id,source_order_id
     ) values(
       gen_random_uuid(),v_event_fingerprint,'release',v_item.product_id,v_assignment.bin_id,
       v_assignment.quantity,v_stock_after,v_total,v_total-v_assignment.quantity,
       v_bin_before,v_bin_before-v_assignment.quantity,v_event_reason,auth.uid(),p_order_id
     ) returning id into v_event_id;
   end loop;
 end loop;

 return jsonb_build_object('order_id',p_order_id,'status','consumed',
   'product_count',(select count(distinct product_id) from own_business.order_stock_reservations
     where order_id=p_order_id and status='consumed'),'idempotent_replay',false);
end $$;

-- Destination-less stock consumption is no longer available to authenticated clients.
create or replace function private.admin_consume_own_order_stock(p_order_id text)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 raise exception 'Explicit bin assignments are required before Own order stock can be consumed'
   using errcode='22023';
end $$;
revoke all on function private.admin_consume_own_order_stock(text) from public,anon,authenticated;
revoke all on function public.admin_consume_own_order_stock(text) from public,anon,authenticated;
revoke all on function private.admin_consume_own_order_stock_with_bins(text,jsonb) from public,anon,authenticated;
grant execute on function private.admin_consume_own_order_stock_with_bins(text,jsonb) to authenticated;

create or replace function public.admin_consume_own_order_stock_with_bins(
 p_order_id text,p_bin_assignments jsonb
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_consume_own_order_stock_with_bins($1,$2) $$;
revoke all on function public.admin_consume_own_order_stock_with_bins(text,jsonb) from public,anon;
grant execute on function public.admin_consume_own_order_stock_with_bins(text,jsonb) to authenticated;

create or replace function private.guard_own_order_bin_stock_before_dispatch()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 if new.current_status='dispatched' and old.current_status is distinct from 'dispatched' then
   if exists(select 1 from own_business.order_stock_reservations
     where order_id=new.order_id and status='active') then
     raise exception 'Consume all reserved stock with explicit Bin assignments before dispatch'
       using errcode='55000';
   end if;
   if not exists(select 1 from own_business.order_stock_reservations
     where order_id=new.order_id and status='consumed') then
     raise exception 'Order stock must be consumed from selected Bins before dispatch'
       using errcode='55000';
   end if;
   if exists(
     select 1
     from (
       select product_id,sum(quantity)::integer as consumed_quantity
       from own_business.order_stock_reservations
       where order_id=new.order_id and status='consumed'
       group by product_id
     ) c
     left join (
       select product_id,sum(quantity)::integer as released_quantity
       from private.own_warehouse_bin_stock_events
       where source_order_id=new.order_id and event_type='release'
       group by product_id
     ) b using(product_id)
     where coalesce(b.released_quantity,0)<>c.consumed_quantity
   ) then
     raise exception 'Order stock bin ledger is incomplete; dispatch is blocked'
       using errcode='55000';
   end if;
 end if;
 return new;
end $$;
revoke all on function private.guard_own_order_bin_stock_before_dispatch() from public,anon,authenticated;
drop trigger if exists own_order_bin_stock_before_dispatch on own_business.order_lifecycle;
create trigger own_order_bin_stock_before_dispatch
before update of current_status on own_business.order_lifecycle
for each row execute function private.guard_own_order_bin_stock_before_dispatch();

comment on column private.own_warehouse_bin_stock_events.source_order_id is
'Own order stock consumption provenance. A dispatch can proceed only when each consumed reservation quantity has a matching bin release ledger quantity.';
