-- Manual stock adjustments must be assigned to an explicit active bin.
create or replace function private.admin_list_own_active_bins()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_bins jsonb;
begin
 if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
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
 where h.location_type='bin' and h.status='active' and w.status='active';
 return jsonb_build_object('bins',v_bins,'count',jsonb_array_length(v_bins));
end $$;

create or replace function private.admin_adjust_own_product_stock_with_bin(
 p_request_id uuid,p_product_id text,p_bin_id uuid,p_quantity_delta integer,p_reason text
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_stock integer; v_cost numeric(12,2); v_after integer; v_quantity integer;
 v_total integer; v_bin_before integer; v_bin_after integer;
 v_event private.own_warehouse_bin_stock_events%rowtype;
 v_fingerprint text; v_event_id uuid; v_adjustment_id uuid;
 v_reason text:=btrim(coalesce(p_reason,''));
begin
 if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_product_id is null or btrim(p_product_id)='' or p_bin_id is null or
    p_quantity_delta is null or p_quantity_delta=0 or length(v_reason) not between 3 and 2000 then
   raise exception 'Manual stock adjustment requires product, active bin, non-zero quantity and reason' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|','manual_adjustment',p_product_id,p_bin_id::text,p_quantity_delta::text,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:bin_stock_request:'||p_request_id::text,0));
 select * into v_event from private.own_warehouse_bin_stock_events where request_id=p_request_id;
 if found then
   if v_event.request_fingerprint<>v_fingerprint then
     raise exception 'Manual adjustment request ID reused with different payload' using errcode='23505';
   end if;
   return v_event.id;
 end if;

 select coalesce(p.stock,0),coalesce(p.purchase_price,0)
 into v_stock,v_cost
 from own_business.products p where p.id=p_product_id and p.supplier_id='own' for update;
 if not found then raise exception 'Own Business product not found' using errcode='P0002'; end if;

 perform 1 from own_business.warehouse_locations l
 join own_business.warehouses w on w.id=l.warehouse_id
 where l.id=p_bin_id and l.location_type='bin' and l.status='active' and w.status='active'
 for share of l,w;
 if not found then raise exception 'Manual adjustment requires an active bin in an active Own warehouse' using errcode='55000'; end if;

 v_total:=private.own_bin_stock_allocated_total(p_product_id);
 v_bin_before:=private.own_bin_stock_balance(p_bin_id,p_product_id);
 v_after:=v_stock+p_quantity_delta;
 if v_after<0 then raise exception 'Stock cannot be negative' using errcode='22023'; end if;

 if p_quantity_delta>0 then
   if v_total>v_stock then
     raise exception 'Bin allocation exceeds aggregate stock; release the discrepancy before positive adjustment' using errcode='55000';
   end if;
   v_quantity:=p_quantity_delta;
   v_bin_after:=v_bin_before+v_quantity;
   insert into private.own_warehouse_bin_stock_events(
     request_id,request_fingerprint,event_type,product_id,to_bin_id,quantity,aggregate_stock_snapshot,
     allocated_total_before,allocated_total_after,to_bin_balance_before,to_bin_balance_after,reason,actor_id
   ) values(
     p_request_id,v_fingerprint,'allocation',p_product_id,p_bin_id,v_quantity,v_after,
     v_total,v_total+v_quantity,v_bin_before,v_bin_after,left(v_reason,500),auth.uid()
   ) returning id into v_event_id;
 else
   v_quantity:=abs(p_quantity_delta);
   if v_quantity>v_bin_before then
     raise exception 'Negative adjustment exceeds stock allocated to the selected bin' using errcode='22023';
   end if;
   v_bin_after:=v_bin_before-v_quantity;
   insert into private.own_warehouse_bin_stock_events(
     request_id,request_fingerprint,event_type,product_id,from_bin_id,quantity,aggregate_stock_snapshot,
     allocated_total_before,allocated_total_after,from_bin_balance_before,from_bin_balance_after,reason,actor_id
   ) values(
     p_request_id,v_fingerprint,'release',p_product_id,p_bin_id,v_quantity,v_after,
     v_total,v_total-v_quantity,v_bin_before,v_bin_after,left(v_reason,500),auth.uid()
   ) returning id into v_event_id;
 end if;

 update own_business.products set stock=v_after,updated_at=now() where id=p_product_id;
 insert into own_business.inventory_adjustments(
   product_id,quantity_delta,unit_cost_snapshot,stock_before,stock_after,reason,created_by
 ) values(
   p_product_id,p_quantity_delta,v_cost,v_stock,v_after,left(v_reason,2000),auth.uid()
 ) returning id into v_adjustment_id;

 insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
 values('inventory_adjustment',v_adjustment_id,'bin_assigned_adjustment',auth.uid(),jsonb_build_object(
   'product_id',p_product_id,'bin_id',p_bin_id,'quantity_delta',p_quantity_delta,
   'stock_before',v_stock,'stock_after',v_after,'bin_event_id',v_event_id
 ));
 return v_event_id;
end $$;

-- Retire the old product-only adjustment function and RPC to prevent unlocated stock changes.
create or replace function private.admin_adjust_own_product_stock_strict(
 p_product_id text,p_quantity_delta integer,p_reason text
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 raise exception 'Explicit active bin selection is required for manual stock adjustment'
   using errcode='22023';
end $$;

revoke all on function private.admin_adjust_own_product_stock_strict(text,integer,text)
 from public,anon,authenticated;
revoke all on function public.admin_adjust_own_product_stock(text,integer,text)
 from public,anon,authenticated;
revoke all on function private.admin_adjust_own_product_stock_with_bin(uuid,text,uuid,integer,text)
 from public,anon,authenticated;
grant execute on function private.admin_adjust_own_product_stock_with_bin(uuid,text,uuid,integer,text)
 to authenticated;

create or replace function public.admin_list_own_active_bins()
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_active_bins() $$;
create or replace function public.admin_adjust_own_product_stock_with_bin(
 p_request_id uuid,p_product_id text,p_bin_id uuid,p_quantity_delta integer,p_reason text
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_adjust_own_product_stock_with_bin($1,$2,$3,$4,$5) $$;

revoke all on function private.admin_list_own_active_bins() from public,anon,authenticated;
grant execute on function private.admin_list_own_active_bins() to authenticated;
revoke all on function public.admin_list_own_active_bins() from public,anon;
grant execute on function public.admin_list_own_active_bins() to authenticated;
revoke all on function public.admin_adjust_own_product_stock_with_bin(uuid,text,uuid,integer,text) from public,anon;
grant execute on function public.admin_adjust_own_product_stock_with_bin(uuid,text,uuid,integer,text) to authenticated;

comment on function public.admin_adjust_own_product_stock_with_bin(uuid,text,uuid,integer,text) is
'Manual Own stock adjustments require an explicit active bin and atomically update the canonical product stock, inventory adjustment ledger and bin allocation ledger.';
