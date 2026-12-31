-- Supplier catalogue CSV/source ingestion with immutable snapshots and maker-checker publication.
create table if not exists public.supplier_catalog_import_batches (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  supplier_id text not null references public.suppliers(id) on delete restrict,
  source_key text not null default 'manual_csv' check (source_key in ('manual_csv','manual_api','resellhat')),
  source_file_name text not null default '',
  status text not null default 'staged'
    check (status in ('staged','imported','partially_imported','rejected')),
  row_count integer not null default 0 check (row_count >= 0),
  ready_count integer not null default 0 check (ready_count >= 0),
  invalid_count integer not null default 0 check (invalid_count >= 0),
  imported_count integer not null default 0 check (imported_count >= 0),
  duplicate_count integer not null default 0 check (duplicate_count >= 0),
  created_by uuid not null references auth.users(id),
  reviewed_by uuid references auth.users(id),
  review_reason text not null default '',
  reviewed_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists supplier_catalog_import_batches_supplier_idx
  on public.supplier_catalog_import_batches(supplier_id,created_at desc,id desc);
create index if not exists supplier_catalog_import_batches_review_idx
  on public.supplier_catalog_import_batches(status,created_at asc)
  where status='staged';

create table if not exists public.supplier_catalog_import_rows (
  id uuid primary key default gen_random_uuid(),
  batch_id uuid not null references public.supplier_catalog_import_batches(id) on delete restrict,
  row_number integer not null check (row_number > 0),
  supplier_product_id text not null default '',
  title text not null default '',
  brand text not null default '',
  category text not null default '',
  purchase_price numeric(12,2),
  selling_price numeric(12,2),
  stock integer,
  image_url text not null default '',
  description text not null default '',
  sizes text[] not null default '{}',
  colors text[] not null default '{}',
  existing_product_id text,
  imported_product_id text,
  status text not null default 'ready'
    check (status in ('ready','invalid','duplicate','imported','skipped')),
  validation_errors jsonb not null default '[]'::jsonb
    check (jsonb_typeof(validation_errors)='array'),
  source_snapshot jsonb not null default '{}'::jsonb
    check (jsonb_typeof(source_snapshot)='object'),
  created_at timestamptz not null default now(),
  unique(batch_id,row_number)
);
create index if not exists supplier_catalog_import_rows_batch_idx
  on public.supplier_catalog_import_rows(batch_id,row_number);
create index if not exists supplier_catalog_import_rows_sku_idx
  on public.supplier_catalog_import_rows(batch_id,supplier_product_id);

create table if not exists public.supplier_catalog_import_events (
  id uuid primary key default gen_random_uuid(),
  batch_id uuid not null references public.supplier_catalog_import_batches(id) on delete restrict,
  event_type text not null check (event_type in ('staged','approved','rejected','partially_imported')),
  reason text not null default '',
  actor_id uuid references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists supplier_catalog_import_events_batch_idx
  on public.supplier_catalog_import_events(batch_id,created_at desc);

alter table public.supplier_catalog_import_batches enable row level security;
alter table public.supplier_catalog_import_rows enable row level security;
alter table public.supplier_catalog_import_events enable row level security;
revoke all on public.supplier_catalog_import_batches,public.supplier_catalog_import_rows,
  public.supplier_catalog_import_events from public,anon,authenticated;

create or replace function private.admin_create_supplier_catalog_import_batch(
  p_request_id uuid,p_supplier_id text,p_source_file_name text,p_rows jsonb
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_batch_id uuid;
  v_existing public.supplier_catalog_import_batches%rowtype;
  v_row jsonb;
  v_row_number integer:=0;
  v_sku text;
  v_existing_product_id text;
  v_title text;
  v_brand text;
  v_category text;
  v_purchase numeric(12,2);
  v_selling numeric(12,2);
  v_stock integer;
  v_image text;
  v_description text;
  v_sizes text[];
  v_colors text[];
  v_errors jsonb;
  v_status text;
  v_pricing_mode text;
  v_count integer;
  v_ready integer;
  v_invalid integer;
  v_duplicates integer;
begin
  if not private.can_manage_products() then
    raise exception 'Supplier catalogue import permission required' using errcode='42501';
  end if;
  if p_request_id is null or nullif(btrim(p_supplier_id),'') is null
    or p_rows is null or jsonb_typeof(p_rows) is distinct from 'array'
    or coalesce(jsonb_array_length(p_rows),0) not between 1 and 500
    or length(coalesce(p_source_file_name,''))>240 then
    raise exception 'Invalid supplier catalogue import batch' using errcode='22023';
  end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id) then
    raise exception 'Supplier not found' using errcode='P0002';
  end if;
  select * into v_existing from public.supplier_catalog_import_batches where request_id=p_request_id;
  if found then
    if v_existing.supplier_id<>p_supplier_id then
      raise exception 'Import request ID was reused for another supplier' using errcode='23505';
    end if;
    return v_existing.id;
  end if;
  select pricing_mode into v_pricing_mode from public.suppliers where id=p_supplier_id;
  insert into public.supplier_catalog_import_batches(
    request_id,supplier_id,source_file_name,row_count,created_by
  ) values(p_request_id,p_supplier_id,left(btrim(coalesce(p_source_file_name,'')),240),
    jsonb_array_length(p_rows),auth.uid())
  returning id into v_batch_id;

  for v_row in select value from jsonb_array_elements(p_rows)
  loop
    v_row_number:=v_row_number+1;
    v_sku:=left(btrim(coalesce(v_row->>'supplier_product_id','')),160);
    v_title:=left(btrim(coalesce(v_row->>'title','')),240);
    v_brand:=left(btrim(coalesce(v_row->>'brand','')),120);
    v_category:=left(btrim(coalesce(v_row->>'category','')),160);
    v_image:=left(btrim(coalesce(v_row->>'image_url','')),1000);
    v_description:=left(coalesce(v_row->>'description',''),2000);
    v_errors:='[]'::jsonb;
    v_purchase:=null;
    v_selling:=null;
    v_stock:=null;
    v_sizes:='{}';
    v_colors:='{}';

    if v_sku='' then v_errors:=v_errors||jsonb_build_array('Supplier Product ID is required'); end if;
    if v_title='' then v_errors:=v_errors||jsonb_build_array('Product title is required'); end if;
    if length(coalesce(v_row->>'supplier_product_id',''))>160 then v_errors:=v_errors||jsonb_build_array('Supplier Product ID exceeds 160 characters'); end if;
    if length(coalesce(v_row->>'title',''))>240 then v_errors:=v_errors||jsonb_build_array('Product title exceeds 240 characters'); end if;
    if coalesce(v_row->>'purchase_price','') !~ '^[0-9]{1,10}([.][0-9]{1,2})?$' then
      v_errors:=v_errors||jsonb_build_array('Purchase price must be a non-negative amount with up to 2 decimals');
    else v_purchase:=(v_row->>'purchase_price')::numeric(12,2); end if;
    if nullif(v_row->>'selling_price','') is not null then
      if (v_row->>'selling_price') !~ '^[0-9]{1,10}([.][0-9]{1,2})?$' then
        v_errors:=v_errors||jsonb_build_array('Selling price must be a non-negative amount with up to 2 decimals');
      else v_selling:=(v_row->>'selling_price')::numeric(12,2); end if;
    elsif v_pricing_mode<>'purchase_plus_percentage' then
      v_errors:=v_errors||jsonb_build_array('Selling price is required by the current supplier pricing mode');
    end if;
    if coalesce(v_row->>'stock','') !~ '^[0-9]{1,9}$' then
      v_errors:=v_errors||jsonb_build_array('Stock must be a non-negative whole number');
    else v_stock:=(v_row->>'stock')::integer; end if;
    if v_image<>'' and v_image !~* '^https://[^[:space:]]+$' then
      v_errors:=v_errors||jsonb_build_array('Image URL must use HTTPS');
    end if;
    if length(coalesce(v_row->>'brand',''))>120 or length(coalesce(v_row->>'category',''))>160
      or length(coalesce(v_row->>'description',''))>2000 then
      v_errors:=v_errors||jsonb_build_array('Brand, category or description exceeds the supported length');
    end if;
    if jsonb_typeof(coalesce(v_row->'sizes','[]'::jsonb))<>'array'
      or jsonb_typeof(coalesce(v_row->'colors','[]'::jsonb))<>'array' then
      v_errors:=v_errors||jsonb_build_array('Sizes and colors must be arrays');
    else
      select coalesce(array_agg(left(value,80)),'{}'::text[]) into v_sizes
        from jsonb_array_elements_text(coalesce(v_row->'sizes','[]'::jsonb)) where length(value)<=80;
      select coalesce(array_agg(left(value,80)),'{}'::text[]) into v_colors
        from jsonb_array_elements_text(coalesce(v_row->'colors','[]'::jsonb)) where length(value)<=80;
    end if;
    v_status:=case when jsonb_array_length(v_errors)>0 then 'invalid' else 'ready' end;
    v_existing_product_id:=null;
    select p.id into v_existing_product_id from public.products p
      where p.supplier_id=p_supplier_id and p.supplier_product_id=v_sku limit 1;
    insert into public.supplier_catalog_import_rows(
      batch_id,row_number,supplier_product_id,title,brand,category,purchase_price,selling_price,
      stock,image_url,description,sizes,colors,existing_product_id,status,validation_errors,source_snapshot
    ) values (
      v_batch_id,v_row_number,v_sku,v_title,v_brand,v_category,v_purchase,v_selling,v_stock,
      v_image,v_description,v_sizes,v_colors,
      case when v_status='ready' then v_existing_product_id else null end,
      v_status,v_errors,v_row
    );
  end loop;

  update public.supplier_catalog_import_rows r set
    status='duplicate',
    validation_errors=r.validation_errors||jsonb_build_array('Duplicate Supplier Product ID in this import batch')
  where r.batch_id=v_batch_id and r.status='ready'
    and r.supplier_product_id in (
      select supplier_product_id from public.supplier_catalog_import_rows
      where batch_id=v_batch_id group by supplier_product_id having count(*)>1
    );
  select count(*) filter(where status='ready'),
    count(*) filter(where status in ('invalid','duplicate')),
    count(*) filter(where status='duplicate')
    into v_ready,v_invalid,v_duplicates
  from public.supplier_catalog_import_rows where batch_id=v_batch_id;
  update public.supplier_catalog_import_batches set ready_count=v_ready,
    invalid_count=v_invalid,duplicate_count=v_duplicates,updated_at=now() where id=v_batch_id;
  insert into public.supplier_catalog_import_events(batch_id,event_type,reason,actor_id)
  values(v_batch_id,'staged','Supplier catalogue source rows staged for review',auth.uid());
  return v_batch_id;
end;
$$;

create or replace function private.admin_get_supplier_catalog_import_batches(p_supplier_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() then raise exception 'Supplier catalogue permission required' using errcode='42501'; end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id) then raise exception 'Supplier not found' using errcode='P0002'; end if;
  select coalesce(jsonb_agg(to_jsonb(b) order by b.created_at desc,b.id desc),'[]'::jsonb)
    into v_result
  from (
    select id,supplier_id,source_key,source_file_name,status,row_count,ready_count,invalid_count,
      imported_count,duplicate_count,created_by,reviewed_by,review_reason,reviewed_at,created_at
    from public.supplier_catalog_import_batches
    where supplier_id=p_supplier_id
    order by created_at desc,id desc limit 20
  ) b;
  return v_result;
end;
$$;

create or replace function private.admin_get_supplier_catalog_import_batch(p_batch_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() then raise exception 'Supplier catalogue permission required' using errcode='42501'; end if;
  select jsonb_build_object(
    'batch',to_jsonb(b),
    'rows',coalesce((select jsonb_agg(to_jsonb(r) order by r.row_number)
      from public.supplier_catalog_import_rows r where r.batch_id=b.id),'[]'::jsonb)
  ) into v_result
  from public.supplier_catalog_import_batches b where b.id=p_batch_id;
  if v_result is null then raise exception 'Supplier import batch not found' using errcode='P0002'; end if;
  return v_result;
end;
$$;

create or replace function private.admin_review_supplier_catalog_import_batch(
  p_batch_id uuid,p_decision text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_batch public.supplier_catalog_import_batches%rowtype;
  v_supplier public.suppliers%rowtype;
  v_row public.supplier_catalog_import_rows%rowtype;
  v_product_id text;
  v_imported integer:=0;
  v_status text;
  v_price numeric(12,2);
begin
  if not private.can_manage_products() then raise exception 'Supplier catalogue review permission required' using errcode='42501'; end if;
  if p_decision not in ('approved','rejected') or length(btrim(coalesce(p_reason,'')))<8 then
    raise exception 'A review decision and reason of at least 8 characters are required' using errcode='22023';
  end if;
  select * into v_batch from public.supplier_catalog_import_batches where id=p_batch_id for update;
  if not found then raise exception 'Supplier import batch not found' using errcode='P0002'; end if;
  if v_batch.status<>'staged' then raise exception 'Supplier import batch is no longer awaiting review' using errcode='55000'; end if;
  if v_batch.created_by=auth.uid() then raise exception 'The batch creator cannot approve or reject the same import' using errcode='42501'; end if;
  if p_decision='rejected' then
    update public.supplier_catalog_import_batches set status='rejected',reviewed_by=auth.uid(),
      review_reason=left(p_reason,2000),reviewed_at=now(),updated_at=now() where id=p_batch_id;
    insert into public.supplier_catalog_import_events(batch_id,event_type,reason,actor_id)
    values(p_batch_id,'rejected',left(p_reason,2000),auth.uid());
    return jsonb_build_object('status','rejected','imported_count',0);
  end if;
  if not private.supplier_is_operational(v_batch.supplier_id) then
    raise exception 'Supplier onboarding must be active before catalogue publication' using errcode='55000';
  end if;
  if v_batch.ready_count=0 then raise exception 'No valid rows are available to publish' using errcode='55000'; end if;
  select * into v_supplier from public.suppliers where id=v_batch.supplier_id;
  for v_row in
    select * from public.supplier_catalog_import_rows
    where batch_id=p_batch_id and status='ready'
    order by row_number for update
  loop
    if v_supplier.pricing_mode='purchase_plus_percentage' then
      v_price:=round(v_row.purchase_price*(1+v_supplier.profit_percent/100),2);
    else
      v_price:=v_row.selling_price;
    end if;
    insert into public.products(
      id,title,price,purchase_price,brand,description,supplier_category_raw,supplier_id,
      supplier_product_id,stock,image_url,sizes,colors,is_active
    ) values (
      gen_random_uuid()::text,v_row.title,v_price,v_row.purchase_price,v_row.brand,v_row.description,
      nullif(v_row.category,''),v_batch.supplier_id,v_row.supplier_product_id,v_row.stock,
      v_row.image_url,v_row.sizes,v_row.colors,false
    )
    on conflict (supplier_id,supplier_product_id)
      where supplier_id<>'own' and supplier_product_id is not null
    do update set
      title=excluded.title,price=excluded.price,purchase_price=excluded.purchase_price,
      brand=excluded.brand,description=excluded.description,
      supplier_category_raw=excluded.supplier_category_raw,stock=excluded.stock,
      image_url=excluded.image_url,sizes=excluded.sizes,colors=excluded.colors,
      updated_at=now()
    returning id into v_product_id;
    update public.supplier_catalog_import_rows set status='imported',imported_product_id=v_product_id
      where id=v_row.id;
    v_imported:=v_imported+1;
  end loop;
  v_status:=case when v_batch.invalid_count>0 then 'partially_imported' else 'imported' end;
  update public.supplier_catalog_import_batches set status=v_status,imported_count=v_imported,
    reviewed_by=auth.uid(),review_reason=left(p_reason,2000),reviewed_at=now(),updated_at=now()
  where id=p_batch_id;
  insert into public.supplier_catalog_import_events(batch_id,event_type,reason,actor_id)
  values(p_batch_id,case when v_status='imported' then 'approved' else 'partially_imported' end,
    left(p_reason,2000),auth.uid());
  return jsonb_build_object('status',v_status,'imported_count',v_imported);
end;
$$;

revoke all on function private.admin_create_supplier_catalog_import_batch(uuid,text,text,jsonb),
  private.admin_get_supplier_catalog_import_batches(text),
  private.admin_get_supplier_catalog_import_batch(uuid),
  private.admin_review_supplier_catalog_import_batch(uuid,text,text)
from public,anon;
grant execute on function private.admin_create_supplier_catalog_import_batch(uuid,text,text,jsonb),
  private.admin_get_supplier_catalog_import_batches(text),
  private.admin_get_supplier_catalog_import_batch(uuid),
  private.admin_review_supplier_catalog_import_batch(uuid,text,text)
to authenticated;

create or replace function public.admin_create_supplier_catalog_import_batch(
  p_request_id uuid,p_supplier_id text,p_source_file_name text,p_rows jsonb
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_supplier_catalog_import_batch($1,$2,$3,$4) $$;
create or replace function public.admin_get_supplier_catalog_import_batches(p_supplier_id text)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_supplier_catalog_import_batches($1) $$;
create or replace function public.admin_get_supplier_catalog_import_batch(p_batch_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_supplier_catalog_import_batch($1) $$;
create or replace function public.admin_review_supplier_catalog_import_batch(
  p_batch_id uuid,p_decision text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_review_supplier_catalog_import_batch($1,$2,$3) $$;

revoke all on function public.admin_create_supplier_catalog_import_batch(uuid,text,text,jsonb),
  public.admin_get_supplier_catalog_import_batches(text),
  public.admin_get_supplier_catalog_import_batch(uuid),
  public.admin_review_supplier_catalog_import_batch(uuid,text,text)
from public,anon;
grant execute on function public.admin_create_supplier_catalog_import_batch(uuid,text,text,jsonb),
  public.admin_get_supplier_catalog_import_batches(text),
  public.admin_get_supplier_catalog_import_batch(uuid),
  public.admin_review_supplier_catalog_import_batch(uuid,text,text)
to authenticated;
