-- Own customer return pickup/drop-off logistics, kept separate from outbound courier RTO reattempts.
-- Receipt confirmation delegates to the existing immutable customer return/QC intake; no stock/refund/payment write occurs here.

create table if not exists own_business.customer_return_logistics_requests (
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null unique,
 request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}
 order_id text not null references own_business.orders(id) on delete restrict,
 method text not null check(method in ('pickup','dropoff')),
 status text not null check(status in ('requested','pickup_scheduled','in_transit','dropoff_pending','exception','received','cancelled')),
 reason text not null check(length(btrim(reason)) between 3 and 2000),
 carrier_name text not null default '',
 tracking_reference text not null default '',
 pickup_scheduled_at timestamptz,
 warehouse_receipt_reference text not null default '',
 linked_return_id uuid references own_business.customer_returns(id) on delete restrict,
 version bigint not null default 1 check(version>0),
 created_by uuid not null default auth.uid() references auth.users(id) on delete restrict,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 check((status<>'received') or (linked_return_id is not null and length(btrim(warehouse_receipt_reference))>0)),
 check((method<>'pickup') or (status not in ('pickup_scheduled','in_transit','received') or
   (length(btrim(carrier_name))>0 and length(btrim(tracking_reference))>0 and pickup_scheduled_at is not null))),
 check((method<>'dropoff') or status<>'pickup_scheduled')
);

create table if not exists own_business.customer_return_logistics_items (
 id uuid primary key default gen_random_uuid(),
 logistics_request_id uuid not null references own_business.customer_return_logistics_requests(id) on delete restrict,
 order_id text not null references own_business.orders(id) on delete restrict,
 order_item_id uuid not null references own_business.order_items(id) on delete restrict,
 product_id uuid not null references own_business.products(id) on delete restrict,
 product_title_snapshot text not null,
 quantity integer not null check(quantity>0),
 created_at timestamptz not null default now(),
 unique(logistics_request_id,order_item_id)
);

create table if not exists own_business.customer_return_logistics_events (
 id uuid primary key default gen_random_uuid(),
 action_request_id uuid not null unique,
 logistics_request_id uuid not null references own_business.customer_return_logistics_requests(id) on delete restrict,
 order_id text not null references own_business.orders(id) on delete restrict,
 event_type text not null check(event_type in ('return_requested','pickup_scheduled','return_in_transit','dropoff_pending','return_exception','return_received','return_cancelled')),
 actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
 reason text not null,
 payload jsonb not null default '{}'::jsonb check(jsonb_typeof(payload)='object'),
 created_at timestamptz not null default now()
);

create index if not exists own_return_logistics_order_idx
 on own_business.customer_return_logistics_requests(order_id,created_at desc,id desc);
create index if not exists own_return_logistics_items_order_idx
 on own_business.customer_return_logistics_items(order_id,order_item_id);
create index if not exists own_return_logistics_events_idx
 on own_business.customer_return_logistics_events(logistics_request_id,created_at desc,id desc);

alter table own_business.customer_return_logistics_requests enable row level security;
alter table own_business.customer_return_logistics_items enable row level security;
alter table own_business.customer_return_logistics_events enable row level security;
revoke all on own_business.customer_return_logistics_requests,
 own_business.customer_return_logistics_items,own_business.customer_return_logistics_events
 from public,anon,authenticated;

create or replace function private.prevent_own_customer_return_logistics_item_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Own customer return logistics item snapshots are immutable' using errcode='55000'; end $$;

drop trigger if exists own_customer_return_logistics_items_immutable on own_business.customer_return_logistics_items;
create trigger own_customer_return_logistics_items_immutable before update or delete
on own_business.customer_return_logistics_items for each row
execute function private.prevent_own_customer_return_logistics_item_mutation();

drop trigger if exists own_customer_return_logistics_events_immutable on own_business.customer_return_logistics_events;
create trigger own_customer_return_logistics_events_immutable before update or delete
on own_business.customer_return_logistics_events for each row
execute function private.prevent_own_customer_return_mutation();

create or replace function private.prevent_own_customer_return_logistics_transition()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_allowed boolean:=false;
begin
 if tg_op='DELETE' then
   raise exception 'Own customer return logistics records are immutable' using errcode='55000';
 end if;
 if new.id is distinct from old.id or new.request_id is distinct from old.request_id
   or new.receipt_request_id is distinct from old.receipt_request_id
   or new.order_id is distinct from old.order_id or new.method is distinct from old.method
   or new.reason is distinct from old.reason or new.created_by is distinct from old.created_by
   or new.created_at is distinct from old.created_at then
   raise exception 'Own customer return logistics identity is immutable' using errcode='55000';
 end if;
 if old.status='requested' and new.status in ('pickup_scheduled','cancelled') then
   v_allowed:=new.version=old.version+1 and new.method='pickup'
     and (new.status<>'pickup_scheduled' or (new.carrier_name<>'' and new.tracking_reference<>'' and new.pickup_scheduled_at is not null));
 elsif old.status='dropoff_pending' and new.status in ('received','cancelled') then
   v_allowed:=new.version=old.version+1;
 elsif old.status='pickup_scheduled' and new.status in ('in_transit','cancelled') then
   v_allowed:=new.version=old.version+1;
 elsif old.status='in_transit' and new.status in ('received','exception') then
   v_allowed:=new.version=old.version+1;
 elsif old.status='exception' and new.status in ('in_transit','received','cancelled') then
   v_allowed:=new.version=old.version+1;
 end if;
 if new.status='received' then
   v_allowed:=v_allowed and new.linked_return_id is not null
     and new.warehouse_receipt_reference<>'' and new.linked_return_id is distinct from old.linked_return_id;
 else
   v_allowed:=v_allowed and new.linked_return_id is not distinct from old.linked_return_id
     and new.warehouse_receipt_reference is not distinct from old.warehouse_receipt_reference;
 end if;
 if new.status not in ('pickup_scheduled') and old.status<>'pickup_scheduled'
   and new.status<>'received' then
   v_allowed:=v_allowed and new.carrier_name is not distinct from old.carrier_name
     and new.tracking_reference is not distinct from old.tracking_reference
     and new.pickup_scheduled_at is not distinct from old.pickup_scheduled_at;
 end if;
 if not v_allowed then
   raise exception 'Invalid Own customer return logistics transition' using errcode='55000';
 end if;
 return new;
