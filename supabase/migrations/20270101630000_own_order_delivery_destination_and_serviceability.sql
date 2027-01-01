-- Structured Own order destination and exact courier coverage matching.
alter table own_business.orders
 add column if not exists delivery_district text not null default '',
 add column if not exists delivery_area text not null default '',
 add column if not exists delivery_postal_code text not null default '';
alter table own_business.orders
 drop constraint if exists own_order_delivery_destination_lengths;
alter table own_business.orders
 add constraint own_order_delivery_destination_lengths check(
   length(delivery_district)<=100 and length(delivery_area)<=120 and length(delivery_postal_code)<=20
 );

create table if not exists own_business.order_intake_destination_requests (
 id uuid primary key default gen_random_uuid(),
 actor_id uuid not null references auth.users(id) on delete restrict,
 idempotency_key uuid not null,
 request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
 order_id text references own_business.orders(id) on delete restrict,
 created_at timestamptz not null default now(),
 unique(actor_id,idempotency_key)
);
alter table own_business.order_intake_destination_requests enable row level security;
revoke all on own_business.order_intake_destination_requests from public,anon,authenticated;

create or replace function private.admin_create_own_manual_order_v2(
 p_idempotency_key uuid,p_customer_name text,p_phone text,p_address text,
 p_delivery_district text,p_delivery_area text,p_delivery_postal_code text,
 p_notes text,p_payment_method text,p_items jsonb
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_actor uuid:=auth.uid(); v_district text:=btrim(coalesce(p_delivery_district,''));
 v_area text:=btrim(coalesce(p_delivery_area,'')); v_postal text:=btrim(coalesce(p_delivery_postal_code,''));
 v_fingerprint text; v_existing own_business.order_intake_destination_requests%rowtype;
 v_result jsonb; v_order_id text;
begin
 if v_actor is null or not private.can_manage_orders() or not private.can_manage_products() then
   raise exception 'Own order and product management permissions required' using errcode='42501';
 end if;
 if p_idempotency_key is null or length(v_district) not between 2 and 100 or
   length(v_area)>120 or length(v_postal)>20 then
   raise exception 'Delivery district is required; area and postal code must be valid' using errcode='22023';
 end if;
 v_fingerprint:=md5(jsonb_build_object(
   'customer_name',btrim(coalesce(p_customer_name,'')),'phone',btrim(coalesce(p_phone,'')),
   'address',btrim(coalesce(p_address,'')),'delivery_district',v_district,
   'delivery_area',v_area,'delivery_postal_code',v_postal,'notes',btrim(coalesce(p_notes,'')),
   'payment_method',lower(btrim(coalesce(p_payment_method,''))),'items',p_items
 )::text);
 perform pg_advisory_xact_lock(hashtextextended('own:manual_order_destination:'||v_actor::text||':'||p_idempotency_key::text,0));
 select * into v_existing from own_business.order_intake_destination_requests
 where actor_id=v_actor and idempotency_key=p_idempotency_key for update;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Order idempotency key was reused with different destination details' using errcode='23505';
   end if;
   if v_existing.order_id is not null then
     select jsonb_build_object('order_id',o.id,'status',o.status,'item_count',jsonb_array_length(o.items),
       'subtotal',o.subtotal,'total_amount',o.total_amount,'idempotent_replay',true,
       'delivery_district',o.delivery_district,'delivery_area',o.delivery_area,
       'delivery_postal_code',o.delivery_postal_code)
     into v_result from own_business.orders o where o.id=v_existing.order_id;
     return v_result;
   end if;
 else
   insert into own_business.order_intake_destination_requests(actor_id,idempotency_key,request_fingerprint)
   values(v_actor,p_idempotency_key,v_fingerprint);
 end if;
 -- The v2 destination request owns idempotency. Use a fresh inner key so
 -- legacy v1 intake retries cannot collide with or rewrite this destination.
 v_result:=private.admin_create_own_manual_order(
   gen_random_uuid(),p_customer_name,p_phone,p_address,p_notes,p_payment_method,p_items
 );
 v_order_id:=v_result->>'order_id';
 if nullif(v_order_id,'') is null then raise exception 'Own manual order creation returned no order ID' using errcode='P0001'; end if;
 update own_business.orders set
   delivery_district=v_district,delivery_area=v_area,delivery_postal_code=v_postal,
   updated_at=now()
 where id=v_order_id;
 update own_business.order_intake_destination_requests set order_id=v_order_id
 where actor_id=v_actor and idempotency_key=p_idempotency_key;
 return v_result||jsonb_build_object(
   'delivery_district',v_district,'delivery_area',v_area,'delivery_postal_code',v_postal
 );
end $$;

create or replace function private.admin_get_own_order_delivery_destination(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 select jsonb_build_object('order_id',o.id,'delivery_district',o.delivery_district,
   'delivery_area',o.delivery_area,'delivery_postal_code',o.delivery_postal_code)
 into v_result from own_business.orders o where o.id=p_order_id;
 if not found then raise exception 'Own order not found' using errcode='P0002'; end if;
 return v_result;
end $$;

create or replace function private.guard_own_order_shipment_destination_coverage()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_district text; v_area text; v_postal text;
begin
 if new.carrier_type<>'courier' then return new; end if;
 select delivery_district,delivery_area,delivery_postal_code
 into v_district,v_area,v_postal from own_business.orders where id=new.order_id;
 if not found or length(btrim(coalesce(v_district,'')))<2 then
   raise exception 'Courier shipment requires a structured order delivery district' using errcode='23514';
 end if;
 if not exists(
   select 1 from own_business.courier_service_coverage sc
   where sc.id=new.courier_coverage_id and sc.courier_id=new.courier_id and sc.status='active'
     and lower(btrim(sc.district))=lower(btrim(v_district))
     and (btrim(sc.area)='' or lower(btrim(sc.area))=lower(btrim(v_area)))
     and (btrim(sc.postal_code)='' or btrim(sc.postal_code)=btrim(v_postal))
 ) then
   raise exception 'Selected courier coverage does not match the order destination' using errcode='23514';
 end if;
 return new;
end $$;
revoke all on function private.guard_own_order_shipment_destination_coverage() from public,anon,authenticated;
drop trigger if exists own_order_shipment_destination_coverage_guard on own_business.order_shipments;
create trigger own_order_shipment_destination_coverage_guard
before insert or update of carrier_type,courier_id,courier_coverage_id,order_id
on own_business.order_shipments for each row
execute function private.guard_own_order_shipment_destination_coverage();

revoke all on function private.admin_create_own_manual_order_v2(uuid,text,text,text,text,text,text,text,text,jsonb),
 private.admin_get_own_order_delivery_destination(text) from public,anon,authenticated;
grant execute on function private.admin_create_own_manual_order_v2(uuid,text,text,text,text,text,text,text,text,jsonb),
 private.admin_get_own_order_delivery_destination(text) to authenticated;

create or replace function public.admin_create_own_manual_order_v2(
 p_idempotency_key uuid,p_customer_name text,p_phone text,p_address text,
 p_delivery_district text,p_delivery_area text,p_delivery_postal_code text,
 p_notes text,p_payment_method text,p_items jsonb
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_create_own_manual_order_v2($1,$2,$3,$4,$5,$6,$7,$8,$9,$10) $$;
create or replace function public.admin_get_own_order_delivery_destination(p_order_id text)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_order_delivery_destination($1) $$;

revoke all on function public.admin_create_own_manual_order_v2(uuid,text,text,text,text,text,text,text,text,jsonb),
 public.admin_get_own_order_delivery_destination(text) from public,anon;
grant execute on function public.admin_create_own_manual_order_v2(uuid,text,text,text,text,text,text,text,text,jsonb),
 public.admin_get_own_order_delivery_destination(text) to authenticated;

comment on column own_business.orders.delivery_district is
'Explicit operator/customer-entered destination district used for exact Own courier serviceability matching; never parsed from free-form address.';
comment on table own_business.order_intake_destination_requests is
'Actor-scoped idempotency for Own manual order intake including structured delivery destination fields.';
