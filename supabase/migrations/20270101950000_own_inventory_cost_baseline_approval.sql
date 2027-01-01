-- Own Business opening inventory valuation and landed-cost approval.
-- This workflow records a Finance-approved cost baseline; it never changes stock or existing purchase/adjustment ledgers.
create table if not exists own_business.inventory_cost_baselines (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null,
  product_id text not null references own_business.products(id) on delete restrict,
  quantity_snapshot bigint not null check (quantity_snapshot > 0),
  quantity_snapshot_at timestamptz not null default now(),
  valuation_date date not null,
  direct_acquisition_total numeric(18,2) not null check (direct_acquisition_total >= 0),
  freight_total numeric(18,2) not null default 0 check (freight_total >= 0),
  duty_total numeric(18,2) not null default 0 check (duty_total >= 0),
  handling_total numeric(18,2) not null default 0 check (handling_total >= 0),
  total_value numeric(18,2) not null check (total_value > 0),
  unit_cost numeric(18,4) not null check (unit_cost > 0),
  source_type text not null check (source_type in ('physical_count','purchase_invoice','opening_statement','other')),
  source_reference text not null,
  evidence_reference text not null,
  reason text not null,
  status text not null default 'draft'
    check (status in ('draft','submitted','approved','rejected','superseded')),
  created_by uuid not null references auth.users(id),
  submitted_by uuid references auth.users(id),
  reviewed_by uuid references auth.users(id),
  reviewed_quantity bigint,
  reviewed_total_value numeric(18,2),
  review_reason text not null default '',
  submitted_at timestamptz,
  reviewed_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(created_by,request_id),
  check (length(btrim(source_reference)) between 1 and 200),
  check (length(btrim(evidence_reference)) between 1 and 500),
  check (length(btrim(reason)) between 10 and 2000)
);
create index if not exists own_inventory_cost_baselines_product_idx
  on own_business.inventory_cost_baselines(product_id,status,reviewed_at desc);
create index if not exists own_inventory_cost_baselines_queue_idx
  on own_business.inventory_cost_baselines(status,created_at desc);
create unique index if not exists own_inventory_cost_baselines_one_approved_idx
  on own_business.inventory_cost_baselines(product_id) where status='approved';

create table if not exists own_business.inventory_cost_baseline_events (
  id uuid primary key default gen_random_uuid(),
  baseline_id uuid not null references own_business.inventory_cost_baselines(id) on delete restrict,
  event_type text not null check (event_type in ('created','submitted','approved','rejected','superseded')),
  actor_id uuid references auth.users(id),
  reason text not null default '',
  before_status text not null default '',
  after_status text not null default '',
  quantity_snapshot bigint not null,
  total_value numeric(18,2) not null,
  occurred_at timestamptz not null default now()
);
create index if not exists own_inventory_cost_baseline_events_idx
  on own_business.inventory_cost_baseline_events(baseline_id,occurred_at desc);

alter table own_business.inventory_cost_baselines enable row level security;
alter table own_business.inventory_cost_baseline_events enable row level security;
revoke all on own_business.inventory_cost_baselines,own_business.inventory_cost_baseline_events
  from public,anon,authenticated;

