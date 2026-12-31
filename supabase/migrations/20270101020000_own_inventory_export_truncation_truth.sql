-- Report the real total match count for bounded Own inventory movement exports.
-- The immutable audit row records the number of rows actually included in the CSV.
create or replace function private.admin_export_own_inventory_movements(
 p_query text default '',p_limit integer default 1000,p_reason text default ''
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_query text:=lower(btrim(coalesce(p_query,'')));
 v_rows jsonb;
 v_count integer;
 v_total_count integer;
 v_export_id uuid;
begin
 if not private.can_manage_products() then
   raise exception 'Inventory export permission denied' using errcode='42501';
 end if;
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
 ), page as (
   select * from filtered
   order by created_at desc,id desc
   limit p_limit
 )
 select
   (select count(*)::integer from filtered),
   coalesce((
     select jsonb_agg(jsonb_build_object(
       'id',p.id,'product_id',p.product_id,'product_title',p.product_title,
       'movement_type',p.movement_type,'quantity',p.quantity,'unit_cost',p.unit_cost,
       'total_cost',p.total_cost,'stock_before',p.stock_before,'stock_after',p.stock_after,
       'vendor_name',p.vendor_name,'invoice_ref',p.invoice_ref,'reason',p.reason,'created_at',p.created_at
     ) order by p.created_at desc,p.id desc)
     from page p
   ),'[]'::jsonb)
 into v_total_count,v_rows;

 v_count := jsonb_array_length(v_rows);
 insert into own_business.inventory_export_events(actor_id,query_hash,row_count,reason)
 values(auth.uid(),md5(v_query),v_count,btrim(p_reason)) returning id into v_export_id;

 return jsonb_build_object(
   'export_id',v_export_id,
   'row_count',v_count,
   'total_count',v_total_count,
   'truncated',v_total_count>v_count,
   'rows',v_rows
 );
end $$;

create or replace function public.admin_export_own_inventory_movements(
 p_query text default '',p_limit integer default 1000,p_reason text default ''
) returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_export_own_inventory_movements($1,$2,$3) $$;

revoke all on function private.admin_export_own_inventory_movements(text,integer,text),
 public.admin_export_own_inventory_movements(text,integer,text) from public,anon;
grant execute on function private.admin_export_own_inventory_movements(text,integer,text),
 public.admin_export_own_inventory_movements(text,integer,text) to authenticated;
