-- Server-side date/type/search parity for Own inventory movement pages and audited CSV exports.
alter table own_business.inventory_export_events
  add column if not exists movement_type text not null default 'all'
    check (movement_type in ('all','purchase','adjustment')),
  add column if not exists from_date date,
  add column if not exists to_date date,
  add column if not exists filter_hash text;

create or replace function private.admin_get_own_inventory_movements(
  p_offset integer,
  p_limit integer,
  p_query text,
  p_movement_type text,
  p_from_date date,
  p_to_date date
)
returns table(
  id uuid, product_id text, product_title text, movement_type text, quantity integer,
  unit_cost numeric, total_cost numeric, stock_before integer, stock_after integer,
  vendor_name text, invoice_ref text, reason text, created_at timestamptz
)
language plpgsql stable security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_query text := lower(btrim(coalesce(p_query,'')));
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode = '42501';
  end if;
  if p_offset < 0 or p_limit < 1 or p_limit > 100
     or length(v_query) > 120
     or coalesce(p_movement_type,'all') not in ('all','purchase','adjustment')
     or (p_from_date is not null and p_to_date is not null and p_from_date > p_to_date) then
    raise exception 'Invalid Own inventory movement filters' using errcode = '22023';
  end if;

  return query
  with movement_rows as (
    select ip.id, ip.product_id, p.title as product_title, 'purchase'::text as movement_type,
      ip.quantity, ip.unit_cost, ip.total_cost, null::integer as stock_before,
      null::integer as stock_after, ip.vendor_name, ip.invoice_ref, ip.note as reason, ip.created_at
    from own_business.inventory_purchases ip
    join own_business.products p on p.id = ip.product_id
    union all
    select a.id, a.product_id, p.title as product_title, 'adjustment'::text as movement_type,
      a.quantity_delta, a.unit_cost_snapshot, null::numeric, a.stock_before, a.stock_after,
      ''::text, ''::text, a.reason, a.created_at
    from own_business.inventory_adjustments a
    join own_business.products p on p.id = a.product_id
  )
  select m.id, m.product_id, m.product_title, m.movement_type, m.quantity,
    m.unit_cost, m.total_cost, m.stock_before, m.stock_after, m.vendor_name,
    m.invoice_ref, m.reason, m.created_at
  from movement_rows m
  where (coalesce(p_movement_type,'all') = 'all' or m.movement_type = p_movement_type)
    and (p_from_date is null or m.created_at >= p_from_date::timestamptz)
    and (p_to_date is null or m.created_at < (p_to_date + 1)::timestamptz)
    and (v_query = '' or strpos(lower(coalesce(m.product_title,'')),v_query)>0
      or strpos(lower(coalesce(m.vendor_name,'')),v_query)>0
      or strpos(lower(coalesce(m.invoice_ref,'')),v_query)>0
      or strpos(lower(coalesce(m.reason,'')),v_query)>0
      or strpos(lower(coalesce(m.product_id,'')),v_query)>0)
  order by m.created_at desc, m.id desc
  offset p_offset limit p_limit;
end;
$$;

create or replace function public.admin_get_own_inventory_movements(
  p_offset integer,
  p_limit integer,
  p_query text,
  p_movement_type text,
  p_from_date date,
  p_to_date date
)
returns table(
  id uuid, product_id text, product_title text, movement_type text, quantity integer,
  unit_cost numeric, total_cost numeric, stock_before integer, stock_after integer,
  vendor_name text, invoice_ref text, reason text, created_at timestamptz
)
language sql stable security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select * from private.admin_get_own_inventory_movements($1,$2,$3,$4,$5,$6) $$;

revoke all on function private.admin_get_own_inventory_movements(integer,integer,text,text,date,date),
  public.admin_get_own_inventory_movements(integer,integer,text,text,date,date)
from public, anon, authenticated;
grant execute on function private.admin_get_own_inventory_movements(integer,integer,text,text,date,date),
  public.admin_get_own_inventory_movements(integer,integer,text,text,date,date)
to authenticated;

create or replace function private.admin_export_own_inventory_movements(
  p_query text,
  p_limit integer,
  p_reason text,
  p_movement_type text,
  p_from_date date,
  p_to_date date
)
returns jsonb
language plpgsql security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_query text := lower(btrim(coalesce(p_query,'')));
  v_type text := coalesce(p_movement_type,'all');
  v_rows jsonb;
  v_count integer;
  v_total_count integer;
  v_export_id uuid;
  v_filter_hash text;
