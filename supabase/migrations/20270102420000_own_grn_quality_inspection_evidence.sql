-- Own GRN quality inspection evidence: sample size, structured checklist and existing disposition.
alter table own_business.goods_receipt_items
  add column if not exists inspection_sample_size integer,
  add column if not exists inspection_checklist jsonb not null default '[]'::jsonb;

do $$
begin
  if not exists (select 1 from pg_constraint where conname='own_goods_receipt_item_sample_size_check'
      and conrelid='own_business.goods_receipt_items'::regclass) then
    alter table own_business.goods_receipt_items add constraint own_goods_receipt_item_sample_size_check
      check (inspection_sample_size is null or (inspection_sample_size > 0 and inspection_sample_size <= received_quantity));
  end if;
  if not exists (select 1 from pg_constraint where conname='own_goods_receipt_item_checklist_array_check'
      and conrelid='own_business.goods_receipt_items'::regclass) then
    alter table own_business.goods_receipt_items add constraint own_goods_receipt_item_checklist_array_check
      check (jsonb_typeof(inspection_checklist)='array');
  end if;
end $$;

comment on column own_business.goods_receipt_items.inspection_sample_size is
'Number of units sampled during the immutable GRN quality inspection; null for historical inspections recorded before sample-size evidence was introduced.';
comment on column own_business.goods_receipt_items.inspection_checklist is
'Structured Own GRN quality checklist evidence. Each item stores a stable check ID, display label, pass/fail/not-applicable result and optional note.';

