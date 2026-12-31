-- Own Business product variants, SKU/barcode registry and immutable revision history.
-- This aggregate is intentionally separate from Supplier and Reseller catalogues.
create table if not exists public.own_product_variants (
  id text primary key default gen_random_uuid()::text,
  product_id text not null references public.products(id) on delete restrict,
  sku text not null,
  barcode text,
  option_values jsonb not null default '{}'::jsonb
    check (jsonb_typeof(option_values) = 'object'),
  unit text not null default 'piece',
  price_override numeric(12,2) check (price_override is null or price_override >= 0),
  weight_grams numeric(12,3) check (weight_grams is null or weight_grams >= 0),
  length_cm numeric(10,2) check (length_cm is null or length_cm >= 0),
  width_cm numeric(10,2) check (width_cm is null or width_cm >= 0),
  height_cm numeric(10,2) check (height_cm is null or height_cm >= 0),
  is_active boolean not null default true,
  version integer not null default 1 check (version > 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint own_product_variants_sku_nonblank check (length(btrim(sku)) between 1 and 80),
  constraint own_product_variants_unit_nonblank check (length(btrim(unit)) between 1 and 32)
);
create unique index if not exists own_product_variants_sku_unique
  on public.own_product_variants (lower(sku));
create unique index if not exists own_product_variants_barcode_unique
  on public.own_product_variants (barcode) where barcode is not null and btrim(barcode) <> '';
create index if not exists own_product_variants_product_active_idx
  on public.own_product_variants(product_id, is_active, created_at);

create table if not exists public.own_product_variant_history (
  id bigint generated always as identity primary key,
  variant_id text not null references public.own_product_variants(id) on delete restrict,
  product_id text not null references public.products(id) on delete restrict,
  version integer not null,
  event_type text not null check (event_type in ('created','updated','activated','deactivated')),
  before_state jsonb,
  after_state jsonb not null,
  actor_id uuid not null default auth.uid(),
  occurred_at timestamptz not null default now()
);
create index if not exists own_product_variant_history_variant_idx
  on public.own_product_variant_history(variant_id, occurred_at desc);

create or replace function private.own_variant_snapshot(p_variant public.own_product_variants)
returns jsonb language sql immutable
set search_path = pg_catalog, pg_temp
as $$
  select jsonb_build_object(
    'id', p_variant.id, 'product_id', p_variant.product_id,
    'sku', p_variant.sku, 'barcode', p_variant.barcode,
    'option_values', p_variant.option_values, 'unit', p_variant.unit,
    'price_override', p_variant.price_override, 'weight_grams', p_variant.weight_grams,
    'length_cm', p_variant.length_cm, 'width_cm', p_variant.width_cm,
    'height_cm', p_variant.height_cm, 'is_active', p_variant.is_active,
    'version', p_variant.version, 'created_at', p_variant.created_at,
    'updated_at', p_variant.updated_at
  )
$$;

create or replace function private.own_product_variant_history_trigger()
returns trigger language plpgsql security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare v_event text;
begin
  if tg_op = 'INSERT' then
    v_event := 'created';
    insert into public.own_product_variant_history(
      variant_id, product_id, version, event_type, before_state, after_state
    ) values (new.id, new.product_id, new.version, v_event, null, private.own_variant_snapshot(new));
    return new;
  end if;
  v_event := case
    when old.is_active is distinct from new.is_active and
         (to_jsonb(old) - 'is_active' - 'version' - 'updated_at') =
         (to_jsonb(new) - 'is_active' - 'version' - 'updated_at')
      then case when new.is_active then 'activated' else 'deactivated' end
    else 'updated'
  end;
  insert into public.own_product_variant_history(
    variant_id, product_id, version, event_type, before_state, after_state
  ) values (
    new.id, new.product_id, new.version, v_event,
    private.own_variant_snapshot(old), private.own_variant_snapshot(new)
  );
  return new;
end;
$$;

drop trigger if exists own_product_variant_history_write on public.own_product_variants;
create trigger own_product_variant_history_write
after insert or update on public.own_product_variants
for each row execute function private.own_product_variant_history_trigger();

alter table public.own_product_variants enable row level security;
alter table public.own_product_variant_history enable row level security;
revoke all on public.own_product_variants, public.own_product_variant_history
  from public, anon, authenticated;
grant select on public.own_product_variants, public.own_product_variant_history to authenticated;

drop policy if exists own_product_variants_admin_read on public.own_product_variants;
create policy own_product_variants_admin_read on public.own_product_variants
for select to authenticated
using (private.can_manage_products());
drop policy if exists own_product_variant_history_admin_read on public.own_product_variant_history;
create policy own_product_variant_history_admin_read on public.own_product_variant_history
for select to authenticated
using (private.can_manage_products() and exists (
  select 1 from public.products p where p.id = product_id and p.supplier_id = 'own'
));

create or replace function private.admin_list_own_product_variants(p_product_id text)
returns setof public.own_product_variants
language plpgsql stable security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
begin
  if not private.can_manage_products() then
    raise exception 'অনুমতি নেই' using errcode = '42501';
  end if;
  if not exists (select 1 from public.products p where p.id = p_product_id and p.supplier_id = 'own') then
    raise exception 'নিজস্ব পণ্য পাওয়া যায়নি' using errcode = 'P0002';
  end if;
  return query select v.* from public.own_product_variants v
    where v.product_id = p_product_id order by v.created_at, v.id;
end;
$$;

create or replace function private.admin_save_own_product_variant(
  p_variant_id text,
  p_product_id text,
  p_sku text,
  p_barcode text,
  p_option_values jsonb,
  p_unit text,
  p_price_override numeric,
  p_weight_grams numeric,
  p_length_cm numeric,
  p_width_cm numeric,
  p_height_cm numeric,
  p_is_active boolean,
  p_expected_version integer
) returns jsonb
language plpgsql security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare v_variant public.own_product_variants%rowtype;
begin
  if not private.can_manage_products() then
    raise exception 'অনুমতি নেই' using errcode = '42501';
  end if;
  if not exists (select 1 from public.products p where p.id = p_product_id and p.supplier_id = 'own') then
    raise exception 'নিজস্ব পণ্য পাওয়া যায়নি' using errcode = 'P0002';
  end if;
  if nullif(btrim(coalesce(p_sku, '')), '') is null or length(btrim(p_sku)) > 80 then
    raise exception 'SKU আবশ্যক এবং ৮০ অক্ষরের মধ্যে হতে হবে' using errcode = '22023';
  end if;
  if nullif(btrim(coalesce(p_unit, '')), '') is null or length(btrim(p_unit)) > 32 then
    raise exception 'একক সঠিক নয়' using errcode = '22023';
  end if;
  if p_option_values is null or jsonb_typeof(p_option_values) <> 'object' then
    raise exception 'Variant option object সঠিক নয়' using errcode = '22023';
  end if;
  if p_expected_version is null or p_expected_version < 0 then
    raise exception 'Version আবশ্যক' using errcode = '22023';
  end if;

  if nullif(btrim(coalesce(p_variant_id, '')), '') is null then
    if p_expected_version <> 0 then raise exception 'নতুন variant-এর version শূন্য হতে হবে' using errcode = '22023'; end if;
    insert into public.own_product_variants(
      product_id, sku, barcode, option_values, unit, price_override,
      weight_grams, length_cm, width_cm, height_cm, is_active
    ) values (
      p_product_id, btrim(p_sku), nullif(btrim(coalesce(p_barcode, '')), ''),
      p_option_values, btrim(p_unit), p_price_override,
      p_weight_grams, p_length_cm, p_width_cm, p_height_cm, coalesce(p_is_active, true)
    ) returning * into v_variant;
  else
    update public.own_product_variants
    set product_id = p_product_id,
        sku = btrim(p_sku),
        barcode = nullif(btrim(coalesce(p_barcode, '')), ''),
        option_values = p_option_values,
        unit = btrim(p_unit),
        price_override = p_price_override,
        weight_grams = p_weight_grams,
        length_cm = p_length_cm,
        width_cm = p_width_cm,
        height_cm = p_height_cm,
        is_active = coalesce(p_is_active, true),
        version = version + 1,
        updated_at = now()
    where id = p_variant_id and product_id = p_product_id and version = p_expected_version
    returning * into v_variant;
    if not found then
      if exists (select 1 from public.own_product_variants where id = p_variant_id) then
        raise exception 'Variant পরিবর্তিত হয়েছে; নতুন তথ্য লোড করে আবার চেষ্টা করুন' using errcode = '40001';
      end if;
      raise exception 'নিজস্ব variant পাওয়া যায়নি' using errcode = 'P0002';
    end if;
  end if;
  return private.own_variant_snapshot(v_variant);
end;
$$;

create or replace function public.admin_list_own_product_variants(p_product_id text)
returns setof public.own_product_variants
language sql stable security invoker
set search_path = public, private, pg_temp
as $$ select * from private.admin_list_own_product_variants($1) $$;

create or replace function public.admin_save_own_product_variant(
  p_variant_id text, p_product_id text, p_sku text, p_barcode text,
  p_option_values jsonb, p_unit text, p_price_override numeric,
  p_weight_grams numeric, p_length_cm numeric, p_width_cm numeric,
  p_height_cm numeric, p_is_active boolean, p_expected_version integer
) returns jsonb
language sql security invoker
set search_path = public, private, pg_temp
as $$ select private.admin_save_own_product_variant(
  $1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13
) $$;

revoke all on function private.own_variant_snapshot(public.own_product_variants),
  private.own_product_variant_history_trigger(),
  private.admin_list_own_product_variants(text),
  private.admin_save_own_product_variant(text,text,text,text,jsonb,text,numeric,numeric,numeric,numeric,numeric,boolean,integer)
from public, anon;
grant execute on function private.admin_list_own_product_variants(text),
  private.admin_save_own_product_variant(text,text,text,text,jsonb,text,numeric,numeric,numeric,numeric,numeric,boolean,integer)
to authenticated;
revoke all on function public.admin_list_own_product_variants(text),
  public.admin_save_own_product_variant(text,text,text,text,jsonb,text,numeric,numeric,numeric,numeric,numeric,boolean,integer)
from public, anon;
grant execute on function public.admin_list_own_product_variants(text),
  public.admin_save_own_product_variant(text,text,text,text,jsonb,text,numeric,numeric,numeric,numeric,numeric,boolean,integer)
to authenticated;

comment on table public.own_product_variants is
'Own Business-only SKU/barcode and physical/commercial variant metadata. No stock or supplier/reseller records are stored here.';
comment on table public.own_product_variant_history is
'Append-only before/after snapshots for Own product variant metadata changes.';

create or replace function private.admin_list_own_product_variant_history(
  p_product_id text,
  p_variant_id text default null
) returns table (
  variant_id text,
  product_id text,
  version integer,
  event_type text,
  before_state jsonb,
  after_state jsonb,
  actor_id uuid,
  occurred_at timestamptz
)
language plpgsql stable security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
begin
  if not private.can_manage_products() then
    raise exception 'অনুমতি নেই' using errcode = '42501';
  end if;
  if not exists (
    select 1 from public.products p where p.id = p_product_id and p.supplier_id = 'own'
  ) then
    raise exception 'নিজস্ব পণ্য পাওয়া যায়নি' using errcode = 'P0002';
  end if;
  if p_variant_id is not null and not exists (
    select 1 from public.own_product_variants v
    where v.id = p_variant_id and v.product_id = p_product_id
  ) then
    raise exception 'নিজস্ব variant পাওয়া যায়নি' using errcode = 'P0002';
  end if;
  return query
    select h.variant_id, h.product_id, h.version, h.event_type,
           h.before_state, h.after_state, h.actor_id, h.occurred_at
    from public.own_product_variant_history h
    where h.product_id = p_product_id
      and (p_variant_id is null or h.variant_id = p_variant_id)
    order by h.occurred_at desc, h.id desc
    limit 200;
end;
$$;

create or replace function public.admin_list_own_product_variant_history(
  p_product_id text,
  p_variant_id text default null
) returns table (
  variant_id text,
  product_id text,
  version integer,
  event_type text,
  before_state jsonb,
  after_state jsonb,
  actor_id uuid,
  occurred_at timestamptz
)
language sql stable security invoker
set search_path = public, private, pg_temp
as $$ select * from private.admin_list_own_product_variant_history($1,$2) $$;

revoke all on function private.admin_list_own_product_variant_history(text,text),
  public.admin_list_own_product_variant_history(text,text) from public, anon;
grant execute on function private.admin_list_own_product_variant_history(text,text),
  public.admin_list_own_product_variant_history(text,text) to authenticated;
