-- Keyset-paginated, read-only continuation for Own Business PO receipt history.
-- Cursor order is stable and matches the initial detail projection: received_at DESC, id DESC.
create or replace function private.admin_get_own_purchase_order_receipt_history_page(
  p_purchase_order_id uuid,
  p_before_received_at timestamptz,
  p_before_receipt_id uuid,
  p_limit integer default 30
)
returns jsonb
language plpgsql
stable
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_limit integer := greatest(1, least(coalesce(p_limit, 30), 100));
  v_result jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;
  if p_purchase_order_id is null or p_before_received_at is null or p_before_receipt_id is null then
    raise exception 'Purchase order and complete receipt cursor are required' using errcode='22023';
  end if;
  if not exists (
    select 1 from own_business.purchase_orders po where po.id=p_purchase_order_id
  ) then
    raise exception 'Purchase order not found' using errcode='P0002';
  end if;

  with page_rows as materialized (
    select gr.id,gr.grn_no,gr.status,gr.supplier_delivery_ref,gr.received_by,
      gr.received_at,gr.note
    from own_business.goods_receipts gr
    where gr.purchase_order_id=p_purchase_order_id
      and (gr.received_at,gr.id) < (p_before_received_at,p_before_receipt_id)
    order by gr.received_at desc,gr.id desc
    limit v_limit+1
  ),
  visible as materialized (
    select * from page_rows
    order by received_at desc,id desc
    limit v_limit
  )
  select jsonb_build_object(
    'receipts',coalesce((
      select jsonb_agg(
        jsonb_build_object(
          'id',gr.id,
          'grn_no',gr.grn_no,
          'status',gr.status,
          'supplier_delivery_ref',gr.supplier_delivery_ref,
          'received_by',gr.received_by,
          'received_at',gr.received_at,
          'note',gr.note,
          'items',coalesce((
            select jsonb_agg(jsonb_build_object(
              'id',gri.id,
              'purchase_order_item_id',gri.purchase_order_item_id,
              'product_title_snapshot',poi.product_title_snapshot,
              'received_quantity',gri.received_quantity,
              'accepted_quantity',gri.accepted_quantity,
              'rejected_quantity',gri.rejected_quantity,
              'inspection_status',gri.inspection_status,
              'inspection_note',gri.inspection_note,
              'inspected_by',gri.inspected_by,
              'inspected_at',gri.inspected_at
            ) order by poi.product_title_snapshot,gri.id)
            from own_business.goods_receipt_items gri
            join own_business.purchase_order_items poi
              on poi.id=gri.purchase_order_item_id
             and poi.purchase_order_id=p_purchase_order_id
            where gri.goods_receipt_id=gr.id
          ),'[]'::jsonb),
          'audit_events',coalesce((
            select jsonb_agg(jsonb_build_object(
              'action',a.action,
              'actor_id',a.actor_id,
              'occurred_at',a.created_at,
              'note',coalesce(a.details->>'note','')
            ) order by a.created_at,a.id)
            from (
              select audit.action,audit.actor_id,audit.created_at,audit.details,audit.id
              from own_business.procurement_audit audit
              where audit.entity_type='goods_receipt'
                and audit.entity_id=gr.id
                and audit.action in ('received_pending_inspection','inspection_completed')
              order by audit.created_at desc,audit.id desc
              limit 20
            ) a
          ),'[]'::jsonb)
        ) order by gr.received_at desc,gr.id desc
      )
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
  p_purchase_order_id uuid,
  p_before_received_at timestamptz,
  p_before_receipt_id uuid,
  p_limit integer default 30
)
returns jsonb
language sql
stable
security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$
  select private.admin_get_own_purchase_order_receipt_history_page($1,$2,$3,$4)
$$;

revoke all on function public.admin_get_own_purchase_order_receipt_history_page(uuid,timestamptz,uuid,integer)
  from public,anon;
grant execute on function public.admin_get_own_purchase_order_receipt_history_page(uuid,timestamptz,uuid,integer)
  to authenticated;

comment on function public.admin_get_own_purchase_order_receipt_history_page(uuid,timestamptz,uuid,integer) is
'Returns a bounded keyset page of older Own Business GRNs for one PO, ordered by received_at DESC and id DESC, with immutable receipt-line and persisted inspection audit evidence.';
