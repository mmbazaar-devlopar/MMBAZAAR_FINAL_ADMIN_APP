-- Extend channel-aware Own collection/refund writes for courier-collected COD receivables.
create or replace function private.admin_record_own_customer_collection_v2(
  p_request_id uuid,
  p_order_id text,
  p_amount numeric,
  p_method text,
  p_payment_channel text,
  p_transaction_ref text default '',
  p_note text default ''
)
returns uuid
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_id uuid;
  v_method text := btrim(coalesce(p_method, ''));
  v_order_id text := btrim(coalesce(p_order_id, ''));
  v_channel text := lower(btrim(coalesce(p_payment_channel, '')));
  v_reference text := btrim(coalesce(p_transaction_ref, ''));
  v_note text := btrim(coalesce(p_note, ''));
  v_inserted integer;
  v_existing own_business.customer_collection_requests%rowtype;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_request_id is null or v_order_id = '' then
    raise exception 'Collection request ID and Own order ID are required' using errcode = '22023';
  end if;
  if p_amount is null or p_amount <= 0 or p_amount <> round(p_amount, 2)
     or char_length(v_method) not between 1 and 50
     or v_channel not in ('cash', 'cod_cash', 'cod_courier', 'bank', 'mobile_wallet', 'card', 'other')
     or char_length(v_reference) > 200 or char_length(v_note) > 2000 then
    raise exception 'Collection amount, method or channel is invalid' using errcode = '22023';
  end if;

  insert into own_business.customer_collection_requests(
    request_id, actor_id, order_id, amount, method, transaction_ref, note, payment_channel
  ) values (
    p_request_id, auth.uid(), v_order_id, p_amount, v_method, v_reference, v_note, v_channel
  ) on conflict (request_id) do nothing;
  get diagnostics v_inserted = row_count;

  if v_inserted = 0 then
    select * into v_existing from own_business.customer_collection_requests
    where request_id = p_request_id for update;
    if v_existing.actor_id <> auth.uid()
       or v_existing.order_id <> v_order_id
       or v_existing.amount <> p_amount
       or v_existing.method <> v_method
       or v_existing.transaction_ref <> v_reference
       or v_existing.note <> v_note
       or v_existing.payment_channel <> v_channel then
      raise exception 'Collection request ID was already used for a different receipt'
        using errcode = '22023';
    end if;
    if v_existing.collection_id is null then
      raise exception 'Collection request is incomplete; reconcile the Own ledger before retrying'
        using errcode = '40001';
    end if;
    return v_existing.collection_id;
  end if;

  perform 1 from own_business.orders o where o.id = v_order_id for update;
  if not found then
    raise exception 'Own Business order was not found' using errcode = 'P0002';
  end if;
  if not exists (
    select 1 from own_business.order_items oi
    join own_business.products p on p.id = oi.product_id
    where oi.order_id = v_order_id and oi.source_owner = 'own'
      and p.supplier_id = 'own' and p.supplier_product_id is null
      and oi.quantity_snapshot > 0
  ) or exists (
    select 1 from own_business.order_items oi
    left join own_business.products p on p.id = oi.product_id
    where oi.order_id = v_order_id
      and (oi.source_owner <> 'own' or oi.quantity_snapshot is null
        or oi.quantity_snapshot <= 0 or p.id is null
        or p.supplier_id <> 'own' or p.supplier_product_id is not null)
  ) then
    raise exception 'Only a complete canonical Own Business order can receive an Own collection'
      using errcode = 'P0002';
  end if;

  insert into own_business.customer_collections(
    order_id, amount, method, transaction_ref, note, recorded_by, payment_channel
  ) values (
    v_order_id, p_amount, v_method, v_reference, v_note, auth.uid(), v_channel
  ) returning id into v_id;

  update own_business.customer_collection_requests
  set collection_id = v_id
  where request_id = p_request_id;
  return v_id;
end;
$$;


