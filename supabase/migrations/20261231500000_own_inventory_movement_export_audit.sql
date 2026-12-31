-- Audited Own Inventory movement export. Product/stock ledger remains authoritative.
create table if not exists own_business.inventory_export_events (
  id uuid primary key default gen_random_uuid(),
  actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
  query_hash text not null,
  row_count integer not null check(row_count between 0 and 1000),
  reason text not null check(length(btrim(reason)) between 3 and 500),
  occurred_at timestamptz not null default now()
);
alter table own_business.inventory_export_events enable row level security;
revoke all on own_business.inventory_export_events from public,anon,authenticated;
drop policy if exists own_inventory_export_events_read on own_business.inventory_export_events;
create policy own_inventory_export_events_read on own_business.inventory_export_events
for select to authenticated using(private.can_manage_products());

create or replace function private.reject_own_inventory_export_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Inventory export audit is append-only' using errcode='55000'; end $$;
drop trigger if exists own_inventory_export_events_immutable on own_business.inventory_export_events;
create trigger own_inventory_export_events_immutable before update or delete
on own_business.inventory_export_events for each row
execute function private.reject_own_inventory_export_mutation();

create or replace function private.admin_export_own_inventory_movements(
 p_query text default '',p_limit integer default 1000,p_reason text default ''
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_query text:=lower(btrim(coalesce(p_query,'')));v_rows jsonb;v_count integer;v_export_id uuid;
begin
 if not private.can_manage_products() then raise exception 'Inventory export permission denied' using errcode='42501'; end if;
 if length(v_query)>120 or p_limit<1 or p_limit>1000
   or length(btrim(coalesce(p_reason,''))) not between 3 and 500 then
   raise exception 'Invalid inventory export filter, limit or reason' using errcode='22023';
 end if;
 with movement_rows as (
   select p.id::text id,p.product_id,pr.title product_title,'purchase'::text movement_type,
     p.quantity,p.unit_cost,p.total_cost,null::integer stock_before,null::integer stock_after,
     p.vendor_name,p.invoice_ref,p.note reason,p.created_at
   from public.own_inventory_purchases p
   join public.products pr on pr.id=p.product_id and pr.supplier_id='own'
   union all
   select a.id::text id,a.product_id,pr.title product_title,'adjustment'::text movement_type,
     a.quantity_delta quantity,a.unit_cost_snapshot unit_cost,null::numeric total_cost,
     a.stock_before,a.stock_after,''::text vendor_name,''::text invoice_ref,a.reason,a.created_at
   from public.own_inventory_adjustments a
   join public.products pr on pr.id=a.product_id and pr.supplier_id='own'
 ), filtered as (
   select * from movement_rows m
   where v_query='' or strpos(lower(coalesce(m.product_title,'')),v_query)>0
     or strpos(lower(coalesce(m.vendor_name,'')),v_query)>0
     or strpos(lower(coalesce(m.invoice_ref,'')),v_query)>0
     or strpos(lower(coalesce(m.reason,'')),v_query)>0
     or strpos(lower(coalesce(m.product_id,'')),v_query)>0
   order by m.created_at desc,m.id desc
   limit p_limit
 )
 select count(*)::integer,coalesce(jsonb_agg(jsonb_build_object(
   'id',f.id,'product_id',f.product_id,'product_title',f.product_title,
   'movement_type',f.movement_type,'quantity',f.quantity,'unit_cost',f.unit_cost,
   'total_cost',f.total_cost,'stock_before',f.stock_before,'stock_after',f.stock_after,
   'vendor_name',f.vendor_name,'invoice_ref',f.invoice_ref,'reason',f.reason,'created_at',f.created_at
 ) order by f.created_at desc,f.id desc),'[]'::jsonb) into v_count,v_rows from filtered f;
 insert into own_business.inventory_export_events(actor_id,query_hash,row_count,reason)
 values(auth.uid(),md5(v_query),v_count,btrim(p_reason)) returning id into v_export_id;
 return jsonb_build_object('export_id',v_export_id,'row_count',v_count,'rows',v_rows,'truncated',false);
end $$;

create or replace function public.admin_export_own_inventory_movements(
 p_query text default '',p_limit integer default 1000,p_reason text default ''
) returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_export_own_inventory_movements($1,$2,$3) $$;

revoke all on function private.admin_export_own_inventory_movements(text,integer,text),
 public.admin_export_own_inventory_movements(text,integer,text) from public,anon;
grant execute on function private.admin_export_own_inventory_movements(text,integer,text),
 public.admin_export_own_inventory_movements(text,integer,text) to authenticated;

comment on table own_business.inventory_export_events is
'Append-only audit of Own inventory movement exports. Search text is not stored; only its digest is retained.';
