-- Add the PO's optional, read-only source requisition reference.
-- The FK is the authoritative relationship; never infer it from matching line items.
create or replace function private.admin_get_own_purchase_order_detail(p_purchase_order_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;
  select to_jsonb(po)||jsonb_build_object(
    'items',coalesce((
      select jsonb_agg(to_jsonb(x) order by x.product_title_snapshot)
      from (
        select i.id,i.product_id,i.product_title_snapshot,i.sku_snapshot,i.ordered_quantity,
          i.received_quantity,i.ordered_quantity-i.received_quantity as outstanding_quantity,
          i.unit_cost,i.line_total
        from own_business.purchase_order_items i
        where i.purchase_order_id=po.id
      ) x
    ),'[]'::jsonb),
    'source_rfq_reference',(
      select jsonb_build_object(
        'rfq_id',r.id,
        'rfq_number',r.rfq_no,
        'quotation_id',a.entity_id,
        'awarded_at',a.created_at,
        'awarded_by',a.actor_id
      )
      from own_business.procurement_audit a
      join own_business.purchase_rfqs r
        on r.id=(a.details->>'rfq_id')::uuid
      where a.entity_type='quotation'
        and a.action='awarded'
        and a.details->>'purchase_order_id'=po.id::text
      order by a.created_at desc,a.id desc
      limit 1
    ),
    'source_requisition_reference',(
      select jsonb_build_object(
        'requisition_id',r.id,
        'requisition_number',r.requisition_no,
        'status',r.status,
        'created_at',r.created_at
      )
      from own_business.purchase_requisitions r
      where r.id=po.requisition_id
      limit 1
    )
  ) into v_result
  from own_business.purchase_orders po
  where po.id=p_purchase_order_id;
  if v_result is null then
    raise exception 'Purchase order not found' using errcode='P0002';
  end if;
  return v_result;
end;
$$;

revoke all on function private.admin_get_own_purchase_order_detail(uuid)
  from public,anon,authenticated;
grant execute on function private.admin_get_own_purchase_order_detail(uuid)
  to authenticated;

create or replace function public.admin_get_own_purchase_order_detail(p_purchase_order_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_purchase_order_detail($1) $$;

revoke all on function public.admin_get_own_purchase_order_detail(uuid)
  from public,anon;
grant execute on function public.admin_get_own_purchase_order_detail(uuid)
  to authenticated;

comment on function public.admin_get_own_purchase_order_detail(uuid) is
'Returns Own Business purchase-order detail, immutable PO item snapshots, and optional bounded read-only source RFQ/award and source requisition references.';
