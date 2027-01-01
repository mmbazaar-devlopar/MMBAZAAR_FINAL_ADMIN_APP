-- Own Business quotation submission must revalidate invited vendor lifecycle under row locks.
-- RFQ and vendor locks serialize quotation submission against RFQ closure and vendor archive/reactivation.
create or replace function private.admin_record_own_vendor_quotation(
  p_rfq_id uuid,
  p_vendor_id uuid,
  p_quotation_no text,
  p_items jsonb,
  p_valid_until date default null,
  p_delivery_days integer default 0,
  p_payment_terms text default '',
  p_freight_cost numeric default 0,
  p_other_cost numeric default 0,
  p_note text default ''
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_id uuid:=gen_random_uuid();
  v_rfq own_business.purchase_rfqs%rowtype;
  v_vendor_status text;
  v_item jsonb;
  v_req_item own_business.purchase_requisition_items%rowtype;
  v_cost numeric(14,2);
  v_qty integer;
  v_total numeric(16,2):=0;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;

  -- Serialize with RFQ award/cancel and other quotation submissions.
  select * into v_rfq
  from own_business.purchase_rfqs
  where id=p_rfq_id
  for update;
  if not found or v_rfq.status<>'open' then
    raise exception 'RFQ is not open' using errcode='55000';
  end if;

  if p_vendor_id is null then
    raise exception 'A vendor is required' using errcode='22023';
  end if;

  -- Archive/reactivation uses the same vendor row lock. An invitation made
  -- while active does not grant permanent eligibility to submit a new quote.
  select status into v_vendor_status
  from own_business.procurement_vendors
  where id=p_vendor_id
  for update;
  if not found then
    raise exception 'Procurement vendor not found' using errcode='P0002';
  end if;
  if v_vendor_status<>'active' then
    raise exception 'Vendor is not eligible to submit a new quotation (current status: %)',v_vendor_status
      using errcode='55000';
  end if;

  if not exists(
    select 1 from own_business.purchase_rfq_vendors
    where rfq_id=p_rfq_id and vendor_id=p_vendor_id
  ) then
    raise exception 'Vendor was not invited to this RFQ' using errcode='42501';
  end if;

  if nullif(btrim(p_quotation_no),'') is null
     or jsonb_typeof(p_items)<>'array'
     or jsonb_array_length(p_items)=0 then
    raise exception 'Quotation number and line items are required' using errcode='22023';
  end if;
  if p_delivery_days not between 0 and 365
     or coalesce(p_freight_cost,0)<0
     or coalesce(p_other_cost,0)<0 then
    raise exception 'Invalid quotation terms' using errcode='22023';
  end if;

  insert into own_business.vendor_quotations(
    id,quotation_no,rfq_id,vendor_id,valid_until,delivery_days,
    payment_terms,freight_cost,other_cost,note,recorded_by
  ) values (
    v_id,btrim(p_quotation_no),p_rfq_id,p_vendor_id,p_valid_until,p_delivery_days,
    left(coalesce(p_payment_terms,''),500),p_freight_cost,p_other_cost,
    left(coalesce(p_note,''),2000),auth.uid()
  );

  for v_item in select value from jsonb_array_elements(p_items) loop
    select * into v_req_item
    from own_business.purchase_requisition_items
    where id=(v_item->>'requisition_item_id')::uuid
      and requisition_id=v_rfq.requisition_id;
    if not found then
      raise exception 'Quotation line does not belong to RFQ requisition' using errcode='22023';
    end if;

    v_qty:=coalesce((v_item->>'quantity')::integer,0);
    v_cost:=round(coalesce((v_item->>'unit_cost')::numeric,-1),2);
    if v_qty<=0 or v_qty>coalesce(v_req_item.approved_quantity,0) or v_cost<0 then
      raise exception 'Invalid quoted quantity or cost' using errcode='22023';
    end if;

    insert into own_business.vendor_quotation_items(
      quotation_id,requisition_item_id,product_id,offered_quantity,unit_cost
    ) values(v_id,v_req_item.id,v_req_item.product_id,v_qty,v_cost);
    v_total:=v_total+(v_qty*v_cost);
  end loop;

  v_total:=v_total+coalesce(p_freight_cost,0)+coalesce(p_other_cost,0);
  update own_business.vendor_quotations set total_amount=v_total where id=v_id;
  update own_business.purchase_rfq_vendors
  set response_status='responded',responded_at=now()
  where rfq_id=p_rfq_id and vendor_id=p_vendor_id;

  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values(
    'quotation',v_id,'recorded',auth.uid(),
    jsonb_build_object(
      'rfq_id',p_rfq_id,
      'vendor_id',p_vendor_id,
      'vendor_status_at_submission',v_vendor_status,
      'total_amount',v_total
    )
  );
  return v_id;
end;
$$;

revoke all on function private.admin_record_own_vendor_quotation(
  uuid,uuid,text,jsonb,date,integer,text,numeric,numeric,text
) from public,anon,authenticated;
grant execute on function private.admin_record_own_vendor_quotation(
  uuid,uuid,text,jsonb,date,integer,text,numeric,numeric,text
) to authenticated;

-- Keep the public signature stable for the existing Android repository.
create or replace function public.admin_record_own_vendor_quotation(
  p_rfq_id uuid,
  p_vendor_id uuid,
  p_quotation_no text,
  p_items jsonb,
  p_valid_until date default null,
  p_delivery_days integer default 0,
  p_payment_terms text default '',
  p_freight_cost numeric default 0,
  p_other_cost numeric default 0,
  p_note text default ''
) returns uuid
language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$
  select private.admin_record_own_vendor_quotation($1,$2,$3,$4,$5,$6,$7,$8,$9,$10)
$$;

revoke all on function public.admin_record_own_vendor_quotation(
  uuid,uuid,text,jsonb,date,integer,text,numeric,numeric,text
) from public,anon;
grant execute on function public.admin_record_own_vendor_quotation(
  uuid,uuid,text,jsonb,date,integer,text,numeric,numeric,text
) to authenticated;

comment on function public.admin_record_own_vendor_quotation(
  uuid,uuid,text,jsonb,date,integer,text,numeric,numeric,text
) is
'Records a quotation only for an invited active Own Business procurement vendor; RFQ and vendor row locks serialize submission against RFQ and vendor lifecycle transitions.';
