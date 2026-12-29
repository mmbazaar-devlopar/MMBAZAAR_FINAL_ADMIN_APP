-- Independent Reseller order intake and read-only Admin queue.
-- Client submissions are recorded as submitted, never auto-accepted or paid.
-- This migration is additive and does not modify legacy public.orders.

create table if not exists reseller_business.orders (
  id uuid primary key default gen_random_uuid(),
  reseller_id uuid not null references reseller_business.resellers(id) on delete restrict,
  client_request_id uuid not null,
  submitted_via text not null check (submitted_via in ('reseller_app','reseller_website')),
  customer_name text not null check (length(btrim(customer_name)) between 2 and 160),
  customer_phone text not null check (length(btrim(customer_phone)) between 5 and 40),
  delivery_address text not null check (length(btrim(delivery_address)) between 5 and 2000),
  customer_note text not null default '',
  product_subtotal numeric(14,2) not null check (product_subtotal >= 0),
  delivery_charge_scope_snapshot text not null
    check (delivery_charge_scope_snapshot in ('per_product','per_order')),
  status text not null default 'submitted' check (status = 'submitted'),
  submitted_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  unique(reseller_id,client_request_id)
);

create index if not exists reseller_orders_created_idx
  on reseller_business.orders(created_at desc,id desc);
create index if not exists reseller_orders_reseller_created_idx
  on reseller_business.orders(reseller_id,created_at desc);

create table if not exists reseller_business.order_items (
  id uuid primary key default gen_random_uuid(),
  order_id uuid not null references reseller_business.orders(id) on delete restrict,
  catalogue_product_id uuid not null references reseller_business.catalogue_products(id) on delete restrict,
  source_sector text not null check (source_sector in ('own_business','supplier_business')),
  source_product_id text not null,
  source_supplier_id text,
  product_title_snapshot text not null,
  quantity integer not null check (quantity between 1 and 1000),
  source_base_price_snapshot numeric(14,2) not null check (source_base_price_snapshot >= 0),
  reseller_markup_percent_snapshot numeric(8,3) not null check (reseller_markup_percent_snapshot >= 0),
  customer_price_snapshot numeric(14,2) not null check (customer_price_snapshot >= 0),
  delivery_charge_snapshot numeric(14,2) not null check (delivery_charge_snapshot >= 0),
  product_subtotal_snapshot numeric(14,2) not null check (product_subtotal_snapshot >= 0),
  created_at timestamptz not null default now()
);

create index if not exists reseller_order_items_order_idx
  on reseller_business.order_items(order_id);

create table if not exists reseller_business.order_status_history (
  id bigint generated always as identity primary key,
  order_id uuid not null references reseller_business.orders(id) on delete restrict,
  old_status text,
  new_status text not null check (new_status='submitted'),
  note text not null default '',
  changed_at timestamptz not null default now(),
  changed_by uuid references auth.users(id)
);


create table if not exists reseller_business.customer_collection_events (
  id uuid primary key default gen_random_uuid(),
  order_id uuid not null references reseller_business.orders(id) on delete restrict,
  amount numeric(14,2) not null check (amount > 0),
  payment_method text not null check (length(btrim(payment_method)) between 2 and 80),
  reference text not null default '' check (length(reference) <= 200),
  note text not null default '' check (length(note) <= 2000),
  received_at timestamptz not null default now(),
  recorded_by uuid not null references auth.users(id)
);
create index if not exists reseller_customer_collection_order_idx
  on reseller_business.customer_collection_events(order_id,received_at desc);
alter table reseller_business.customer_collection_events enable row level security;
revoke all on reseller_business.customer_collection_events from public,anon,authenticated;

alter table reseller_business.orders enable row level security;
alter table reseller_business.order_items enable row level security;
alter table reseller_business.order_status_history enable row level security;
revoke all on reseller_business.orders from public,anon,authenticated;
revoke all on reseller_business.order_items from public,anon,authenticated;
revoke all on reseller_business.order_status_history from public,anon,authenticated;

create or replace function private.reseller_submit_order_impl(p_order jsonb)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_reseller_id uuid;
  v_request_id uuid;
  v_channel text;
  v_name text;
  v_phone text;
  v_address text;
  v_note text;
  v_delivery_scope text;
  v_pricing_configured boolean;
  v_delivery_configured boolean;
  v_order_id uuid;
  v_existing_id uuid;
  v_item jsonb;
  v_product_id uuid;
  v_quantity integer;
  v_product record;
  v_line_total numeric(14,2);
  v_subtotal numeric(14,2) := 0;
  v_count integer := 0;
  v_items jsonb;
