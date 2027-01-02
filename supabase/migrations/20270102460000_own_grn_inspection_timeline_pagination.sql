-- Bounded cursor pagination for the existing GRN audit timeline.
create or replace function private.admin_get_own_goods_receipt_audit_page(
  p_goods_receipt_id uuid,p_before_created_at timestamptz default null,
  p_before_id uuid default null,p_limit integer default 20
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp as $$
declare
  v_limit integer:=least(greatest(coalesce(p_limit,20),1),50);
  v_events jsonb; v_has_more boolean; v_next_created_at timestamptz; v_next_id uuid;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;
  if (p_before_created_at is null) <> (p_before_id is null) then
    raise exception 'Both GRN audit cursor fields are required together' using errcode='22023';
  end if;
  if not exists (select 1 from own_business.goods_receipts where id=p_goods_receipt_id) then
    raise exception 'Goods receipt not found' using errcode='P0002';
  end if;
  with candidates as materialized (
    select audit.id,audit.action,audit.actor_id,audit.created_at,audit.details
    from own_business.procurement_audit audit
    where audit.entity_type='goods_receipt' and audit.entity_id=p_goods_receipt_id
      and audit.action in ('received_pending_inspection','inspection_completed')
      and (p_before_created_at is null or (audit.created_at,audit.id)<(p_before_created_at,p_before_id))
    order by audit.created_at desc,audit.id desc limit v_limit+1
  ), page as materialized (
    select * from candidates order by created_at desc,id desc limit v_limit
  )
  select coalesce(jsonb_agg(jsonb_build_object(
      'id',page.id,'action',page.action,'actor_id',page.actor_id,'occurred_at',page.created_at,
      'note',coalesce(page.details->>'note',''),'details',page.details
    ) order by page.created_at asc,page.id asc),'[]'::jsonb),
    (select count(*)>v_limit from candidates),
    (select created_at from page order by created_at asc,id asc limit 1),
    (select id from page order by created_at asc,id asc limit 1)
  into v_events,v_has_more,v_next_created_at,v_next_id from page;
  return jsonb_build_object('events',v_events,'has_more',coalesce(v_has_more,false),
    'next_created_at',v_next_created_at,'next_id',v_next_id);
end;
$$;
revoke all on function private.admin_get_own_goods_receipt_audit_page(uuid,timestamptz,uuid,integer)
  from public,anon,authenticated;
grant execute on function private.admin_get_own_goods_receipt_audit_page(uuid,timestamptz,uuid,integer) to authenticated;
create or replace function public.admin_get_own_goods_receipt_audit_page(
  p_goods_receipt_id uuid,p_before_created_at timestamptz default null,
  p_before_id uuid default null,p_limit integer default 20
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_goods_receipt_audit_page($1,$2,$3,$4) $$;
revoke all on function public.admin_get_own_goods_receipt_audit_page(uuid,timestamptz,uuid,integer) from public,anon;
grant execute on function public.admin_get_own_goods_receipt_audit_page(uuid,timestamptz,uuid,integer) to authenticated;

create or replace function private.admin_get_own_goods_receipt_detail(p_goods_receipt_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;
  select to_jsonb(gr)||jsonb_build_object(
    'items',coalesce((
      select jsonb_agg(jsonb_build_object(
        'id',gri.id,'purchase_order_item_id',gri.purchase_order_item_id,
        'product_id',poi.product_id,'product_title',poi.product_title_snapshot,
        'received_quantity',gri.received_quantity,'accepted_quantity',gri.accepted_quantity,
        'rejected_quantity',gri.rejected_quantity,'inspection_status',gri.inspection_status,
        'inspection_note',gri.inspection_note,'inspection_sample_size',gri.inspection_sample_size,'inspection_sample_basis',gri.inspection_sample_basis,
        'inspection_checklist',gri.inspection_checklist,'inspected_by',gri.inspected_by,'inspected_at',gri.inspected_at,
        'inventory_posting',case when ip.id is null then null else jsonb_build_object(
          'id',ip.id,'quantity',ip.quantity,'unit_cost',ip.unit_cost,'total_cost',ip.total_cost,
          'vendor_name',ip.vendor_name,'invoice_ref',ip.invoice_ref,'note',ip.note,
          'created_by',ip.created_by,'created_at',ip.created_at) end
      ) order by poi.product_title_snapshot,gri.id)
      from own_business.goods_receipt_items gri
      join own_business.purchase_order_items poi on poi.id=gri.purchase_order_item_id
      left join own_business.inventory_purchases ip on ip.source_receipt_item_id=gri.id
      where gri.goods_receipt_id=gr.id
    ),'[]'::jsonb),
    'inventory_provenance_summary',(
      select jsonb_build_object(
        'line_count',count(*)::integer,
        'accepted_line_count',(count(*) filter (where coalesce(gri.accepted_quantity,0)>0))::integer,
        'posted_line_count',(count(*) filter (where ip.id is not null))::integer,
        'missing_posting_line_count',(count(*) filter (where coalesce(gri.accepted_quantity,0)>0 and ip.id is null))::integer,
        'quantity_mismatch_line_count',(count(*) filter (where coalesce(gri.accepted_quantity,0)>0 and ip.id is not null and ip.quantity is distinct from gri.accepted_quantity))::integer,
        'zero_accepted_line_count',(count(*) filter (where coalesce(gri.accepted_quantity,0)=0))::integer,
        'accepted_quantity_total',coalesce(sum(coalesce(gri.accepted_quantity,0)),0),
        'posted_quantity_total',coalesce(sum(coalesce(ip.quantity,0)),0)
      )
      from own_business.goods_receipt_items gri
      left join own_business.inventory_purchases ip on ip.source_receipt_item_id=gri.id
      where gri.goods_receipt_id=gr.id
    ),
    'audit_events_page',private.admin_get_own_goods_receipt_audit_page(gr.id,null,null,20)
  ) into v_result
  from own_business.goods_receipts gr where gr.id=p_goods_receipt_id;
  if v_result is null then raise exception 'Goods receipt not found' using errcode='P0002'; end if;
  return v_result;
end; $$;

comment on function public.admin_get_own_goods_receipt_detail(uuid) is
'Returns Own GRN detail, inventory posting provenance, and a bounded read-only receipt audit timeline with immutable inspection line snapshots.';
revoke all on function private.admin_get_own_goods_receipt_detail(uuid) from public,anon,authenticated;
grant execute on function private.admin_get_own_goods_receipt_detail(uuid) to authenticated;
create or replace function public.admin_get_own_goods_receipt_detail(p_goods_receipt_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_goods_receipt_detail($1) $$;
revoke all on function public.admin_get_own_goods_receipt_detail(uuid) from public,anon;
grant execute on function public.admin_get_own_goods_receipt_detail(uuid) to authenticated;
