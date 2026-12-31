create or replace function private.supplier_is_operational(p_supplier_id text)
returns boolean language sql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
  select exists(select 1 from public.suppliers s where s.id::text=p_supplier_id)
    and not exists(
      select 1 from public.supplier_business_profiles bp
      where bp.supplier_id=p_supplier_id and bp.verification_status<>'active'
    )
$$;
revoke all on function private.supplier_is_operational(text) from public,anon,authenticated;

create or replace function private.enforce_supplier_onboarding_for_product()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  if new.supplier_id is null or new.supplier_id='own' then return new; end if;
  if not private.supplier_is_operational(new.supplier_id::text) then
    raise exception 'Supplier must be verified and active before publishing new supplier products' using errcode='55000';
  end if;
  return new;
end;
$$;
revoke all on function private.enforce_supplier_onboarding_for_product() from public,anon,authenticated;
drop trigger if exists supplier_onboarding_product_gate on public.products;
create trigger supplier_onboarding_product_gate
before insert or update of supplier_id on public.products
for each row execute function private.enforce_supplier_onboarding_for_product();

create or replace function public.admin_save_supplier_fulfillment_for_supplier(
  p_order_id text,p_supplier_id text,p_supplier_order_id text,p_supplier_order_status text,
  p_supplier_courier text default '',p_supplier_tracking_id text default '',p_supplier_order_note text default ''
) returns void language plpgsql security definer
set search_path=public,private,pg_temp
as $$
declare v_status text; v_current_status text;
begin
  if not private.can_manage_orders() then raise exception 'অনুমতি নেই'; end if;
  if not exists(select 1 from public.orders where id=p_order_id) then raise exception 'অর্ডার পাওয়া যায়নি'; end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id) then raise exception 'সাপ্লায়ার পাওয়া যায়নি'; end if;
  if not exists (
    select 1 from public.orders o
    cross join lateral jsonb_array_elements(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end) item
    left join public.products p on p.id=item->>'id'
    where o.id=p_order_id and coalesce(nullif(item->>'supplierId',''),nullif(item->>'supplier_id',''),p.supplier_id)=p_supplier_id
  ) then raise exception 'এই অর্ডারে এই সাপ্লায়ারের কোনো পণ্য নেই'; end if;
  v_status:=lower(coalesce(p_supplier_order_status,'not_ordered'));
  if v_status not in ('not_ordered','ordered','processing','shipped','delivered','cancelled','returned') then
    raise exception 'অবৈধ সাপ্লায়ার স্ট্যাটাস';
  end if;
  select supplier_order_status into v_current_status
    from public.order_supplier_fulfillment_by_supplier
    where order_id=p_order_id and supplier_id=p_supplier_id for update;
  if v_status='ordered' and coalesce(v_current_status,'not_ordered') not in ('ordered','processing','shipped','delivered')
    and exists(select 1 from public.supplier_business_profiles where supplier_id=p_supplier_id)
    and not private.supplier_is_operational(p_supplier_id) then
    raise exception 'Supplier onboarding verification is required before placing a new supplier order' using errcode='55000';
  end if;
  if v_status<>'not_ordered' and nullif(trim(coalesce(p_supplier_order_id,'')),'') is null then
    raise exception 'সাপ্লায়ার অর্ডার ID প্রয়োজন';
  end if;
  insert into public.order_supplier_fulfillment_by_supplier(
    order_id,supplier_id,supplier_order_id,supplier_order_status,
    supplier_courier,supplier_tracking_id,supplier_order_note,updated_at
  ) values(
    p_order_id,p_supplier_id,left(coalesce(p_supplier_order_id,''),200),v_status,
    left(coalesce(p_supplier_courier,''),100),left(coalesce(p_supplier_tracking_id,''),200),
    left(coalesce(p_supplier_order_note,''),2000),now()
  )
  on conflict(order_id,supplier_id) do update set
    supplier_order_id=excluded.supplier_order_id,supplier_order_status=excluded.supplier_order_status,
    supplier_courier=excluded.supplier_courier,supplier_tracking_id=excluded.supplier_tracking_id,
    supplier_order_note=excluded.supplier_order_note,updated_at=now();
end;
$$;
revoke all on function public.admin_save_supplier_fulfillment_for_supplier(text,text,text,text,text,text,text) from public,anon;
grant execute on function public.admin_save_supplier_fulfillment_for_supplier(text,text,text,text,text,text,text) to authenticated;
