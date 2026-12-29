-- Reseller Website self-service application, profile, order history and wishlist.
-- Uses the independent reseller_business schema only. No Own/Supplier/legacy public order tables touched.

create table if not exists reseller_business.wishlist_items (
  reseller_id uuid not null references reseller_business.resellers(id) on delete cascade,
  catalogue_product_id uuid not null references reseller_business.catalogue_products(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (reseller_id, catalogue_product_id)
);
alter table reseller_business.wishlist_items enable row level security;
revoke all on reseller_business.wishlist_items from public, anon, authenticated;

create or replace function private.reseller_apply_impl(p_profile jsonb)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_email text;
  v_name text;
  v_phone text;
  v_business text;
  v_website text;
  v_address text;
  v_id uuid;
  v_status text;
  v_created boolean := false;
begin
  if v_uid is null then
    raise exception 'authentication required' using errcode='42501';
  end if;
  if p_profile is null or jsonb_typeof(p_profile) <> 'object' then
    raise exception 'application profile is invalid';
  end if;

  select au.email into v_email from auth.users au where au.id=v_uid;
  if v_email is null then raise exception 'authenticated account not found'; end if;

  if not exists (
    select 1 from public.users u
    where u.id=v_uid and u.role='customer' and not u.is_blocked
  ) or exists(select 1 from public.staff s where s.uid=v_uid) then
    raise exception 'account is not eligible for reseller application' using errcode='42501';
  end if;

  v_name := nullif(btrim(coalesce(p_profile->>'name',p_profile->>'display_name','')),'');
  v_phone := nullif(btrim(coalesce(p_profile->>'phone','')),'');
  v_business := nullif(btrim(coalesce(p_profile->>'business_name','')),'');
  v_website := nullif(btrim(coalesce(p_profile->>'website_url','')),'');
  v_address := nullif(btrim(coalesce(p_profile->>'address','')),'');
  if v_name is null or length(v_name) not between 2 and 160
     or v_phone is null or length(v_phone) not between 5 and 40
     or v_business is null or length(v_business)>160 then
    raise exception 'name, phone and business name are required';
  end if;
  if v_website is not null and length(v_website)>500 then
    raise exception 'website URL is too long';
  end if;

  select r.id,r.status into v_id,v_status
  from reseller_business.resellers r
  where r.auth_user_id=v_uid
  limit 1;
  if v_id is not null then
    return jsonb_build_object('id',v_id,'status',v_status,'already_applied',true);
  end if;

  insert into reseller_business.resellers(
    display_name,phone,whatsapp,email,address,status,admin_notes,auth_user_id,created_by,updated_by
  ) values (
    v_name,v_phone,v_phone,v_email,
    concat_ws(E'\n',v_business,coalesce(v_website,''),coalesce(v_address,'')),
    'pending','Website application',v_uid,v_uid,v_uid
  )
  on conflict (auth_user_id) where auth_user_id is not null
  do nothing
  returning id,status into v_id,v_status;

  if v_id is not null then
    v_created := true;
    insert into reseller_business.reseller_status_history(
      reseller_id,old_status,new_status,note,changed_by
    ) values(v_id,null,'pending','Reseller Website application submitted',v_uid);
  else
    select r.id,r.status into v_id,v_status
    from reseller_business.resellers r where r.auth_user_id=v_uid limit 1;
  end if;

  return jsonb_build_object('id',v_id,'status',v_status,'already_applied',not v_created);
end
$$;

create or replace function public.reseller_apply(p_profile jsonb)
returns jsonb
language sql
security definer
set search_path = 'pg_catalog','public','private','reseller_business','pg_temp'
as $$ select private.reseller_apply_impl($1) $$;
revoke all on function private.reseller_apply_impl(jsonb) from public,anon,authenticated;
revoke all on function public.reseller_apply(jsonb) from public,anon;
grant execute on function public.reseller_apply(jsonb) to authenticated;

create or replace function private.reseller_get_my_profile_impl()
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare v_result jsonb;
begin
  if auth.uid() is null then raise exception 'authentication required' using errcode='42501'; end if;
  select jsonb_build_object(
    'id',r.id,'display_name',r.display_name,'phone',r.phone,'whatsapp',r.whatsapp,
    'email',r.email,'address',r.address,'status',r.status,'markup_percent',r.markup_percent,
    'created_at',r.created_at,'updated_at',r.updated_at
  ) into v_result
  from reseller_business.resellers r
  where r.auth_user_id=auth.uid();
  return coalesce(v_result,'{}'::jsonb);
end
$$;
create or replace function public.reseller_get_my_profile()
returns jsonb
language sql
stable
security definer
set search_path = 'pg_catalog','public','private','reseller_business','pg_temp'
as $$ select private.reseller_get_my_profile_impl() $$;
revoke all on function private.reseller_get_my_profile_impl() from public,anon,authenticated;
revoke all on function public.reseller_get_my_profile() from public,anon;
grant execute on function public.reseller_get_my_profile() to authenticated;

create or replace function private.reseller_get_my_orders_impl(p_limit integer default 50,p_offset integer default 0)
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  v_reseller_id uuid;
  v_limit integer := greatest(1,least(coalesce(p_limit,50),100));
  v_offset integer := greatest(coalesce(p_offset,0),0);
  v_items jsonb;
  v_total bigint;
begin
  if auth.uid() is null then raise exception 'authentication required' using errcode='42501'; end if;
  v_reseller_id := private.current_final_reseller_id();
  if v_reseller_id is null then raise exception 'active reseller account is not linked' using errcode='42501'; end if;
  select count(*) into v_total from reseller_business.orders o where o.reseller_id=v_reseller_id;
  select coalesce(jsonb_agg(to_jsonb(q) order by q.created_at desc),'[]'::jsonb) into v_items
  from (
    select o.id,o.submitted_via,o.customer_name,o.customer_phone,o.delivery_address,
      o.customer_note,o.product_subtotal,o.delivery_charge_scope_snapshot,o.status,
      o.submitted_at,o.created_at,
      coalesce((select jsonb_agg(jsonb_build_object(
        'id',i.id,'catalogue_product_id',i.catalogue_product_id,
        'product_title',i.product_title_snapshot,'quantity',i.quantity,
        'source_base_price_snapshot',i.source_base_price_snapshot,
        'reseller_markup_percent_snapshot',i.reseller_markup_percent_snapshot,
        'customer_price_snapshot',i.customer_price_snapshot,
        'delivery_charge_snapshot',i.delivery_charge_snapshot,
        'product_subtotal_snapshot',i.product_subtotal_snapshot
      ) order by i.created_at,i.id) from reseller_business.order_items i where i.order_id=o.id),'[]'::jsonb) as items
    from reseller_business.orders o
    where o.reseller_id=v_reseller_id
    order by o.created_at desc,o.id desc
    limit v_limit offset v_offset
  ) q;
  return jsonb_build_object('items',v_items,'total_count',v_total,'limit',v_limit,'offset',v_offset);
end
$$;
create or replace function public.reseller_get_my_orders(p_limit integer default 50,p_offset integer default 0)
returns jsonb
language sql
stable
security definer
set search_path = 'pg_catalog','public','private','reseller_business','pg_temp'
as $$ select private.reseller_get_my_orders_impl($1,$2) $$;
revoke all on function private.reseller_get_my_orders_impl(integer,integer) from public,anon,authenticated;
revoke all on function public.reseller_get_my_orders(integer,integer) from public,anon;
grant execute on function public.reseller_get_my_orders(integer,integer) to authenticated;

create or replace function private.reseller_get_my_wishlist_impl()
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare v_reseller_id uuid;
begin
  if auth.uid() is null then raise exception 'authentication required' using errcode='42501'; end if;
  v_reseller_id := private.current_final_reseller_id();
  if v_reseller_id is null then raise exception 'active reseller account is not linked' using errcode='42501'; end if;
  return jsonb_build_object('product_ids',coalesce((
    select jsonb_agg(w.catalogue_product_id order by w.created_at desc)
    from reseller_business.wishlist_items w where w.reseller_id=v_reseller_id
  ),'[]'::jsonb));
end
$$;
create or replace function public.reseller_get_my_wishlist()
returns jsonb
language sql
stable
security definer
set search_path = 'pg_catalog','public','private','reseller_business','pg_temp'
as $$ select private.reseller_get_my_wishlist_impl() $$;
revoke all on function private.reseller_get_my_wishlist_impl() from public,anon,authenticated;
revoke all on function public.reseller_get_my_wishlist() from public,anon;
grant execute on function public.reseller_get_my_wishlist() to authenticated;

create or replace function private.reseller_toggle_my_wishlist_impl(p_catalogue_product_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare v_reseller_id uuid; v_added boolean;
begin
  if auth.uid() is null then raise exception 'authentication required' using errcode='42501'; end if;
  v_reseller_id := private.current_final_reseller_id();
  if v_reseller_id is null then raise exception 'active reseller account is not linked' using errcode='42501'; end if;
  if not exists (
    select 1 from reseller_business.reseller_catalogue_access a
    join reseller_business.catalogue_products p on p.id=a.catalogue_product_id
    where a.reseller_id=v_reseller_id and a.catalogue_product_id=p_catalogue_product_id
      and a.eligible=true and p.published=true
  ) then raise exception 'product is not available to this reseller'; end if;
  delete from reseller_business.wishlist_items
    where reseller_id=v_reseller_id and catalogue_product_id=p_catalogue_product_id;
  if found then
    v_added := false;
  else
    insert into reseller_business.wishlist_items(reseller_id,catalogue_product_id)
    values(v_reseller_id,p_catalogue_product_id);
    v_added := true;
  end if;
  return jsonb_build_object('added',v_added);
end
$$;
create or replace function public.reseller_toggle_my_wishlist(p_catalogue_product_id uuid)
returns jsonb
language sql
security definer
set search_path = 'pg_catalog','public','private','reseller_business','pg_temp'
as $$ select private.reseller_toggle_my_wishlist_impl($1) $$;
revoke all on function private.reseller_toggle_my_wishlist_impl(uuid) from public,anon,authenticated;
revoke all on function public.reseller_toggle_my_wishlist(uuid) from public,anon;
grant execute on function public.reseller_toggle_my_wishlist(uuid) to authenticated;

comment on table reseller_business.wishlist_items is 'Reseller-owned saved catalogue selections; isolated from Own and Supplier records.';
