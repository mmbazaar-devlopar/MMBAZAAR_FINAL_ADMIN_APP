-- Own bin stock allocation subledger. Product stock remains the aggregate source of truth.
create table if not exists private.own_warehouse_bin_stock_events (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
  event_type text not null check(event_type in ('allocation','release','transfer')),
  product_id text not null references own_business.products(id) on delete restrict,
  from_bin_id uuid references own_business.warehouse_locations(id) on delete restrict,
  to_bin_id uuid references own_business.warehouse_locations(id) on delete restrict,
  quantity integer not null check(quantity>0),
  aggregate_stock_snapshot integer not null check(aggregate_stock_snapshot>=0),
  allocated_total_before integer not null check(allocated_total_before>=0),
  allocated_total_after integer not null check(allocated_total_after>=0),
  from_bin_balance_before integer,
  from_bin_balance_after integer,
  to_bin_balance_before integer,
  to_bin_balance_after integer,
  reason text not null check(length(btrim(reason)) between 3 and 500),
  actor_id uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now(),
  check (
    (event_type='allocation' and from_bin_id is null and to_bin_id is not null
      and from_bin_balance_before is null and from_bin_balance_after is null
      and to_bin_balance_before is not null and to_bin_balance_after is not null)
    or
    (event_type='release' and from_bin_id is not null and to_bin_id is null
      and from_bin_balance_before is not null and from_bin_balance_after is not null
      and to_bin_balance_before is null and to_bin_balance_after is null)
    or
    (event_type='transfer' and from_bin_id is not null and to_bin_id is not null
      and from_bin_id<>to_bin_id and from_bin_balance_before is not null
      and from_bin_balance_after is not null and to_bin_balance_before is not null
      and to_bin_balance_after is not null)
  )
);
create index if not exists own_bin_stock_events_product_created_idx
  on private.own_warehouse_bin_stock_events(product_id,created_at desc,id desc);
create index if not exists own_bin_stock_events_from_bin_created_idx
  on private.own_warehouse_bin_stock_events(from_bin_id,created_at desc,id desc)
  where from_bin_id is not null;
create index if not exists own_bin_stock_events_to_bin_created_idx
  on private.own_warehouse_bin_stock_events(to_bin_id,created_at desc,id desc)
  where to_bin_id is not null;
alter table private.own_warehouse_bin_stock_events enable row level security;
revoke all on private.own_warehouse_bin_stock_events from public,anon,authenticated;

create or replace function private.prevent_own_bin_stock_event_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Own bin stock ledger events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_bin_stock_event_mutation() from public,anon,authenticated;
drop trigger if exists own_bin_stock_events_immutable on private.own_warehouse_bin_stock_events;
create trigger own_bin_stock_events_immutable before update or delete
on private.own_warehouse_bin_stock_events for each row
execute function private.prevent_own_bin_stock_event_mutation();

create or replace function private.own_bin_stock_balance(p_bin_id uuid,p_product_id text)
returns integer language sql stable
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
 select coalesce(sum(
   case when e.to_bin_id=p_bin_id then e.quantity else 0 end -
   case when e.from_bin_id=p_bin_id then e.quantity else 0 end
 ),0)::integer
 from private.own_warehouse_bin_stock_events e
 where e.product_id=p_product_id and (e.to_bin_id=p_bin_id or e.from_bin_id=p_bin_id)
$$;
revoke all on function private.own_bin_stock_balance(uuid,text) from public,anon,authenticated;

create or replace function private.own_bin_stock_allocated_total(p_product_id text)
returns integer language sql stable
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
 select coalesce(sum(
   case when e.event_type='allocation' then e.quantity
        when e.event_type='release' then -e.quantity
        else 0 end
 ),0)::integer
 from private.own_warehouse_bin_stock_events e
 where e.product_id=p_product_id
$$;
revoke all on function private.own_bin_stock_allocated_total(text) from public,anon,authenticated;

