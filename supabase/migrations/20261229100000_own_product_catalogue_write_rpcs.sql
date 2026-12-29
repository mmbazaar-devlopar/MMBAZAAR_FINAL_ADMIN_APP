-- Own Business product catalogue writes through narrow, role-checked RPCs.
-- Stock and purchase cost remain owned by Inventory/Purchases and are not client-editable here.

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
) returns jsonb
language plpgsql security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare v_product public.products%rowtype;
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
    insert into public.products (
      title, price, old_price, brand, description, category_id,
      image_url, is_active, supplier_id, stock, purchase_price
    ) values (
      btrim(p_title), p_price, p_old_price, btrim(coalesce(p_brand, '')),
      btrim(coalesce(p_description, '')), nullif(btrim(coalesce(p_category_id, '')), ''),
      btrim(coalesce(p_image_url, '')), coalesce(p_is_active, true),
      'own', 0, 0
    ) returning * into v_product;
  else
    update public.products
    set title = btrim(p_title),
        price = p_price,
        old_price = p_old_price,
        brand = btrim(coalesce(p_brand, '')),
        description = btrim(coalesce(p_description, '')),
        category_id = nullif(btrim(coalesce(p_category_id, '')), ''),
        image_url = btrim(coalesce(p_image_url, '')),
        is_active = coalesce(p_is_active, true),
        updated_at = now()
    where id = p_product_id and supplier_id = 'own'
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
  p_product_id text, p_is_active boolean
) returns jsonb
language plpgsql security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare v_product public.products%rowtype;
begin
  if not private.can_manage_products() then
    raise exception 'অনুমতি নেই' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_product_id, '')), '') is null or p_is_active is null then
    raise exception 'পণ্য ও সক্রিয়তার মান আবশ্যক' using errcode = '22023';
  end if;
  update public.products
  set is_active = p_is_active, updated_at = now()
  where id = p_product_id and supplier_id = 'own'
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

revoke all on function private.admin_save_own_product(text,text,numeric,numeric,text,text,text,text,boolean),
  private.admin_set_own_product_active(text,boolean) from public, anon;
grant execute on function private.admin_save_own_product(text,text,numeric,numeric,text,text,text,text,boolean),
  private.admin_set_own_product_active(text,boolean) to authenticated;

create or replace function public.admin_save_own_product(
  p_product_id text, p_title text, p_price numeric,
  p_old_price numeric default null, p_brand text default '',
  p_description text default '', p_category_id text default null,
  p_image_url text default '', p_is_active boolean default true
) returns jsonb
language sql security invoker
set search_path = public, private, pg_temp
as $$ select private.admin_save_own_product($1,$2,$3,$4,$5,$6,$7,$8,$9) $$;

create or replace function public.admin_set_own_product_active(
  p_product_id text, p_is_active boolean
) returns jsonb
language sql security invoker
set search_path = public, private, pg_temp
as $$ select private.admin_set_own_product_active($1,$2) $$;

revoke all on function public.admin_save_own_product(text,text,numeric,numeric,text,text,text,text,boolean),
  public.admin_set_own_product_active(text,boolean) from public, anon;
grant execute on function public.admin_save_own_product(text,text,numeric,numeric,text,text,text,text,boolean),
  public.admin_set_own_product_active(text,boolean) to authenticated;

comment on function public.admin_save_own_product(text,text,numeric,numeric,text,text,text,text,boolean)
is 'Own catalogue create/update. Never accepts stock or purchase cost; private implementation enforces product-management authorization.';
comment on function public.admin_set_own_product_active(text,boolean)
is 'Own catalogue activation toggle only; supplier products and inventory/cost fields are not writable.';
