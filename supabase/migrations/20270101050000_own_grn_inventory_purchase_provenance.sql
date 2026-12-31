-- Durable provenance from accepted Own GRN lines to canonical inventory purchase events.
alter table own_business.inventory_purchases
  add column if not exists source_receipt_item_id uuid
  references own_business.goods_receipt_items(id) on delete restrict;

create unique index if not exists own_inventory_purchases_source_receipt_item_uidx
  on own_business.inventory_purchases(source_receipt_item_id)
  where source_receipt_item_id is not null;

create or replace function private.admin_inspect_own_goods_receipt(
  p_goods_receipt_id uuid,
  p_items jsonb,
  p_note text default ''
) returns void
language plpgsql security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_receipt own_business.goods_receipts%rowtype;
  v_item jsonb;
  v_line own_business.goods_receipt_items%rowtype;
  v_po_item own_business.purchase_order_items%rowtype;
  v_product own_business.products%rowtype;
  v_accepted integer;
  v_rejected integer;
  v_stock integer;
  v_cost numeric(12,2);
  v_purchase_id uuid;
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
    if v_accepted < 0 or v_rejected < 0
      or v_accepted + v_rejected <> v_line.received_quantity then
      raise exception 'Every received unit must be accepted or rejected' using errcode='22023';
    end if;

    select * into v_po_item
    from own_business.purchase_order_items
    where id=v_line.purchase_order_item_id;
    select * into v_product
    from own_business.products
    where id=v_po_item.product_id
    for update;
    if not found then raise exception 'Own Business product not found' using errcode='P0002'; end if;

    if v_accepted > 0 then
      v_stock := coalesce(v_product.stock,0);
      v_cost := coalesce(v_product.purchase_price,0);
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
    jsonb_build_object('note',left(coalesce(p_note,''),2000)));
end;
$$;

create or replace function private.admin_get_own_inventory_reconciliation()
returns jsonb
language plpgsql stable security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;

  with product_ledger as (
    select p.id product_id, p.title product_title, coalesce(p.stock,0)::integer current_stock,
      coalesce(a.adjustment_count,0)::bigint adjustment_count,
      a.latest_stock_after::integer latest_adjustment_stock_after,
      a.latest_adjustment_at,
      coalesce(ip.purchase_count,0)::bigint purchase_count,
      ip.latest_purchase_at,
      coalesce(grn.accepted_receipt_line_count,0)::bigint accepted_receipt_line_count,
      coalesce(grn.unlinked_accepted_receipt_line_count,0)::bigint unlinked_accepted_receipt_line_count
    from own_business.products p
    left join lateral (
      select count(*) adjustment_count,
        (array_agg(x.stock_after order by x.created_at desc,x.id desc))[1] latest_stock_after,
        max(x.created_at) latest_adjustment_at
      from own_business.inventory_adjustments x where x.product_id=p.id
    ) a on true
    left join lateral (
      select count(*) purchase_count,max(x.created_at) latest_purchase_at
      from own_business.inventory_purchases x where x.product_id=p.id
    ) ip on true
    left join lateral (
      select count(*) filter(where gri.accepted_quantity>0) accepted_receipt_line_count,
        count(*) filter(where gri.accepted_quantity>0 and not exists(
          select 1 from own_business.inventory_purchases ledger
          where ledger.source_receipt_item_id=gri.id
        )) unlinked_accepted_receipt_line_count
      from own_business.goods_receipt_items gri
      join own_business.purchase_order_items poi on poi.id=gri.purchase_order_item_id
      where poi.product_id=p.id
    ) grn on true
  ), classified as (
    select *,
      case
        when unlinked_accepted_receipt_line_count>0 then 'unlinked_grn_ledger'
        when adjustment_count=0 then 'no_adjustment_anchor'
        when latest_purchase_at is not null and latest_purchase_at>latest_adjustment_at then 'purchase_after_anchor'
        when latest_adjustment_stock_after is distinct from current_stock then 'stock_mismatch'
        else 'anchored_match'
      end reconciliation_status
    from product_ledger
  )
  select jsonb_build_object(
    'product_count',count(*),
    'anchored_match_count',count(*) filter(where reconciliation_status='anchored_match'),
    'stock_mismatch_count',count(*) filter(where reconciliation_status='stock_mismatch'),
    'no_adjustment_anchor_count',count(*) filter(where reconciliation_status='no_adjustment_anchor'),
    'purchase_after_anchor_count',count(*) filter(where reconciliation_status='purchase_after_anchor'),
    'unlinked_grn_ledger_count',count(*) filter(where reconciliation_status='unlinked_grn_ledger'),
    'unlinked_accepted_receipt_line_count',coalesce(sum(unlinked_accepted_receipt_line_count),0),
    'opening_balance_unverified_count',count(*),
    'products',coalesce(jsonb_agg(jsonb_build_object(
      'product_id',product_id,'product_title',product_title,'current_stock',current_stock,
      'adjustment_count',adjustment_count,'latest_adjustment_stock_after',latest_adjustment_stock_after,
      'latest_adjustment_at',latest_adjustment_at,'purchase_count',purchase_count,
      'latest_purchase_at',latest_purchase_at,
      'accepted_receipt_line_count',accepted_receipt_line_count,
      'unlinked_accepted_receipt_line_count',unlinked_accepted_receipt_line_count,
      'reconciliation_status',reconciliation_status,'opening_balance_verified',false
    ) order by case reconciliation_status
      when 'stock_mismatch' then 1 when 'unlinked_grn_ledger' then 2
      when 'purchase_after_anchor' then 3 when 'no_adjustment_anchor' then 4 else 5 end,
      product_title),'[]'::jsonb)
  ) into v_result
  from classified;
  return coalesce(v_result,jsonb_build_object('product_count',0,'products','[]'::jsonb));
end;
$$;

revoke all on function private.admin_inspect_own_goods_receipt(uuid,jsonb,text),
  private.admin_get_own_inventory_reconciliation()
from public,anon,authenticated;
grant execute on function private.admin_inspect_own_goods_receipt(uuid,jsonb,text),
  private.admin_get_own_inventory_reconciliation()
to authenticated;

comment on column own_business.inventory_purchases.source_receipt_item_id is
'Unique provenance link for inventory purchase events created by accepted Own GRN receipt lines; legacy rows remain null until safely attributable.';