begin
  if auth.uid() is null then
    raise exception 'authentication required' using errcode='42501';
  end if;
  if p_order is null or jsonb_typeof(p_order)<>'object' then
    raise exception 'order payload must be an object';
  end if;

  v_reseller_id := private.current_final_reseller_id();
  if v_reseller_id is null then
    raise exception 'active reseller account is not linked' using errcode='42501';
  end if;

  v_request_id := nullif(btrim(p_order->>'client_request_id'),'')::uuid;
  v_channel := p_order->>'submitted_via';
  v_name := nullif(btrim(p_order->>'customer_name'),'');
  v_phone := nullif(btrim(p_order->>'customer_phone'),'');
  v_address := nullif(btrim(p_order->>'delivery_address'),'');
  v_note := left(coalesce(p_order->>'customer_note',''),2000);

  if v_request_id is null then raise exception 'client request id is required'; end if;
  if v_channel is null or v_channel not in ('reseller_app','reseller_website') then
    raise exception 'unsupported reseller submission channel';
  end if;
  if v_name is null or length(v_name) not between 2 and 160
     or v_phone is null or length(v_phone) not between 5 and 40
     or v_address is null or length(v_address) not between 5 and 2000 then
    raise exception 'customer name, phone and delivery address are required';
  end if;

  perform 1 from reseller_business.resellers
  where id=v_reseller_id and status='active'
  for share;
  if not found then raise exception 'reseller account is not active'; end if;

  if jsonb_typeof(p_order->'items') is distinct from 'array' then
    raise exception 'order items must be an array';
  end if;
  if jsonb_array_length(p_order->'items') not between 1 and 50 then
    raise exception 'order must contain between 1 and 50 product lines';
  end if;

  select pricing_configured,delivery_configured,delivery_charge_scope
    into v_pricing_configured,v_delivery_configured,v_delivery_scope
  from reseller_business.policy_settings
  where id=true;
  if not coalesce(v_pricing_configured,false)
     or not coalesce(v_delivery_configured,false)
     or v_delivery_scope is null or v_delivery_scope not in ('per_product','per_order') then
    raise exception 'reseller pricing and delivery policies must be configured';
  end if;

  select id into v_existing_id
  from reseller_business.orders
  where reseller_id=v_reseller_id and client_request_id=v_request_id;
  if v_existing_id is not null then
    return jsonb_build_object('order_id',v_existing_id,'duplicate_request',true);
  end if;

  -- Resolve every product from the authenticated reseller's current eligibility.
  -- Client-supplied price, markup, source ownership and delivery values are ignored.
  for v_item in select value from jsonb_array_elements(p_order->'items')
  loop
    v_product_id := nullif(btrim(v_item->>'catalogue_product_id'),'')::uuid;
    v_quantity := nullif(v_item->>'quantity','')::integer;
    if v_product_id is null or v_quantity is null or v_quantity not between 1 and 1000 then
      raise exception 'invalid product or quantity in order';
    end if;

    select
      p.id,p.source_sector,p.source_product_id,p.source_supplier_id,p.title,
      p.source_base_price,a.markup_percent,a.customer_price,a.delivery_charge
    into v_product
    from reseller_business.catalogue_products p
    join reseller_business.reseller_catalogue_access a
      on a.catalogue_product_id=p.id
    where p.id=v_product_id
      and a.reseller_id=v_reseller_id
      and a.eligible=true
      and p.published=true
      and a.customer_price is not null
      and a.delivery_charge is not null
    for share of p,a;

    if not found then
      raise exception 'one or more products are not currently available to this reseller';
    end if;

    v_line_total := round(v_product.customer_price*v_quantity,2);
    v_subtotal := v_subtotal+v_line_total;
    v_count := v_count+1;
  end loop;

  insert into reseller_business.orders(
    reseller_id,client_request_id,submitted_via,customer_name,customer_phone,
    delivery_address,customer_note,product_subtotal,delivery_charge_scope_snapshot,status
  ) values(
    v_reseller_id,v_request_id,v_channel,v_name,v_phone,v_address,v_note,
    v_subtotal,v_delivery_scope,'submitted'
  ) on conflict(reseller_id,client_request_id) do nothing
    returning id into v_order_id;

  if v_order_id is null then
    select id into v_existing_id
    from reseller_business.orders
    where reseller_id=v_reseller_id and client_request_id=v_request_id;
    return jsonb_build_object('order_id',v_existing_id,'duplicate_request',true);
  end if;

  for v_item in select value from jsonb_array_elements(p_order->'items')
  loop
    v_product_id := (v_item->>'catalogue_product_id')::uuid;
    v_quantity := (v_item->>'quantity')::integer;

    select
      p.id,p.source_sector,p.source_product_id,p.source_supplier_id,p.title,
      p.source_base_price,a.markup_percent,a.customer_price,a.delivery_charge
    into v_product
    from reseller_business.catalogue_products p
    join reseller_business.reseller_catalogue_access a
      on a.catalogue_product_id=p.id
    where p.id=v_product_id
      and a.reseller_id=v_reseller_id
      and a.eligible=true
      and p.published=true
    for share of p,a;

    insert into reseller_business.order_items(
      order_id,catalogue_product_id,source_sector,source_product_id,source_supplier_id,
      product_title_snapshot,quantity,source_base_price_snapshot,
      reseller_markup_percent_snapshot,customer_price_snapshot,
      delivery_charge_snapshot,product_subtotal_snapshot
    ) values(
      v_order_id,v_product.id,v_product.source_sector,v_product.source_product_id,
      v_product.source_supplier_id,v_product.title,v_quantity,v_product.source_base_price,
      v_product.markup_percent,v_product.customer_price,v_product.delivery_charge,
      round(v_product.customer_price*v_quantity,2)
    );
  end loop;

  insert into reseller_business.order_status_history(
    order_id,old_status,new_status,note,changed_by
  ) values(v_order_id,null,'submitted','Order submitted by authenticated reseller',auth.uid());

  return jsonb_build_object(
    'order_id',v_order_id,
    'status','submitted',
    'product_subtotal',v_subtotal,
    'delivery_charge_scope',v_delivery_scope,
    'item_count',v_count
  );
