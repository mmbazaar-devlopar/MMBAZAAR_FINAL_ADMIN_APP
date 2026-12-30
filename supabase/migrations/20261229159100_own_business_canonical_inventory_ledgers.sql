-- Canonical Own Business purchase and stock-adjustment ledgers.
create table if not exists own_business.inventory_purchases (
  like public.own_inventory_purchases including all
);
create table if not exists own_business.inventory_adjustments (
  like public.own_inventory_adjustments including all
);

-- LIKE INCLUDING ALL does not guarantee a copied primary key on every legacy schema.
create unique index if not exists own_business_inventory_purchases_id_uidx
  on own_business.inventory_purchases(id);
create unique index if not exists own_business_inventory_adjustments_id_uidx
  on own_business.inventory_adjustments(id);

-- Preserve only events belonging to products migrated into the canonical Own catalogue.
insert into own_business.inventory_purchases
select ip.*
from public.own_inventory_purchases ip
join own_business.products p on p.id = ip.product_id
on conflict (id) do nothing;

insert into own_business.inventory_adjustments
select ia.*
from public.own_inventory_adjustments ia
join own_business.products p on p.id = ia.product_id
on conflict (id) do nothing;

do $$
begin
  if not exists (
    select 1 from pg_constraint
    where conrelid = 'own_business.inventory_purchases'::regclass
      and conname = 'own_business_inventory_purchases_product_fk'
  ) then
    alter table own_business.inventory_purchases
      add constraint own_business_inventory_purchases_product_fk
      foreign key (product_id) references own_business.products(id) on delete restrict;
  end if;
  if not exists (
    select 1 from pg_constraint
    where conrelid = 'own_business.inventory_adjustments'::regclass
      and conname = 'own_business_inventory_adjustments_product_fk'
  ) then
    alter table own_business.inventory_adjustments
      add constraint own_business_inventory_adjustments_product_fk
      foreign key (product_id) references own_business.products(id) on delete restrict;
  end if;
end;
$$;

alter table own_business.inventory_purchases enable row level security;
alter table own_business.inventory_adjustments enable row level security;
revoke all on own_business.inventory_purchases, own_business.inventory_adjustments
from public, anon, authenticated;

create or replace function private.admin_record_own_product_purchase_strict(
  p_product_id text,
  p_quantity integer,
  p_unit_cost numeric,
  p_vendor_name text default '',
  p_invoice_ref text default '',
  p_note text default ''
)
returns uuid
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_stock integer;
  v_cost numeric(12,2);
  v_id uuid;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode = '42501';
  end if;
  if p_product_id is null or btrim(p_product_id) = ''
     or p_quantity is null or p_quantity <= 0
     or p_unit_cost is null or p_unit_cost < 0
     or p_unit_cost <> round(p_unit_cost, 2) then
    raise exception 'Invalid Own Business purchase values' using errcode = '22023';
  end if;

  select p.stock, p.purchase_price into v_stock, v_cost
  from own_business.products p where p.id = p_product_id for update;
  if not found then
    raise exception 'Own Business product not found' using errcode = 'P0002';
  end if;

  update own_business.products
  set stock = coalesce(v_stock, 0) + p_quantity,
      purchase_price = case
        when coalesce(v_stock, 0) <= 0 then p_unit_cost
        else round(
          ((coalesce(v_stock, 0) * coalesce(v_cost, 0)) + (p_quantity * p_unit_cost))
          / (coalesce(v_stock, 0) + p_quantity), 2
        )
      end,
      updated_at = now()
  where id = p_product_id;

  insert into own_business.inventory_purchases(
    product_id, quantity, unit_cost, vendor_name, invoice_ref, note, created_by
  ) values (
    p_product_id, p_quantity, p_unit_cost,
    left(coalesce(p_vendor_name, ''), 200),
    left(coalesce(p_invoice_ref, ''), 200),
    left(coalesce(p_note, ''), 2000),
    auth.uid()
  ) returning id into v_id;
  return v_id;
end;
$$;

create or replace function private.admin_adjust_own_product_stock_strict(
  p_product_id text,
  p_quantity_delta integer,
  p_reason text
)
returns uuid
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_stock integer;
  v_cost numeric(12,2);
  v_after integer;
  v_id uuid;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode = '42501';
  end if;
  if p_product_id is null or btrim(p_product_id) = ''
     or p_quantity_delta is null or p_quantity_delta = 0
     or nullif(btrim(coalesce(p_reason, '')), '') is null then
    raise exception 'Invalid Own Business stock adjustment' using errcode = '22023';
  end if;

  select coalesce(p.stock, 0), coalesce(p.purchase_price, 0)
    into v_stock, v_cost
  from own_business.products p where p.id = p_product_id for update;
  if not found then
    raise exception 'Own Business product not found' using errcode = 'P0002';
  end if;

  v_after := v_stock + p_quantity_delta;
  if v_after < 0 then
    raise exception 'Stock cannot be negative' using errcode = '22023';
  end if;

  update own_business.products
  set stock = v_after, updated_at = now()
  where id = p_product_id;

  insert into own_business.inventory_adjustments(
    product_id, quantity_delta, unit_cost_snapshot, stock_before, stock_after, reason, created_by
  ) values (
    p_product_id, p_quantity_delta, v_cost, v_stock, v_after,
    left(btrim(p_reason), 2000), auth.uid()
  ) returning id into v_id;
  return v_id;
end;
$$;

