-- Align idempotent Own customer collection recording with canonical own_business orders.
-- Manual Own intake orders are stored only in own_business.orders, never copied into public.orders.

create or replace function private.admin_record_own_customer_collection(
  p_request_id uuid,
  p_order_id text,
  p_amount numeric,
  p_method text,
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
  v_reference text := btrim(coalesce(p_transaction_ref, ''));
  v_note text := btrim(coalesce(p_note, ''));
  v_inserted integer;
  v_existing own_business.customer_collection_requests%rowtype;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_request_id is null or v_order_id = '' then
    raise exception 'Collection request ID and Own order ID are required'
      using errcode = '22023';
  end if;
  if p_amount is null or p_amount <= 0 or p_amount <> round(p_amount, 2) then
    raise exception 'Collection amount must be positive with at most two decimals'
      using errcode = '22023';
  end if;
  if char_length(v_method) not between 1 and 50
     or char_length(v_reference) > 200 or char_length(v_note) > 2000 then
    raise exception 'Collection method, reference or note is invalid'
      using errcode = '22023';
  end if;

  insert into own_business.customer_collection_requests(
    request_id, actor_id, order_id, amount, method, transaction_ref, note
  ) values (
    p_request_id, auth.uid(), v_order_id, p_amount, v_method, v_reference, v_note
  ) on conflict (request_id) do nothing;
  get diagnostics v_inserted = row_count;

  if v_inserted = 0 then
    select * into v_existing
    from own_business.customer_collection_requests
    where request_id = p_request_id
    for update;
    if v_existing.actor_id <> auth.uid()
       or v_existing.order_id <> v_order_id
       or v_existing.amount <> p_amount
       or v_existing.method <> v_method
       or v_existing.transaction_ref <> v_reference
       or v_existing.note <> v_note then
      raise exception 'Collection request ID was already used for a different receipt'
        using errcode = '22023';
    end if;
    if v_existing.collection_id is null then
      raise exception 'Collection request is incomplete; reconcile the Own ledger before retrying'
        using errcode = '40001';
    end if;
    return v_existing.collection_id;
  end if;

  perform 1 from own_business.orders o
  where o.id = v_order_id
  for update;
  if not found then
    raise exception 'Own Business order was not found in the canonical Own order store'
      using errcode = 'P0002';
  end if;
  if not exists (
    select 1 from own_business.order_items oi
    join own_business.products p on p.id = oi.product_id
    where oi.order_id = v_order_id
      and oi.source_owner = 'own'
      and p.supplier_id = 'own'
      and p.supplier_product_id is null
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
    order_id, amount, method, transaction_ref, note, recorded_by
  ) values (
    v_order_id, p_amount, v_method, v_reference, v_note, auth.uid()
  ) returning id into v_id;

  update own_business.customer_collection_requests
  set collection_id = v_id
  where request_id = p_request_id;

  return v_id;
end;
$$;

revoke all on function private.admin_record_own_customer_collection(
  uuid,text,numeric,text,text,text
) from public, anon, authenticated;
grant execute on function private.admin_record_own_customer_collection(
  uuid,text,numeric,text,text,text
) to authenticated;
