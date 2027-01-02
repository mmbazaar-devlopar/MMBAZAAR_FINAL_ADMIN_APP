-- Exact, read-only PO receipt-line provenance plus linked supplier replacement shipment history.
-- The only ledger relationship used is inventory_purchases.source_receipt_item_id = goods_receipt_items.id.
-- Missing links remain null; this migration never creates or repairs stock ledger rows.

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
      select jsonb_agg(to_jsonb(x) order by x.product_title_snapshot,x.id)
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
        'rfq_id',r.id,'rfq_number',r.rfq_no,'quotation_id',a.entity_id,
        'awarded_at',a.created_at,'awarded_by',a.actor_id
      )
      from own_business.procurement_audit a
      join own_business.purchase_rfqs r on r.id=(a.details->>'rfq_id')::uuid
      where a.entity_type='quotation' and a.action='awarded'
        and a.details->>'purchase_order_id'=po.id::text
      order by a.created_at desc,a.id desc limit 1
    ),
    'source_requisition_reference',(
      select jsonb_build_object(
        'requisition_id',r.id,'requisition_number',r.requisition_no,
        'status',r.status,'created_at',r.created_at
      )
      from own_business.purchase_requisitions r where r.id=po.requisition_id limit 1
    ),
    'inventory_provenance_summary',(
      select jsonb_build_object(
        'receipt_line_count',count(*)::integer,
        'accepted_line_count',(count(*) filter (where coalesce(gri.accepted_quantity,0)>0))::integer,
        'posted_line_count',(count(*) filter (where ip.id is not null))::integer,
        'missing_posting_line_count',(count(*) filter (where coalesce(gri.accepted_quantity,0)>0 and ip.id is null))::integer,
        'quantity_mismatch_line_count',(count(*) filter (where coalesce(gri.accepted_quantity,0)>0 and ip.id is not null and ip.quantity is distinct from gri.accepted_quantity))::integer,
        'zero_accepted_line_count',(count(*) filter (where coalesce(gri.accepted_quantity,0)=0))::integer,
        'accepted_quantity_total',coalesce(sum(coalesce(gri.accepted_quantity,0)),0),
        'posted_quantity_total',coalesce(sum(coalesce(ip.quantity,0)),0)
      )
      from own_business.goods_receipts gr
      join own_business.goods_receipt_items gri on gri.goods_receipt_id=gr.id
      join own_business.purchase_order_items poi on poi.id=gri.purchase_order_item_id and poi.purchase_order_id=po.id
      left join own_business.inventory_purchases ip on ip.source_receipt_item_id=gri.id
      where gr.purchase_order_id=po.id
    ),
    'receipt_history',coalesce((
      select jsonb_agg(jsonb_build_object(
        'id',gr.id,'grn_no',gr.grn_no,'status',gr.status,
        'supplier_delivery_ref',gr.supplier_delivery_ref,'received_by',gr.received_by,
        'received_at',gr.received_at,'note',gr.note,
        'source_replacement_shipment',(
          select jsonb_build_object(
            'id',rs.id,'shipment_no',rs.shipment_no,
            'supplier_shipment_reference',rs.supplier_shipment_reference,
            'status',rs.status,'expected_quantity',rs.expected_quantity,
            'received_quantity',rs.received_quantity,'accepted_quantity',rs.accepted_quantity,
            'rejected_quantity',rs.rejected_quantity,'posted_at',rs.posted_at
          )
          from own_business.supplier_replacement_shipments rs
          where rs.id=gr.source_replacement_shipment_id
        ),
        'items',coalesce((
          select jsonb_agg(jsonb_build_object(
            'id',gri.id,'purchase_order_item_id',gri.purchase_order_item_id,
            'product_title_snapshot',poi.product_title_snapshot,
            'received_quantity',gri.received_quantity,
            'accepted_quantity',gri.accepted_quantity,
            'rejected_quantity',gri.rejected_quantity,
            'inspection_status',gri.inspection_status,
            'inspection_note',gri.inspection_note,
            'inspected_by',gri.inspected_by,'inspected_at',gri.inspected_at,
            'inventory_posting',case when ip.id is null then null else jsonb_build_object(
              'id',ip.id,'quantity',ip.quantity,'unit_cost',ip.unit_cost,
              'total_cost',ip.total_cost,'vendor_name',ip.vendor_name,
              'invoice_ref',ip.invoice_ref,'note',ip.note,
              'created_by',ip.created_by,'created_at',ip.created_at
            ) end
          ) order by poi.product_title_snapshot,gri.id)
          from own_business.goods_receipt_items gri
          join own_business.purchase_order_items poi
            on poi.id=gri.purchase_order_item_id and poi.purchase_order_id=po.id
          left join own_business.inventory_purchases ip
            on ip.source_receipt_item_id=gri.id
          where gri.goods_receipt_id=gr.id
        ),'[]'::jsonb),
        'audit_events',coalesce((
          select jsonb_agg(jsonb_build_object(
            'action',a.action,'actor_id',a.actor_id,'occurred_at',a.created_at,
            'note',coalesce(a.details->>'note','')
          ) order by a.created_at,a.id)
          from (
            select audit.action,audit.actor_id,audit.created_at,audit.details,audit.id
            from own_business.procurement_audit audit
            where audit.entity_type='goods_receipt' and audit.entity_id=gr.id
              and audit.action in ('received_pending_inspection','inspection_completed')
            order by audit.created_at desc,audit.id desc limit 20
          ) a
        ),'[]'::jsonb)
      ) order by gr.received_at desc,gr.id desc)
      from (
        select receipt.* from own_business.goods_receipts receipt
        where receipt.purchase_order_id=po.id
        order by receipt.received_at desc,receipt.id desc limit 100
      ) gr
    ),'[]'::jsonb)
  ) into v_result
  from own_business.purchase_orders po
  where po.id=p_purchase_order_id;

  if v_result is null then
    raise exception 'Purchase order not found' using errcode='P0002';
  end if;
  return v_result;
