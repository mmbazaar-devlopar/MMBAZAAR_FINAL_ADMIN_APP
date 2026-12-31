-- Saved Own OMS queue views and expanded server-side filter presets (no stored search text).
create table if not exists own_business.order_saved_views (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
  name text not null check(length(btrim(name)) between 2 and 48),
  status_filter text not null default 'all',
  priority_filter text not null default 'all',
  sla_filter text not null default 'all' check(sla_filter in ('all','due','overdue','resolved')),
  assigned_to_me boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(owner_id,name),
  check(status_filter in ('all','pending','confirmed','processing','packed','dispatched','delivered','cancelled')),
  check(priority_filter in ('all','low','normal','high','urgent'))
);
alter table own_business.order_saved_views enable row level security;
revoke all on own_business.order_saved_views from public,anon,authenticated;
drop policy if exists own_order_saved_views_owner_read on own_business.order_saved_views;
create policy own_order_saved_views_owner_read on own_business.order_saved_views
for select to authenticated using(owner_id=auth.uid() and private.can_manage_orders());

create or replace function private.admin_search_own_orders_v2(
 p_query text default '',p_status text default 'all',p_priority text default 'all',
 p_assigned_to_me boolean default false,p_sla_filter text default 'all',
 p_offset integer default 0,p_limit integer default 50
) returns setof public.orders
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_query text:=lower(btrim(coalesce(p_query,'')));
        v_status text:=lower(btrim(coalesce(p_status,'all')));
        v_priority text:=lower(btrim(coalesce(p_priority,'all')));
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if length(v_query)>120 or p_offset<0 or p_limit<1 or p_limit>100
   or v_status not in ('all','pending','confirmed','processing','packed','dispatched','delivered','cancelled')
   or v_priority not in ('all','low','normal','high','urgent')
   or p_sla_filter not in ('all','due','overdue','resolved') then
   raise exception 'Invalid Own order queue filter' using errcode='22023';
 end if;
 return query
 select o.*
 from own_business.orders o
 where (v_status='all' or lower(btrim(o.status))=v_status)
   and (v_priority='all' or exists(
     select 1 from own_business.order_operations op
     where op.order_id=o.id and op.priority=v_priority
   ))
   and (not coalesce(p_assigned_to_me,false) or exists(
     select 1 from own_business.order_operations op
     where op.order_id=o.id and op.assignee_id=auth.uid()
   ))
   and (
     p_sla_filter='all'
     or (p_sla_filter='due' and exists(
       select 1 from own_business.order_sla_targets sla
       where sla.order_id=o.id and sla.status='open' and sla.due_at>=now()
     ))
     or (p_sla_filter='overdue' and exists(
       select 1 from own_business.order_sla_targets sla
       where sla.order_id=o.id and sla.status='open' and sla.due_at<now()
     ))
     or (p_sla_filter='resolved' and exists(
       select 1 from own_business.order_sla_targets sla
       where sla.order_id=o.id and sla.status='resolved'
     ))
   )
   and (
     v_query=''
     or strpos(lower(coalesce(o.id,'')),v_query)>0
     or strpos(lower(coalesce(o.customer_name,'')),v_query)>0
     or strpos(lower(coalesce(o.phone,'')),v_query)>0
     or strpos(lower(coalesce(o.address,'')),v_query)>0
     or strpos(lower(coalesce(o.items::text,'')),v_query)>0
     or exists(
       select 1 from own_business.order_items oi
       join public.own_product_variants v on v.product_id=oi.product_id
       where oi.order_id=o.id and (
         strpos(lower(coalesce(v.sku,'')),v_query)>0
         or strpos(lower(coalesce(v.barcode,'')),v_query)>0
       )
     )
     or exists(
       select 1 from own_business.order_shipments shipment
       where shipment.order_id=o.id and (
         strpos(lower(coalesce(shipment.tracking_reference,'')),v_query)>0
         or strpos(lower(coalesce(shipment.tracking_url,'')),v_query)>0
       )
     )
     or exists(
       select 1 from own_business.customer_collections collection
       where collection.order_id=o.id
         and strpos(lower(coalesce(collection.transaction_ref,'')),v_query)>0
     )
   )
 order by o.created_at desc,o.id desc
 offset p_offset limit p_limit;
end $$;