begin
  if not private.can_manage_products() then
    raise exception 'Inventory export permission denied' using errcode = '42501';
  end if;
  if length(v_query) > 120 or p_limit < 1 or p_limit > 1000
    or length(btrim(coalesce(p_reason,''))) not between 3 and 500
    or v_type not in ('all','purchase','adjustment')
    or (p_from_date is not null and p_to_date is not null and p_from_date > p_to_date) then
    raise exception 'Invalid inventory export filters, limit or reason' using errcode = '22023';
  end if;

  v_filter_hash := md5(v_query || '|' || v_type || '|' ||
    coalesce(p_from_date::text,'') || '|' || coalesce(p_to_date::text,''));

  with movement_rows as (
    select ip.id::text as id, ip.product_id, p.title as product_title, 'purchase'::text as movement_type,
      ip.quantity, ip.unit_cost, ip.total_cost, null::integer as stock_before,
      null::integer as stock_after, ip.vendor_name, ip.invoice_ref, ip.note as reason, ip.created_at
    from own_business.inventory_purchases ip
    join own_business.products p on p.id = ip.product_id
    union all
    select a.id::text, a.product_id, p.title, 'adjustment'::text,
      a.quantity_delta, a.unit_cost_snapshot, null::numeric, a.stock_before, a.stock_after,
      ''::text, ''::text, a.reason, a.created_at
    from own_business.inventory_adjustments a
    join own_business.products p on p.id = a.product_id
  ), filtered as (
    select * from movement_rows m
    where (v_type = 'all' or m.movement_type = v_type)
      and (p_from_date is null or m.created_at >= p_from_date::timestamptz)
      and (p_to_date is null or m.created_at < (p_to_date + 1)::timestamptz)
      and (v_query = '' or strpos(lower(coalesce(m.product_title,'')),v_query)>0
        or strpos(lower(coalesce(m.vendor_name,'')),v_query)>0
        or strpos(lower(coalesce(m.invoice_ref,'')),v_query)>0
        or strpos(lower(coalesce(m.reason,'')),v_query)>0
        or strpos(lower(coalesce(m.product_id,'')),v_query)>0)
  ), page as (
    select * from filtered order by created_at desc, id desc limit p_limit
  )
  select (select count(*)::integer from filtered),
    coalesce((select jsonb_agg(jsonb_build_object(
      'id',p.id,'product_id',p.product_id,'product_title',p.product_title,
      'movement_type',p.movement_type,'quantity',p.quantity,'unit_cost',p.unit_cost,
      'total_cost',p.total_cost,'stock_before',p.stock_before,'stock_after',p.stock_after,
      'vendor_name',p.vendor_name,'invoice_ref',p.invoice_ref,'reason',p.reason,'created_at',p.created_at
    ) order by p.created_at desc,p.id desc) from page p),'[]'::jsonb)
  into v_total_count,v_rows;

  v_count := jsonb_array_length(v_rows);
  insert into own_business.inventory_export_events(
    actor_id,query_hash,row_count,reason,movement_type,from_date,to_date,filter_hash
  ) values(auth.uid(),md5(v_query),v_count,btrim(p_reason),v_type,p_from_date,p_to_date,v_filter_hash)
  returning id into v_export_id;

  return jsonb_build_object(
    'export_id',v_export_id,'row_count',v_count,'total_count',v_total_count,
    'truncated',v_total_count>v_count,'rows',v_rows,'movement_type',v_type,
    'from_date',p_from_date,'to_date',p_to_date,'filter_hash',v_filter_hash
  );
end;
$$;

create or replace function public.admin_export_own_inventory_movements(
  p_query text,
  p_limit integer,
  p_reason text,
  p_movement_type text,
  p_from_date date,
  p_to_date date
)
returns jsonb
language sql security invoker
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ select private.admin_export_own_inventory_movements($1,$2,$3,$4,$5,$6) $$;

revoke all on function private.admin_export_own_inventory_movements(text,integer,text,text,date,date),
  public.admin_export_own_inventory_movements(text,integer,text,text,date,date)
from public, anon;
grant execute on function private.admin_export_own_inventory_movements(text,integer,text,text,date,date),
  public.admin_export_own_inventory_movements(text,integer,text,text,date,date)
to authenticated;

comment on function private.admin_get_own_inventory_movements(integer,integer,text,text,date,date) is
'Server-filtered paginated Own inventory movement read model; dates are inclusive in UTC date boundaries.';
comment on function private.admin_export_own_inventory_movements(text,integer,text,text,date,date) is
'Audited bounded Own inventory CSV export; audit stores applied type/date filters and a digest of the complete filter set.';
