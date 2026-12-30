-- Allow QC-accepted customer return quantities to re-enter Own inventory through
-- the same immutable recovery/adjustment ledger, without exceeding accepted return QC.

alter table own_business.order_stock_recovery_receipts
  drop constraint if exists order_stock_recovery_receipts_source_check;
alter table own_business.order_stock_recovery_receipts
  add constraint order_stock_recovery_receipts_source_check
  check (source in ('pre_dispatch_recovery', 'return_to_origin', 'customer_return'));

create or replace function private.guard_own_order_stock_recovery_source()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_status text;
begin
  select l.current_status into v_status
  from own_business.order_lifecycle l where l.order_id = new.order_id;

  if new.source = 'pre_dispatch_recovery' then
    if v_status not in ('pending', 'confirmed', 'processing', 'packed')
       or exists (
         select 1 from own_business.order_shipments s
         where s.order_id = new.order_id
           and s.status in ('dispatched', 'delivered', 'returned_to_origin')
       ) then
      raise exception 'Pre-dispatch stock recovery is not allowed for this order state'
        using errcode = '23514';
    end if;
  elsif new.source = 'return_to_origin' then
    if v_status <> 'dispatched' or not exists (
      select 1 from own_business.order_shipments s
      where s.order_id = new.order_id and s.status = 'returned_to_origin'
    ) then
      raise exception 'Return-to-origin stock recovery requires a returned dispatched shipment'
        using errcode = '23514';
    end if;
  elsif new.source = 'customer_return' then
    if v_status <> 'delivered' or not exists (
      select 1 from own_business.order_shipments s
      where s.order_id = new.order_id and s.status = 'delivered'
        and s.delivery_proof_reference <> ''
    ) or not exists (
      select 1
      from own_business.customer_returns r
      join own_business.customer_return_items ri on ri.return_id = r.id
      join own_business.customer_return_qc qc on qc.return_item_id = ri.id
      where r.order_id = new.order_id and qc.accepted_quantity > 0
    ) then
      raise exception 'Customer return stock recovery requires delivered order and accepted return QC'
        using errcode = '23514';
    end if;
  end if;
  return new;
end;
$$;

create or replace function private.guard_own_customer_return_stock_recovery_item()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_source text;
  v_order_id text;
  v_order_item_id uuid;
  v_accepted_total integer := 0;
  v_returned_total integer := 0;
  v_already_recovered integer := 0;
  v_already_received integer := 0;
begin
  select r.source, r.order_id into v_source, v_order_id
  from own_business.order_stock_recovery_receipts r
  where r.id = new.receipt_id;
  if v_source <> 'customer_return' then
    return new;
  end if;

  select l.order_item_id into v_order_item_id
  from own_business.order_stock_consumption_links l
  where l.id = new.consumption_link_id and l.order_id = v_order_id;
  if not found then
    raise exception 'Customer return recovery line does not match the order'
      using errcode = 'P0002';
  end if;

  select coalesce(sum(ri.returned_quantity), 0)::integer into v_returned_total
  from own_business.customer_returns r
  join own_business.customer_return_items ri on ri.return_id = r.id
  where r.order_id = v_order_id and ri.order_item_id = v_order_item_id;

  select coalesce(sum(qc.accepted_quantity), 0)::integer into v_accepted_total
  from own_business.customer_returns r
  join own_business.customer_return_items ri on ri.return_id = r.id
  join own_business.customer_return_qc qc on qc.return_item_id = ri.id
  where r.order_id = v_order_id and ri.order_item_id = v_order_item_id;

  select coalesce(sum(ri.received_quantity), 0)::integer,
         coalesce(sum(ri.accepted_quantity), 0)::integer
    into v_already_received, v_already_recovered
  from own_business.order_stock_recovery_items ri
  join own_business.order_stock_recovery_receipts r on r.id = ri.receipt_id
  join own_business.order_stock_consumption_links l on l.id = ri.consumption_link_id
  where r.order_id = v_order_id and r.source = 'customer_return'
    and l.order_item_id = v_order_item_id;

  if new.received_quantity > (v_returned_total - v_already_received) then
    raise exception 'Received stock cannot exceed total customer-return quantity'
      using errcode = '23514';
  end if;
  if new.accepted_quantity > (v_accepted_total - v_already_recovered) then
    raise exception 'Stock recovery cannot exceed customer-return QC accepted quantity'
      using errcode = '23514';
  end if;
  return new;
end;
$$;