create or replace function private.admin_record_own_customer_refund_v2(
  p_request_id uuid,
  p_order_id text,
  p_return_id uuid,
  p_collection_id uuid,
  p_amount numeric,
  p_method text,
  p_payment_channel text,
  p_transaction_ref text,
  p_reason text
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_existing own_business.customer_refunds%rowtype;
  v_collection own_business.customer_collections%rowtype;
  v_refunded numeric(14,2);
  v_method text := btrim(coalesce(p_method, ''));
  v_channel text := lower(btrim(coalesce(p_payment_channel, '')));
  v_reference text := btrim(coalesce(p_transaction_ref, ''));
  v_reason text := btrim(coalesce(p_reason, ''));
  v_refund_id uuid;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_request_id is null or p_return_id is null or p_collection_id is null
     or p_amount is null or p_amount <= 0 or p_amount <> round(p_amount, 2)
     or char_length(v_method) not between 1 and 50
     or v_channel not in ('cash', 'cod_cash', 'cod_courier', 'bank', 'mobile_wallet', 'card', 'other')
     or char_length(v_reference) not between 1 and 200
     or char_length(v_reason) not between 1 and 2000 then
    raise exception 'Actual refund details are invalid' using errcode = '22023';
  end if;

  select * into v_existing from own_business.customer_refunds
  where request_id = p_request_id;
  if found then
    if v_existing.order_id <> p_order_id
       or v_existing.return_id <> p_return_id
       or v_existing.collection_id <> p_collection_id
       or v_existing.amount <> p_amount
       or v_existing.method <> v_method
       or v_existing.payment_channel <> v_channel
       or v_existing.transaction_ref <> v_reference
       or v_existing.reason <> v_reason then
      raise exception 'Refund request ID was reused with different details'
        using errcode = '23505';
    end if;
    return private.admin_get_own_order_refund_eligibility(p_order_id);
  end if;

  perform 1 from own_business.orders o
  join own_business.order_lifecycle l on l.order_id = o.id
  join own_business.order_shipments s on s.order_id = o.id
  where o.id = p_order_id and l.current_status = 'delivered'
    and s.status = 'delivered' and s.delivery_proof_reference <> ''
  for update of o, l, s;
  if not found then
    raise exception 'Refund can only be recorded for delivered Own orders with POD'
      using errcode = '22023';
  end if;

  if not exists (
    select 1 from own_business.customer_returns r
    join own_business.customer_return_items ri on ri.return_id = r.id
    join own_business.customer_return_qc qc on qc.return_item_id = ri.id
    where r.id = p_return_id and r.order_id = p_order_id and qc.accepted_quantity > 0
  ) or exists (
    select 1 from own_business.customer_return_items ri
    left join own_business.customer_return_qc qc on qc.return_item_id = ri.id
    where ri.return_id = p_return_id and qc.id is null
  ) then
    raise exception 'Refund requires a completed return QC with accepted quantity'
      using errcode = '23514';
  end if;

  select * into v_collection from own_business.customer_collections
  where id = p_collection_id and order_id = p_order_id for update;
  if not found then
    raise exception 'Actual Own customer collection was not found for this order'
      using errcode = 'P0002';
  end if;
  select coalesce(sum(rf.amount), 0) into v_refunded
  from own_business.customer_refunds rf where rf.collection_id = p_collection_id;
  if p_amount > (v_collection.amount - v_refunded) then
    raise exception 'Refund exceeds the unrefunded amount of this actual collection'
      using errcode = '23514';
  end if;

  insert into own_business.customer_refunds(
    request_id, order_id, return_id, collection_id, amount,
    method, transaction_ref, reason, recorded_by, payment_channel
  ) values (
    p_request_id, p_order_id, p_return_id, p_collection_id, p_amount,
    v_method, v_reference, v_reason, auth.uid(), v_channel
  ) returning id into v_refund_id;

  insert into own_business.customer_return_events(
    order_id, return_id, event_type, actor_id, reason, payload
  ) values (
    p_order_id, p_return_id, 'refund_recorded', auth.uid(), v_reason,
    jsonb_build_object(
      'refund_id', v_refund_id, 'collection_id', p_collection_id,
      'amount', p_amount, 'method', v_method, 'payment_channel', v_channel,
      'transaction_ref', v_reference
    )
  );
  return private.admin_get_own_order_refund_eligibility(p_order_id);
end;
$$;


revoke all on function private.admin_record_own_customer_collection_v2(uuid,text,numeric,text,text,text,text),
  private.admin_record_own_customer_refund_v2(uuid,text,uuid,uuid,numeric,text,text,text,text)
from public, anon, authenticated;
grant execute on function private.admin_record_own_customer_collection_v2(uuid,text,numeric,text,text,text,text),
  private.admin_record_own_customer_refund_v2(uuid,text,uuid,uuid,numeric,text,text,text,text)
to authenticated;
