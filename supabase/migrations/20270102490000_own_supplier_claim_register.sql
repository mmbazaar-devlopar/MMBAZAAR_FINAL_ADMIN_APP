-- Immutable Own supplier claim register. Claims capture source evidence only;
-- debit notes, payable changes, returns and inventory movements remain separate workflows.

create table if not exists own_business.supplier_claims (
  id uuid primary key default gen_random_uuid(),
  claim_no text not null unique default (
    'SC-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,12))
  ),
  source_type text not null check (source_type in ('goods_receipt_item','supplier_invoice_item')),
  source_id uuid not null,
  source_line_id uuid not null,
  claim_type text not null check (claim_type in ('quality_rejection','invoice_variance')),
  vendor_id uuid not null references own_business.procurement_vendors(id) on delete restrict,
  vendor_name_snapshot text not null,
  purchase_order_id uuid not null references own_business.purchase_orders(id) on delete restrict,
  product_id uuid,
  product_title_snapshot text not null,
  source_reference text not null,
  reason text not null check (length(btrim(reason)) between 3 and 2000),
  evidence_snapshot jsonb not null,
  status text not null default 'submitted'
    check (status in ('submitted','acknowledged','disputed','accepted','rejected','closed')),
  supplier_reference text not null default '',
  supplier_response text not null default '',
  submitted_by uuid not null references auth.users(id),
  submitted_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(source_type,source_line_id)
);
create index if not exists own_supplier_claims_status_created_idx
  on own_business.supplier_claims(status,submitted_at desc,id desc);
create index if not exists own_supplier_claims_vendor_created_idx
  on own_business.supplier_claims(vendor_id,submitted_at desc,id desc);

create or replace function private.guard_own_supplier_claim_snapshot()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $
begin
  if tg_op='DELETE' then
    raise exception 'Supplier claims cannot be deleted' using errcode='55000';
  end if;
  if new.id is distinct from old.id
     or new.claim_no is distinct from old.claim_no
     or new.source_type is distinct from old.source_type
     or new.source_id is distinct from old.source_id
     or new.source_line_id is distinct from old.source_line_id
     or new.claim_type is distinct from old.claim_type
     or new.vendor_id is distinct from old.vendor_id
     or new.vendor_name_snapshot is distinct from old.vendor_name_snapshot
     or new.purchase_order_id is distinct from old.purchase_order_id
     or new.product_id is distinct from old.product_id
     or new.product_title_snapshot is distinct from old.product_title_snapshot
     or new.source_reference is distinct from old.source_reference
     or new.reason is distinct from old.reason
     or new.evidence_snapshot is distinct from old.evidence_snapshot
     or new.submitted_by is distinct from old.submitted_by
     or new.submitted_at is distinct from old.submitted_at then
    raise exception 'Supplier claim source and submission evidence are immutable'
      using errcode='55000';
  end if;
  return new;
end;
$;
revoke all on function private.guard_own_supplier_claim_snapshot()
from public,anon,authenticated;
drop trigger if exists own_supplier_claim_snapshot_guard
  on own_business.supplier_claims;
create trigger own_supplier_claim_snapshot_guard
before update or delete on own_business.supplier_claims
for each row execute function private.guard_own_supplier_claim_snapshot();

