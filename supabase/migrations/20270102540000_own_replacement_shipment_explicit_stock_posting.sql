-- Explicit Warehouse/Product action to post previously inspected replacement quantities
-- through the existing GRN acceptance and warehouse-bin stock ledger.

alter table own_business.supplier_replacement_shipments
  add column if not exists posted_at timestamptz,
  add column if not exists posted_by uuid references auth.users(id);

alter table own_business.goods_receipts
  add column if not exists source_replacement_shipment_id uuid
  references own_business.supplier_replacement_shipments(id) on delete restrict;

create unique index if not exists own_goods_receipts_replacement_shipment_uidx
  on own_business.goods_receipts(source_replacement_shipment_id)
  where source_replacement_shipment_id is not null;

alter table own_business.supplier_replacement_shipment_events
  drop constraint if exists supplier_replacement_shipment_events_event_type_check;
alter table own_business.supplier_replacement_shipment_events
  add constraint own_supplier_replacement_shipment_event_type_check
  check (event_type in (
    'replacement_planned','replacement_in_transit','replacement_received',
    'replacement_inspected','replacement_closed','replacement_cancelled',
    'replacement_stock_posted'
  ));

create or replace function private.guard_own_supplier_replacement_shipment()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if tg_op='DELETE' then
    raise exception 'Supplier replacement shipment records cannot be deleted' using errcode='55000';
  end if;
  if new.id is distinct from old.id
     or new.shipment_no is distinct from old.shipment_no
     or new.return_case_id is distinct from old.return_case_id
     or new.claim_id is distinct from old.claim_id
     or new.vendor_id is distinct from old.vendor_id
     or new.vendor_name_snapshot is distinct from old.vendor_name_snapshot
     or new.purchase_order_id is distinct from old.purchase_order_id
     or new.product_id is distinct from old.product_id
     or new.product_title_snapshot is distinct from old.product_title_snapshot
     or new.warehouse_id is distinct from old.warehouse_id
     or new.expected_quantity is distinct from old.expected_quantity
     or new.supplier_shipment_reference is distinct from old.supplier_shipment_reference
     or new.expected_arrival_date is distinct from old.expected_arrival_date
     or new.evidence_snapshot is distinct from old.evidence_snapshot
     or new.reason is distinct from old.reason
     or new.created_by is distinct from old.created_by
     or new.created_at is distinct from old.created_at then
    raise exception 'Supplier replacement shipment identity and expected evidence are immutable'
      using errcode='55000';
  end if;
  if old.received_at is not null and (
       new.received_quantity is distinct from old.received_quantity
       or new.receipt_bin_id is distinct from old.receipt_bin_id
       or new.receipt_note is distinct from old.receipt_note
       or new.received_by is distinct from old.received_by
       or new.received_at is distinct from old.received_at
     ) then
    raise exception 'Replacement receipt evidence is immutable once recorded' using errcode='55000';
  end if;
  if old.inspected_at is not null and (
       new.accepted_quantity is distinct from old.accepted_quantity
       or new.rejected_quantity is distinct from old.rejected_quantity
       or new.inspection_note is distinct from old.inspection_note
       or new.inspected_by is distinct from old.inspected_by
       or new.inspected_at is distinct from old.inspected_at
     ) then
    raise exception 'Replacement inspection evidence is immutable once recorded' using errcode='55000';
  end if;
  if old.posted_at is not null and (
       new.posted_at is distinct from old.posted_at
       or new.posted_by is distinct from old.posted_by
     ) then
    raise exception 'Replacement stock posting lineage is immutable once recorded' using errcode='55000';
  end if;
  if new.posted_at is not null and new.posted_by is null then
    raise exception 'Replacement stock posting actor is required' using errcode='23514';
  end if;
  if new.accepted_quantity+new.rejected_quantity>new.received_quantity then
    raise exception 'Replacement accepted and rejected quantities exceed received quantity'
      using errcode='23514';
  end if;
  return new;
end;
$$;

