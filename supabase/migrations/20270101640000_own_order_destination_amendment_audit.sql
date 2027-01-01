-- Versioned and audited amendments to structured Own order delivery destination.
alter table own_business.orders
 add column if not exists delivery_destination_version bigint not null default 1;
alter table own_business.orders
 drop constraint if exists own_order_delivery_destination_version_positive;
alter table own_business.orders
 add constraint own_order_delivery_destination_version_positive check(delivery_destination_version>0);

create table if not exists private.own_order_destination_events (
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null unique,
 request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
 order_id text not null references own_business.orders(id) on delete restrict,
 previous_snapshot jsonb not null check(jsonb_typeof(previous_snapshot)='object'),
 next_snapshot jsonb not null check(jsonb_typeof(next_snapshot)='object'),
 reason text not null check(length(btrim(reason)) between 3 and 1000),
 actor_id uuid not null references auth.users(id) on delete restrict,
 created_at timestamptz not null default now()
);
create index if not exists own_order_destination_events_order_idx
 on private.own_order_destination_events(order_id,created_at desc,id desc);
alter table private.own_order_destination_events enable row level security;
revoke all on private.own_order_destination_events from public,anon,authenticated;

create or replace function private.prevent_own_order_destination_event_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Order delivery destination history is immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_order_destination_event_mutation() from public,anon,authenticated;
drop trigger if exists own_order_destination_events_immutable on private.own_order_destination_events;
create trigger own_order_destination_events_immutable before update or delete
on private.own_order_destination_events for each row
execute function private.prevent_own_order_destination_event_mutation();

create or replace function private.admin_update_own_order_delivery_destination(
 p_request_id uuid,p_order_id text,p_expected_destination_version bigint,
 p_delivery_district text,p_delivery_area text,p_delivery_postal_code text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_order own_business.orders%rowtype; v_previous jsonb; v_next jsonb;
 v_district text:=btrim(coalesce(p_delivery_district,'')); v_area text:=btrim(coalesce(p_delivery_area,''));
 v_postal text:=btrim(coalesce(p_delivery_postal_code,'')); v_reason text:=btrim(coalesce(p_reason,''));
 v_fingerprint text; v_existing private.own_order_destination_events%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or nullif(btrim(coalesce(p_order_id,'')),'') is null or
   p_expected_destination_version is null or p_expected_destination_version<1 or
   length(v_district) not between 2 and 100 or length(v_area)>120 or length(v_postal)>20 or
   length(v_reason) not between 3 and 1000 then
   raise exception 'Structured delivery destination amendment is invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_order_id,p_expected_destination_version::text,
   v_district,v_area,v_postal,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:order_destination_request:'||p_request_id::text,0));
 select * into v_existing from private.own_order_destination_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Destination amendment request ID reused with different details' using errcode='23505';
   end if;
   return jsonb_build_object('destination',v_existing.next_snapshot,'idempotent_replay',true);
 end if;
 select * into v_order from own_business.orders where id=p_order_id for update;
 if not found then raise exception 'Own order not found' using errcode='P0002'; end if;
 if v_order.delivery_destination_version<>p_expected_destination_version then
   raise exception 'Delivery destination changed; refresh order details' using errcode='40001';
 end if;
 if exists(select 1 from own_business.order_shipments s where s.order_id=p_order_id and
   (s.courier_id is not null or s.status in ('dispatched','delivered','returned_to_origin'))) then
   raise exception 'Destination cannot be amended after courier assignment or dispatch; use an approved shipment correction workflow' using errcode='55000';
 end if;
 v_previous:=jsonb_build_object(
   'delivery_district',v_order.delivery_district,'delivery_area',v_order.delivery_area,
   'delivery_postal_code',v_order.delivery_postal_code,
   'delivery_destination_version',v_order.delivery_destination_version
 );
 update own_business.orders set delivery_district=v_district,delivery_area=v_area,
   delivery_postal_code=v_postal,delivery_destination_version=delivery_destination_version+1,
   updated_at=now()
 where id=p_order_id returning * into v_order;
 v_next:=jsonb_build_object(
   'order_id',v_order.id,'delivery_district',v_order.delivery_district,
   'delivery_area',v_order.delivery_area,'delivery_postal_code',v_order.delivery_postal_code,
   'delivery_destination_version',v_order.delivery_destination_version
 );
 insert into private.own_order_destination_events(
   request_id,request_fingerprint,order_id,previous_snapshot,next_snapshot,reason,actor_id
 ) values(p_request_id,v_fingerprint,p_order_id,v_previous,v_next,v_reason,auth.uid());
 return jsonb_build_object('destination',v_next,'idempotent_replay',false);
end $$;

create or replace function private.admin_get_own_order_delivery_destination(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 select jsonb_build_object(
   'order_id',o.id,'delivery_district',o.delivery_district,'delivery_area',o.delivery_area,
   'delivery_postal_code',o.delivery_postal_code,'delivery_destination_version',o.delivery_destination_version,
   'events',coalesce((select jsonb_agg(jsonb_build_object(
     'previous_snapshot',e.previous_snapshot,'next_snapshot',e.next_snapshot,
     'reason',e.reason,'actor_id',e.actor_id,'created_at',e.created_at)
     order by e.created_at desc,e.id desc)
     from private.own_order_destination_events e where e.order_id=o.id),'[]'::jsonb)
 ) into v_result from own_business.orders o where o.id=p_order_id;
 if not found then raise exception 'Own order not found' using errcode='P0002'; end if;
 return v_result;
end $$;

revoke all on function private.admin_update_own_order_delivery_destination(uuid,text,bigint,text,text,text,text),
 private.admin_get_own_order_delivery_destination(text) from public,anon,authenticated;
grant execute on function private.admin_update_own_order_delivery_destination(uuid,text,bigint,text,text,text,text),
 private.admin_get_own_order_delivery_destination(text) to authenticated;

create or replace function public.admin_update_own_order_delivery_destination(
 p_request_id uuid,p_order_id text,p_expected_destination_version bigint,
 p_delivery_district text,p_delivery_area text,p_delivery_postal_code text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_update_own_order_delivery_destination($1,$2,$3,$4,$5,$6,$7) $$;
create or replace function public.admin_get_own_order_delivery_destination(p_order_id text)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_order_delivery_destination($1) $$;

revoke all on function public.admin_update_own_order_delivery_destination(uuid,text,bigint,text,text,text,text),
 public.admin_get_own_order_delivery_destination(text) from public,anon;
grant execute on function public.admin_update_own_order_delivery_destination(uuid,text,bigint,text,text,text,text),
 public.admin_get_own_order_delivery_destination(text) to authenticated;

comment on column own_business.orders.delivery_destination_version is
'Optimistic version for structured destination amendments, separate from order lifecycle and item/price snapshots.';
comment on table private.own_order_destination_events is
'Append-only before/after audit history for structured Own order delivery destination corrections.';