create or replace function private.admin_create_own_inventory_cost_baseline(
  p_request_id uuid,p_product_id text,p_quantity_snapshot bigint,p_valuation_date date,
  p_direct_acquisition_total numeric,p_freight_total numeric,p_duty_total numeric,
  p_handling_total numeric,p_source_type text,p_source_reference text,
  p_evidence_reference text,p_reason text
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_existing uuid;
  v_id uuid:=gen_random_uuid();
  v_stock bigint;
  v_total numeric(18,2);
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_request_id is null or nullif(btrim(p_product_id),'') is null or p_quantity_snapshot<=0
     or p_valuation_date is null then raise exception 'Product, positive quantity and valuation date are required' using errcode='22023'; end if;
  if p_direct_acquisition_total is null or p_freight_total is null or p_duty_total is null or p_handling_total is null
     or least(p_direct_acquisition_total,p_freight_total,p_duty_total,p_handling_total)<0 then
    raise exception 'Cost components cannot be negative or null' using errcode='22023';
  end if;
  if p_source_type not in ('physical_count','purchase_invoice','opening_statement','other')
     or nullif(btrim(p_source_reference),'') is null or length(p_source_reference)>200
     or nullif(btrim(p_evidence_reference),'') is null or length(p_evidence_reference)>500
     or length(btrim(coalesce(p_reason,'')))<10 or length(p_reason)>2000 then
    raise exception 'Valid source, evidence reference and reason are required' using errcode='22023';
  end if;
  select id into v_existing from own_business.inventory_cost_baselines
    where created_by=auth.uid() and request_id=p_request_id;
  if v_existing is not null then return v_existing; end if;

  select coalesce(stock,0)::bigint into v_stock
    from own_business.products where id=p_product_id for update;
  if not found then raise exception 'Own Business product not found' using errcode='P0002'; end if;
  if v_stock<>p_quantity_snapshot then
    raise exception 'Quantity snapshot must match current Own stock; refresh the count before saving' using errcode='40001';
  end if;

  v_total:=round(p_direct_acquisition_total+p_freight_total+p_duty_total+p_handling_total,2);
  if v_total<=0 or v_total>9999999999999999.99 then
    raise exception 'Total inventory value must be positive and within the supported amount range' using errcode='22003';
  end if;
  insert into own_business.inventory_cost_baselines(
    id,request_id,product_id,quantity_snapshot,valuation_date,direct_acquisition_total,
    freight_total,duty_total,handling_total,total_value,unit_cost,source_type,
    source_reference,evidence_reference,reason,created_by
  ) values(
    v_id,p_request_id,p_product_id,p_quantity_snapshot,p_valuation_date,
    round(p_direct_acquisition_total,2),round(p_freight_total,2),round(p_duty_total,2),
    round(p_handling_total,2),v_total,round(v_total/p_quantity_snapshot,4),
    p_source_type,btrim(p_source_reference),btrim(p_evidence_reference),btrim(p_reason),auth.uid()
  );
  insert into own_business.inventory_cost_baseline_events(
    baseline_id,event_type,actor_id,reason,before_status,after_status,quantity_snapshot,total_value
  ) values(v_id,'created',auth.uid(),btrim(p_reason),'','draft',p_quantity_snapshot,v_total);
  return v_id;
end;
$$;

create or replace function private.admin_submit_own_inventory_cost_baseline(
  p_baseline_id uuid,p_reason text
) returns void
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_row own_business.inventory_cost_baselines%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if length(btrim(coalesce(p_reason,'')))<10 or length(p_reason)>2000 then
    raise exception 'Submission reason must contain at least 10 characters' using errcode='22023';
  end if;
  select * into v_row from own_business.inventory_cost_baselines where id=p_baseline_id for update;
  if not found then raise exception 'Cost baseline not found' using errcode='P0002'; end if;
  if v_row.status='submitted' and v_row.submitted_by=auth.uid() then return; end if;
  if v_row.status<>'draft' or v_row.created_by<>auth.uid() then
    raise exception 'Only the draft creator can submit this draft' using errcode='55000';
  end if;
  update own_business.inventory_cost_baselines set status='submitted',
    submitted_by=auth.uid(),submitted_at=now(),reason=left(btrim(p_reason),2000),updated_at=now()
    where id=p_baseline_id;
  insert into own_business.inventory_cost_baseline_events(
    baseline_id,event_type,actor_id,reason,before_status,after_status,quantity_snapshot,total_value
  ) values(p_baseline_id,'submitted',auth.uid(),btrim(p_reason),'draft','submitted',
    v_row.quantity_snapshot,v_row.total_value);
end;
$$;

create or replace function private.admin_review_own_inventory_cost_baseline(
  p_baseline_id uuid,p_decision text,p_confirmed_quantity bigint,p_confirmed_total_value numeric,p_reason text
) returns void
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_row own_business.inventory_cost_baselines%rowtype;
  v_stock bigint;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_decision not in ('approved','rejected') or p_confirmed_quantity is null
     or p_confirmed_total_value is null or length(btrim(coalesce(p_reason,'')))<10
     or length(p_reason)>2000 then
    raise exception 'A valid decision and review reason are required' using errcode='22023';
  end if;
  select * into v_row from own_business.inventory_cost_baselines where id=p_baseline_id for update;
  if not found then raise exception 'Cost baseline not found' using errcode='P0002'; end if;
  if v_row.status in ('approved','rejected') and v_row.reviewed_by=auth.uid()
     and v_row.status=p_decision then return; end if;
  if v_row.status<>'submitted' then raise exception 'Only submitted baselines can be reviewed' using errcode='55000'; end if;
  if p_confirmed_quantity<>v_row.quantity_snapshot or round(p_confirmed_total_value,2)<>v_row.total_value then
    raise exception 'Independent quantity and total-value reconciliation must exactly match the submitted baseline' using errcode='22023';
  end if;
  if v_row.created_by=auth.uid() or v_row.submitted_by=auth.uid() then
    raise exception 'Independent maker-checker review is required' using errcode='42501';
  end if;

  if p_decision='approved' then
    select coalesce(stock,0)::bigint into v_stock
      from own_business.products where id=v_row.product_id for update;
    if not found or v_stock<>v_row.quantity_snapshot
     or exists(select 1 from own_business.inventory_purchases ip
       where ip.product_id=v_row.product_id and ip.created_at>v_row.quantity_snapshot_at)
     or exists(select 1 from own_business.inventory_adjustments ia
       where ia.product_id=v_row.product_id and ia.created_at>v_row.quantity_snapshot_at) then
      raise exception 'Own stock or cost movement changed after the captured snapshot; reject and create a fresh baseline' using errcode='40001';
    end if;
    with superseded as (
      update own_business.inventory_cost_baselines set status='superseded',updated_at=now()
      where product_id=v_row.product_id and status='approved'
      returning id,quantity_snapshot,total_value
    )
    insert into own_business.inventory_cost_baseline_events(
      baseline_id,event_type,actor_id,reason,before_status,after_status,quantity_snapshot,total_value
    )
    select id,'superseded',auth.uid(),'Replaced by approved baseline '||p_baseline_id::text,
      'approved','superseded',quantity_snapshot,total_value
    from superseded;
  end if;

  update own_business.inventory_cost_baselines set status=p_decision,
    reviewed_by=auth.uid(),reviewed_quantity=p_confirmed_quantity,
    reviewed_total_value=round(p_confirmed_total_value,2),
    reviewed_at=now(),review_reason=btrim(p_reason),updated_at=now()
    where id=p_baseline_id;
  insert into own_business.inventory_cost_baseline_events(
    baseline_id,event_type,actor_id,reason,before_status,after_status,quantity_snapshot,total_value
  ) values(p_baseline_id,p_decision,auth.uid(),btrim(p_reason),'submitted',p_decision,
    v_row.quantity_snapshot,v_row.total_value);
end;
$$;

create or replace function private.admin_get_own_inventory_cost_baselines(
  p_status text default 'all',p_limit integer default 100
) returns jsonb
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_status not in ('all','draft','submitted','approved','rejected','superseded')
     or p_limit not between 1 and 100 then raise exception 'Invalid baseline filter or page size' using errcode='22023'; end if;
  select coalesce(jsonb_agg(item order by created_at desc),'[]'::jsonb) into v_result
  from (
    select b.created_at,jsonb_build_object(
      'id',b.id,'request_id',b.request_id,'product_id',b.product_id,'product_title',p.title,
      'quantity_snapshot',b.quantity_snapshot,'quantity_snapshot_at',b.quantity_snapshot_at,'valuation_date',b.valuation_date,
      'direct_acquisition_total',b.direct_acquisition_total,'freight_total',b.freight_total,
      'duty_total',b.duty_total,'handling_total',b.handling_total,'total_value',b.total_value,
      'unit_cost',b.unit_cost,'source_type',b.source_type,'source_reference',b.source_reference,
      'evidence_reference',b.evidence_reference,'reason',b.reason,'status',b.status,
      'created_by',b.created_by,'submitted_by',b.submitted_by,'reviewed_by',b.reviewed_by,
      'reviewed_quantity',b.reviewed_quantity,'reviewed_total_value',b.reviewed_total_value,
      'review_reason',b.review_reason,'submitted_at',b.submitted_at,'reviewed_at',b.reviewed_at,
      'created_at',b.created_at,
      'events',coalesce((select jsonb_agg(jsonb_build_object(
        'id',e.id,'event_type',e.event_type,'actor_id',e.actor_id,'reason',e.reason,
        'before_status',e.before_status,'after_status',e.after_status,
        'quantity_snapshot',e.quantity_snapshot,'total_value',e.total_value,'occurred_at',e.occurred_at
      ) order by e.occurred_at desc) from own_business.inventory_cost_baseline_events e
        where e.baseline_id=b.id),'[]'::jsonb)
    ) item
    from own_business.inventory_cost_baselines b
    join own_business.products p on p.id=b.product_id
    where p_status='all' or b.status=p_status
    order by b.created_at desc limit p_limit
  ) q;
  return v_result;
end;
$$;

revoke all on function private.admin_create_own_inventory_cost_baseline(uuid,text,bigint,date,numeric,numeric,numeric,numeric,text,text,text,text) from public,anon,authenticated;
revoke all on function private.admin_submit_own_inventory_cost_baseline(uuid,text) from public,anon,authenticated;
revoke all on function private.admin_review_own_inventory_cost_baseline(uuid,text,bigint,numeric,text) from public,anon,authenticated;
revoke all on function private.admin_get_own_inventory_cost_baselines(text,integer) from public,anon,authenticated;
grant execute on function private.admin_create_own_inventory_cost_baseline(uuid,text,bigint,date,numeric,numeric,numeric,numeric,text,text,text,text) to authenticated;
grant execute on function private.admin_submit_own_inventory_cost_baseline(uuid,text) to authenticated;
grant execute on function private.admin_review_own_inventory_cost_baseline(uuid,text,bigint,numeric,text) to authenticated;
grant execute on function private.admin_get_own_inventory_cost_baselines(text,integer) to authenticated;

create or replace function public.admin_create_own_inventory_cost_baseline(
  p_request_id uuid,p_product_id text,p_quantity_snapshot bigint,p_valuation_date date,
  p_direct_acquisition_total numeric,p_freight_total numeric,p_duty_total numeric,
  p_handling_total numeric,p_source_type text,p_source_reference text,
  p_evidence_reference text,p_reason text
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_create_own_inventory_cost_baseline($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12) $$;
create or replace function public.admin_submit_own_inventory_cost_baseline(p_baseline_id uuid,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_submit_own_inventory_cost_baseline($1,$2) $$;
create or replace function public.admin_review_own_inventory_cost_baseline(
  p_baseline_id uuid,p_decision text,p_confirmed_quantity bigint,p_confirmed_total_value numeric,p_reason text
) returns void language sql security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $ select private.admin_review_own_inventory_cost_baseline($1,$2,$3,$4,$5) $;
create or replace function public.admin_get_own_inventory_cost_baselines(p_status text default 'all',p_limit integer default 100)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_inventory_cost_baselines($1,$2) $$;

revoke all on function public.admin_create_own_inventory_cost_baseline(uuid,text,bigint,date,numeric,numeric,numeric,numeric,text,text,text,text) from public,anon;
revoke all on function public.admin_submit_own_inventory_cost_baseline(uuid,text) from public,anon;
revoke all on function public.admin_review_own_inventory_cost_baseline(uuid,text,bigint,numeric,text) from public,anon;
revoke all on function public.admin_get_own_inventory_cost_baselines(text,integer) from public,anon;
grant execute on function public.admin_create_own_inventory_cost_baseline(uuid,text,bigint,date,numeric,numeric,numeric,numeric,text,text,text,text) to authenticated;
grant execute on function public.admin_submit_own_inventory_cost_baseline(uuid,text) to authenticated;
grant execute on function public.admin_review_own_inventory_cost_baseline(uuid,text,bigint,numeric,text) to authenticated;
grant execute on function public.admin_get_own_inventory_cost_baselines(text,integer) to authenticated;

-- A baseline remains usable for margin only while it still matches current stock and no later stock-cost movement exists.
create or replace function private.admin_get_own_product_cost_evidence(p_product_ids text[])
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_products() then
    raise exception 'Own product cost evidence permission required' using errcode='42501';
  end if;
  if p_product_ids is null or cardinality(p_product_ids) not between 1 and 100
    or cardinality(p_product_ids)<>(select count(distinct ids.product_id) from unnest(p_product_ids) as ids(product_id))
    or exists(select 1 from unnest(p_product_ids) as ids(product_id) where nullif(btrim(ids.product_id),'') is null) then
    raise exception 'One to one hundred unique Own product IDs are required' using errcode='22023';
  end if;

  select jsonb_build_object(
    'items',coalesce(jsonb_agg(jsonb_build_object(
      'product_id',p.id,'product_title',p.title,'is_active',p.is_active,
      'current_stock',coalesce(p.stock,0),'selling_price',p.price,
      'legacy_purchase_price_reference',coalesce(p.purchase_price,0),
      'purchase_count',coalesce(pe.purchase_count,0),'purchased_quantity',coalesce(pe.purchased_quantity,0),
      'purchase_cost_total',coalesce(pe.purchase_cost_total,0),
      'ledger_weighted_purchase_unit_cost',pe.ledger_weighted_purchase_unit_cost,
      'grn_linked_purchase_count',coalesce(pe.grn_linked_purchase_count,0),
      'unlinked_purchase_count',coalesce(pe.unlinked_purchase_count,0),
      'adjustment_count',coalesce(a.adjustment_count,0),'latest_adjustment_at',a.latest_adjustment_at,
      'baseline_id',baseline.id,'baseline_valuation_date',baseline.valuation_date,
      'baseline_quantity_snapshot',baseline.quantity_snapshot,
      'baseline_direct_acquisition_total',baseline.direct_acquisition_total,
      'baseline_freight_total',baseline.freight_total,'baseline_duty_total',baseline.duty_total,
      'baseline_handling_total',baseline.handling_total,'baseline_total_value',baseline.total_value,
      'baseline_approved_at',baseline.reviewed_at,
      'opening_balance_verified',coalesce(eligible.is_current,false),
      'cost_status',case when baseline.id is null then 'unverified_opening_balance'
        when coalesce(eligible.is_current,false) then 'verified_opening_balance'
        else 'stale_after_inventory_movement' end,
      'landed_cost_status',case when baseline.id is null then 'not_available_no_approved_baseline'
        when coalesce(eligible.is_current,false) then 'verified_components'
        else 'stale_after_inventory_movement' end,
      'verified_unit_cost',case when coalesce(eligible.is_current,false) then baseline.unit_cost else null end,
      'margin_eligible',coalesce(eligible.is_current,false)
    ) order by p.title,p.id),'[]'::jsonb),
    'source','own_business.inventory_cost_baselines + own_business.inventory_purchases + own_business.inventory_adjustments + own_business.products',
    'policy','Only an independently approved baseline matching current stock with no subsequent purchase or adjustment movement is margin-eligible.'
  ) into v_result
  from own_business.products p
  left join lateral (
    select count(*)::integer purchase_count,coalesce(sum(ip.quantity),0)::bigint purchased_quantity,
      coalesce(sum(ip.total_cost),0)::numeric(16,2) purchase_cost_total,
      case when coalesce(sum(ip.quantity),0)>0 then round(sum(ip.total_cost)/sum(ip.quantity),2) else null end ledger_weighted_purchase_unit_cost,
      count(*) filter(where ip.source_receipt_item_id is not null)::integer grn_linked_purchase_count,
      count(*) filter(where ip.source_receipt_item_id is null)::integer unlinked_purchase_count
    from own_business.inventory_purchases ip where ip.product_id=p.id
  ) pe on true
  left join lateral (
    select count(*)::integer adjustment_count,max(ia.created_at) latest_adjustment_at
    from own_business.inventory_adjustments ia where ia.product_id=p.id
  ) a on true
  left join lateral (
    select b.* from own_business.inventory_cost_baselines b
    where b.product_id=p.id and b.status='approved'
    order by b.reviewed_at desc limit 1
  ) baseline on true
  left join lateral (
    select (baseline.id is not null
      and baseline.quantity_snapshot=coalesce(p.stock,0)::bigint
      and not exists(select 1 from own_business.inventory_purchases ip
        where ip.product_id=p.id and ip.created_at>baseline.quantity_snapshot_at)
      and not exists(select 1 from own_business.inventory_adjustments ia
        where ia.product_id=p.id and ia.created_at>baseline.quantity_snapshot_at)
    ) as is_current
  ) eligible on true
  where p.id=any(p_product_ids);
  if jsonb_array_length(v_result->'items')<>cardinality(p_product_ids) then
    raise exception 'One or more product IDs are not in Own Business' using errcode='P0002';
  end if;
  return v_result;
end;
$$;