end;
$$;

revoke all on function private.admin_get_own_purchase_order_detail(uuid) from public,anon,authenticated;
grant execute on function private.admin_get_own_purchase_order_detail(uuid) to authenticated;

create or replace function public.admin_get_own_purchase_order_detail(p_purchase_order_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_purchase_order_detail($1) $$;

revoke all on function public.admin_get_own_purchase_order_detail(uuid) from public,anon;
grant execute on function public.admin_get_own_purchase_order_detail(uuid) to authenticated;

comment on function public.admin_get_own_purchase_order_detail(uuid) is
'Returns Own PO detail, immutable snapshots, bounded GRN/inspection history, exact per-line inventory purchase provenance via source_receipt_item_id, and a read-only PO-level reconciliation summary.';

create or replace function private.admin_get_own_purchase_order_receipt_history_page(
  p_purchase_order_id uuid,p_before_received_at timestamptz,p_before_receipt_id uuid,p_limit integer default 30
)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_limit integer := greatest(1,least(coalesce(p_limit,30),100));
  v_result jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;
  if p_purchase_order_id is null or p_before_received_at is null or p_before_receipt_id is null then
    raise exception 'Purchase order and complete receipt cursor are required' using errcode='22023';
  end if;
  if not exists(select 1 from own_business.purchase_orders po where po.id=p_purchase_order_id) then
    raise exception 'Purchase order not found' using errcode='P0002';
  end if;

  with page_rows as materialized (
    select gr.id,gr.grn_no,gr.status,gr.supplier_delivery_ref,gr.received_by,gr.received_at,gr.note
    from own_business.goods_receipts gr
    where gr.purchase_order_id=p_purchase_order_id
      and (gr.received_at,gr.id)<(p_before_received_at,p_before_receipt_id)
    order by gr.received_at desc,gr.id desc limit v_limit+1
  ),
  visible as materialized (
    select * from page_rows order by received_at desc,id desc limit v_limit
  )
  select jsonb_build_object(
    'receipts',coalesce((
      select jsonb_agg(jsonb_build_object(
        'id',gr.id,'grn_no',gr.grn_no,'status',gr.status,
        'supplier_delivery_ref',gr.supplier_delivery_ref,'received_by',gr.received_by,
        'received_at',gr.received_at,'note',gr.note,
        'source_replacement_shipment',(
          select jsonb_build_object(
            'id',rs.id,'shipment_no',rs.shipment_no,
            'supplier_shipment_reference',rs.supplier_shipment_reference,
            'status',rs.status,'expected_quantity',rs.expected_quantity,
            'received_quantity',rs.received_quantity,'accepted_quantity',rs.accepted_quantity,
            'rejected_quantity',rs.rejected_quantity,'posted_at',rs.posted_at
          )
          from own_business.supplier_replacement_shipments rs
          where rs.id=gr.source_replacement_shipment_id
        ),
        'items',coalesce((
          select jsonb_agg(jsonb_build_object(
            'id',gri.id,'purchase_order_item_id',gri.purchase_order_item_id,
            'product_title_snapshot',poi.product_title_snapshot,
            'received_quantity',gri.received_quantity,
            'accepted_quantity',gri.accepted_quantity,
            'rejected_quantity',gri.rejected_quantity,
            'inspection_status',gri.inspection_status,
            'inspection_note',gri.inspection_note,
            'inspected_by',gri.inspected_by,'inspected_at',gri.inspected_at,
            'inventory_posting',case when ip.id is null then null else jsonb_build_object(
              'id',ip.id,'quantity',ip.quantity,'unit_cost',ip.unit_cost,
              'total_cost',ip.total_cost,'vendor_name',ip.vendor_name,
              'invoice_ref',ip.invoice_ref,'note',ip.note,
              'created_by',ip.created_by,'created_at',ip.created_at
            ) end
          ) order by poi.product_title_snapshot,gri.id)
          from own_business.goods_receipt_items gri
          join own_business.purchase_order_items poi
            on poi.id=gri.purchase_order_item_id and poi.purchase_order_id=p_purchase_order_id
          left join own_business.inventory_purchases ip
            on ip.source_receipt_item_id=gri.id
          where gri.goods_receipt_id=gr.id
        ),'[]'::jsonb),
        'audit_events',coalesce((
          select jsonb_agg(jsonb_build_object(
            'action',a.action,'actor_id',a.actor_id,'occurred_at',a.created_at,
            'note',coalesce(a.details->>'note','')
          ) order by a.created_at,a.id)
          from (
            select audit.action,audit.actor_id,audit.created_at,audit.details,audit.id
            from own_business.procurement_audit audit
            where audit.entity_type='goods_receipt' and audit.entity_id=gr.id
              and audit.action in ('received_pending_inspection','inspection_completed')
            order by audit.created_at desc,audit.id desc limit 20
          ) a
        ),'[]'::jsonb)
      ) order by gr.received_at desc,gr.id desc)
      from visible gr
    ),'[]'::jsonb),
    'has_more',(select count(*)>v_limit from page_rows),
    'next_received_at',(select received_at from visible order by received_at asc,id asc limit 1),
    'next_receipt_id',(select id from visible order by received_at asc,id asc limit 1)
  ) into v_result;
  return v_result;
end;
$$;

revoke all on function private.admin_get_own_purchase_order_receipt_history_page(uuid,timestamptz,uuid,integer)
  from public,anon,authenticated;
grant execute on function private.admin_get_own_purchase_order_receipt_history_page(uuid,timestamptz,uuid,integer)
  to authenticated;

create or replace function public.admin_get_own_purchase_order_receipt_history_page(
  p_purchase_order_id uuid,p_before_received_at timestamptz,p_before_receipt_id uuid,p_limit integer default 30
)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_purchase_order_receipt_history_page($1,$2,$3,$4) $$;

revoke all on function public.admin_get_own_purchase_order_receipt_history_page(uuid,timestamptz,uuid,integer)
  from public,anon;
grant execute on function public.admin_get_own_purchase_order_receipt_history_page(uuid,timestamptz,uuid,integer)
  to authenticated;

comment on function public.admin_get_own_purchase_order_receipt_history_page(uuid,timestamptz,uuid,integer) is
'Returns a bounded keyset page of older Own GRNs with immutable inspection evidence and exact inventory purchase provenance joined only by source_receipt_item_id.';