create or replace function private.admin_post_own_supplier_replacement_to_stock(
  p_shipment_id uuid,p_bin_id uuid,p_expected_updated_at timestamptz,p_reason text
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_shipment own_business.supplier_replacement_shipments%rowtype;
  v_return own_business.supplier_return_cases%rowtype;
  v_source_grn_item own_business.goods_receipt_items%rowtype;
  v_po own_business.purchase_orders%rowtype;
  v_receipt_id uuid;
  v_receipt_item_id uuid;
  v_grn_no text:='GRN-'||to_char(clock_timestamp() at time zone 'UTC','YYYYMMDD')||'-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,8));
  v_reason text:=btrim(coalesce(p_reason,''));
  v_items jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required to post replacement stock' using errcode='42501';
  end if;
  if p_shipment_id is null or p_bin_id is null or p_expected_updated_at is null
     or length(v_reason) not between 3 and 2000 then
    raise exception 'Inspected replacement shipment, active destination bin and posting reason are required'
      using errcode='22023';
  end if;
  select * into v_shipment from own_business.supplier_replacement_shipments
  where id=p_shipment_id for update;
  if not found then raise exception 'Supplier replacement shipment not found' using errcode='P0002'; end if;

  select id into v_receipt_id
  from own_business.goods_receipts
  where source_replacement_shipment_id=p_shipment_id;
  if v_receipt_id is not null then
    return v_receipt_id;
  end if;
  if v_shipment.posted_at is not null then
    raise exception 'Replacement posting lineage exists but the linked GRN is missing'
      using errcode='55000';
  end if;
  if v_shipment.updated_at is distinct from p_expected_updated_at then
    raise exception 'Replacement shipment changed since it was loaded. Refresh and retry.'
      using errcode='40001';
  end if;
  if v_shipment.status not in ('accepted','partially_accepted')
     or v_shipment.accepted_quantity<=0 or v_shipment.inspected_at is null then
    raise exception 'Only inspected replacement shipments with accepted quantity can post stock'
      using errcode='55000';
  end if;
  select * into v_return from own_business.supplier_return_cases
  where id=v_shipment.return_case_id for share;
  if not found then raise exception 'Source supplier return case not found' using errcode='P0002'; end if;
  select * into v_source_grn_item from own_business.goods_receipt_items
  where id=v_return.goods_receipt_item_id for share;
  if not found then raise exception 'Original source GRN line not found' using errcode='P0002'; end if;
  if v_source_grn_item.purchase_order_item_id is null then
    raise exception 'Original source GRN line has no PO item lineage' using errcode='55000';
  end if;
  select * into v_po from own_business.purchase_orders
  where id=v_shipment.purchase_order_id for share;
  if not found or v_po.warehouse_id is distinct from v_shipment.warehouse_id
     or coalesce(jsonb_typeof(v_po.delivery_address_snapshot),'null')<>'object' then
    raise exception 'Source PO has no valid destination warehouse snapshot for stock posting'
      using errcode='55000';
  end if;
  perform 1
  from own_business.warehouse_locations l
  join own_business.warehouses w on w.id=l.warehouse_id
  where l.id=p_bin_id and l.location_type='bin' and l.status='active'
    and l.warehouse_id=v_shipment.warehouse_id and w.status='active'
  for share of l,w;
  if not found then
    raise exception 'Select an active destination bin in the replacement shipment warehouse'
      using errcode='55000';
  end if;

  insert into own_business.goods_receipts(
    id,grn_no,purchase_order_id,status,supplier_delivery_ref,received_by,note,
    source_replacement_shipment_id
  ) values (
    gen_random_uuid(),v_grn_no,v_shipment.purchase_order_id,'inspection_pending',
    v_shipment.supplier_shipment_reference,auth.uid(),
    left('Replacement shipment '||v_shipment.shipment_no||' • '||v_reason,2000),
    p_shipment_id
  ) returning id into v_receipt_id;

  insert into own_business.goods_receipt_items(
    goods_receipt_id,purchase_order_item_id,received_quantity
  ) values (
    v_receipt_id,v_source_grn_item.purchase_order_item_id,v_shipment.received_quantity
  ) returning id into v_receipt_item_id;

  v_items:=jsonb_build_array(jsonb_build_object(
    'receipt_item_id',v_receipt_item_id,
    'accepted_quantity',v_shipment.accepted_quantity,
    'rejected_quantity',v_shipment.rejected_quantity,
    'sample_size',v_shipment.received_quantity,
    'checklist','[]'::jsonb,
    'note',left(v_shipment.inspection_note,1000)
  ));

  -- Reuse the canonical GRN inspection path so product stock, inventory_purchases,
  -- accepted-only quantity and warehouse-bin stock events are posted consistently.
  perform private.admin_inspect_own_goods_receipt(
    v_receipt_id,v_items,p_bin_id,
    left('Replacement shipment '||v_shipment.shipment_no||' • '||v_reason,2000)
  );

  update own_business.supplier_replacement_shipments
  set posted_at=now(),posted_by=auth.uid(),updated_at=now()
  where id=p_shipment_id;

  insert into own_business.supplier_replacement_shipment_events(
    shipment_id,event_type,previous_status,next_status,reason,evidence,actor_id
  ) values (
    p_shipment_id,'replacement_stock_posted',v_shipment.status,v_shipment.status,v_reason,
    jsonb_build_object('goods_receipt_id',v_receipt_id,'grn_number',v_grn_no,
      'destination_bin_id',p_bin_id,'received_quantity',v_shipment.received_quantity,
      'accepted_quantity',v_shipment.accepted_quantity,'rejected_quantity',v_shipment.rejected_quantity),
    auth.uid()
  );
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_replacement_shipment',p_shipment_id,'replacement_stock_posted',auth.uid(),
    jsonb_build_object('goods_receipt_id',v_receipt_id,'grn_number',v_grn_no,
      'destination_bin_id',p_bin_id,'accepted_quantity',v_shipment.accepted_quantity,
      'rejected_quantity',v_shipment.rejected_quantity));
  return v_receipt_id;