-- GRN inspection posts accepted quantities to an explicit bin in the PO's snapshotted warehouse.
create or replace function private.admin_inspect_own_goods_receipt(
  p_goods_receipt_id uuid,
  p_items jsonb,
  p_bin_id uuid,
  p_note text default ''
) returns void
language plpgsql security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_receipt own_business.goods_receipts%rowtype;
  v_po own_business.purchase_orders%rowtype;
  v_item jsonb;
  v_line own_business.goods_receipt_items%rowtype;
  v_po_item own_business.purchase_order_items%rowtype;
  v_product own_business.products%rowtype;
  v_accepted integer;
  v_rejected integer;
  v_sample_size integer;
  v_checklist jsonb;
  v_accepted_total integer:=0;
  v_stock integer;
  v_cost numeric(12,2);
  v_purchase_id uuid;
  v_bin_before integer;
  v_total_allocated integer;
  v_event_request_fingerprint text;
  v_event_reason text;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;
  select * into v_receipt
  from own_business.goods_receipts
  where id=p_goods_receipt_id
  for update;
  if not found or v_receipt.status <> 'inspection_pending' then
    raise exception 'Goods receipt is not awaiting inspection' using errcode='55000';
  end if;
  if jsonb_typeof(p_items) <> 'array' or jsonb_array_length(p_items)=0 then
    raise exception 'Inspection lines are required' using errcode='22023';
  end if;

  select coalesce(sum(greatest(coalesce((value->>'accepted_quantity')::integer,0),0)),0)::integer
    into v_accepted_total
  from jsonb_array_elements(p_items);

  select * into v_po
  from own_business.purchase_orders
  where id=v_receipt.purchase_order_id
  for share;
  if not found then raise exception 'Source Purchase Order not found' using errcode='P0002'; end if;

  -- Match product row locks before the bin lock, consistent with manual bin stock operations.
  perform 1
  from own_business.products p
  join own_business.purchase_order_items poi on poi.product_id=p.id
  join own_business.goods_receipt_items gri on gri.purchase_order_item_id=poi.id
  where gri.goods_receipt_id=p_goods_receipt_id and p.supplier_id='own'
  order by p.id
  for update of p;

  if v_accepted_total>0 then
    if p_bin_id is null then
      raise exception 'An explicit active destination bin is required for accepted quantities' using errcode='22023';
    end if;
    if v_po.warehouse_id is null or coalesce(jsonb_typeof(v_po.delivery_address_snapshot),'null')<>'object' then
      raise exception 'This historical Purchase Order has no recorded warehouse snapshot; accepted stock cannot be assigned safely' using errcode='55000';
    end if;
    perform 1
    from own_business.warehouse_locations l
    join own_business.warehouses w on w.id=l.warehouse_id
    where l.id=p_bin_id and l.location_type='bin' and l.status='active'
      and w.id=v_po.warehouse_id and w.status='active'
    for share of l,w;
    if not found then
      raise exception 'Select an active bin inside the Purchase Order destination warehouse' using errcode='55000';
    end if;
  elsif p_bin_id is not null then
    raise exception 'A bin must only be supplied when at least one unit is accepted' using errcode='22023';
  end if;

  for v_item in select value from jsonb_array_elements(p_items) loop
    select * into v_line
    from own_business.goods_receipt_items
    where id=(v_item->>'receipt_item_id')::uuid
      and goods_receipt_id=p_goods_receipt_id
    for update;
    if not found then raise exception 'Receipt line not found' using errcode='P0002'; end if;
    if v_line.inspection_status <> 'pending' then
      raise exception 'Receipt line was already inspected' using errcode='55000';
    end if;

    v_accepted := coalesce((v_item->>'accepted_quantity')::integer,0);
    v_rejected := coalesce((v_item->>'rejected_quantity')::integer,0);
    v_sample_size := coalesce(nullif(v_item->>'sample_size','')::integer,v_line.received_quantity);
    v_checklist := coalesce(v_item->'checklist','[]'::jsonb);
    if v_accepted < 0 or v_rejected < 0
      or v_accepted + v_rejected <> v_line.received_quantity then
      raise exception 'Every received unit must be accepted or rejected' using errcode='22023';
    end if;
    if v_sample_size < 1 or v_sample_size > v_line.received_quantity then
      raise exception 'Inspection sample size must be between one and received quantity' using errcode='22023';
    end if;
    if coalesce(jsonb_typeof(v_checklist),'') <> 'array' or jsonb_array_length(v_checklist) > 12 then
      raise exception 'Inspection checklist must be a bounded JSON array' using errcode='22023';
    end if;
    if exists (
      select 1 from jsonb_array_elements(v_checklist) check_item
      where jsonb_typeof(check_item) <> 'object'
        or nullif(btrim(check_item->>'check_id'),'') is null
        or nullif(btrim(check_item->>'label'),'') is null
        or coalesce(check_item->>'result','') not in ('pass','fail','not_applicable')
    ) then
      raise exception 'Inspection checklist contains an invalid result' using errcode='22023';
    end if;

    select * into v_po_item
    from own_business.purchase_order_items
    where id=v_line.purchase_order_item_id;
    select * into v_product
    from own_business.products
    where id=v_po_item.product_id
    for update;
    if not found or v_product.supplier_id<>'own' then
      raise exception 'Own Business product not found' using errcode='P0002';
    end if;

    if v_accepted > 0 then
      v_stock := coalesce(v_product.stock,0);
      v_cost := coalesce(v_product.purchase_price,0);
      v_total_allocated:=private.own_bin_stock_allocated_total(v_product.id);
      v_bin_before:=private.own_bin_stock_balance(p_bin_id,v_product.id);

      update own_business.products
      set stock=v_stock+v_accepted,
        purchase_price=case
          when v_stock=0 then v_po_item.unit_cost
          else round(((v_stock*v_cost)+(v_accepted*v_po_item.unit_cost))/(v_stock+v_accepted),2)
        end,
        updated_at=now()
      where id=v_product.id;

      insert into own_business.inventory_purchases(
        product_id,quantity,unit_cost,vendor_name,invoice_ref,note,created_by,source_receipt_item_id
      )
      select v_product.id,v_accepted,v_po_item.unit_cost,po.vendor_name_snapshot,'',
        'GRN ' || v_receipt.grn_no || ' • ' || left(coalesce(p_note,''),1000),
        auth.uid(),v_line.id
      from own_business.purchase_orders po
      where po.id=v_receipt.purchase_order_id
      returning id into v_purchase_id;

      v_event_request_fingerprint:=md5(concat_ws('|','grn_accept',p_goods_receipt_id::text,
        v_line.id::text,p_bin_id::text,v_accepted::text,auth.uid()::text));
      v_event_reason:=left('GRN '||v_receipt.grn_no||' accepted stock assigned to PO warehouse bin. '||
        coalesce(p_note,''),500);
      insert into private.own_warehouse_bin_stock_events(
        request_id,request_fingerprint,event_type,product_id,to_bin_id,quantity,aggregate_stock_snapshot,
        allocated_total_before,allocated_total_after,to_bin_balance_before,to_bin_balance_after,reason,actor_id
      ) values(
        v_line.id,v_event_request_fingerprint,'allocation',v_product.id,p_bin_id,v_accepted,
        v_stock+v_accepted,v_total_allocated,v_total_allocated+v_accepted,
        v_bin_before,v_bin_before+v_accepted,v_event_reason,auth.uid()
      );
    end if;

    update own_business.goods_receipt_items
    set accepted_quantity=v_accepted,
      rejected_quantity=v_rejected,
      inspection_status=case
        when v_accepted=0 then 'rejected'
        when v_rejected=0 then 'accepted'
        else 'partially_accepted'
      end,
      inspection_note=left(coalesce(v_item->>'note',''),1000),
      inspection_sample_size=v_sample_size,
      inspection_checklist=v_checklist,
      inspected_by=auth.uid(),
      inspected_at=now()
    where id=v_line.id;
  end loop;

  if exists(
    select 1 from own_business.goods_receipt_items
    where goods_receipt_id=p_goods_receipt_id and inspection_status='pending'
  ) then
    raise exception 'Every receipt line must be inspected' using errcode='22023';
  end if;

  update own_business.goods_receipts
  set status=case
    when not exists(select 1 from own_business.goods_receipt_items
      where goods_receipt_id=p_goods_receipt_id and accepted_quantity>0) then 'rejected'
    when exists(select 1 from own_business.goods_receipt_items
      where goods_receipt_id=p_goods_receipt_id and rejected_quantity>0) then 'partially_accepted'
    else 'accepted'
  end
  where id=p_goods_receipt_id;

  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('goods_receipt',p_goods_receipt_id,'inspection_completed',auth.uid(),
    jsonb_build_object('note',left(coalesce(p_note,''),2000),'bin_id',p_bin_id,
      'accepted_quantity',v_accepted_total));
