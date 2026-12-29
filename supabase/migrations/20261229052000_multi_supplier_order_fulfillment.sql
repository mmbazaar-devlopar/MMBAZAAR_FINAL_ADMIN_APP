-- Store each supplier's fulfillment independently for a customer order.
-- The legacy order_supplier_fulfillment table and RPCs remain untouched for backward compatibility.
create table if not exists public.order_supplier_fulfillment_by_supplier (
  order_id text not null references public.orders(id) on delete cascade,
  supplier_id text not null references public.suppliers(id) on delete restrict,
  supplier_order_id text not null default '',
  supplier_order_status text not null default 'not_ordered'
    check (supplier_order_status in ('not_ordered','ordered','processing','shipped','delivered','cancelled','returned')),
  supplier_courier text not null default '',
  supplier_tracking_id text not null default '',
  supplier_order_note text not null default '',
  updated_at timestamptz not null default now(),
  primary key (order_id, supplier_id)
);

create index if not exists idx_order_supplier_fulfillment_supplier
  on public.order_supplier_fulfillment_by_supplier (supplier_id, updated_at desc);

alter table public.order_supplier_fulfillment_by_supplier enable row level security;
revoke all on public.order_supplier_fulfillment_by_supplier from anon, authenticated;

create or replace function public.admin_get_supplier_fulfillments(p_order_id text)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, private, pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_orders() then raise exception 'অনুমতি নেই'; end if;
  if not exists (select 1 from public.orders where id = p_order_id) then
    raise exception 'অর্ডার পাওয়া যায়নি';
  end if;

  select coalesce(jsonb_agg(jsonb_build_object(
    'order_id', f.order_id,
    'supplier_id', f.supplier_id,
    'supplier_name', s.name,
    'supplier_order_id', f.supplier_order_id,
    'supplier_order_status', f.supplier_order_status,
    'supplier_courier', f.supplier_courier,
    'supplier_tracking_id', f.supplier_tracking_id,
    'supplier_order_note', f.supplier_order_note,
    'supplier_order_updated_at', f.updated_at
  ) order by s.name), '[]'::jsonb)
  into v_result
  from public.order_supplier_fulfillment_by_supplier f
  join public.suppliers s on s.id::text = f.supplier_id
  where f.order_id = p_order_id;

  return v_result;
end;
$$;

create or replace function public.admin_save_supplier_fulfillment_for_supplier(
  p_order_id text,
  p_supplier_id text,
  p_supplier_order_id text,
  p_supplier_order_status text,
  p_supplier_courier text default '',
  p_supplier_tracking_id text default '',
  p_supplier_order_note text default ''
)
returns void
language plpgsql
security definer
set search_path = public, private, pg_temp
as $$
declare v_status text;
begin
  if not private.can_manage_orders() then raise exception 'অনুমতি নেই'; end if;
  if not exists (select 1 from public.orders where id = p_order_id) then
    raise exception 'অর্ডার পাওয়া যায়নি';
  end if;
  if not exists (select 1 from public.suppliers where id::text = p_supplier_id) then
    raise exception 'সাপ্লায়ার পাওয়া যায়নি';
  end if;

  if not exists (
    select 1
    from public.orders o
    cross join lateral jsonb_array_elements(
      case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end
    ) item
    left join public.products p on p.id = item->>'id'
    where o.id = p_order_id
      and coalesce(
        nullif(item->>'supplierId', ''),
        nullif(item->>'supplier_id', ''),
        p.supplier_id
      ) = p_supplier_id
  ) then
    raise exception 'এই অর্ডারে এই সাপ্লায়ারের কোনো পণ্য নেই';
  end if;

  v_status := lower(coalesce(p_supplier_order_status, 'not_ordered'));
  if v_status not in ('not_ordered','ordered','processing','shipped','delivered','cancelled','returned') then
    raise exception 'অবৈধ সাপ্লায়ার স্ট্যাটাস';
  end if;
  if v_status <> 'not_ordered' and nullif(trim(coalesce(p_supplier_order_id,'')), '') is null then
    raise exception 'সাপ্লায়ার অর্ডার ID প্রয়োজন';
  end if;

  insert into public.order_supplier_fulfillment_by_supplier (
    order_id, supplier_id, supplier_order_id, supplier_order_status,
    supplier_courier, supplier_tracking_id, supplier_order_note, updated_at
  ) values (
    p_order_id, p_supplier_id, left(coalesce(p_supplier_order_id,''), 200), v_status,
    left(coalesce(p_supplier_courier,''), 100),
    left(coalesce(p_supplier_tracking_id,''), 200),
    left(coalesce(p_supplier_order_note,''), 2000), now()
  )
  on conflict (order_id, supplier_id) do update set
    supplier_order_id = excluded.supplier_order_id,
    supplier_order_status = excluded.supplier_order_status,
    supplier_courier = excluded.supplier_courier,
    supplier_tracking_id = excluded.supplier_tracking_id,
    supplier_order_note = excluded.supplier_order_note,
    updated_at = now();
end;
$$;

revoke all on function public.admin_get_supplier_fulfillments(text) from public;
revoke all on function public.admin_save_supplier_fulfillment_for_supplier(text,text,text,text,text,text,text) from public;
grant execute on function public.admin_get_supplier_fulfillments(text) to authenticated;
grant execute on function public.admin_save_supplier_fulfillment_for_supplier(text,text,text,text,text,text,text) to authenticated;
