-- Read model for the invited vendor and approved requisition lines on an Own RFQ.
create or replace function private.admin_get_own_purchase_rfq_detail(p_rfq_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
  select to_jsonb(r)||jsonb_build_object(
    'vendors',coalesce((select jsonb_agg(jsonb_build_object(
      'id',v.id,'vendor_code',v.vendor_code,'legal_name',v.legal_name,
      'response_status',rv.response_status
    ) order by v.legal_name)
    from own_business.purchase_rfq_vendors rv
    join own_business.procurement_vendors v on v.id=rv.vendor_id
    where rv.rfq_id=r.id),'[]'::jsonb),
    'items',coalesce((select jsonb_agg(jsonb_build_object(
      'id',ri.id,'product_id',ri.product_id,'product_title',p.title,
      'requested_quantity',ri.requested_quantity,'approved_quantity',ri.approved_quantity
    ) order by p.title)
    from own_business.purchase_requisition_items ri
    join own_business.products p on p.id=ri.product_id
    where ri.requisition_id=r.requisition_id),'[]'::jsonb)
  ) into v_result from own_business.purchase_rfqs r where r.id=p_rfq_id;
  if v_result is null then raise exception 'RFQ not found' using errcode='P0002'; end if;
  return v_result;
end;
$$;
revoke all on function private.admin_get_own_purchase_rfq_detail(uuid) from public,anon,authenticated;
grant execute on function private.admin_get_own_purchase_rfq_detail(uuid) to authenticated;
create or replace function public.admin_get_own_purchase_rfq_detail(p_rfq_id uuid)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_purchase_rfq_detail($1) $$;
revoke all on function public.admin_get_own_purchase_rfq_detail(uuid) from public,anon;
grant execute on function public.admin_get_own_purchase_rfq_detail(uuid) to authenticated;