revoke all on function private.guard_own_customer_return_stock_recovery_item()
from public, anon, authenticated;
drop trigger if exists own_customer_return_stock_recovery_item_guard
  on own_business.order_stock_recovery_items;
create trigger own_customer_return_stock_recovery_item_guard
before insert on own_business.order_stock_recovery_items
for each row execute function private.guard_own_customer_return_stock_recovery_item();

create or replace function private.admin_receive_own_customer_return_stock_recovery(
  p_order_id text,
  p_idempotency_key uuid,
  p_reason text,
  p_evidence_reference text,
  p_items jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_actor uuid := auth.uid();
  v_reason text := btrim(coalesce(p_reason, ''));
  v_evidence text := btrim(coalesce(p_evidence_reference, ''));
  v_items jsonb;
  v_fingerprint text;
  v_existing own_business.order_stock_recovery_receipts%rowtype;
  v_receipt_id uuid;
  v_item record;
  v_link own_business.order_stock_consumption_links%rowtype;
  v_stock integer;
  v_after integer;
  v_adjustment_id uuid;
  v_received integer := 0;
  v_accepted integer := 0;
  v_rejected integer := 0;
begin
  if v_actor is null or not private.can_manage_orders() or not private.can_manage_products() then
    raise exception 'Order and product management permissions required'
      using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null
     or p_idempotency_key is null or v_reason = ''
     or char_length(v_reason) > 2000 or v_evidence = ''
     or char_length(v_evidence) > 500
     or p_items is null or jsonb_typeof(p_items) <> 'array'
     or jsonb_array_length(p_items) not between 1 and 100 then
    raise exception 'Invalid customer return stock recovery request'
      using errcode = '22023';
  end if;
  if exists (
    select 1 from jsonb_array_elements(p_items) item
    where nullif(btrim(item->>'consumption_link_id'), '') is null
       or coalesce(item->>'received_quantity', '') !~ '^[0-9]{1,9}$'
       or coalesce(item->>'accepted_quantity', '') !~ '^[0-9]{1,9}$'
       or coalesce(item->>'condition', '') not in ('good', 'damaged', 'missing', 'incomplete', 'other')
       or char_length(coalesce(item->>'note', '')) > 1000
  ) then
    raise exception 'Customer return recovery line values are invalid'
      using errcode = '22023';
  end if;
  if (select count(*) from jsonb_array_elements(p_items))
     <> (select count(distinct item->>'consumption_link_id') from jsonb_array_elements(p_items) item) then
    raise exception 'Duplicate recovery line is not allowed' using errcode = '22023';
  end if;

  select jsonb_agg(jsonb_build_object(
    'consumption_link_id', btrim(item->>'consumption_link_id'),
    'received_quantity', (item->>'received_quantity')::integer,
    'accepted_quantity', (item->>'accepted_quantity')::integer,
    'condition', item->>'condition',
    'note', btrim(coalesce(item->>'note', ''))
  ) order by item->>'consumption_link_id')
  into v_items from jsonb_array_elements(p_items) item;

  v_fingerprint := md5(jsonb_build_object(
    'order_id', p_order_id, 'source', 'customer_return',
    'reason', v_reason, 'evidence_reference', v_evidence, 'items', v_items
  )::text);

  perform 1 from own_business.orders o
  join own_business.order_lifecycle l on l.order_id = o.id
  join own_business.order_shipments s on s.order_id = o.id
  where o.id = p_order_id and l.current_status = 'delivered'
    and s.status = 'delivered' and s.delivery_proof_reference <> ''
  for update of o, l, s;
  if not found then
    raise exception 'Customer return recovery requires delivered Own order with POD'
      using errcode = '22023';
  end if;

  select * into v_existing
  from own_business.order_stock_recovery_receipts
  where created_by = v_actor and idempotency_key = p_idempotency_key;
  if found then
    if v_existing.request_fingerprint <> v_fingerprint or v_existing.order_id <> p_order_id then
      raise exception 'Recovery idempotency key was reused with different details'
        using errcode = '23505';
    end if;
    return private.admin_get_own_order_stock_recovery(p_order_id);
  end if;

  insert into own_business.order_stock_recovery_receipts(
    order_id, source, idempotency_key, request_fingerprint,
    reason, evidence_reference, created_by
  ) values (
    p_order_id, 'customer_return', p_idempotency_key, v_fingerprint,
    v_reason, v_evidence, v_actor
  ) returning id into v_receipt_id;

  for v_item in
    select (item->>'consumption_link_id')::uuid as consumption_link_id,
           (item->>'received_quantity')::integer as received_quantity,
           (item->>'accepted_quantity')::integer as accepted_quantity,
           item->>'condition' as condition,
           btrim(coalesce(item->>'note', '')) as note
    from jsonb_array_elements(v_items) item
    order by item->>'consumption_link_id'
  loop
    select * into v_link
    from own_business.order_stock_consumption_links l
    where l.id = v_item.consumption_link_id and l.order_id = p_order_id
    for update;
    if not found then
      raise exception 'Consumed stock reference does not belong to this Own order'
        using errcode = 'P0002';
    end if;
    if v_item.received_quantity > (v_link.consumed_quantity - v_link.recovered_quantity)
       or v_item.accepted_quantity > v_item.received_quantity
       or (v_item.accepted_quantity > 0 and v_item.condition <> 'good')
       or (v_item.accepted_quantity = 0 and v_item.condition = 'good') then
      raise exception 'Received/accepted quantities or QC condition are inconsistent'
        using errcode = '22023';
    end if;

    insert into own_business.order_stock_recovery_items(
      receipt_id, consumption_link_id, product_id, outstanding_before,
      received_quantity, accepted_quantity, rejected_quantity,
      condition, note, qc_by
    ) values (
      v_receipt_id, v_link.id, v_link.product_id,
      v_link.consumed_quantity - v_link.recovered_quantity,
      v_item.received_quantity, v_item.accepted_quantity,
      v_item.received_quantity - v_item.accepted_quantity,
      v_item.condition, v_item.note, v_actor
    );

    if v_item.accepted_quantity > 0 then
      select coalesce(p.stock, 0) into v_stock
      from own_business.products p where p.id = v_link.product_id for update;
      if not found then
        raise exception 'Own Business product for recovery was not found'
          using errcode = 'P0002';
      end if;
      v_after := v_stock + v_item.accepted_quantity;
      update own_business.products
      set stock = v_after, updated_at = now()
      where id = v_link.product_id;

      insert into own_business.inventory_adjustments(
        product_id, quantity_delta, unit_cost_snapshot,
        stock_before, stock_after, reason, created_by
      ) values (
        v_link.product_id, v_item.accepted_quantity,
        v_link.unit_cost_snapshot, v_stock, v_after,
        'Own customer return stock recovery: ' || v_receipt_id, v_actor
      ) returning id into v_adjustment_id;

      update own_business.order_stock_recovery_items
      set inventory_adjustment_id = v_adjustment_id
      where receipt_id = v_receipt_id and consumption_link_id = v_link.id;

      update own_business.order_stock_consumption_links
      set recovered_quantity = recovered_quantity + v_item.accepted_quantity
      where id = v_link.id;
    end if;
    v_received := v_received + v_item.received_quantity;
    v_accepted := v_accepted + v_item.accepted_quantity;
    v_rejected := v_rejected + (v_item.received_quantity - v_item.accepted_quantity);
  end loop;

  insert into own_business.order_stock_recovery_events(
    order_id, receipt_id, event_type, actor_id, reason, payload
  ) values (
    p_order_id, v_receipt_id, 'stock_recovery_received', v_actor, v_reason,
    jsonb_build_object(
      'source', 'customer_return', 'received_quantity', v_received,
      'accepted_quantity', v_accepted, 'rejected_quantity', v_rejected,
      'line_count', jsonb_array_length(v_items)
    )
  );
  return private.admin_get_own_order_stock_recovery(p_order_id);
end;
$$;

revoke all on function private.admin_receive_own_customer_return_stock_recovery(
  text,uuid,text,text,jsonb
) from public, anon, authenticated;
grant execute on function private.admin_receive_own_customer_return_stock_recovery(
  text,uuid,text,text,jsonb
) to authenticated;

create or replace function public.admin_receive_own_customer_return_stock_recovery(
  p_order_id text, p_idempotency_key uuid, p_reason text,
  p_evidence_reference text, p_items jsonb
)
returns jsonb language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_receive_own_customer_return_stock_recovery(
  p_order_id, p_idempotency_key, p_reason, p_evidence_reference, p_items
) $$;

revoke all on function public.admin_receive_own_customer_return_stock_recovery(
  text,uuid,text,text,jsonb
) from public, anon;
grant execute on function public.admin_receive_own_customer_return_stock_recovery(
  text,uuid,text,text,jsonb
) to authenticated;
