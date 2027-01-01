-- Preserve why each competing submitted quotation is closed during award.
-- Vendor lifecycle state is captured under the same vendor-row lock used by
-- archive/reactivation, so an ineligible vendor is not mislabeled as a normal
-- commercial loser without an auditable eligibility snapshot.
create or replace function private.admin_award_own_vendor_quotation(
  p_quotation_id uuid,
  p_notes text default ''
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_quote own_business.vendor_quotations%rowtype;
  v_rfq own_business.purchase_rfqs%rowtype;
  v_vendor_status text;
  v_competitor record;
  v_competitor_vendor_status text;
  v_po uuid;
  v_items jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;

  -- Lock RFQ first, matching quotation submission and cancellation ordering.
  select * into v_rfq
  from own_business.purchase_rfqs
  where id=(
    select rfq_id
    from own_business.vendor_quotations
    where id=p_quotation_id
  )
  for update;
  if not found or v_rfq.status<>'open' then
    raise exception 'RFQ is no longer open' using errcode='55000';
  end if;

  select * into v_quote
  from own_business.vendor_quotations
  where id=p_quotation_id
    and rfq_id=v_rfq.id
    and status='submitted'
  for update;
  if not found then
    raise exception 'Submitted quotation not found' using errcode='P0002';
  end if;

  -- The selected vendor must still be active to receive a new PO.
  select status into v_vendor_status
  from own_business.procurement_vendors
  where id=v_quote.vendor_id
  for update;
  if not found then
    raise exception 'Procurement vendor not found' using errcode='P0002';
  end if;
  if v_vendor_status<>'active' then
    raise exception 'Vendor is not eligible for a new purchase order (current status: %)',v_vendor_status
      using errcode='55000';
  end if;

  select coalesce(
    jsonb_agg(
      jsonb_build_object(
        'product_id',qi.product_id,
        'quantity',qi.offered_quantity,
        'unit_cost',qi.unit_cost
      )
      order by qi.id
    ),
    '[]'::jsonb
  )
  into v_items
  from own_business.vendor_quotation_items qi
  where qi.quotation_id=p_quotation_id;

  if jsonb_array_length(v_items)=0 then
    raise exception 'Quotation has no awardable line items' using errcode='22023';
  end if;

  -- Keep the selected vendor lock while the PO issuer snapshots vendor data.
  v_po:=private.admin_issue_own_purchase_order(
    v_rfq.requisition_id,
    v_quote.vendor_id,
    v_items,
    current_date+v_quote.delivery_days,
    v_quote.freight_cost,
    0,
    v_quote.other_cost,
    p_notes
  );

  update own_business.vendor_quotations
  set status='accepted'
  where id=p_quotation_id;

  -- Close each competing submission without deleting or rewriting its
  -- commercial terms. Capture lifecycle eligibility separately per quotation.
  for v_competitor in
    select q.id,q.vendor_id
    from own_business.vendor_quotations q
    where q.rfq_id=v_quote.rfq_id
      and q.id<>p_quotation_id
      and q.status='submitted'
    order by q.id
    for update
  loop
    select status into v_competitor_vendor_status
    from own_business.procurement_vendors
    where id=v_competitor.vendor_id
    for update;

    update own_business.vendor_quotations
    set status='rejected'
    where id=v_competitor.id;

    insert into own_business.procurement_audit(
      entity_type,entity_id,action,actor_id,details
    ) values (
      'quotation',
      v_competitor.id,
      'rejected_after_award',
      auth.uid(),
      jsonb_build_object(
        'rfq_id',v_quote.rfq_id,
        'awarded_quotation_id',p_quotation_id,
        'vendor_id',v_competitor.vendor_id,
        'vendor_status_at_award',v_competitor_vendor_status,
        'rejection_reason',
          case
            when v_competitor_vendor_status is distinct from 'active'
              then 'vendor_ineligible_at_award'
            else 'commercially_not_selected'
          end,
        'commercial_terms_preserved',true
      )
    );
  end loop;

  update own_business.purchase_rfqs
  set status='awarded',updated_at=now()
  where id=v_quote.rfq_id;

  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values(
    'quotation',
    p_quotation_id,
    'awarded',
    auth.uid(),
    jsonb_build_object(
      'purchase_order_id',v_po,
      'vendor_id',v_quote.vendor_id,
      'vendor_status_at_award',v_vendor_status
    )
  );
  return v_po;
end;
$$;

revoke all on function private.admin_award_own_vendor_quotation(uuid,text)
  from public,anon,authenticated;
grant execute on function private.admin_award_own_vendor_quotation(uuid,text)
  to authenticated;

-- Keep the public RPC signature stable for the Android repository.
create or replace function public.admin_award_own_vendor_quotation(
  p_quotation_id uuid,
  p_notes text default ''
) returns uuid
language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$
  select private.admin_award_own_vendor_quotation($1,$2)
$$;

revoke all on function public.admin_award_own_vendor_quotation(uuid,text)
  from public,anon;
grant execute on function public.admin_award_own_vendor_quotation(uuid,text)
  to authenticated;

comment on function public.admin_award_own_vendor_quotation(uuid,text) is
'Awards an eligible Own Business quotation and records each competing quotation closure with a locked vendor lifecycle snapshot and explicit rejection reason.';