end $$;

drop trigger if exists own_customer_return_logistics_transition_guard on own_business.customer_return_logistics_requests;
create trigger own_customer_return_logistics_transition_guard before update or delete
on own_business.customer_return_logistics_requests for each row
execute function private.prevent_own_customer_return_logistics_transition();

create or replace function private.guard_own_customer_return_item_logistics_reservation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $
declare
 v_order_item own_business.order_items%rowtype;
 v_returned integer;
 v_reserved integer;
 v_excluded_request uuid;
begin
 v_excluded_request:=nullif(current_setting('app.own_return_logistics_request_id',true),'')::uuid;
 select * into v_order_item from own_business.order_items
 where id=new.order_item_id and order_id=new.order_id for update;
 if not found then
   raise exception 'Customer return line does not belong to this Own order' using errcode='P0002';
 end if;
 select coalesce(sum(ri.returned_quantity),0)::integer into v_returned
 from own_business.customer_return_items ri where ri.order_item_id=new.order_item_id;
 select coalesce(sum(li.quantity),0)::integer into v_reserved
 from own_business.customer_return_logistics_items li
 join own_business.customer_return_logistics_requests lr on lr.id=li.logistics_request_id
 where li.order_item_id=new.order_item_id
   and lr.status not in ('received','cancelled')
   and (v_excluded_request is null or lr.id<>v_excluded_request);
 if v_returned+v_reserved+new.returned_quantity>v_order_item.quantity_snapshot then
   raise exception 'Customer return quantity conflicts with active pickup/drop-off reservations' using errcode='22023';
 end if;
 return new;
end $;

drop trigger if exists own_customer_return_logistics_quantity_guard on own_business.customer_return_items;
create trigger own_customer_return_logistics_quantity_guard
before insert on own_business.customer_return_items
for each row execute function private.guard_own_customer_return_item_logistics_reservation();