create or replace function private.admin_get_own_inventory_snapshot()
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_result jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode = '42501';
  end if;

  select jsonb_build_object(
    'product_count', count(*),
    'stock_units', coalesce(sum(coalesce(p.stock, 0)), 0),
    'stock_value', coalesce(sum(coalesce(p.stock, 0) * coalesce(p.purchase_price, 0)), 0),
    'products', coalesce(jsonb_agg(jsonb_build_object(
      'id', p.id, 'title', p.title, 'stock', coalesce(p.stock, 0),
      'purchase_price', coalesce(p.purchase_price, 0)
    ) order by p.created_at desc), '[]'::jsonb)
  ) into v_result
  from own_business.products p;

  v_result := v_result || jsonb_build_object(
    'purchases', coalesce((
      select jsonb_agg(to_jsonb(x) order by x.created_at desc, x.id desc)
      from (
        select ip.id, ip.product_id, p.title as product_title, ip.quantity,
               ip.unit_cost, ip.total_cost, ip.vendor_name, ip.invoice_ref, ip.note, ip.created_at
        from own_business.inventory_purchases ip
        join own_business.products p on p.id = ip.product_id
        order by ip.created_at desc, ip.id desc limit 100
      ) x
    ), '[]'::jsonb),
    'adjustments', coalesce((
      select jsonb_agg(to_jsonb(x) order by x.created_at desc, x.id desc)
      from (
        select a.id, a.product_id, p.title as product_title, a.quantity_delta,
               a.unit_cost_snapshot, a.stock_before, a.stock_after, a.reason, a.created_at
        from own_business.inventory_adjustments a
        join own_business.products p on p.id = a.product_id
        order by a.created_at desc, a.id desc limit 100
      ) x
    ), '[]'::jsonb)
  );
  return v_result;
end;
$$;

create or replace function private.admin_get_own_purchase_history(
  p_offset integer default 0,
  p_limit integer default 50
)
returns table(
  id uuid, product_id text, product_title text, quantity integer,
  unit_cost numeric, total_cost numeric, vendor_name text, invoice_ref text,
  note text, created_at timestamptz
)
language plpgsql stable security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode = '42501';
  end if;
  if p_offset < 0 or p_limit < 1 or p_limit > 100 then
    raise exception 'Invalid purchase history page request' using errcode = '22023';
  end if;
  return query
  select ip.id, ip.product_id, p.title, ip.quantity, ip.unit_cost, ip.total_cost,
         ip.vendor_name, ip.invoice_ref, ip.note, ip.created_at
  from own_business.inventory_purchases ip
  join own_business.products p on p.id = ip.product_id
  order by ip.created_at desc, ip.id desc
  offset p_offset limit p_limit;
end;
$$;

create or replace function private.admin_get_own_inventory_movements(
  p_offset integer default 0,
  p_limit integer default 50
)
returns table(
  id uuid, product_id text, product_title text, movement_type text, quantity integer,
  unit_cost numeric, total_cost numeric, stock_before integer, stock_after integer,
  vendor_name text, invoice_ref text, reason text, created_at timestamptz
)
language plpgsql stable security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode = '42501';
  end if;
  if p_offset < 0 or p_limit < 1 or p_limit > 100 then
    raise exception 'Invalid inventory movement page request' using errcode = '22023';
  end if;
  return query
  select m.id, m.product_id, m.product_title, m.movement_type, m.quantity,
         m.unit_cost, m.total_cost, m.stock_before, m.stock_after,
         m.vendor_name, m.invoice_ref, m.reason, m.created_at
  from (
    select ip.id, ip.product_id, p.title as product_title, 'purchase'::text as movement_type,
           ip.quantity, ip.unit_cost, ip.total_cost, null::integer as stock_before,
           null::integer as stock_after, ip.vendor_name, ip.invoice_ref,
           ip.note as reason, ip.created_at
    from own_business.inventory_purchases ip
    join own_business.products p on p.id = ip.product_id
    union all
    select a.id, a.product_id, p.title as product_title, 'adjustment'::text as movement_type,
           a.quantity_delta as quantity, a.unit_cost_snapshot as unit_cost,
           null::numeric as total_cost, a.stock_before, a.stock_after,
           ''::text as vendor_name, ''::text as invoice_ref, a.reason, a.created_at
    from own_business.inventory_adjustments a
    join own_business.products p on p.id = a.product_id
  ) m
  order by m.created_at desc, m.id desc
  offset p_offset limit p_limit;
end;
$$;

revoke all on function private.admin_record_own_product_purchase_strict(text,integer,numeric,text,text,text),
  private.admin_adjust_own_product_stock_strict(text,integer,text),
  private.admin_get_own_inventory_snapshot(),
  private.admin_get_own_purchase_history(integer,integer),
  private.admin_get_own_inventory_movements(integer,integer)
from public, anon, authenticated;
grant execute on function private.admin_record_own_product_purchase_strict(text,integer,numeric,text,text,text),
  private.admin_adjust_own_product_stock_strict(text,integer,text),
  private.admin_get_own_inventory_snapshot(),
  private.admin_get_own_purchase_history(integer,integer),
  private.admin_get_own_inventory_movements(integer,integer)
to authenticated;

comment on table own_business.inventory_purchases is 'Canonical Own Business purchase ledger.';
comment on table own_business.inventory_adjustments is 'Canonical Own Business stock adjustment ledger.';

-- Keep the legacy Own inventory summary RPC contract pointed at canonical ledgers.
create or replace function private.admin_get_own_inventory_summary()
returns jsonb
language sql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_get_own_inventory_snapshot() $$;

revoke all on function private.admin_get_own_inventory_summary()
from public, anon, authenticated;
grant execute on function private.admin_get_own_inventory_summary()
to authenticated;
