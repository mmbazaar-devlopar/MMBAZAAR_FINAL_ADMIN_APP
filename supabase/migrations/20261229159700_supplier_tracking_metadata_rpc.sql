-- Supplier tracking metadata can be recorded without changing supplier lifecycle status.
-- Lifecycle transitions remain disabled until an explicit transition policy is approved.

create or replace function private.admin_update_supplier_fulfillment_tracking_impl(
  p_order_id text,
  p_supplier_id text,
  p_supplier_order_id text default '',
  p_supplier_courier text default '',
  p_supplier_tracking_id text default '',
  p_supplier_order_note text default ''
)
returns void
language plpgsql
security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare
  v_order public.orders%rowtype;
begin
  if not private.can_manage_orders() then
    raise exception 'সাপ্লায়ার tracking তথ্য পরিবর্তনের অনুমতি নেই'
      using errcode = '42501';
  end if;

  select * into v_order
  from public.orders
  where id = p_order_id;
  if not found then
    raise exception 'অর্ডার পাওয়া যায়নি' using errcode = 'P0002';
  end if;

  if not exists (
    select 1
    from jsonb_array_elements(
      case when jsonb_typeof(v_order.items) = 'array' then v_order.items else '[]'::jsonb end
    ) item
    where coalesce(
      nullif(item->>'supplierId', ''),
      nullif(item->>'supplier_id', '')
    ) = p_supplier_id
  ) then
    raise exception 'এই অর্ডারে order-time snapshot অনুযায়ী এই সাপ্লায়ারের পণ্য নেই'
      using errcode = '23503';
  end if;

  if length(coalesce(p_supplier_order_id, '')) > 200
     or length(coalesce(p_supplier_courier, '')) > 100
     or length(coalesce(p_supplier_tracking_id, '')) > 200
     or length(coalesce(p_supplier_order_note, '')) > 2000 then
    raise exception 'Supplier tracking field length exceeded'
      using errcode = '22023';
  end if;

  insert into public.order_supplier_fulfillment_by_supplier (
    order_id, supplier_id, supplier_order_id, supplier_order_status,
    supplier_courier, supplier_tracking_id, supplier_order_note, updated_at
  ) values (
    p_order_id, p_supplier_id, trim(coalesce(p_supplier_order_id, '')), 'not_ordered',
    trim(coalesce(p_supplier_courier, '')),
    trim(coalesce(p_supplier_tracking_id, '')),
    trim(coalesce(p_supplier_order_note, '')), now()
  )
  on conflict (order_id, supplier_id) do update set
    supplier_order_id = excluded.supplier_order_id,
    supplier_courier = excluded.supplier_courier,
    supplier_tracking_id = excluded.supplier_tracking_id,
    supplier_order_note = excluded.supplier_order_note,
    updated_at = now();
end;
$$;

revoke all on function private.admin_update_supplier_fulfillment_tracking_impl(text,text,text,text,text,text)
  from public, anon;
grant execute on function private.admin_update_supplier_fulfillment_tracking_impl(text,text,text,text,text,text)
  to authenticated;

create or replace function public.admin_update_supplier_fulfillment_tracking(
  p_order_id text,
  p_supplier_id text,
  p_supplier_order_id text default '',
  p_supplier_courier text default '',
  p_supplier_tracking_id text default '',
  p_supplier_order_note text default ''
)
returns void
language sql
security invoker
set search_path = public, private, pg_temp
as $$
  select private.admin_update_supplier_fulfillment_tracking_impl($1,$2,$3,$4,$5,$6);
$$;

revoke all on function public.admin_update_supplier_fulfillment_tracking(text,text,text,text,text,text)
  from public, anon;
grant execute on function public.admin_update_supplier_fulfillment_tracking(text,text,text,text,text,text)
  to authenticated;

comment on function public.admin_update_supplier_fulfillment_tracking(text,text,text,text,text,text) is
  'Updates supplier order reference, courier, tracking ID and internal note only. Never changes supplier_order_status.';