end;
$$;

create or replace function private.admin_get_own_supplier_replacement_shipments(
  p_offset integer default 0,p_limit integer default 50
) returns jsonb
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_items jsonb; v_total integer; v_returned integer;
begin
  if not private.can_manage_products() and not private.can_manage_finance() then
    raise exception 'Procurement or Finance access required' using errcode='42501';
  end if;
  if coalesce(p_offset,0)<0 or coalesce(p_offset,0)>1000000
     or p_limit is null or p_limit not between 1 and 100 then
    raise exception 'Invalid replacement shipment page request' using errcode='22023';
  end if;
  with page as materialized (
    select s.*,
      (select gr.grn_no from own_business.goods_receipts gr
        where gr.source_replacement_shipment_id=s.id limit 1) as posted_grn_no,
      (select jsonb_build_object('event_type',e.event_type,'reason',e.reason,
        'created_at',e.created_at,'evidence',e.evidence)
       from own_business.supplier_replacement_shipment_events e
       where e.shipment_id=s.id order by e.created_at desc,e.id desc limit 1) as latest_event
    from own_business.supplier_replacement_shipments s
    order by s.created_at desc,s.id desc offset p_offset limit p_limit
  )
  select coalesce(jsonb_agg(to_jsonb(page) order by page.created_at desc,page.id desc),'[]'::jsonb),
    (select count(*)::integer from own_business.supplier_replacement_shipments),
    (select count(*)::integer from page)
  into v_items,v_total,v_returned from page;
  return jsonb_build_object('items',coalesce(v_items,'[]'::jsonb),
    'total_count',coalesce(v_total,0),'has_more',coalesce(p_offset,0)+coalesce(v_returned,0)<coalesce(v_total,0),
    'next_offset',coalesce(p_offset,0)+coalesce(v_returned,0));
end;
$$;

create or replace function private.admin_get_own_supplier_replacement_shipment_detail(p_shipment_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() and not private.can_manage_finance() then
    raise exception 'Procurement or Finance access required' using errcode='42501';
  end if;
  select to_jsonb(s)||jsonb_build_object(
    'posted_grn_no',(select gr.grn_no from own_business.goods_receipts gr
      where gr.source_replacement_shipment_id=s.id limit 1),
    'events',coalesce((
      select jsonb_agg(to_jsonb(e) order by e.created_at asc,e.id asc)
      from (
        select * from own_business.supplier_replacement_shipment_events
        where shipment_id=s.id order by created_at desc,id desc limit 50
      ) e
    ),'[]'::jsonb),
    'events_has_more',(select count(*)>50 from own_business.supplier_replacement_shipment_events e where e.shipment_id=s.id)
  ) into v_result
  from own_business.supplier_replacement_shipments s where s.id=p_shipment_id;
  if v_result is null then raise exception 'Supplier replacement shipment not found' using errcode='P0002'; end if;
  return v_result;
end;
$$;

revoke all on function private.admin_post_own_supplier_replacement_to_stock(uuid,uuid,timestamptz,text)
from public,anon,authenticated;
grant execute on function private.admin_post_own_supplier_replacement_to_stock(uuid,uuid,timestamptz,text)
to authenticated;
create or replace function public.admin_post_own_supplier_replacement_to_stock(
  p_shipment_id uuid,p_bin_id uuid,p_expected_updated_at timestamptz,p_reason text
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_post_own_supplier_replacement_to_stock($1,$2,$3,$4) $$;
revoke all on function public.admin_post_own_supplier_replacement_to_stock(uuid,uuid,timestamptz,text)
from public,anon;
grant execute on function public.admin_post_own_supplier_replacement_to_stock(uuid,uuid,timestamptz,text)
to authenticated;

comment on column own_business.goods_receipts.source_replacement_shipment_id is
'Optional immutable source link for a deliberately posted supplier replacement shipment; PO received quantity is not incremented by the replacement path.';
comment on function private.admin_post_own_supplier_replacement_to_stock(uuid,uuid,timestamptz,text) is
'Warehouse/Product-authorized explicit posting of already-inspected accepted replacement quantity through the canonical GRN inspection and warehouse-bin stock ledger. Receipt/inspection alone never posts stock; this function creates one linked GRN and is idempotent per replacement shipment.';