create or replace function private.admin_list_own_order_saved_views()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 select coalesce(jsonb_agg(jsonb_build_object(
   'id',v.id,'name',v.name,'status_filter',v.status_filter,
   'priority_filter',v.priority_filter,'sla_filter',v.sla_filter,
   'assigned_to_me',v.assigned_to_me,'updated_at',v.updated_at
 ) order by v.name),'[]'::jsonb) into v_rows
 from own_business.order_saved_views v where v.owner_id=auth.uid();
 return v_rows;
end $$;

create or replace function private.admin_save_own_order_saved_view(
 p_name text,p_status_filter text,p_priority_filter text,p_sla_filter text,p_assigned_to_me boolean
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v own_business.order_saved_views%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if length(btrim(coalesce(p_name,''))) not between 2 and 48
   or p_status_filter not in ('all','pending','confirmed','processing','packed','dispatched','delivered','cancelled')
   or p_priority_filter not in ('all','low','normal','high','urgent')
   or p_sla_filter not in ('all','due','overdue','resolved') then
   raise exception 'Invalid saved order view filter' using errcode='22023';
 end if;
 insert into own_business.order_saved_views(owner_id,name,status_filter,priority_filter,sla_filter,assigned_to_me)
 values(auth.uid(),btrim(p_name),p_status_filter,p_priority_filter,p_sla_filter,coalesce(p_assigned_to_me,false))
 on conflict(owner_id,name) do update set status_filter=excluded.status_filter,
   priority_filter=excluded.priority_filter,sla_filter=excluded.sla_filter,
   assigned_to_me=excluded.assigned_to_me,updated_at=now()
 returning * into v;
 return jsonb_build_object('id',v.id,'name',v.name,'status_filter',v.status_filter,
   'priority_filter',v.priority_filter,'sla_filter',v.sla_filter,'assigned_to_me',v.assigned_to_me,
   'updated_at',v.updated_at);
end $$;

create or replace function private.admin_delete_own_order_saved_view(p_view_id uuid)
returns boolean language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 delete from own_business.order_saved_views where id=p_view_id and owner_id=auth.uid();
 return found;
end $$;

create or replace function public.admin_search_own_orders_v2(
 p_query text default '',p_status text default 'all',p_priority text default 'all',
 p_assigned_to_me boolean default false,p_sla_filter text default 'all',
 p_offset integer default 0,p_limit integer default 50
) returns setof public.orders
language sql stable security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select * from private.admin_search_own_orders_v2($1,$2,$3,$4,$5,$6,$7) $$;
create or replace function public.admin_list_own_order_saved_views()
returns jsonb language sql stable security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_list_own_order_saved_views() $$;
create or replace function public.admin_save_own_order_saved_view(
 p_name text,p_status_filter text,p_priority_filter text,p_sla_filter text,p_assigned_to_me boolean
) returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_save_own_order_saved_view($1,$2,$3,$4,$5) $$;
create or replace function public.admin_delete_own_order_saved_view(p_view_id uuid)
returns boolean language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_delete_own_order_saved_view($1) $$;

revoke all on function private.admin_search_own_orders_v2(text,text,text,boolean,text,integer,integer),
 private.admin_list_own_order_saved_views(),private.admin_save_own_order_saved_view(text,text,text,text,boolean),
 private.admin_delete_own_order_saved_view(uuid),
 public.admin_search_own_orders_v2(text,text,text,boolean,text,integer,integer),
 public.admin_list_own_order_saved_views(),public.admin_save_own_order_saved_view(text,text,text,text,boolean),
 public.admin_delete_own_order_saved_view(uuid) from public,anon;
grant execute on function private.admin_search_own_orders_v2(text,text,text,boolean,text,integer,integer),
 private.admin_list_own_order_saved_views(),private.admin_save_own_order_saved_view(text,text,text,text,boolean),
 private.admin_delete_own_order_saved_view(uuid),
 public.admin_search_own_orders_v2(text,text,text,boolean,text,integer,integer),
 public.admin_list_own_order_saved_views(),public.admin_save_own_order_saved_view(text,text,text,text,boolean),
 public.admin_delete_own_order_saved_view(uuid) to authenticated;

comment on table own_business.order_saved_views is
'User-scoped Own OMS filter presets. Search text and customer PII are intentionally not persisted.';
