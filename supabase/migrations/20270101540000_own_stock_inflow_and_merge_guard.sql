-- All Own purchase stock must enter through a PO-backed, Bin-assigned GRN.
create or replace function private.admin_record_own_product_purchase_strict(
 p_product_id text,
 p_quantity integer,
 p_unit_cost numeric,
 p_vendor_name text default '',
 p_invoice_ref text default '',
 p_note text default ''
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 raise exception 'Direct product purchase posting is retired. Receive stock through a Goods Receipt Note and select its PO-matched Bin.'
   using errcode='22023';
end $$;
revoke all on function private.admin_record_own_product_purchase_strict(text,integer,numeric,text,text,text)
 from public,anon,authenticated;
revoke all on function public.admin_record_own_product_purchase(text,integer,numeric,text,text,text)
 from public,anon,authenticated;

create or replace function private.admin_preview_own_product_merge(
 p_source_product_id text,p_target_product_id text
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 s own_business.products%rowtype;
 t own_business.products%rowtype;
 blockers jsonb:='[]'::jsonb;
 counts jsonb;
begin
 if not private.can_manage_products() then
   raise exception 'Own product merge permission denied' using errcode='42501';
 end if;
 select * into s from own_business.products where id=p_source_product_id and supplier_id='own';
 select * into t from own_business.products where id=p_target_product_id and supplier_id='own';
 if not found or s.id is null or t.id is null then
   raise exception 'Both products must belong to Own Business' using errcode='P0002';
 end if;
 if s.id=t.id then raise exception 'Source and target must be different products' using errcode='22023'; end if;
 if not s.is_active or not t.is_active then blockers:=blockers||jsonb_build_array('Both source and target products must be active'); end if;
 if s.category_id is distinct from t.category_id then blockers:=blockers||jsonb_build_array('Products must belong to the same category'); end if;
 if lower(regexp_replace(btrim(s.title),'\s+',' ','g'))<>lower(regexp_replace(btrim(t.title),'\s+',' ','g'))
   or lower(btrim(coalesce(s.brand,'')))<>lower(btrim(coalesce(t.brand,''))) then
   blockers:=blockers||jsonb_build_array('Normalized title and brand do not match');
 end if;
 if exists(select 1 from own_business.product_merge_registry where source_product_id in (s.id,t.id)) then
   blockers:=blockers||jsonb_build_array('A source or target product is already part of a merge');
 end if;

 select jsonb_build_object(
   'stock',s.stock,
   'variants',(select count(*) from public.own_product_variants v where v.product_id=s.id),
   'attribute_values',(select count(*) from public.own_product_attribute_values a where a.product_id=s.id),
   'media',(select count(*) from public.own_product_media m where m.product_id=s.id),
   'media_assets',(select count(*) from public.own_product_media_assets a where a.product_id=s.id),
   'order_items',(select count(*) from own_business.order_items oi where oi.product_id=s.id),
   'inventory_purchases',(select count(*) from own_business.inventory_purchases ip where ip.product_id=s.id),
   'inventory_adjustments',(select count(*) from own_business.inventory_adjustments ia where ia.product_id=s.id),
   'bin_stock_events',(select count(*) from private.own_warehouse_bin_stock_events e where e.product_id=s.id),
   'active_import_rows',(select count(*) from public.own_product_pim_import_job_rows r
      join public.own_product_pim_import_jobs j on j.id=r.job_id
      where r.product_id=s.id and j.status in ('previewed','applying'))
 ) into counts;

 if coalesce((counts->>'stock')::numeric,0)<>0 then blockers:=blockers||jsonb_build_array('Source product has stock; inventory must be reconciled separately'); end if;
 if (counts->>'variants')::integer>0 then blockers:=blockers||jsonb_build_array('Source product has variants; variant registry merge is not supported in this safe workflow'); end if;
 if (counts->>'attribute_values')::integer>0 then blockers:=blockers||jsonb_build_array('Source product has PIM attribute values; transfer requires a dedicated attribute conflict review'); end if;
 if (counts->>'media')::integer>0 or (counts->>'media_assets')::integer>0 then blockers:=blockers||jsonb_build_array('Source product has media records; media rights/asset transfer requires separate review'); end if;
 if (counts->>'order_items')::integer>0 then blockers:=blockers||jsonb_build_array('Source product is referenced by historical order items; order snapshots are preserved and cannot be reassigned here'); end if;
 if (counts->>'inventory_purchases')::integer>0 or (counts->>'inventory_adjustments')::integer>0 then blockers:=blockers||jsonb_build_array('Source product has inventory ledger history; stock ledger transfer is not supported in this workflow'); end if;
 if (counts->>'bin_stock_events')::integer>0 then blockers:=blockers||jsonb_build_array('Source product has Bin stock ledger history; Bin allocations and movements require separate reconciliation before merge'); end if;
 if (counts->>'active_import_rows')::integer>0 then blockers:=blockers||jsonb_build_array('Source product is referenced by an active import job'); end if;

 return jsonb_build_object(
   'source_product_id',s.id,'source_title',s.title,'target_product_id',t.id,'target_title',t.title,
   'category_id',s.category_id,'dependency_counts',counts,
   'blockers',blockers,'can_merge',jsonb_array_length(blockers)=0
 );
end $$;

revoke all on function private.admin_preview_own_product_merge(text,text) from public,anon,authenticated;
grant execute on function private.admin_preview_own_product_merge(text,text) to authenticated;

comment on function private.admin_record_own_product_purchase_strict(text,integer,numeric,text,text,text) is
'Retired direct stock inflow. Own purchases must be accepted through PO-backed GRN inspection with explicit PO-matched Bin assignment.';
comment on function private.admin_preview_own_product_merge(text,text) is
'Safe Own product merge preview. Source products with any Bin stock ledger history are blocked because Bin allocation transfer is not supported by this merge workflow.';
