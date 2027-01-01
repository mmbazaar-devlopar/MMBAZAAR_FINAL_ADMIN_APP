-- Cursor pagination for immutable, audit-backed Own requisition decision/conversion history.
create or replace function private.admin_get_own_purchase_requisition_timeline_page(
  p_requisition_id uuid,
  p_before_occurred_at timestamptz default null,
  p_before_event_id text default null,
  p_limit integer default 30
) returns jsonb
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_items jsonb;
  v_has_more boolean;
  v_next_occurred_at timestamptz;
  v_next_event_id text;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;
  if p_requisition_id is null or p_limit not between 1 and 100
     or ((p_before_occurred_at is null) <> (p_before_event_id is null))
     or (p_before_event_id is not null and length(p_before_event_id)>160) then
    raise exception 'Invalid requisition timeline page request' using errcode='22023';
  end if;
  if not exists(select 1 from own_business.purchase_requisitions r where r.id=p_requisition_id) then
    raise exception 'Purchase requisition not found' using errcode='P0002';
  end if;

  with all_events as (
    select
      'audit:'||a.id::text as event_id,
      a.action as event_type,
      a.actor_id,
      a.created_at as occurred_at,
      coalesce(a.details->>'note','') as note,
      null::uuid as reference_id,
      ''::text as reference_number
    from own_business.procurement_audit a
    where a.entity_type='requisition'
      and a.entity_id=p_requisition_id
      and a.action in ('submitted','approved','rejected')

    union all

    select
      'rfq-audit:'||a.id::text,
      'rfq_created'::text,
      a.actor_id,
      a.created_at,
      coalesce(a.details->>'notes',''),
      q.id,
      q.rfq_no
    from own_business.procurement_audit a
    join own_business.purchase_rfqs q on q.id=a.entity_id
    where a.entity_type='rfq'
      and a.action='created'
      and a.details->>'requisition_id'=p_requisition_id::text

    union all

    select
      'po-audit:'||a.id::text,
      'purchase_order_issued'::text,
      a.actor_id,
      a.created_at,
      coalesce(p.notes,''),
      p.id,
      p.po_no
    from own_business.procurement_audit a
    join own_business.purchase_orders p on p.id=a.entity_id
    where a.entity_type='purchase_order'
      and a.action='issued'
      and p.requisition_id=p_requisition_id
  ), page_rows as (
    select e.*
    from all_events e
    where p_before_occurred_at is null
       or (e.occurred_at,e.event_id)<(p_before_occurred_at,p_before_event_id)
    order by e.occurred_at desc,e.event_id desc
    limit p_limit+1
  ), numbered as (
    select page_rows.*,row_number() over(order by occurred_at desc,event_id desc) as rn
    from page_rows
  )
  select
    coalesce(jsonb_agg(jsonb_build_object(
      'event_id',n.event_id,'event_type',n.event_type,'actor_id',n.actor_id,
      'occurred_at',n.occurred_at,'note',n.note,'reference_id',n.reference_id,
      'reference_number',n.reference_number
    ) order by n.occurred_at desc,n.event_id desc) filter(where n.rn<=p_limit),'[]'::jsonb),
    coalesce(bool_or(n.rn>p_limit),false)
  into v_items,v_has_more
  from numbered n;

  if jsonb_array_length(v_items)>0 then
    select (item->>'occurred_at')::timestamptz,item->>'event_id'
      into v_next_occurred_at,v_next_event_id
    from jsonb_array_elements(v_items) with ordinality as x(item,ord)
    order by ord desc limit 1;
  end if;

  return jsonb_build_object(
    'items',v_items,'has_more',v_has_more,
    'next_occurred_at',case when v_has_more then v_next_occurred_at end,
    'next_event_id',case when v_has_more then v_next_event_id end
  );
end;
$$;

revoke all on function private.admin_get_own_purchase_requisition_timeline_page(uuid,timestamptz,text,integer)
  from public,anon,authenticated;
grant execute on function private.admin_get_own_purchase_requisition_timeline_page(uuid,timestamptz,text,integer)
  to authenticated;

create or replace function public.admin_get_own_purchase_requisition_timeline_page(
  p_requisition_id uuid,
  p_before_occurred_at timestamptz default null,
  p_before_event_id text default null,
  p_limit integer default 30
) returns jsonb
language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_purchase_requisition_timeline_page($1,$2,$3,$4) $$;

revoke all on function public.admin_get_own_purchase_requisition_timeline_page(uuid,timestamptz,text,integer)
  from public,anon;
grant execute on function public.admin_get_own_purchase_requisition_timeline_page(uuid,timestamptz,text,integer)
  to authenticated;

comment on function public.admin_get_own_purchase_requisition_timeline_page(uuid,timestamptz,text,integer) is
'Product-management-authorized keyset pagination over persisted Own requisition submission, decision, RFQ creation, and PO issuance audit evidence, ordered by occurred_at/event_id descending. Read-only; does not synthesize or mutate history.';