create or replace function private.admin_create_own_customer_return_logistics_request(
 p_order_id text,p_request_id uuid,p_method text,p_reason text,p_items jsonb
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_method text:=lower(btrim(coalesce(p_method,'')));
 v_reason text:=btrim(coalesce(p_reason,''));
 v_items jsonb;
 v_fingerprint text;
 v_existing own_business.customer_return_logistics_requests%rowtype;
 v_request own_business.customer_return_logistics_requests%rowtype;
 v_item record;
 v_order_item own_business.order_items%rowtype;
 v_returned integer;
 v_reserved integer;
begin
 if not private.can_manage_orders() then raise exception 'Own return logistics permission required' using errcode='42501'; end if;
 if nullif(btrim(coalesce(p_order_id,'')),'') is null or p_request_id is null
   or v_method not in ('pickup','dropoff') or length(v_reason) not between 3 and 2000
   or p_items is null or jsonb_typeof(p_items)<>'array'
   or jsonb_array_length(p_items) not between 1 and 100 then
   raise exception 'Own return pickup/drop-off request is invalid' using errcode='22023';
 end if;
 if exists(select 1 from jsonb_array_elements(p_items) x
   where jsonb_typeof(x)<>'object' or nullif(btrim(x->>'order_item_id'),'') is null
     or coalesce(x->>'quantity','') !~ '^[1-9][0-9]{0,3}$') then
   raise exception 'Each return logistics line requires a valid item and quantity' using errcode='22023';
 end if;
 if (select count(*) from jsonb_array_elements(p_items)) <>
   (select count(distinct x->>'order_item_id') from jsonb_array_elements(p_items) x) then
   raise exception 'Duplicate return logistics lines are not allowed' using errcode='22023';
 end if;
 select jsonb_agg(jsonb_build_object('order_item_id',btrim(x->>'order_item_id'),
   'quantity',(x->>'quantity')::integer) order by x->>'order_item_id')
 into v_items from jsonb_array_elements(p_items) x;
 v_fingerprint:=md5(jsonb_build_object('order_id',p_order_id,'method',v_method,
   'reason',v_reason,'items',v_items)::text);

 perform pg_advisory_xact_lock(hashtextextended('own:return:logistics:'||p_request_id::text,0));
 select * into v_existing from own_business.customer_return_logistics_requests
 where request_id=p_request_id;
 if found then
   if v_existing.order_id<>p_order_id or v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Return logistics request ID was reused with different details or items' using errcode='23505';
   end if;
   return private.admin_get_own_customer_return_logistics(p_order_id);
 end if;

 perform 1 from own_business.orders o
 join own_business.order_lifecycle l on l.order_id=o.id
 where o.id=p_order_id and l.current_status='delivered'
 for update of o,l;
 if not found or not exists(select 1 from own_business.order_shipments s
   where s.order_id=p_order_id and s.status='delivered' and s.delivery_proof_reference<>'') then
   raise exception 'Return pickup/drop-off requires a delivered Own order with POD' using errcode='22023';
 end if;

 insert into own_business.customer_return_logistics_requests(
   request_id,request_fingerprint,receipt_request_id,order_id,method,status,reason,created_by
 ) values(
   p_request_id,v_fingerprint,gen_random_uuid(),p_order_id,v_method,
   case when v_method='pickup' then 'requested' else 'dropoff_pending' end,
   v_reason,auth.uid()
 ) returning * into v_request;

 for v_item in
   select (x->>'order_item_id')::uuid as order_item_id,(x->>'quantity')::integer as quantity
   from jsonb_array_elements(v_items) x order by x->>'order_item_id'
 loop
   select * into v_order_item from own_business.order_items oi
   where oi.id=v_item.order_item_id and oi.order_id=p_order_id for update;
   if not found then raise exception 'Return logistics item does not belong to this Own order' using errcode='P0002'; end if;
   select coalesce(sum(ri.returned_quantity),0)::integer into v_returned
   from own_business.customer_return_items ri where ri.order_item_id=v_item.order_item_id;
   select coalesce(sum(li.quantity),0)::integer into v_reserved
   from own_business.customer_return_logistics_items li
   join own_business.customer_return_logistics_requests lr on lr.id=li.logistics_request_id
   where li.order_item_id=v_item.order_item_id and lr.status not in ('received','cancelled');
   if v_item.quantity>(v_order_item.quantity_snapshot-v_returned-v_reserved) then
     raise exception 'Requested return quantity exceeds the remaining unreturned quantity' using errcode='22023';
   end if;
   insert into own_business.customer_return_logistics_items(
     logistics_request_id,order_id,order_item_id,product_id,product_title_snapshot,quantity
   ) values(v_request.id,p_order_id,v_order_item.id,v_order_item.product_id,
     v_order_item.product_title_snapshot,v_item.quantity);
 end loop;

 insert into own_business.customer_return_logistics_events(
   action_request_id,logistics_request_id,order_id,event_type,reason,payload
 ) values(p_request_id,v_request.id,p_order_id,'return_requested',v_reason,
   jsonb_build_object('method',v_method,'line_count',jsonb_array_length(v_items)));
 return private.admin_get_own_customer_return_logistics(p_order_id);
end $$;

create or replace function private.admin_transition_own_customer_return_logistics(
 p_action_request_id uuid,p_order_id text,p_logistics_request_id uuid,p_expected_version bigint,
 p_target_status text,p_carrier_name text,p_tracking_reference text,
 p_pickup_scheduled_at timestamptz,p_warehouse_receipt_reference text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_request own_business.customer_return_logistics_requests%rowtype;
 v_existing own_business.customer_return_logistics_events%rowtype;
 v_target text:=lower(btrim(coalesce(p_target_status,'')));
 v_carrier text:=btrim(coalesce(p_carrier_name,''));
 v_tracking text:=btrim(coalesce(p_tracking_reference,''));
 v_receipt text:=btrim(coalesce(p_warehouse_receipt_reference,''));
 v_reason text:=btrim(coalesce(p_reason,''));
 v_return_id uuid;
 v_snapshot jsonb;
 v_items jsonb;
 v_fingerprint text;
begin
 if not private.can_manage_orders() then raise exception 'Own return logistics permission required' using errcode='42501'; end if;
 if p_action_request_id is null or p_logistics_request_id is null or p_expected_version is null
   or p_expected_version<1 or length(v_reason) not between 3 and 2000
   or v_target not in ('pickup_scheduled','in_transit','exception','received','cancelled') then
   raise exception 'Return logistics transition is invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_order_id,p_logistics_request_id::text,p_expected_version::text,
   v_target,v_carrier,v_tracking,coalesce(p_pickup_scheduled_at::text,''),v_receipt,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:return:logistics-action:'||p_action_request_id::text,0));
 select * into v_existing from own_business.customer_return_logistics_events
 where action_request_id=p_action_request_id;
 if found then
   if v_existing.payload->>'request_fingerprint'<>v_fingerprint then
     raise exception 'Return logistics action request ID was reused with different details' using errcode='23505';
   end if;
   return private.admin_get_own_customer_return_logistics(p_order_id);
 end if;
 select * into v_request from own_business.customer_return_logistics_requests
 where id=p_logistics_request_id and order_id=p_order_id for update;
 if not found or v_request.version<>p_expected_version then
   raise exception 'Return logistics request is stale or not part of this Own order' using errcode='40001';
 end if;
 if v_target='pickup_scheduled' and (v_request.status<>'requested' or v_request.method<>'pickup'
   or v_carrier='' or length(v_carrier)>120 or v_tracking='' or length(v_tracking)>160
   or p_pickup_scheduled_at is null) then
   raise exception 'Pickup scheduling requires a pickup request, carrier, tracking reference and timestamp' using errcode='22023';
 end if;
 if v_target='in_transit' and v_request.status not in ('pickup_scheduled','exception') then
   raise exception 'Only a scheduled pickup or exception can move in transit' using errcode='40001';
 end if;
 if v_target='received' then
   if v_request.status not in ('in_transit','dropoff_pending','exception')
     or length(v_receipt) not between 1 and 500 then
     raise exception 'Warehouse receipt confirmation requires an active return transport and receipt reference' using errcode='22023';
   end if;
   select coalesce(jsonb_agg(jsonb_build_object(
     'order_item_id',i.order_item_id,'returned_quantity',i.quantity
   ) order by i.order_item_id),'[]'::jsonb) into v_items
   from own_business.customer_return_logistics_items i where i.logistics_request_id=v_request.id;

   -- Lock order lines and include other active return requests in the cap before delegating to the existing immutable intake.
   for v_return_id in
     select i.order_item_id from own_business.customer_return_logistics_items i
     where i.logistics_request_id=v_request.id order by i.order_item_id
   loop
     perform 1 from own_business.order_items oi where oi.id=v_return_id for update;
   end loop;
   if exists(
     select 1
     from own_business.customer_return_logistics_items current_items
     join own_business.order_items oi on oi.id=current_items.order_item_id
     where current_items.logistics_request_id=v_request.id
       and current_items.quantity + coalesce((
         select sum(ri.returned_quantity) from own_business.customer_return_items ri
         where ri.order_item_id=current_items.order_item_id
       ),0) + coalesce((
         select sum(other_items.quantity)
         from own_business.customer_return_logistics_items other_items
         join own_business.customer_return_logistics_requests other_request
           on other_request.id=other_items.logistics_request_id
         where other_items.order_item_id=current_items.order_item_id
           and other_request.id<>v_request.id
           and other_request.status not in ('received','cancelled')
       ),0) > oi.quantity_snapshot
   ) then
     raise exception 'Return receipt would exceed the remaining order-item return quantity' using errcode='22023';
   end if;

   perform set_config('app.own_return_logistics_request_id',v_request.id::text,true);
   v_snapshot:=private.admin_create_own_customer_return(
     p_order_id,v_request.receipt_request_id,
     'Customer return logistics receipt: '||v_request.reason,
     v_receipt,v_items
   );
   perform set_config('app.own_return_logistics_request_id','',true);
   select r.id into v_return_id from own_business.customer_returns r
   where r.order_id=p_order_id and r.request_id=v_request.receipt_request_id
     and r.created_by=auth.uid();
   if v_return_id is null then raise exception 'Customer return QC case was not created' using errcode='P0001'; end if;
 else
   v_return_id:=null;
 end if;

 update own_business.customer_return_logistics_requests
 set status=v_target,
   carrier_name=case when v_target='pickup_scheduled' then v_carrier else carrier_name end,
   tracking_reference=case when v_target='pickup_scheduled' then v_tracking else tracking_reference end,
   pickup_scheduled_at=case when v_target='pickup_scheduled' then p_pickup_scheduled_at else pickup_scheduled_at end,
   warehouse_receipt_reference=case when v_target='received' then v_receipt else warehouse_receipt_reference end,
   linked_return_id=case when v_target='received' then v_return_id else linked_return_id end,
   version=version+1,updated_at=now()
 where id=v_request.id;

 insert into own_business.customer_return_logistics_events(
   action_request_id,logistics_request_id,order_id,event_type,reason,payload
 ) values(
   p_action_request_id,v_request.id,p_order_id,
   case v_target when 'pickup_scheduled' then 'pickup_scheduled'
     when 'in_transit' then 'return_in_transit'
     when 'dropoff_pending' then 'dropoff_pending'
     when 'exception' then 'return_exception'
     when 'received' then 'return_received'
     else 'return_cancelled' end,
   v_reason,jsonb_build_object('request_fingerprint',v_fingerprint,
     'from_status',v_request.status,'to_status',v_target,
     'carrier_name',case when v_target='pickup_scheduled' then v_carrier else v_request.carrier_name end,
     'tracking_reference',case when v_target='pickup_scheduled' then v_tracking else v_request.tracking_reference end,
     'warehouse_receipt_reference',v_receipt,'linked_return_id',v_return_id)
 );
 return private.admin_get_own_customer_return_logistics(p_order_id);
end $$;

create or replace function private.admin_get_own_customer_return_logistics(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_rows jsonb;
 v_total integer;
 v_limit constant integer:=100;
 v_event_limit constant integer:=30;
begin
 if not private.can_manage_orders() then raise exception 'Own return logistics read permission denied' using errcode='42501'; end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then raise exception 'Own order not found' using errcode='P0002'; end if;

 select count(*)::integer into v_total
 from own_business.customer_return_logistics_requests r where r.order_id=p_order_id;

 select coalesce(jsonb_agg(page.row_json order by page.created_at desc,page.logistics_request_id desc),'[]'::jsonb)
 into v_rows
 from (
   select r.id as logistics_request_id,r.created_at,
     jsonb_build_object(
       'logistics_request_id',r.id,'request_id',r.request_id,'method',r.method,'status',r.status,
       'reason',r.reason,'carrier_name',r.carrier_name,'tracking_reference',r.tracking_reference,
       'pickup_scheduled_at',r.pickup_scheduled_at,'warehouse_receipt_reference',r.warehouse_receipt_reference,
       'linked_return_id',r.linked_return_id,'version',r.version,'created_at',r.created_at,
       'items',coalesce((
         select jsonb_agg(jsonb_build_object(
           'order_item_id',i.order_item_id,'product_id',i.product_id,
           'product_title',i.product_title_snapshot,'quantity',i.quantity)
           order by i.order_item_id)
         from own_business.customer_return_logistics_items i
         where i.logistics_request_id=r.id
       ),'[]'::jsonb),
       'events',coalesce((
         select jsonb_agg(jsonb_build_object(
           'event_id',e.id,'event_type',e.event_type,'actor_id',e.actor_id,
           'reason',e.reason,'payload',e.payload,'created_at',e.created_at)
           order by e.created_at desc,e.id desc)
         from (
           select e.* from own_business.customer_return_logistics_events e
           where e.logistics_request_id=r.id
           order by e.created_at desc,e.id desc
           limit v_event_limit
         ) e
       ),'[]'::jsonb),
       'event_total_count',(
         select count(*)::integer from own_business.customer_return_logistics_events e
         where e.logistics_request_id=r.id
       ),
       'event_history_truncated',(
         select count(*)>v_event_limit from own_business.customer_return_logistics_events e
         where e.logistics_request_id=r.id
       )
     ) as row_json
   from own_business.customer_return_logistics_requests r
   where r.order_id=p_order_id
   order by r.created_at desc,r.id desc
   limit v_limit
 ) page;

 return jsonb_build_object(
   'requests',v_rows,'total_count',v_total,'page_limit',v_limit,'has_more',v_total>v_limit
 );
end $$;

revoke all on function private.admin_create_own_customer_return_logistics_request(text,uuid,text,text,jsonb)
 from public,anon,authenticated;
grant execute on function private.admin_create_own_customer_return_logistics_request(text,uuid,text,text,jsonb)
 to authenticated;
create or replace function public.admin_create_own_customer_return_logistics_request(
 p_order_id text,p_request_id uuid,p_method text,p_reason text,p_items jsonb
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_create_own_customer_return_logistics_request($1,$2,$3,$4,$5) $$;
revoke all on function public.admin_create_own_customer_return_logistics_request(text,uuid,text,text,jsonb)
 from public,anon;
grant execute on function public.admin_create_own_customer_return_logistics_request(text,uuid,text,text,jsonb)
 to authenticated;

revoke all on function private.admin_transition_own_customer_return_logistics(uuid,text,uuid,bigint,text,text,text,timestamptz,text,text)
 from public,anon,authenticated;
grant execute on function private.admin_transition_own_customer_return_logistics(uuid,text,uuid,bigint,text,text,text,timestamptz,text,text)
 to authenticated;
create or replace function public.admin_transition_own_customer_return_logistics(
 p_action_request_id uuid,p_order_id text,p_logistics_request_id uuid,p_expected_version bigint,
 p_target_status text,p_carrier_name text,p_tracking_reference text,
 p_pickup_scheduled_at timestamptz,p_warehouse_receipt_reference text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_transition_own_customer_return_logistics($1,$2,$3,$4,$5,$6,$7,$8,$9,$10) $$;
revoke all on function public.admin_transition_own_customer_return_logistics(uuid,text,uuid,bigint,text,text,text,timestamptz,text,text)
 from public,anon;
grant execute on function public.admin_transition_own_customer_return_logistics(uuid,text,uuid,bigint,text,text,text,timestamptz,text,text)
 to authenticated;

revoke all on function private.admin_get_own_customer_return_logistics(text)
 from public,anon,authenticated;
grant execute on function private.admin_get_own_customer_return_logistics(text) to authenticated;
create or replace function public.admin_get_own_customer_return_logistics(p_order_id text)
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_customer_return_logistics($1) $$;
revoke all on function public.admin_get_own_customer_return_logistics(text) from public,anon;
grant execute on function public.admin_get_own_customer_return_logistics(text) to authenticated;

comment on table own_business.customer_return_logistics_requests is
'Own customer return pickup/drop-off workflow. Warehouse receipt delegates to the existing customer return/QC intake; no stock, refund or payment posting is performed.';
),
 receipt_request_id uuid not null unique,
 order_id text not null references own_business.orders(id) on delete restrict,
 method text not null check(method in ('pickup','dropoff')),
 status text not null check(status in ('requested','pickup_scheduled','in_transit','dropoff_pending','exception','received','cancelled')),
 reason text not null check(length(btrim(reason)) between 3 and 2000),
 carrier_name text not null default '',
 tracking_reference text not null default '',
 pickup_scheduled_at timestamptz,
 warehouse_receipt_reference text not null default '',
 linked_return_id uuid references own_business.customer_returns(id) on delete restrict,
 version bigint not null default 1 check(version>0),
 created_by uuid not null default auth.uid() references auth.users(id) on delete restrict,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 check((status<>'received') or (linked_return_id is not null and length(btrim(warehouse_receipt_reference))>0)),
 check((method<>'pickup') or (status not in ('pickup_scheduled','in_transit','received') or
   (length(btrim(carrier_name))>0 and length(btrim(tracking_reference))>0 and pickup_scheduled_at is not null))),
 check((method<>'dropoff') or status<>'pickup_scheduled')
);

create table if not exists own_business.customer_return_logistics_items (
 id uuid primary key default gen_random_uuid(),
 logistics_request_id uuid not null references own_business.customer_return_logistics_requests(id) on delete restrict,
 order_id text not null references own_business.orders(id) on delete restrict,
 order_item_id uuid not null references own_business.order_items(id) on delete restrict,
 product_id uuid not null references own_business.products(id) on delete restrict,
 product_title_snapshot text not null,
 quantity integer not null check(quantity>0),
 created_at timestamptz not null default now(),
 unique(logistics_request_id,order_item_id)
);

create table if not exists own_business.customer_return_logistics_events (
 id uuid primary key default gen_random_uuid(),
 action_request_id uuid not null unique,
 logistics_request_id uuid not null references own_business.customer_return_logistics_requests(id) on delete restrict,
 order_id text not null references own_business.orders(id) on delete restrict,
 event_type text not null check(event_type in ('return_requested','pickup_scheduled','return_in_transit','dropoff_pending','return_exception','return_received','return_cancelled')),
 actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
 reason text not null,
 payload jsonb not null default '{}'::jsonb check(jsonb_typeof(payload)='object'),
 created_at timestamptz not null default now()
);

create index if not exists own_return_logistics_order_idx
 on own_business.customer_return_logistics_requests(order_id,created_at desc,id desc);
create index if not exists own_return_logistics_items_order_idx
 on own_business.customer_return_logistics_items(order_id,order_item_id);
create index if not exists own_return_logistics_events_idx
 on own_business.customer_return_logistics_events(logistics_request_id,created_at desc,id desc);

alter table own_business.customer_return_logistics_requests enable row level security;
alter table own_business.customer_return_logistics_items enable row level security;
alter table own_business.customer_return_logistics_events enable row level security;
revoke all on own_business.customer_return_logistics_requests,
 own_business.customer_return_logistics_items,own_business.customer_return_logistics_events
 from public,anon,authenticated;

create or replace function private.prevent_own_customer_return_logistics_item_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Own customer return logistics item snapshots are immutable' using errcode='55000'; end $$;

drop trigger if exists own_customer_return_logistics_items_immutable on own_business.customer_return_logistics_items;
create trigger own_customer_return_logistics_items_immutable before update or delete
on own_business.customer_return_logistics_items for each row
execute function private.prevent_own_customer_return_logistics_item_mutation();

drop trigger if exists own_customer_return_logistics_events_immutable on own_business.customer_return_logistics_events;
create trigger own_customer_return_logistics_events_immutable before update or delete
on own_business.customer_return_logistics_events for each row
execute function private.prevent_own_customer_return_mutation();

create or replace function private.prevent_own_customer_return_logistics_transition()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_allowed boolean:=false;
begin
 if tg_op='DELETE' then
   raise exception 'Own customer return logistics records are immutable' using errcode='55000';
 end if;
 if new.id is distinct from old.id or new.request_id is distinct from old.request_id
   or new.receipt_request_id is distinct from old.receipt_request_id
   or new.order_id is distinct from old.order_id or new.method is distinct from old.method
   or new.reason is distinct from old.reason or new.created_by is distinct from old.created_by
   or new.created_at is distinct from old.created_at then
   raise exception 'Own customer return logistics identity is immutable' using errcode='55000';
 end if;
 if old.status='requested' and new.status in ('pickup_scheduled','cancelled') then
   v_allowed:=new.version=old.version+1 and new.method='pickup'
     and (new.status<>'pickup_scheduled' or (new.carrier_name<>'' and new.tracking_reference<>'' and new.pickup_scheduled_at is not null));
 elsif old.status='dropoff_pending' and new.status in ('received','cancelled') then
   v_allowed:=new.version=old.version+1;
 elsif old.status='pickup_scheduled' and new.status in ('in_transit','cancelled') then
   v_allowed:=new.version=old.version+1;
 elsif old.status='in_transit' and new.status in ('received','exception') then
   v_allowed:=new.version=old.version+1;
 elsif old.status='exception' and new.status in ('in_transit','received','cancelled') then
   v_allowed:=new.version=old.version+1;
 end if;
 if new.status='received' then
   v_allowed:=v_allowed and new.linked_return_id is not null
     and new.warehouse_receipt_reference<>'' and new.linked_return_id is distinct from old.linked_return_id;
 else
   v_allowed:=v_allowed and new.linked_return_id is not distinct from old.linked_return_id
     and new.warehouse_receipt_reference is not distinct from old.warehouse_receipt_reference;
 end if;
 if new.status not in ('pickup_scheduled') and old.status<>'pickup_scheduled'
   and new.status<>'received' then
   v_allowed:=v_allowed and new.carrier_name is not distinct from old.carrier_name
     and new.tracking_reference is not distinct from old.tracking_reference
     and new.pickup_scheduled_at is not distinct from old.pickup_scheduled_at;
 end if;
 if not v_allowed then
   raise exception 'Invalid Own customer return logistics transition' using errcode='55000';
 end if;
 return new;
end $$;

drop trigger if exists own_customer_return_logistics_transition_guard on own_business.customer_return_logistics_requests;
create trigger own_customer_return_logistics_transition_guard before update or delete
on own_business.customer_return_logistics_requests for each row
execute function private.prevent_own_customer_return_logistics_transition();

create or replace function private.admin_create_own_customer_return_logistics_request(
 p_order_id text,p_request_id uuid,p_method text,p_reason text,p_items jsonb
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_method text:=lower(btrim(coalesce(p_method,'')));
 v_reason text:=btrim(coalesce(p_reason,''));
 v_items jsonb;
 v_fingerprint text;
 v_existing own_business.customer_return_logistics_requests%rowtype;
 v_request own_business.customer_return_logistics_requests%rowtype;
 v_item record;
 v_order_item own_business.order_items%rowtype;
 v_returned integer;
 v_reserved integer;
begin
 if not private.can_manage_orders() then raise exception 'Own return logistics permission required' using errcode='42501'; end if;
 if nullif(btrim(coalesce(p_order_id,'')),'') is null or p_request_id is null
   or v_method not in ('pickup','dropoff') or length(v_reason) not between 3 and 2000
   or p_items is null or jsonb_typeof(p_items)<>'array'
   or jsonb_array_length(p_items) not between 1 and 100 then
   raise exception 'Own return pickup/drop-off request is invalid' using errcode='22023';
 end if;
 if exists(select 1 from jsonb_array_elements(p_items) x
   where jsonb_typeof(x)<>'object' or nullif(btrim(x->>'order_item_id'),'') is null
     or coalesce(x->>'quantity','') !~ '^[1-9][0-9]{0,3}$') then
   raise exception 'Each return logistics line requires a valid item and quantity' using errcode='22023';
 end if;
 if (select count(*) from jsonb_array_elements(p_items)) <>
   (select count(distinct x->>'order_item_id') from jsonb_array_elements(p_items) x) then
   raise exception 'Duplicate return logistics lines are not allowed' using errcode='22023';
 end if;
 select jsonb_agg(jsonb_build_object('order_item_id',btrim(x->>'order_item_id'),
   'quantity',(x->>'quantity')::integer) order by x->>'order_item_id')
 into v_items from jsonb_array_elements(p_items) x;
 v_fingerprint:=md5(jsonb_build_object('order_id',p_order_id,'method',v_method,
   'reason',v_reason,'items',v_items)::text);

 perform pg_advisory_xact_lock(hashtextextended('own:return:logistics:'||p_request_id::text,0));
 select * into v_existing from own_business.customer_return_logistics_requests
 where request_id=p_request_id;
 if found then
   if v_existing.order_id<>p_order_id or v_existing.method<>v_method or v_existing.reason<>v_reason then
     raise exception 'Return logistics request ID was reused with different details' using errcode='23505';
   end if;
   if exists(select 1 from own_business.customer_return_logistics_items i
     where i.logistics_request_id=v_existing.id
     except select nullif(x->>'order_item_id','')::uuid
       from jsonb_array_elements(v_items) x) then
     raise exception 'Return logistics request ID was reused with different items' using errcode='23505';
   end if;
   return private.admin_get_own_customer_return_logistics(p_order_id);
 end if;

 perform 1 from own_business.orders o
 join own_business.order_lifecycle l on l.order_id=o.id
 where o.id=p_order_id and l.current_status='delivered'
 for update of o,l;
 if not found or not exists(select 1 from own_business.order_shipments s
   where s.order_id=p_order_id and s.status='delivered' and s.delivery_proof_reference<>'') then
   raise exception 'Return pickup/drop-off requires a delivered Own order with POD' using errcode='22023';
 end if;

 insert into own_business.customer_return_logistics_requests(
   request_id,receipt_request_id,order_id,method,status,reason,created_by
 ) values(
   p_request_id,gen_random_uuid(),p_order_id,v_method,
   case when v_method='pickup' then 'requested' else 'dropoff_pending' end,
   v_reason,auth.uid()
 ) returning * into v_request;

 for v_item in
   select (x->>'order_item_id')::uuid as order_item_id,(x->>'quantity')::integer as quantity
   from jsonb_array_elements(v_items) x order by x->>'order_item_id'
 loop
   select * into v_order_item from own_business.order_items oi
   where oi.id=v_item.order_item_id and oi.order_id=p_order_id for update;
   if not found then raise exception 'Return logistics item does not belong to this Own order' using errcode='P0002'; end if;
   select coalesce(sum(ri.returned_quantity),0)::integer into v_returned
   from own_business.customer_return_items ri where ri.order_item_id=v_item.order_item_id;
   select coalesce(sum(li.quantity),0)::integer into v_reserved
   from own_business.customer_return_logistics_items li
   join own_business.customer_return_logistics_requests lr on lr.id=li.logistics_request_id
   where li.order_item_id=v_item.order_item_id and lr.status not in ('received','cancelled');
   if v_item.quantity>(v_order_item.quantity_snapshot-v_returned-v_reserved) then
     raise exception 'Requested return quantity exceeds the remaining unreturned quantity' using errcode='22023';
   end if;
   insert into own_business.customer_return_logistics_items(
     logistics_request_id,order_id,order_item_id,product_id,product_title_snapshot,quantity
   ) values(v_request.id,p_order_id,v_order_item.id,v_order_item.product_id,
     v_order_item.product_title_snapshot,v_item.quantity);
 end loop;

 insert into own_business.customer_return_logistics_events(
   action_request_id,logistics_request_id,order_id,event_type,reason,payload
 ) values(p_request_id,v_request.id,p_order_id,'return_requested',v_reason,
   jsonb_build_object('method',v_method,'line_count',jsonb_array_length(v_items)));
 return private.admin_get_own_customer_return_logistics(p_order_id);
end $$;

create or replace function private.admin_transition_own_customer_return_logistics(
 p_action_request_id uuid,p_order_id text,p_logistics_request_id uuid,p_expected_version bigint,
 p_target_status text,p_carrier_name text,p_tracking_reference text,
 p_pickup_scheduled_at timestamptz,p_warehouse_receipt_reference text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_request own_business.customer_return_logistics_requests%rowtype;
 v_existing own_business.customer_return_logistics_events%rowtype;
 v_target text:=lower(btrim(coalesce(p_target_status,'')));
 v_carrier text:=btrim(coalesce(p_carrier_name,''));
 v_tracking text:=btrim(coalesce(p_tracking_reference,''));
 v_receipt text:=btrim(coalesce(p_warehouse_receipt_reference,''));
 v_reason text:=btrim(coalesce(p_reason,''));
 v_return_id uuid;
 v_snapshot jsonb;
 v_items jsonb;
 v_fingerprint text;
begin
 if not private.can_manage_orders() then raise exception 'Own return logistics permission required' using errcode='42501'; end if;
 if p_action_request_id is null or p_logistics_request_id is null or p_expected_version is null
   or p_expected_version<1 or length(v_reason) not between 3 and 2000
   or v_target not in ('pickup_scheduled','in_transit','dropoff_pending','exception','received','cancelled') then
   raise exception 'Return logistics transition is invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_order_id,p_logistics_request_id::text,p_expected_version::text,
   v_target,v_carrier,v_tracking,coalesce(p_pickup_scheduled_at::text,''),v_receipt,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:return:logistics-action:'||p_action_request_id::text,0));
 select * into v_existing from own_business.customer_return_logistics_events
 where action_request_id=p_action_request_id;
 if found then
   if v_existing.payload->>'request_fingerprint'<>v_fingerprint then
     raise exception 'Return logistics action request ID was reused with different details' using errcode='23505';
   end if;
   return private.admin_get_own_customer_return_logistics(p_order_id);
 end if;
 select * into v_request from own_business.customer_return_logistics_requests
 where id=p_logistics_request_id and order_id=p_order_id for update;
 if not found or v_request.version<>p_expected_version then
   raise exception 'Return logistics request is stale or not part of this Own order' using errcode='40001';
 end if;
 if v_target='pickup_scheduled' and (v_request.status<>'requested' or v_request.method<>'pickup'
   or v_carrier='' or length(v_carrier)>120 or v_tracking='' or length(v_tracking)>160
   or p_pickup_scheduled_at is null) then
   raise exception 'Pickup scheduling requires a pickup request, carrier, tracking reference and timestamp' using errcode='22023';
 end if;
 if v_target='in_transit' and v_request.status not in ('pickup_scheduled','exception') then
   raise exception 'Only a scheduled pickup or exception can move in transit' using errcode='40001';
 end if;
 if v_target='dropoff_pending' and (v_request.method<>'dropoff' or v_request.status<>'dropoff_pending') then
   raise exception 'Drop-off request is already awaiting customer handover' using errcode='40001';
 end if;
 if v_target='received' then
   if v_request.status not in ('in_transit','dropoff_pending','exception')
     or length(v_receipt) not between 1 and 500 then
     raise exception 'Warehouse receipt confirmation requires an active return transport and receipt reference' using errcode='22023';
   end if;
   select coalesce(jsonb_agg(jsonb_build_object(
     'order_item_id',i.order_item_id,'returned_quantity',i.quantity
   ) order by i.order_item_id),'[]'::jsonb) into v_items
   from own_business.customer_return_logistics_items i where i.logistics_request_id=v_request.id;

   -- Lock order lines and include other active return requests in the cap before delegating to the existing immutable intake.
   for v_return_id in
     select i.order_item_id from own_business.customer_return_logistics_items i
     where i.logistics_request_id=v_request.id order by i.order_item_id
   loop
     perform 1 from own_business.order_items oi where oi.id=v_return_id for update;
   end loop;
   if exists(
     select 1
     from own_business.customer_return_logistics_items current_items
     join own_business.order_items oi on oi.id=current_items.order_item_id
     where current_items.logistics_request_id=v_request.id
       and current_items.quantity + coalesce((
         select sum(ri.returned_quantity) from own_business.customer_return_items ri
         where ri.order_item_id=current_items.order_item_id
       ),0) + coalesce((
         select sum(other_items.quantity)
         from own_business.customer_return_logistics_items other_items
         join own_business.customer_return_logistics_requests other_request
           on other_request.id=other_items.logistics_request_id
         where other_items.order_item_id=current_items.order_item_id
           and other_request.id<>v_request.id
           and other_request.status not in ('received','cancelled')
       ),0) > oi.quantity_snapshot
   ) then
     raise exception 'Return receipt would exceed the remaining order-item return quantity' using errcode='22023';
   end if;

   v_snapshot:=private.admin_create_own_customer_return(
     p_order_id,v_request.receipt_request_id,
     'Customer return logistics receipt: '||v_request.reason,
     v_receipt,v_items
   );
   select r.id into v_return_id from own_business.customer_returns r
   where r.order_id=p_order_id and r.request_id=v_request.receipt_request_id
     and r.created_by=auth.uid();
   if v_return_id is null then raise exception 'Customer return QC case was not created' using errcode='P0001'; end if;
 else
   v_return_id:=null;
 end if;

 update own_business.customer_return_logistics_requests
 set status=v_target,
   carrier_name=case when v_target='pickup_scheduled' then v_carrier else carrier_name end,
   tracking_reference=case when v_target='pickup_scheduled' then v_tracking else tracking_reference end,
   pickup_scheduled_at=case when v_target='pickup_scheduled' then p_pickup_scheduled_at else pickup_scheduled_at end,
   warehouse_receipt_reference=case when v_target='received' then v_receipt else warehouse_receipt_reference end,
   linked_return_id=case when v_target='received' then v_return_id else linked_return_id end,
   version=version+1,updated_at=now()
 where id=v_request.id;

 insert into own_business.customer_return_logistics_events(
   action_request_id,logistics_request_id,order_id,event_type,reason,payload
 ) values(
   p_action_request_id,v_request.id,p_order_id,
   case v_target when 'pickup_scheduled' then 'pickup_scheduled'
     when 'in_transit' then 'return_in_transit'
     when 'dropoff_pending' then 'dropoff_pending'
     when 'exception' then 'return_exception'
     when 'received' then 'return_received'
     else 'return_cancelled' end,
   v_reason,jsonb_build_object('request_fingerprint',v_fingerprint,
     'from_status',v_request.status,'to_status',v_target,
     'carrier_name',case when v_target='pickup_scheduled' then v_carrier else v_request.carrier_name end,
     'tracking_reference',case when v_target='pickup_scheduled' then v_tracking else v_request.tracking_reference end,
     'warehouse_receipt_reference',v_receipt,'linked_return_id',v_return_id)
 );
 return private.admin_get_own_customer_return_logistics(p_order_id);
end $$;

create or replace function private.admin_get_own_customer_return_logistics(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Own return logistics read permission denied' using errcode='42501'; end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then raise exception 'Own order not found' using errcode='P0002'; end if;
 select coalesce(jsonb_agg(jsonb_build_object(
   'logistics_request_id',r.id,'request_id',r.request_id,'method',r.method,'status',r.status,
   'reason',r.reason,'carrier_name',r.carrier_name,'tracking_reference',r.tracking_reference,
   'pickup_scheduled_at',r.pickup_scheduled_at,'warehouse_receipt_reference',r.warehouse_receipt_reference,
   'linked_return_id',r.linked_return_id,'version',r.version,'created_at',r.created_at,
   'items',coalesce((select jsonb_agg(jsonb_build_object(
     'order_item_id',i.order_item_id,'product_id',i.product_id,
     'product_title',i.product_title_snapshot,'quantity',i.quantity)
     order by i.order_item_id) from own_business.customer_return_logistics_items i
     where i.logistics_request_id=r.id),'[]'::jsonb),
   'events',coalesce((select jsonb_agg(jsonb_build_object(
     'event_id',e.id,'event_type',e.event_type,'actor_id',e.actor_id,
     'reason',e.reason,'payload',e.payload,'created_at',e.created_at)
     order by e.created_at desc,e.id desc)
     from own_business.customer_return_logistics_events e
     where e.logistics_request_id=r.id),'[]'::jsonb)
 ) order by r.created_at desc,r.id desc),'[]'::jsonb)
 into v_rows from own_business.customer_return_logistics_requests r
 where r.order_id=p_order_id;
 return jsonb_build_object('requests',v_rows);
end $$;

revoke all on function private.admin_create_own_customer_return_logistics_request(text,uuid,text,text,jsonb)
 from public,anon,authenticated;
grant execute on function private.admin_create_own_customer_return_logistics_request(text,uuid,text,text,jsonb)
 to authenticated;
create or replace function public.admin_create_own_customer_return_logistics_request(
 p_order_id text,p_request_id uuid,p_method text,p_reason text,p_items jsonb
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_create_own_customer_return_logistics_request($1,$2,$3,$4,$5) $$;
revoke all on function public.admin_create_own_customer_return_logistics_request(text,uuid,text,text,jsonb)
 from public,anon;
grant execute on function public.admin_create_own_customer_return_logistics_request(text,uuid,text,text,jsonb)
 to authenticated;

revoke all on function private.admin_transition_own_customer_return_logistics(uuid,text,uuid,bigint,text,text,text,timestamptz,text,text)
 from public,anon,authenticated;
grant execute on function private.admin_transition_own_customer_return_logistics(uuid,text,uuid,bigint,text,text,text,timestamptz,text,text)
 to authenticated;
create or replace function public.admin_transition_own_customer_return_logistics(
 p_action_request_id uuid,p_order_id text,p_logistics_request_id uuid,p_expected_version bigint,
 p_target_status text,p_carrier_name text,p_tracking_reference text,
 p_pickup_scheduled_at timestamptz,p_warehouse_receipt_reference text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_transition_own_customer_return_logistics($1,$2,$3,$4,$5,$6,$7,$8,$9,$10) $$;
revoke all on function public.admin_transition_own_customer_return_logistics(uuid,text,uuid,bigint,text,text,text,timestamptz,text,text)
 from public,anon;
grant execute on function public.admin_transition_own_customer_return_logistics(uuid,text,uuid,bigint,text,text,text,timestamptz,text,text)
 to authenticated;

revoke all on function private.admin_get_own_customer_return_logistics(text)
 from public,anon,authenticated;
grant execute on function private.admin_get_own_customer_return_logistics(text) to authenticated;
create or replace function public.admin_get_own_customer_return_logistics(p_order_id text)
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_customer_return_logistics($1) $$;
revoke all on function public.admin_get_own_customer_return_logistics(text) from public,anon;
grant execute on function public.admin_get_own_customer_return_logistics(text) to authenticated;

comment on table own_business.customer_return_logistics_requests is
'Own customer return pickup/drop-off workflow. Warehouse receipt delegates to the existing customer return/QC intake; no stock, refund or payment posting is performed.';