create table if not exists own_business.supplier_claim_events (
  id uuid primary key default gen_random_uuid(),
  claim_id uuid not null references own_business.supplier_claims(id) on delete restrict,
  event_type text not null check (event_type in (
    'claim_submitted','supplier_acknowledged','supplier_disputed',
    'supplier_accepted','supplier_rejected','claim_closed'
  )),
  previous_status text,
  next_status text not null,
  reason text not null,
  supplier_reference text not null default '',
  supplier_response text not null default '',
  actor_id uuid not null references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists own_supplier_claim_events_claim_idx
  on own_business.supplier_claim_events(claim_id,created_at desc,id desc);

alter table own_business.supplier_claims enable row level security;
alter table own_business.supplier_claim_events enable row level security;
revoke all on own_business.supplier_claims,own_business.supplier_claim_events
from public,anon,authenticated;

create or replace function private.prevent_own_supplier_claim_event_mutation()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  raise exception 'Supplier claim events are append-only' using errcode='55000';
end;
$$;
revoke all on function private.prevent_own_supplier_claim_event_mutation()
from public,anon,authenticated;
drop trigger if exists own_supplier_claim_events_immutable
  on own_business.supplier_claim_events;
create trigger own_supplier_claim_events_immutable
before update or delete on own_business.supplier_claim_events
for each row execute function private.prevent_own_supplier_claim_event_mutation();

create or replace function private.admin_create_own_supplier_claim(
  p_source_type text,p_source_line_id uuid,p_reason text
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_claim_id uuid;
  v_source_id uuid;
  v_source_reference text;
  v_vendor_id uuid;
  v_vendor_name text;
  v_purchase_order_id uuid;
  v_product_id uuid;
  v_product_title text;
  v_claim_type text;
  v_evidence jsonb;
  v_reason text:=btrim(coalesce(p_reason,''));
begin
  if not private.can_manage_products() and not private.can_manage_finance() then
    raise exception 'Procurement or Finance access required' using errcode='42501';
  end if;
  if p_source_line_id is null or length(v_reason) not between 3 and 2000 then
    raise exception 'A source line and a 3–2000 character claim reason are required' using errcode='22023';
  end if;

  -- Reopening a known source line returns its existing immutable claim instead of duplicating it.
  select id into v_claim_id
  from own_business.supplier_claims
  where source_type=p_source_type and source_line_id=p_source_line_id;
  if v_claim_id is not null then
    return v_claim_id;
  end if;

  if p_source_type='goods_receipt_item' then
    select gr.id,gr.grn_no,po.vendor_id,v.legal_name,po.id,poi.product_id,
      poi.product_title_snapshot,'quality_rejection',
      jsonb_build_object(
        'source_type','goods_receipt_item','goods_receipt_id',gr.id,'grn_number',gr.grn_no,
        'goods_receipt_item_id',gri.id,'purchase_order_id',po.id,'purchase_order_number',po.po_no,
        'warehouse_id',po.warehouse_id,'product_id',poi.product_id,'product_title',poi.product_title_snapshot,
        'received_quantity',gri.received_quantity,'accepted_quantity',gri.accepted_quantity,
        'rejected_quantity',gri.rejected_quantity,'inspection_status',gri.inspection_status,
        'inspection_note',coalesce(gri.inspection_note,''),
        'inspection_sample_size',gri.inspection_sample_size,
        'inspection_sample_basis',gri.inspection_sample_basis,
        'inspection_checklist',coalesce(gri.inspection_checklist,'[]'::jsonb),
        'inspected_at',gri.inspected_at
      )
    into v_source_id,v_source_reference,v_vendor_id,v_vendor_name,v_purchase_order_id,
      v_product_id,v_product_title,v_claim_type,v_evidence
    from own_business.goods_receipt_items gri
    join own_business.goods_receipts gr on gr.id=gri.goods_receipt_id
    join own_business.purchase_orders po on po.id=gr.purchase_order_id
    join own_business.procurement_vendors v on v.id=po.vendor_id
    join own_business.purchase_order_items poi on poi.id=gri.purchase_order_item_id
      and poi.purchase_order_id=po.id
    where gri.id=p_source_line_id and coalesce(gri.rejected_quantity,0)>0
      and gri.inspection_status<>'pending';
    if v_source_id is null then
      raise exception 'The selected GRN line has no completed rejected-quantity evidence' using errcode='55000';
    end if;
  elsif p_source_type='supplier_invoice_item' then
    select i.id,i.invoice_no,i.vendor_id,v.legal_name,po.id,
      coalesce(poi.product_id,ii.product_id),
      coalesce(poi.product_title_snapshot,ii.product_id::text),
      'invoice_variance',
      jsonb_build_object(
        'source_type','supplier_invoice_item','supplier_invoice_id',i.id,
        'invoice_number',i.invoice_no,'invoice_status',i.status,
        'invoice_line_id',ii.id,'purchase_order_id',po.id,'purchase_order_number',po.po_no,
        'warehouse_id',po.warehouse_id,'purchase_order_item_id',ii.purchase_order_item_id,
        'product_id',coalesce(poi.product_id,ii.product_id),
        'product_title',coalesce(poi.product_title_snapshot,ii.product_id::text),
        'invoice_quantity',ii.invoiced_quantity,'po_quantity',poi.ordered_quantity,
        'accepted_grn_quantity',coalesce(receipts.accepted_quantity,0),
        'received_grn_quantity',coalesce(receipts.received_quantity,0),
        'rejected_grn_quantity',coalesce(receipts.rejected_quantity,0),
        'invoice_unit_cost',ii.unit_cost,'po_unit_cost',poi.unit_cost,
        'discrepancy_code',case
          when poi.id is null then 'missing_po_link'
          when ii.product_id is distinct from poi.product_id then 'product_link_mismatch'
          when ii.invoiced_quantity>coalesce(receipts.accepted_quantity,0) then 'invoice_exceeds_accepted'
          when ii.invoiced_quantity<>poi.ordered_quantity then 'po_quantity_variance'
          when ii.unit_cost<>poi.unit_cost then 'unit_cost_variance'
          else 'matched'
        end,
        'receipt_evidence',coalesce(receipts.receipt_evidence,'[]'::jsonb)
      )
    into v_source_id,v_source_reference,v_vendor_id,v_vendor_name,v_purchase_order_id,
      v_product_id,v_product_title,v_claim_type,v_evidence
    from own_business.supplier_invoice_items ii
    join own_business.supplier_invoices i on i.id=ii.invoice_id
    join own_business.purchase_orders po on po.id=i.purchase_order_id and po.vendor_id=i.vendor_id
    join own_business.procurement_vendors v on v.id=i.vendor_id
    left join own_business.purchase_order_items poi
      on poi.id=ii.purchase_order_item_id and poi.purchase_order_id=po.id
    left join lateral (
      select coalesce(sum(gri.accepted_quantity),0)::integer as accepted_quantity,
        coalesce(sum(gri.received_quantity),0)::integer as received_quantity,
        coalesce(sum(gri.rejected_quantity),0)::integer as rejected_quantity,
        coalesce(jsonb_agg(jsonb_build_object(
          'goods_receipt_id',gr.id,'grn_number',gr.grn_no,
          'goods_receipt_item_id',gri.id,'received_quantity',gri.received_quantity,
          'accepted_quantity',gri.accepted_quantity,'rejected_quantity',gri.rejected_quantity,
          'inspection_status',gri.inspection_status
        ) order by gr.created_at,gri.id),'[]'::jsonb) as receipt_evidence
      from own_business.goods_receipt_items gri
      join own_business.goods_receipts gr on gr.id=gri.goods_receipt_id
      where gri.purchase_order_item_id=ii.purchase_order_item_id
        and gr.purchase_order_id=po.id
        and gr.status in ('accepted','partially_accepted','rejected')
    ) receipts on true
    where ii.id=p_source_line_id
      and (
        poi.id is null
        or ii.product_id is distinct from poi.product_id
        or ii.invoiced_quantity is distinct from poi.ordered_quantity
        or ii.invoiced_quantity is distinct from coalesce(receipts.accepted_quantity,0)
        or ii.unit_cost is distinct from poi.unit_cost
      );
    if v_source_id is null then
      raise exception 'The selected invoice line has no current three-way-match variance evidence' using errcode='55000';
    end if;
  else
    raise exception 'Unsupported supplier claim source type' using errcode='22023';
  end if;

  insert into own_business.supplier_claims(
    source_type,source_id,source_line_id,claim_type,vendor_id,vendor_name_snapshot,
    purchase_order_id,product_id,product_title_snapshot,source_reference,reason,
    evidence_snapshot,status,submitted_by
  ) values (
    p_source_type,v_source_id,p_source_line_id,v_claim_type,v_vendor_id,v_vendor_name,
    v_purchase_order_id,v_product_id,v_product_title,v_source_reference,v_reason,
    v_evidence,'submitted',auth.uid()
  ) returning id into v_claim_id;

  insert into own_business.supplier_claim_events(
    claim_id,event_type,previous_status,next_status,reason,actor_id
  ) values (v_claim_id,'claim_submitted',null,'submitted',v_reason,auth.uid());

  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_claim',v_claim_id,'claim_submitted',auth.uid(),
    jsonb_build_object('source_type',p_source_type,'source_id',v_source_id,
      'source_line_id',p_source_line_id,'claim_type',v_claim_type));
  return v_claim_id;
end;
$$;

create or replace function private.admin_transition_own_supplier_claim(
  p_claim_id uuid,p_target_status text,p_supplier_reference text,
  p_supplier_response text,p_reason text,p_expected_updated_at timestamptz
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_claim own_business.supplier_claims%rowtype;
  v_target text:=lower(btrim(coalesce(p_target_status,'')));
  v_reference text:=btrim(coalesce(p_supplier_reference,''));
  v_response text:=btrim(coalesce(p_supplier_response,''));
  v_reason text:=btrim(coalesce(p_reason,''));
  v_event_id uuid;
  v_event_type text;
begin
  if not private.can_manage_products() and not private.can_manage_finance() then
    raise exception 'Procurement or Finance access required' using errcode='42501';
  end if;
  if p_claim_id is null or p_expected_updated_at is null
     or length(v_reason) not between 3 and 2000 or length(v_reference)>200
     or length(v_response)>2000 then
    raise exception 'Invalid supplier claim transition payload' using errcode='22023';
  end if;
  if v_target not in ('acknowledged','disputed','accepted','rejected','closed') then
    raise exception 'Unsupported supplier claim target status' using errcode='22023';
  end if;

  select * into v_claim from own_business.supplier_claims
  where id=p_claim_id for update;
  if not found then raise exception 'Supplier claim not found' using errcode='P0002'; end if;
  if v_claim.updated_at is distinct from p_expected_updated_at then
    raise exception 'Supplier claim changed since it was loaded. Refresh and retry.'
      using errcode='40001';
  end if;
  if not (
    (v_claim.status='submitted' and v_target in ('acknowledged','disputed','accepted','rejected'))
    or (v_claim.status='acknowledged' and v_target in ('disputed','accepted','rejected'))
    or (v_claim.status='disputed' and v_target in ('accepted','rejected'))
    or (v_claim.status in ('accepted','rejected') and v_target='closed')
  ) then
    raise exception 'Supplier claim status transition is not allowed' using errcode='55000';
  end if;
  if v_target<>'closed' and length(v_response) not between 3 and 2000 then
    raise exception 'Supplier response evidence of 3–2000 characters is required' using errcode='22023';
  end if;

  v_event_type:=case v_target
    when 'acknowledged' then 'supplier_acknowledged'
    when 'disputed' then 'supplier_disputed'
    when 'accepted' then 'supplier_accepted'
    when 'rejected' then 'supplier_rejected'
    else 'claim_closed'
  end;
  insert into own_business.supplier_claim_events(
    claim_id,event_type,previous_status,next_status,reason,
    supplier_reference,supplier_response,actor_id
  ) values (
    p_claim_id,v_event_type,v_claim.status,v_target,v_reason,
    v_reference,v_response,auth.uid()
  ) returning id into v_event_id;

  update own_business.supplier_claims set
    status=v_target,
    supplier_reference=case when v_target='closed' then supplier_reference else v_reference end,
    supplier_response=case when v_target='closed' then supplier_response else v_response end,
    updated_at=now()
  where id=p_claim_id;

  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_claim',p_claim_id,v_event_type,auth.uid(),
    jsonb_build_object('event_id',v_event_id,'previous_status',v_claim.status,
      'next_status',v_target,'supplier_reference',v_reference,'reason',v_reason));
  return v_event_id;
end;
$$;

create or replace function private.admin_get_own_supplier_claims(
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
    raise exception 'Invalid supplier claim page request' using errcode='22023';
  end if;
  with page as materialized (
    select c.*,
      (select jsonb_build_object(
        'event_type',e.event_type,'reason',e.reason,
        'supplier_reference',e.supplier_reference,'supplier_response',e.supplier_response,
        'created_at',e.created_at
      ) from own_business.supplier_claim_events e
        where e.claim_id=c.id order by e.created_at desc,e.id desc limit 1) as latest_event
    from own_business.supplier_claims c
    order by c.submitted_at desc,c.id desc
    offset p_offset limit least(p_limit,100)
  )
  select coalesce(jsonb_agg(to_jsonb(page) order by page.submitted_at desc,page.id desc),'[]'::jsonb),
    (select count(*)::integer from own_business.supplier_claims),
    (select count(*)::integer from page)
  into v_items,v_total,v_returned from page;
  return jsonb_build_object('items',coalesce(v_items,'[]'::jsonb),
    'total_count',coalesce(v_total,0),'has_more',coalesce(p_offset,0)+coalesce(v_returned,0)<coalesce(v_total,0),
    'next_offset',coalesce(p_offset,0)+coalesce(v_returned,0));
end;
$$;

create or replace function private.admin_get_own_supplier_claim_detail(p_claim_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() and not private.can_manage_finance() then
    raise exception 'Procurement or Finance access required' using errcode='42501';
  end if;
  select to_jsonb(c)||jsonb_build_object(
    'events',coalesce((
      select jsonb_agg(to_jsonb(e) order by e.created_at asc,e.id asc)
      from (
        select * from own_business.supplier_claim_events
        where claim_id=c.id order by created_at desc,id desc limit 50
      ) e
    ),'[]'::jsonb),
    'events_has_more',(select count(*)>50 from own_business.supplier_claim_events e where e.claim_id=c.id)
  ) into v_result
  from own_business.supplier_claims c where c.id=p_claim_id;
  if v_result is null then raise exception 'Supplier claim not found' using errcode='P0002'; end if;
  return v_result;
end;
$$;

revoke all on function private.admin_create_own_supplier_claim(text,uuid,text),
  private.admin_transition_own_supplier_claim(uuid,text,text,text,text,timestamptz),
  private.admin_get_own_supplier_claims(integer,integer),
  private.admin_get_own_supplier_claim_detail(uuid)
from public,anon,authenticated;
grant execute on function private.admin_create_own_supplier_claim(text,uuid,text),
  private.admin_transition_own_supplier_claim(uuid,text,text,text,text,timestamptz),
  private.admin_get_own_supplier_claims(integer,integer),
  private.admin_get_own_supplier_claim_detail(uuid)
to authenticated;

create or replace function public.admin_create_own_supplier_claim(
  p_source_type text,p_source_line_id uuid,p_reason text
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_own_supplier_claim($1,$2,$3) $$;
create or replace function public.admin_transition_own_supplier_claim(
  p_claim_id uuid,p_target_status text,p_supplier_reference text,
  p_supplier_response text,p_reason text,p_expected_updated_at timestamptz
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_transition_own_supplier_claim($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_get_own_supplier_claims(
  p_offset integer default 0,p_limit integer default 50
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_supplier_claims($1,$2) $$;
create or replace function public.admin_get_own_supplier_claim_detail(p_claim_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_supplier_claim_detail($1) $$;

revoke all on function public.admin_create_own_supplier_claim(text,uuid,text),
  public.admin_transition_own_supplier_claim(uuid,text,text,text,text,timestamptz),
  public.admin_get_own_supplier_claims(integer,integer),
  public.admin_get_own_supplier_claim_detail(uuid)
from public,anon;
grant execute on function public.admin_create_own_supplier_claim(text,uuid,text),
  public.admin_transition_own_supplier_claim(uuid,text,text,text,text,timestamptz),
  public.admin_get_own_supplier_claims(integer,integer),
  public.admin_get_own_supplier_claim_detail(uuid)
to authenticated;

comment on table own_business.supplier_claims is
'Own supplier claim register. Each claim references one exact GRN item or supplier invoice item and stores an immutable source evidence snapshot; it never posts debit notes, payable changes or stock movements.';
comment on table own_business.supplier_claim_events is
'Append-only supplier claim submission, supplier response and closure history. Supplier responses are manually captured by authorized Own staff.';