end
$$;

revoke all on function private.reseller_submit_order_impl(jsonb) from public,anon,authenticated;

create or replace function public.reseller_submit_order(p_order jsonb)
returns jsonb
language sql
security definer
set search_path = 'pg_catalog','public','private','pg_temp'
as $$ select private.reseller_submit_order_impl($1) $$;

revoke all on function public.reseller_submit_order(jsonb) from public,anon;
grant execute on function public.reseller_submit_order(jsonb) to authenticated;

create or replace function private.admin_get_reseller_orders(
  p_search text default null,
  p_limit integer default 50,
  p_offset integer default 0
)
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  v_search text := nullif(btrim(coalesce(p_search,'')),'');
  v_limit integer := greatest(1,least(coalesce(p_limit,50),100));
  v_offset integer := greatest(coalesce(p_offset,0),0);
  v_total bigint;
  v_items jsonb;
begin
  if not private.is_admin() then
    raise exception 'admin access required' using errcode='42501';
  end if;

  select count(*) into v_total
  from reseller_business.orders o
  join reseller_business.resellers r on r.id=o.reseller_id
  where v_search is null
     or o.id::text ilike '%'||v_search||'%'
     or o.customer_name ilike '%'||v_search||'%'
     or o.customer_phone ilike '%'||v_search||'%'
     or r.display_name ilike '%'||v_search||'%'
     or r.phone ilike '%'||v_search||'%';

  select coalesce(jsonb_agg(to_jsonb(q) order by q.created_at desc),'[]'::jsonb)
  into v_items
  from (
    select
      o.id,o.reseller_id,r.display_name as reseller_name,r.phone as reseller_phone,
      o.submitted_via,o.customer_name,o.customer_phone,o.delivery_address,
      o.customer_note,o.product_subtotal,o.delivery_charge_scope_snapshot,
      o.status,o.submitted_at,o.created_at,
      coalesce((
        select jsonb_agg(jsonb_build_object(
          'id',i.id,
          'catalogue_product_id',i.catalogue_product_id,
          'source_sector',i.source_sector,
          'source_product_id',i.source_product_id,
          'source_supplier_id',i.source_supplier_id,
          'product_title',i.product_title_snapshot,
          'quantity',i.quantity,
          'source_base_price_snapshot',i.source_base_price_snapshot,
          'reseller_markup_percent_snapshot',i.reseller_markup_percent_snapshot,
          'customer_price_snapshot',i.customer_price_snapshot,
          'delivery_charge_snapshot',i.delivery_charge_snapshot,
          'product_subtotal_snapshot',i.product_subtotal_snapshot
        ) order by i.created_at,i.id)
        from reseller_business.order_items i where i.order_id=o.id
      ),'[]'::jsonb) as items,
      coalesce((
        select sum(c.amount)
        from reseller_business.customer_collection_events c
        where c.order_id=o.id
      ),0) as customer_collected_total,
      coalesce((
        select jsonb_agg(jsonb_build_object(
          'id',c.id,'amount',c.amount,'payment_method',c.payment_method,
          'reference',c.reference,'note',c.note,'received_at',c.received_at
        ) order by c.received_at desc,c.id)
        from reseller_business.customer_collection_events c
        where c.order_id=o.id
      ),'[]'::jsonb) as collections
    from reseller_business.orders o
    join reseller_business.resellers r on r.id=o.reseller_id
    where v_search is null
       or o.id::text ilike '%'||v_search||'%'
       or o.customer_name ilike '%'||v_search||'%'
       or o.customer_phone ilike '%'||v_search||'%'
       or r.display_name ilike '%'||v_search||'%'
       or r.phone ilike '%'||v_search||'%'
    order by o.created_at desc,o.id desc
    limit v_limit offset v_offset
  ) q;

  return jsonb_build_object(
    'items',v_items,
    'total_count',v_total,
    'limit',v_limit,
    'offset',v_offset
  );