end;
$$;



-- Bounded GRN-level reconciliation summary based only on explicit receipt-item ledger provenance.
-- This is a read-only projection; it never creates, repairs, or backfills inventory ledger rows.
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
        'inspection_note',gri.inspection_note,'inspection_sample_size',gri.inspection_sample_size,'inspection_checklist',gri.inspection_checklist,'inspected_by',gri.inspected_by,'inspected_at',gri.inspected_at,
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
    )
  ) into v_result
  from own_business.goods_receipts gr where gr.id=p_goods_receipt_id;
  if v_result is null then raise exception 'Goods receipt not found' using errcode='P0002'; end if;
  return v_result;
end; $$;
revoke all on function private.admin_get_own_goods_receipt_detail(uuid) from public,anon,authenticated;
grant execute on function private.admin_get_own_goods_receipt_detail(uuid) to authenticated;
create or replace function public.admin_get_own_goods_receipt_detail(p_goods_receipt_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_goods_receipt_detail($1) $$;
revoke all on function public.admin_get_own_goods_receipt_detail(uuid) from public,anon;
grant execute on function public.admin_get_own_goods_receipt_detail(uuid) to authenticated;
comment on function public.admin_get_own_goods_receipt_detail(uuid) is
'Returns Own GRN detail, exact read-only inventory purchase ledger provenance by source_receipt_item_id, and a GRN-level reconciliation summary. Missing links and quantity mismatches are reported without ledger mutation.';

