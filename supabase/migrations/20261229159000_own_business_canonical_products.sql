-- Canonical Own Business product source-of-truth.
-- public.products remains a neutral storefront projection for existing clients.
create table if not exists own_business.products (like public.products including all);
do $$
begin
  if not exists (
    select 1 from pg_constraint
    where conrelid = 'own_business.products'::regclass
      and conname = 'own_business_products_owner_check'
  ) then
    alter table own_business.products
      add constraint own_business_products_owner_check
      check (supplier_id = 'own' and supplier_product_id is null);
  end if;
end;
$$;

-- Preserve all existing Own rows; legacy public data is not deleted or modified.
insert into own_business.products
select p.* from public.products p
where p.supplier_id = 'own'
on conflict (id) do nothing;

alter table own_business.products enable row level security;
revoke all on own_business.products from public, anon, authenticated;

-- Keep existing User App/Website catalogue readers working through a neutral projection.
create or replace function private.sync_own_product_storefront_projection()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  insert into public.products
  select (new).*
  on conflict (id) do update
    set title = excluded.title,
        price = excluded.price,
        old_price = excluded.old_price,
        purchase_price = excluded.purchase_price,
        brand = excluded.brand,
        description = excluded.description,
        category_id = excluded.category_id,
        category_locked = excluded.category_locked,
        category_confidence = excluded.category_confidence,
        category_match_type = excluded.category_match_type,
        category_review_status = excluded.category_review_status,
        supplier_category_raw = excluded.supplier_category_raw,
        supplier_id = 'own',
        supplier_product_id = null,
        stock = excluded.stock,
        image_url = excluded.image_url,
        image_gallery = excluded.image_gallery,
        sizes = excluded.sizes,
        colors = excluded.colors,
        variant_stock = excluded.variant_stock,
        is_flash_sale = excluded.is_flash_sale,
        flash_ends_at = excluded.flash_ends_at,
        avg_rating = excluded.avg_rating,
        review_count = excluded.review_count,
        is_active = excluded.is_active,
        category_image_label = excluded.category_image_label,
        category_image_confidence = excluded.category_image_confidence,
        category_text_label = excluded.category_text_label,
        category_ai_model = excluded.category_ai_model,
        category_ai_notes = excluded.category_ai_notes,
        category_ai_checked_at = excluded.category_ai_checked_at,
        category_ai_status = excluded.category_ai_status,
        category_previous_id = excluded.category_previous_id,
        search_keywords = excluded.search_keywords,
        search_vector = excluded.search_vector,
        updated_at = excluded.updated_at
  where public.products.supplier_id = 'own';

  if not found then
    raise exception 'Storefront product ID is already owned by another catalogue'
      using errcode = '23505';
  end if;
  return new;
end;
$$;

revoke all on function private.sync_own_product_storefront_projection()
from public, anon, authenticated;

create trigger own_products_storefront_projection
after insert or update on own_business.products
for each row execute function private.sync_own_product_storefront_projection();

create or replace function private.admin_get_own_products_impl()
returns setof public.products
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_products() then
    raise exception 'অনুমতি নেই' using errcode = '42501';
  end if;
  return query select p.* from own_business.products p
    order by p.created_at desc, p.id desc;
end;
$$;

create or replace function private.admin_save_own_product(
  p_product_id text,
  p_title text,
  p_price numeric,
  p_old_price numeric default null,
  p_brand text default '',
  p_description text default '',
  p_category_id text default null,
  p_image_url text default '',
  p_is_active boolean default true
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_product public.products%rowtype;
begin
  if not private.can_manage_products() then
    raise exception 'অনুমতি নেই' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_title, '')), '') is null then
    raise exception 'পণ্যের নাম আবশ্যক' using errcode = '22023';
  end if;
  if p_price is null or p_price < 0 then
    raise exception 'বিক্রয় মূল্য সঠিক নয়' using errcode = '22023';
  end if;
  if p_old_price is not null and p_old_price < 0 then
    raise exception 'পূর্বের মূল্য সঠিক নয়' using errcode = '22023';
  end if;

  if nullif(btrim(coalesce(p_product_id, '')), '') is null then
    insert into own_business.products(
      title, price, old_price, brand, description, category_id,
      image_url, is_active, supplier_id, supplier_product_id, stock, purchase_price
    ) values (
      btrim(p_title), p_price, p_old_price, btrim(coalesce(p_brand, '')),
      btrim(coalesce(p_description, '')), nullif(btrim(coalesce(p_category_id, '')), ''),
      btrim(coalesce(p_image_url, '')), coalesce(p_is_active, true), 'own', null, 0, 0
    ) returning * into v_product;
  else
    update own_business.products
    set title = btrim(p_title), price = p_price, old_price = p_old_price,
        brand = btrim(coalesce(p_brand, '')),
        description = btrim(coalesce(p_description, '')),
        category_id = nullif(btrim(coalesce(p_category_id, '')), ''),
        image_url = btrim(coalesce(p_image_url, '')),
        is_active = coalesce(p_is_active, true), updated_at = now()
    where id = p_product_id
    returning * into v_product;
    if not found then
      raise exception 'নিজস্ব পণ্য পাওয়া যায়নি' using errcode = 'P0002';
    end if;
  end if;

  return jsonb_build_object(
    'id', v_product.id, 'title', v_product.title, 'price', v_product.price,
    'old_price', v_product.old_price, 'brand', v_product.brand,
    'description', v_product.description, 'category_id', v_product.category_id,
    'image_url', v_product.image_url, 'is_active', v_product.is_active
  );
end;
$$;

create or replace function private.admin_set_own_product_active(
  p_product_id text,
  p_is_active boolean
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_product public.products%rowtype;
begin
  if not private.can_manage_products() then
    raise exception 'অনুমতি নেই' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_product_id, '')), '') is null or p_is_active is null then
    raise exception 'পণ্য ও সক্রিয়তার মান আবশ্যক' using errcode = '22023';
  end if;
  update own_business.products
  set is_active = p_is_active, updated_at = now()
  where id = p_product_id
  returning * into v_product;
  if not found then
    raise exception 'নিজস্ব পণ্য পাওয়া যায়নি' using errcode = 'P0002';
  end if;
  return jsonb_build_object(
    'id', v_product.id, 'title', v_product.title, 'price', v_product.price,
    'old_price', v_product.old_price, 'brand', v_product.brand,
    'description', v_product.description, 'category_id', v_product.category_id,
    'image_url', v_product.image_url, 'is_active', v_product.is_active
  );
end;
$$;

revoke all on function private.admin_get_own_products_impl(),
  private.admin_save_own_product(text,text,numeric,numeric,text,text,text,text,boolean),
  private.admin_set_own_product_active(text,boolean)
from public, anon, authenticated;
grant execute on function private.admin_get_own_products_impl(),
  private.admin_save_own_product(text,text,numeric,numeric,text,text,text,text,boolean),
  private.admin_set_own_product_active(text,boolean)
to authenticated;

comment on table own_business.products is
'Canonical Own Business product catalogue. public.products is a neutral storefront projection only.';