end
$$;

revoke all on function private.admin_get_reseller_orders(text,integer,integer) from public,anon,authenticated;

create or replace function public.admin_get_reseller_orders(
  p_search text default null,
  p_limit integer default 50,
  p_offset integer default 0
)
returns jsonb
language sql
security definer
set search_path = 'pg_catalog','public','private','pg_temp'
as $ select private.admin_get_reseller_orders($1,$2,$3) $$;

revoke all on function public.admin_get_reseller_orders(text,integer,integer) from public,anon;
grant execute on function public.admin_get_reseller_orders(text,integer,integer) to authenticated;

create or replace function private.admin_get_reseller_dashboard()
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  v_result jsonb;
begin
  if not private.is_admin() then
    raise exception 'admin access required' using errcode='42501';
  end if;

  select jsonb_build_object(
    'total_resellers',(select count(*) from reseller_business.resellers),
    'active_resellers',(select count(*) from reseller_business.resellers where status='active'),
    'pending_resellers',(select count(*) from reseller_business.resellers where status='pending'),
    'published_products',(select count(*) from reseller_business.catalogue_products where published=true),
    'eligible_assignments',(select count(*) from reseller_business.reseller_catalogue_access where eligible=true),
    'submitted_orders',(select count(*) from reseller_business.orders where status='submitted'),
    'pricing_configured',coalesce((select pricing_configured from reseller_business.policy_settings where id=true),false),
    'delivery_configured',coalesce((select delivery_configured from reseller_business.policy_settings where id=true),false),
    'payout_configured',coalesce((select payout_configured from reseller_business.policy_settings where id=true),false)
  ) into v_result;

  return v_result;
end
$$;

revoke all on function private.admin_get_reseller_dashboard() from public,anon,authenticated;

create or replace function public.admin_get_reseller_dashboard()
returns jsonb
language sql
stable
security definer
set search_path = 'pg_catalog','public','private','pg_temp'
as $$ select private.admin_get_reseller_dashboard() $$;

revoke all on function public.admin_get_reseller_dashboard() from public,anon;
grant execute on function public.admin_get_reseller_dashboard() to authenticated;

create or replace function private.admin_record_reseller_customer_collection(
  p_order_id uuid,
  p_amount numeric,
  p_payment_method text,
  p_reference text default '',
  p_note text default ''
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_id uuid;
  v_method text := nullif(btrim(coalesce(p_payment_method,'')),'');
begin
  if not private.is_admin() then
    raise exception 'admin access required' using errcode='42501';
  end if;
  if p_order_id is null or not exists(
    select 1 from reseller_business.orders where id=p_order_id
  ) then
    raise exception 'reseller order not found';
  end if;
  if p_amount is null or p_amount<=0 then
    raise exception 'collected amount must be greater than zero';
  end if;
  if v_method is null or length(v_method)>80 then
    raise exception 'payment method is required';
  end if;
  if length(coalesce(p_reference,''))>200 or length(coalesce(p_note,''))>2000 then
    raise exception 'collection reference or note is too long';
  end if;

  insert into reseller_business.customer_collection_events(
    order_id,amount,payment_method,reference,note,received_at,recorded_by
  ) values(
    p_order_id,round(p_amount,2),v_method,
    coalesce(p_reference,''),coalesce(p_note,''),now(),auth.uid()
  ) returning id into v_id;

  return v_id;
end
$$;

revoke all on function private.admin_record_reseller_customer_collection(uuid,numeric,text,text,text)
  from public,anon,authenticated;

create or replace function public.admin_record_reseller_customer_collection(
  p_order_id uuid,
  p_amount numeric,
  p_payment_method text,
  p_reference text default '',
  p_note text default ''
)
returns uuid
language sql
security definer
set search_path = 'pg_catalog','public','private','pg_temp'
as $$
  select private.admin_record_reseller_customer_collection($1,$2,$3,$4,$5)
$$;

revoke all on function public.admin_record_reseller_customer_collection(uuid,numeric,text,text,text)
  from public,anon;
grant execute on function public.admin_record_reseller_customer_collection(uuid,numeric,text,text,text)
  to authenticated;