create or replace function private.admin_list_own_bin_stock(p_bin_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_bin jsonb; v_products jsonb; v_bins jsonb; v_total integer;
begin
 if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
 select jsonb_build_object(
   'id',l.id,'warehouse_id',l.warehouse_id,'warehouse_name',w.name,'warehouse_code',w.warehouse_code,
   'location_code',l.location_code,'name',l.name,'status',l.status,'warehouse_status',w.status,
   'location_path',(
     with recursive path as (
       select x.id,x.parent_id,x.location_code,0 depth from own_business.warehouse_locations x where x.id=l.id
       union all
       select p.id,p.parent_id,p.location_code,path.depth+1
       from own_business.warehouse_locations p join path on path.parent_id=p.id
     )
     select string_agg(location_code,' / ' order by depth desc) from path
   )
 ) into v_bin
 from own_business.warehouse_locations l
 join own_business.warehouses w on w.id=l.warehouse_id
 where l.id=p_bin_id and l.location_type='bin';
 if not found then raise exception 'Own bin not found' using errcode='P0002'; end if;

 select count(*)::integer into v_total from own_business.products where supplier_id='own';
 select coalesce(jsonb_agg(jsonb_build_object(
   'product_id',p.id,'product_title',p.title,'aggregate_stock',coalesce(p.stock,0),
   'bin_quantity',private.own_bin_stock_balance(p_bin_id,p.id),
   'allocated_total',private.own_bin_stock_allocated_total(p.id),
   'unallocated_stock',greatest(coalesce(p.stock,0)-private.own_bin_stock_allocated_total(p.id),0),
   'allocation_overage',greatest(private.own_bin_stock_allocated_total(p.id)-coalesce(p.stock,0),0)
 ) order by lower(p.title),p.id),'[]'::jsonb)
 into v_products
 from (select * from own_business.products where supplier_id='own' order by lower(title),id limit 500) p;

 with recursive hierarchy as (
   select l.id,l.warehouse_id,l.parent_id,l.location_type,l.location_code,l.name,l.status,
     l.location_code::text as location_path
   from own_business.warehouse_locations l
   where l.location_type='zone'
   union all
   select c.id,c.warehouse_id,c.parent_id,c.location_type,c.location_code,c.name,c.status,
     p.location_path||' / '||c.location_code
   from own_business.warehouse_locations c join hierarchy p on p.id=c.parent_id
 )
 select coalesce(jsonb_agg(jsonb_build_object(
   'id',h.id,'warehouse_id',h.warehouse_id,'warehouse_name',w.name,'warehouse_code',w.warehouse_code,
   'location_code',h.location_code,'name',h.name,'location_path',h.location_path
 ) order by w.name,h.location_path,h.id),'[]'::jsonb)
 into v_bins
 from hierarchy h join own_business.warehouses w on w.id=h.warehouse_id
 where h.location_type='bin' and h.status='active' and w.status='active' and h.id<>p_bin_id;

 return jsonb_build_object(
   'bin',v_bin,'products',v_products,'active_bins',v_bins,
   'product_count',v_total,'products_truncated',v_total>500
 );
end $$;

create or replace function private.admin_allocate_own_stock_to_bin(
 p_request_id uuid,p_bin_id uuid,p_product_id text,p_quantity integer,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_stock integer; v_total integer; v_bin_before integer; v_bin_after integer;
 v_existing private.own_warehouse_bin_stock_events%rowtype;
 v_fingerprint text; v_event_id uuid; v_reason text:=btrim(coalesce(p_reason,''));
begin
 if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_bin_id is null or p_product_id is null or p_quantity is null or p_quantity<=0
   or length(v_reason) not between 3 and 500 then raise exception 'Bin allocation request is invalid' using errcode='22023'; end if;
 v_fingerprint:=md5(concat_ws('|','allocation',p_bin_id::text,p_product_id,p_quantity::text,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:bin_stock_request:'||p_request_id::text,0));
 select * into v_existing from private.own_warehouse_bin_stock_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Bin stock request ID reused with different payload' using errcode='23505'; end if;
   return jsonb_build_object('event_id',v_existing.id,'event_type',v_existing.event_type,'idempotent_replay',true);
 end if;
 select coalesce(stock,0) into v_stock from own_business.products where id=p_product_id and supplier_id='own' for update;
 if not found then raise exception 'Own Business product not found' using errcode='P0002'; end if;
 perform 1 from own_business.warehouse_locations l
   join own_business.warehouses w on w.id=l.warehouse_id
   where l.id=p_bin_id and l.location_type='bin' and l.status='active' and w.status='active'
   for share of l,w;
 if not found then raise exception 'Select an active bin in an active Own warehouse' using errcode='55000'; end if;
 v_total:=private.own_bin_stock_allocated_total(p_product_id);
 if v_total>v_stock then raise exception 'Bin allocation exceeds aggregate stock; release the discrepancy before allocating' using errcode='55000'; end if;
 if p_quantity>v_stock-v_total then raise exception 'Quantity exceeds unallocated aggregate stock' using errcode='22023'; end if;
 v_bin_before:=private.own_bin_stock_balance(p_bin_id,p_product_id);
 v_bin_after:=v_bin_before+p_quantity;
 insert into private.own_warehouse_bin_stock_events(
  request_id,request_fingerprint,event_type,product_id,to_bin_id,quantity,aggregate_stock_snapshot,
  allocated_total_before,allocated_total_after,to_bin_balance_before,to_bin_balance_after,reason,actor_id
 ) values(
  p_request_id,v_fingerprint,'allocation',p_product_id,p_bin_id,p_quantity,v_stock,
  v_total,v_total+p_quantity,v_bin_before,v_bin_after,v_reason,auth.uid()
 ) returning id into v_event_id;
 return jsonb_build_object('event_id',v_event_id,'event_type','allocation','bin_balance_after',v_bin_after,'idempotent_replay',false);
end $$;

create or replace function private.admin_release_own_stock_from_bin(
 p_request_id uuid,p_bin_id uuid,p_product_id text,p_quantity integer,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_stock integer; v_total integer; v_bin_before integer; v_bin_after integer;
 v_existing private.own_warehouse_bin_stock_events%rowtype;
 v_fingerprint text; v_event_id uuid; v_reason text:=btrim(coalesce(p_reason,''));
begin
 if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_bin_id is null or p_product_id is null or p_quantity is null or p_quantity<=0
   or length(v_reason) not between 3 and 500 then raise exception 'Bin release request is invalid' using errcode='22023'; end if;
 v_fingerprint:=md5(concat_ws('|','release',p_bin_id::text,p_product_id,p_quantity::text,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:bin_stock_request:'||p_request_id::text,0));
 select * into v_existing from private.own_warehouse_bin_stock_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Bin stock request ID reused with different payload' using errcode='23505'; end if;
   return jsonb_build_object('event_id',v_existing.id,'event_type',v_existing.event_type,'idempotent_replay',true);
 end if;
 select coalesce(stock,0) into v_stock from own_business.products where id=p_product_id and supplier_id='own' for update;
 if not found then raise exception 'Own Business product not found' using errcode='P0002'; end if;
 perform 1 from own_business.warehouse_locations where id=p_bin_id and location_type='bin' for share;
 if not found then raise exception 'Own bin not found' using errcode='P0002'; end if;
 v_total:=private.own_bin_stock_allocated_total(p_product_id);
 v_bin_before:=private.own_bin_stock_balance(p_bin_id,p_product_id);
 if p_quantity>v_bin_before then raise exception 'Release quantity exceeds this bin balance' using errcode='22023'; end if;
 v_bin_after:=v_bin_before-p_quantity;
 insert into private.own_warehouse_bin_stock_events(
  request_id,request_fingerprint,event_type,product_id,from_bin_id,quantity,aggregate_stock_snapshot,
  allocated_total_before,allocated_total_after,from_bin_balance_before,from_bin_balance_after,reason,actor_id
 ) values(
  p_request_id,v_fingerprint,'release',p_product_id,p_bin_id,p_quantity,v_stock,
  v_total,v_total-p_quantity,v_bin_before,v_bin_after,v_reason,auth.uid()
 ) returning id into v_event_id;
 return jsonb_build_object('event_id',v_event_id,'event_type','release','bin_balance_after',v_bin_after,'idempotent_replay',false);
end $$;

create or replace function private.admin_transfer_own_stock_between_bins(
 p_request_id uuid,p_source_bin_id uuid,p_destination_bin_id uuid,p_product_id text,p_quantity integer,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_stock integer; v_total integer; v_source_before integer; v_source_after integer;
 v_dest_before integer; v_dest_after integer;
 v_existing private.own_warehouse_bin_stock_events%rowtype;
 v_fingerprint text; v_event_id uuid; v_reason text:=btrim(coalesce(p_reason,''));
begin
 if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_source_bin_id is null or p_destination_bin_id is null or
   p_source_bin_id=p_destination_bin_id or p_product_id is null or p_quantity is null or p_quantity<=0 or
   length(v_reason) not between 3 and 500 then raise exception 'Bin transfer request is invalid' using errcode='22023'; end if;
 v_fingerprint:=md5(concat_ws('|','transfer',p_source_bin_id::text,p_destination_bin_id::text,
   p_product_id,p_quantity::text,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:bin_stock_request:'||p_request_id::text,0));
 select * into v_existing from private.own_warehouse_bin_stock_events where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Bin stock request ID reused with different payload' using errcode='23505'; end if;
   return jsonb_build_object('event_id',v_existing.id,'event_type',v_existing.event_type,'idempotent_replay',true);
 end if;
 select coalesce(stock,0) into v_stock from own_business.products where id=p_product_id and supplier_id='own' for update;
 if not found then raise exception 'Own Business product not found' using errcode='P0002'; end if;
 perform 1 from own_business.warehouse_locations l
   join own_business.warehouses w on w.id=l.warehouse_id
   where l.id in (p_source_bin_id,p_destination_bin_id) and l.location_type='bin'
     and l.status='active' and w.status='active'
   order by l.id for share of l,w;
 if (select count(*) from own_business.warehouse_locations l
   join own_business.warehouses w on w.id=l.warehouse_id
   where l.id in (p_source_bin_id,p_destination_bin_id) and l.location_type='bin'
     and l.status='active' and w.status='active')<>2 then
   raise exception 'Both source and destination must be active bins in active Own warehouses' using errcode='55000';
 end if;
 v_total:=private.own_bin_stock_allocated_total(p_product_id);
 if v_total>v_stock then raise exception 'Bin allocation exceeds aggregate stock; release the discrepancy before transferring' using errcode='55000'; end if;
 v_source_before:=private.own_bin_stock_balance(p_source_bin_id,p_product_id);
 if p_quantity>v_source_before then raise exception 'Transfer quantity exceeds source bin balance' using errcode='22023'; end if;
 v_dest_before:=private.own_bin_stock_balance(p_destination_bin_id,p_product_id);
 v_source_after:=v_source_before-p_quantity;
 v_dest_after:=v_dest_before+p_quantity;
 insert into private.own_warehouse_bin_stock_events(
  request_id,request_fingerprint,event_type,product_id,from_bin_id,to_bin_id,quantity,aggregate_stock_snapshot,
  allocated_total_before,allocated_total_after,from_bin_balance_before,from_bin_balance_after,
  to_bin_balance_before,to_bin_balance_after,reason,actor_id
 ) values(
  p_request_id,v_fingerprint,'transfer',p_product_id,p_source_bin_id,p_destination_bin_id,p_quantity,v_stock,
  v_total,v_total,v_source_before,v_source_after,v_dest_before,v_dest_after,v_reason,auth.uid()
 ) returning id into v_event_id;
 return jsonb_build_object('event_id',v_event_id,'event_type','transfer',
   'source_balance_after',v_source_after,'destination_balance_after',v_dest_after,'idempotent_replay',false);
end $$;

create or replace function private.admin_get_own_bin_stock_history(p_bin_id uuid,p_limit integer default 50)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_events jsonb; v_limit integer;
begin
 if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
 if not exists(select 1 from own_business.warehouse_locations where id=p_bin_id and location_type='bin') then
   raise exception 'Own bin not found' using errcode='P0002';
 end if;
 v_limit:=least(greatest(coalesce(p_limit,50),1),100);
 select coalesce(jsonb_agg(jsonb_build_object(
   'event_id',e.id,'event_type',e.event_type,'product_id',e.product_id,'product_title',p.title,
   'from_bin_id',e.from_bin_id,'to_bin_id',e.to_bin_id,'quantity',e.quantity,
   'aggregate_stock_snapshot',e.aggregate_stock_snapshot,
   'allocated_total_before',e.allocated_total_before,'allocated_total_after',e.allocated_total_after,
   'from_bin_balance_before',e.from_bin_balance_before,'from_bin_balance_after',e.from_bin_balance_after,
   'to_bin_balance_before',e.to_bin_balance_before,'to_bin_balance_after',e.to_bin_balance_after,
   'reason',e.reason,'actor_id',e.actor_id,'created_at',e.created_at
 ) order by e.created_at desc,e.id desc),'[]'::jsonb)
 into v_events
 from (
   select * from private.own_warehouse_bin_stock_events
   where from_bin_id=p_bin_id or to_bin_id=p_bin_id
   order by created_at desc,id desc limit v_limit
 ) e
 join own_business.products p on p.id=e.product_id;
 return jsonb_build_object('bin_id',p_bin_id,'events',v_events,'limit',v_limit);
end $$;

revoke all on function private.admin_list_own_bin_stock(uuid),
 private.admin_allocate_own_stock_to_bin(uuid,uuid,text,integer,text),
 private.admin_release_own_stock_from_bin(uuid,uuid,text,integer,text),
 private.admin_transfer_own_stock_between_bins(uuid,uuid,uuid,text,integer,text),
 private.admin_get_own_bin_stock_history(uuid,integer)
 from public,anon,authenticated;
grant execute on function private.admin_list_own_bin_stock(uuid),
 private.admin_allocate_own_stock_to_bin(uuid,uuid,text,integer,text),
 private.admin_release_own_stock_from_bin(uuid,uuid,text,integer,text),
 private.admin_transfer_own_stock_between_bins(uuid,uuid,uuid,text,integer,text),
 private.admin_get_own_bin_stock_history(uuid,integer) to authenticated;

create or replace function public.admin_list_own_bin_stock(p_bin_id uuid)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_bin_stock($1) $$;
create or replace function public.admin_allocate_own_stock_to_bin(
 p_request_id uuid,p_bin_id uuid,p_product_id text,p_quantity integer,p_reason text
) returns jsonb language sql security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_allocate_own_stock_to_bin($1,$2,$3,$4,$5) $$;
create or replace function public.admin_release_own_stock_from_bin(
 p_request_id uuid,p_bin_id uuid,p_product_id text,p_quantity integer,p_reason text
) returns jsonb language sql security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_release_own_stock_from_bin($1,$2,$3,$4,$5) $$;
create or replace function public.admin_transfer_own_stock_between_bins(
 p_request_id uuid,p_source_bin_id uuid,p_destination_bin_id uuid,p_product_id text,p_quantity integer,p_reason text
) returns jsonb language sql security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_transfer_own_stock_between_bins($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_get_own_bin_stock_history(p_bin_id uuid,p_limit integer default 50)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_bin_stock_history($1,$2) $$;

revoke all on function public.admin_list_own_bin_stock(uuid),
 public.admin_allocate_own_stock_to_bin(uuid,uuid,text,integer,text),
 public.admin_release_own_stock_from_bin(uuid,uuid,text,integer,text),
 public.admin_transfer_own_stock_between_bins(uuid,uuid,uuid,text,integer,text),
 public.admin_get_own_bin_stock_history(uuid,integer) from public,anon;
grant execute on function public.admin_list_own_bin_stock(uuid),
 public.admin_allocate_own_stock_to_bin(uuid,uuid,text,integer,text),
 public.admin_release_own_stock_from_bin(uuid,uuid,text,integer,text),
 public.admin_transfer_own_stock_between_bins(uuid,uuid,uuid,text,integer,text),
 public.admin_get_own_bin_stock_history(uuid,integer) to authenticated;

comment on table private.own_warehouse_bin_stock_events is
'Append-only Own bin allocation subledger. It never mutates product stock; product.stock remains the aggregate stock source of truth. Allocation overage is exposed for reconciliation and blocks new allocation/transfers until released.';
