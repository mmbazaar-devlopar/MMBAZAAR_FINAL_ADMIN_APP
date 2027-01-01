-- Bounded, read-only decision timeline for Own purchase requisitions.
-- Only persisted requisition/RFQ/PO audit evidence is projected; no synthetic events.
create or replace function private.admin_get_own_purchase_requisition_detail(p_requisition_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;

  select to_jsonb(r)||jsonb_build_object(
    'items',coalesce((
      select jsonb_agg(jsonb_build_object(
        'id',i.id,'product_id',i.product_id,'product_title',p.title,
        'requested_quantity',i.requested_quantity,
        'approved_quantity',i.approved_quantity,'note',i.note
      ) order by p.title,i.id)
      from own_business.purchase_requisition_items i
      join own_business.products p on p.id=i.product_id
      where i.requisition_id=r.id
    ),'[]'::jsonb),
    'decision_timeline',coalesce((
      select jsonb_agg(jsonb_build_object(
        'event_id',e.event_id,
        'event_type',e.event_type,
        'actor_id',e.actor_id,
        'occurred_at',e.occurred_at,
        'note',e.note,
        'reference_id',e.reference_id,
        'reference_number',e.reference_number
      ) order by e.occurred_at,e.event_id)
      from (
        select x.* from (
          select
            'audit:'||a.id::text as event_id,
            a.action as event_type,
            a.actor_id,
            a.created_at as occurred_at,
            coalesce(a.details->>'note','') as note,
            null::uuid as reference_id,
            ''::text as reference_number
          from own_business.procurement_audit a
          where a.entity_type='requisition'
            and a.entity_id=r.id
            and a.action in ('submitted','approved','rejected')

          union all

          select
            'rfq-audit:'||a.id::text as event_id,
            'rfq_created'::text as event_type,
            a.actor_id,
            a.created_at as occurred_at,
            coalesce(a.details->>'notes','') as note,
            q.id as reference_id,
            q.rfq_no as reference_number
          from own_business.procurement_audit a
          join own_business.purchase_rfqs q on q.id=a.entity_id
          where a.entity_type='rfq'
            and a.action='created'
            and a.details->>'requisition_id'=r.id::text

          union all

          select
            'po-audit:'||a.id::text as event_id,
            'purchase_order_issued'::text as event_type,
            a.actor_id,
            a.created_at as occurred_at,
            coalesce(p.notes,'') as note,
            p.id as reference_id,
            p.po_no as reference_number
          from own_business.procurement_audit a
          join own_business.purchase_orders p on p.id=a.entity_id
          where a.entity_type='purchase_order'
            and a.action='issued'
            and p.requisition_id=r.id
        ) x
        order by x.occurred_at desc,x.event_id desc
        limit 100
      ) e
    ),'[]'::jsonb)
  ) into v_result
  from own_business.purchase_requisitions r
  where r.id=p_requisition_id;

  if v_result is null then
    raise exception 'Purchase requisition not found' using errcode='P0002';
  end if;
  return v_result;
end;
$$;

revoke all on function private.admin_get_own_purchase_requisition_detail(uuid)
  from public,anon,authenticated;
grant execute on function private.admin_get_own_purchase_requisition_detail(uuid)
  to authenticated;

create or replace function public.admin_get_own_purchase_requisition_detail(p_requisition_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_purchase_requisition_detail($1) $$;

revoke all on function public.admin_get_own_purchase_requisition_detail(uuid)
  from public,anon;
grant execute on function public.admin_get_own_purchase_requisition_detail(uuid)
  to authenticated;

comment on function public.admin_get_own_purchase_requisition_detail(uuid) is
'Returns Own Business purchase requisition detail, lines, and a bounded read-only timeline of persisted submission, decision, RFQ creation, and purchase-order issuance audit evidence.';
