-- Expose the selected quotation's immutable award evidence on Own Business RFQ detail.
-- The award event is the source of actor/time; the linked PO supplies its immutable vendor/name snapshot.
create or replace function private.admin_get_own_purchase_rfq_detail(p_rfq_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_result jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;

  select to_jsonb(r)||jsonb_build_object(
    'vendors',coalesce((
      select jsonb_agg(jsonb_build_object(
        'id',v.id,'vendor_code',v.vendor_code,'legal_name',v.legal_name,
        'response_status',rv.response_status
      ) order by v.legal_name)
      from own_business.purchase_rfq_vendors rv
      join own_business.procurement_vendors v on v.id=rv.vendor_id
      where rv.rfq_id=r.id
    ),'[]'::jsonb),
    'items',coalesce((
      select jsonb_agg(jsonb_build_object(
        'id',ri.id,'product_id',ri.product_id,'product_title',p.title,
        'requested_quantity',ri.requested_quantity,'approved_quantity',ri.approved_quantity
      ) order by p.title)
      from own_business.purchase_requisition_items ri
      join own_business.products p on p.id=ri.product_id
      where ri.requisition_id=r.requisition_id
    ),'[]'::jsonb),
    'quotation_award_context',coalesce((
      select jsonb_agg(jsonb_build_object(
        'quotation_id',bounded.entity_id,
        'vendor_id',bounded.details->>'vendor_id',
        'vendor_status_at_award',bounded.details->>'vendor_status_at_award',
        'rejection_reason',bounded.details->>'rejection_reason',
        'awarded_quotation_id',bounded.details->>'awarded_quotation_id',
        'created_at',bounded.created_at
      ) order by bounded.created_at,bounded.entity_id)
      from (
        select a.entity_id,a.details,a.created_at
        from own_business.procurement_audit a
        where a.entity_type='quotation'
          and a.action='rejected_after_award'
          and a.details->>'rfq_id'=r.id::text
        order by a.created_at,a.entity_id
        limit 30
      ) bounded
    ),'[]'::jsonb),
    'quotation_award_summary',(
      select jsonb_build_object(
        'quotation_id',a.entity_id,
        'purchase_order_id',po.id,
        'purchase_order_no',po.po_no,
        'vendor_id',vq.vendor_id,
        'vendor_name_snapshot',po.vendor_name_snapshot,
        'vendor_status_at_award',a.details->>'vendor_status_at_award',
        'actor_id',a.actor_id,
        'awarded_at',a.created_at
      )
      from own_business.procurement_audit a
      join own_business.vendor_quotations vq
        on vq.id=a.entity_id and vq.rfq_id=r.id
      join own_business.purchase_orders po
        on po.id=(a.details->>'purchase_order_id')::uuid
      where a.entity_type='quotation'
        and a.action='awarded'
      order by a.created_at desc,a.id desc
      limit 1
    )
  ) into v_result
  from own_business.purchase_rfqs r
  where r.id=p_rfq_id;

  if v_result is null then
    raise exception 'RFQ not found' using errcode='P0002';
  end if;
  return v_result;
end;
$$;

revoke all on function private.admin_get_own_purchase_rfq_detail(uuid)
  from public,anon,authenticated;
grant execute on function private.admin_get_own_purchase_rfq_detail(uuid)
  to authenticated;

create or replace function public.admin_get_own_purchase_rfq_detail(p_rfq_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_purchase_rfq_detail($1) $$;

revoke all on function public.admin_get_own_purchase_rfq_detail(uuid)
  from public,anon;
grant execute on function public.admin_get_own_purchase_rfq_detail(uuid)
  to authenticated;

comment on function public.admin_get_own_purchase_rfq_detail(uuid) is
'Returns Own Business RFQ detail, invited vendors, approved lines, bounded quotation rejection context, and the selected quotation award summary from immutable procurement audit and purchase-order snapshots.';
