-- Permit partial return intake only for item quantities mapped to returned packages.
create or replace function private.admin_create_own_customer_return(
  p_order_id text,
  p_request_id uuid,
  p_reason text,
  p_evidence_reference text,
  p_items jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_reason text := btrim(coalesce(p_reason, ''));
  v_evidence text := btrim(coalesce(p_evidence_reference, ''));
  v_items jsonb;
  v_fingerprint text;
  v_existing own_business.customer_returns%rowtype;
  v_return_id uuid;
  v_item record;
  v_order_item own_business.order_items%rowtype;
  v_previously_returned integer;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null or p_request_id is null
     or v_reason = '' or char_length(v_reason) > 2000
     or char_length(v_evidence) > 500
     or p_items is null or jsonb_typeof(p_items) <> 'array'
     or jsonb_array_length(p_items) not between 1 and 100 then
    raise exception 'Invalid Own customer return request' using errcode = '22023';
  end if;
  if exists (
    select 1 from jsonb_array_elements(p_items) item
    where jsonb_typeof(item) <> 'object'
       or nullif(btrim(item->>'order_item_id'), '') is null
       or coalesce(item->>'returned_quantity', '') !~ '^[1-9][0-9]{0,3}$'
  ) then
    raise exception 'Each return line requires order item and returned quantity'
      using errcode = '22023';
  end if;
  if (select count(*) from jsonb_array_elements(p_items))
     <> (select count(distinct item->>'order_item_id') from jsonb_array_elements(p_items) item) then
    raise exception 'Duplicate return item lines are not allowed' using errcode = '22023';
  end if;

  select jsonb_agg(jsonb_build_object(
    'order_item_id', btrim(item->>'order_item_id'),
    'returned_quantity', (item->>'returned_quantity')::integer
  ) order by item->>'order_item_id')
  into v_items from jsonb_array_elements(p_items) item;
  v_fingerprint := md5(jsonb_build_object(
    'order_id', p_order_id, 'reason', v_reason,
    'evidence_reference', v_evidence, 'items', v_items
  )::text);

  perform 1 from own_business.orders o
  join own_business.order_lifecycle l on l.order_id = o.id
  where o.id = p_order_id and l.current_status in ('dispatched','partially_delivered','delivered','returned_to_origin')
  for update of o, l;
  if not found or not exists (
    select 1 from own_business.order_shipments s
    where s.order_id = p_order_id and s.status in ('dispatched','partially_delivered','delivered','returned_to_origin')
      and (s.status = 'delivered' and s.delivery_proof_reference <> '' or
        s.status in ('dispatched','partially_delivered','returned_to_origin') and exists(
          select 1 from own_business.order_shipment_packages p
          where p.shipment_id=s.id and p.status='returned_to_origin'
        ))
  ) then
    raise exception 'Customer return intake requires a delivered Own order with POD'
      using errcode = '22023';
  end if;

  select * into v_existing
  from own_business.customer_returns
  where created_by = auth.uid() and request_id = p_request_id;
  if found then
    if v_existing.request_fingerprint <> v_fingerprint or v_existing.order_id <> p_order_id then
      raise exception 'Return request ID was reused with different details'
        using errcode = '23505';
    end if;
    return private.admin_get_own_order_returns(p_order_id);
  end if;

  insert into own_business.customer_returns(
    order_id, request_id, request_fingerprint, reason, evidence_reference, created_by
  ) values (
    p_order_id, p_request_id, v_fingerprint, v_reason, v_evidence, auth.uid()
  ) returning id into v_return_id;

  for v_item in
    select (item->>'order_item_id')::uuid as order_item_id,
           (item->>'returned_quantity')::integer as returned_quantity
    from jsonb_array_elements(v_items) item
    order by item->>'order_item_id'
  loop
    select * into v_order_item
    from own_business.order_items oi
    where oi.id = v_item.order_item_id and oi.order_id = p_order_id
    for update;
    if not found then
      raise exception 'Return line does not belong to this Own order'
        using errcode = 'P0002';
    end if;
    select coalesce(sum(ri.returned_quantity), 0)::integer
      into v_previously_returned
    from own_business.customer_return_items ri
    where ri.order_item_id = v_item.order_item_id;
    if exists(
      select 1 from own_business.order_lifecycle l
      where l.order_id=p_order_id and l.current_status in ('dispatched','partially_delivered','returned_to_origin')
    ) and v_item.returned_quantity > (
      coalesce((
        select sum(pi.quantity_snapshot)
        from own_business.order_shipment_package_items pi
        join own_business.order_shipment_packages p on p.id=pi.package_id
        join own_business.order_shipments s on s.id=p.shipment_id
        where s.order_id=p_order_id and p.status='returned_to_origin'
          and pi.order_item_id=v_item.order_item_id
      ),0)-v_previously_returned
    ) then
      raise exception 'Partial return quantity exceeds items in returned-to-origin packages'
        using errcode = '22023';
    end if;
    if v_item.returned_quantity > (v_order_item.quantity_snapshot - v_previously_returned) then
      raise exception 'Returned quantity exceeds the remaining order line quantity'
        using errcode = '22023';
    end if;
    insert into own_business.customer_return_items(
      return_id, order_id, order_item_id, returned_quantity
    ) values (
      v_return_id, p_order_id, v_order_item.id, v_item.returned_quantity
    );
  end loop;

  insert into own_business.customer_return_events(
    order_id, return_id, event_type, actor_id, reason, payload
  ) values (
    p_order_id, v_return_id, 'return_received', auth.uid(), v_reason,
    jsonb_build_object('line_count', jsonb_array_length(v_items), 'evidence_reference', v_evidence)
  );
  return private.admin_get_own_order_returns(p_order_id);
end;
$$;

create or replace function private.admin_record_own_customer_return_qc(
  p_return_id uuid,
  p_items jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_order_id text;
  v_item record;
  v_return_item own_business.customer_return_items%rowtype;
  v_count integer := 0;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if p_return_id is null or p_items is null or jsonb_typeof(p_items) <> 'array'
     or jsonb_array_length(p_items) not between 1 and 100 then
    raise exception 'Return QC lines are required' using errcode = '22023';
  end if;
  select order_id into v_order_id
  from own_business.customer_returns
  where id = p_return_id for update;
  if not found then
    raise exception 'Own customer return not found' using errcode = 'P0002';
  end if;
  if exists (
    select 1 from jsonb_array_elements(p_items) item
    where nullif(btrim(item->>'return_item_id'), '') is null
       or coalesce(item->>'accepted_quantity', '') !~ '^[0-9]{1,9}$'
       or coalesce(item->>'rejected_quantity', '') !~ '^[0-9]{1,9}$'
       or coalesce(item->>'condition', '') not in ('good', 'damaged', 'incomplete', 'other')
       or nullif(btrim(coalesce(item->>'reason', '')), '') is null
       or char_length(coalesce(item->>'reason', '')) > 2000
  ) then
    raise exception 'Return QC decision details are invalid' using errcode = '22023';
  end if;
  if (select count(*) from jsonb_array_elements(p_items))
     <> (select count(distinct item->>'return_item_id') from jsonb_array_elements(p_items) item) then
    raise exception 'Duplicate return QC item is not allowed' using errcode = '22023';
  end if;

  for v_item in
    select (item->>'return_item_id')::uuid as return_item_id,
           (item->>'accepted_quantity')::integer as accepted_quantity,
           (item->>'rejected_quantity')::integer as rejected_quantity,
           item->>'condition' as condition,
           btrim(item->>'reason') as reason
    from jsonb_array_elements(p_items) item
    order by item->>'return_item_id'
  loop
    select * into v_return_item
    from own_business.customer_return_items ri
    where ri.id = v_item.return_item_id and ri.return_id = p_return_id
    for update;
    if not found then
      raise exception 'QC line does not belong to this return'
        using errcode = 'P0002';
    end if;
    if v_item.accepted_quantity + v_item.rejected_quantity <> v_return_item.returned_quantity
       or (v_item.accepted_quantity > 0 and v_item.condition <> 'good')
       or (v_item.accepted_quantity = 0 and v_item.condition = 'good') then
      raise exception 'Accepted and rejected quantities must equal returned quantity and match condition'
        using errcode = '22023';
    end if;
    if exists (
      select 1 from own_business.customer_return_qc qc
      where qc.return_item_id = v_return_item.id
    ) then
      raise exception 'This return line already has an immutable QC decision'
        using errcode = '23505';
    end if;
    insert into own_business.customer_return_qc(
      return_item_id, accepted_quantity, rejected_quantity,
      condition, reason, qc_by
    ) values (
      v_return_item.id, v_item.accepted_quantity, v_item.rejected_quantity,
      v_item.condition, v_item.reason, auth.uid()
    );
    v_count := v_count + 1;
  end loop;

  insert into own_business.customer_return_events(
    order_id, return_id, event_type, actor_id, reason, payload
  ) values (
    v_order_id, p_return_id, 'return_qc_recorded', auth.uid(),
    'Customer return line QC recorded',
    jsonb_build_object('qc_line_count', v_count)
  );
  return private.admin_get_own_order_returns(v_order_id);
end;
$$;

create or replace function private.admin_get_own_order_returns(p_order_id text)
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  select jsonb_build_object(
    'order_id', p_order_id,
    'returns', coalesce((
      select jsonb_agg(jsonb_build_object(
        'return_id', r.id,
        'reason', r.reason,
        'evidence_reference', r.evidence_reference,
        'created_by', r.created_by,
        'created_at', r.created_at,
        'items', coalesce((
          select jsonb_agg(jsonb_build_object(
            'return_item_id', ri.id,
            'order_item_id', ri.order_item_id,
            'product_id', oi.product_id,
            'product_title', oi.product_title_snapshot,
            'returned_quantity', ri.returned_quantity,
            'accepted_quantity', qc.accepted_quantity,
            'rejected_quantity', qc.rejected_quantity,
            'condition', qc.condition,
            'qc_reason', qc.reason,
            'qc_at', qc.qc_at
          ) order by oi.item_index)
          from own_business.customer_return_items ri
          join own_business.order_items oi on oi.id = ri.order_item_id
          left join own_business.customer_return_qc qc on qc.return_item_id = ri.id
          where ri.return_id = r.id
        ), '[]'::jsonb)
      ) order by r.created_at desc)
      from own_business.customer_returns r where r.order_id = p_order_id
    ), '[]'::jsonb),
    'events', coalesce((
      select jsonb_agg(jsonb_build_object(
        'event_id', e.id, 'return_id', e.return_id,
        'event_type', e.event_type, 'actor_id', e.actor_id,
        'reason', e.reason, 'created_at', e.created_at
      ) order by e.created_at desc)
      from own_business.customer_return_events e where e.order_id = p_order_id
    ), '[]'::jsonb)
  ) into v_result;
  if not exists (select 1 from own_business.orders where id = p_order_id) then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;
  return v_result;
end;
$$;

create or replace function private.admin_get_own_order_refund_eligibility(p_order_id text)
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  select jsonb_build_object(
    'order_id', p_order_id,
    'collections', coalesce((
      select jsonb_agg(jsonb_build_object(
        'collection_id', c.id,
        'amount_collected', c.amount,
        'method', c.method,
        'transaction_ref', c.transaction_ref,
        'received_at', c.received_at,
        'refunded_amount', coalesce((
          select sum(rf.amount) from own_business.customer_refunds rf
          where rf.collection_id = c.id
        ), 0),
        'refundable_balance', c.amount - coalesce((
          select sum(rf.amount) from own_business.customer_refunds rf
          where rf.collection_id = c.id
        ), 0)
      ) order by c.received_at desc, c.id)
      from own_business.customer_collections c
      where c.order_id = p_order_id
    ), '[]'::jsonb),
    'refunds', coalesce((
      select jsonb_agg(jsonb_build_object(
        'refund_id', rf.id, 'return_id', rf.return_id,
        'collection_id', rf.collection_id, 'amount', rf.amount,
        'method', rf.method, 'transaction_ref', rf.transaction_ref,
        'reason', rf.reason, 'recorded_by', rf.recorded_by,
        'processed_at', rf.processed_at
      ) order by rf.processed_at desc, rf.id)
      from own_business.customer_refunds rf where rf.order_id = p_order_id
    ), '[]'::jsonb)
  ) into v_result;
  if not exists (select 1 from own_business.orders where id = p_order_id) then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;
  return v_result;
end;
$$;

create or replace function private.admin_record_own_customer_refund(
  p_request_id uuid,
  p_order_id text,
  p_return_id uuid,
  p_collection_id uuid,
  p_amount numeric,
  p_method text,
  p_transaction_ref text,
  p_reason text
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_existing own_business.customer_refunds%rowtype;
  v_collection own_business.customer_collections%rowtype;
  v_refunded numeric(14,2);
  v_method text := btrim(coalesce(p_method, ''));
  v_reference text := btrim(coalesce(p_transaction_ref, ''));
  v_reason text := btrim(coalesce(p_reason, ''));
  v_refund_id uuid;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_request_id is null or p_return_id is null or p_collection_id is null
     or p_amount is null or p_amount <= 0 or p_amount <> round(p_amount, 2)
     or char_length(v_method) not between 1 and 50
     or char_length(v_reference) not between 1 and 200
     or char_length(v_reason) not between 1 and 2000 then
    raise exception 'Actual refund details are invalid' using errcode = '22023';
  end if;

  select * into v_existing from own_business.customer_refunds
  where request_id = p_request_id;
  if found then
    if v_existing.order_id <> p_order_id
       or v_existing.return_id <> p_return_id
       or v_existing.collection_id <> p_collection_id
       or v_existing.amount <> p_amount
       or v_existing.method <> v_method
       or v_existing.transaction_ref <> v_reference
       or v_existing.reason <> v_reason then
      raise exception 'Refund request ID was reused with different details'
        using errcode = '23505';
    end if;
    return private.admin_get_own_order_refund_eligibility(p_order_id);
  end if;

  perform 1 from own_business.orders o
  join own_business.order_lifecycle l on l.order_id = o.id
  join own_business.order_shipments s on s.order_id = o.id
  where o.id = p_order_id and l.current_status = 'delivered'
    and s.status = 'delivered' and s.delivery_proof_reference <> ''
  for update of o, l, s;
  if not found then
    raise exception 'Refund can only be recorded for delivered Own orders with POD'
      using errcode = '22023';
  end if;

  if not exists (
    select 1 from own_business.customer_returns r
    join own_business.customer_return_items ri on ri.return_id = r.id
    join own_business.customer_return_qc qc on qc.return_item_id = ri.id
    where r.id = p_return_id and r.order_id = p_order_id
      and qc.accepted_quantity > 0
  ) or exists (
    select 1 from own_business.customer_return_items ri
    left join own_business.customer_return_qc qc on qc.return_item_id = ri.id
    where ri.return_id = p_return_id and qc.id is null
  ) then
    raise exception 'Refund requires a completed return QC with accepted quantity'
      using errcode = '23514';
  end if;

  select * into v_collection
  from own_business.customer_collections
  where id = p_collection_id and order_id = p_order_id
  for update;
  if not found then
    raise exception 'Actual Own customer collection was not found for this order'
      using errcode = 'P0002';
  end if;

  select coalesce(sum(rf.amount), 0) into v_refunded
  from own_business.customer_refunds rf
  where rf.collection_id = p_collection_id;
  if p_amount > (v_collection.amount - v_refunded) then
    raise exception 'Refund exceeds the unrefunded amount of this actual collection'
      using errcode = '23514';
  end if;

  insert into own_business.customer_refunds(
    request_id, order_id, return_id, collection_id, amount,
    method, transaction_ref, reason, recorded_by
  ) values (
    p_request_id, p_order_id, p_return_id, p_collection_id, p_amount,
    v_method, v_reference, v_reason, auth.uid()
  ) returning id into v_refund_id;

  insert into own_business.customer_return_events(
    order_id, return_id, event_type, actor_id, reason, payload
  ) values (
    p_order_id, p_return_id, 'refund_recorded', auth.uid(), v_reason,
    jsonb_build_object(
      'refund_id', v_refund_id, 'collection_id', p_collection_id,
      'amount', p_amount, 'method', v_method, 'transaction_ref', v_reference
    )
  );

  return private.admin_get_own_order_refund_eligibility(p_order_id);
end;
$$;



create table if not exists own_business.order_shipment_package_returns (
 id uuid primary key default gen_random_uuid(),
 package_id uuid not null unique references own_business.order_shipment_packages(id) on delete restrict,
 order_id text not null references own_business.orders(id) on delete restrict,
 return_id uuid not null unique references own_business.customer_returns(id) on delete restrict,
 request_id uuid not null unique,
 reason text not null check(length(btrim(reason)) between 3 and 2000),
 evidence_reference text not null check(length(btrim(evidence_reference)) between 1 and 500),
 created_by uuid not null references auth.users(id) on delete restrict,
 created_at timestamptz not null default now()
);
alter table own_business.order_shipment_package_returns enable row level security;
revoke all on own_business.order_shipment_package_returns from public,anon,authenticated;
create or replace function private.prevent_own_package_return_link_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Package RTO return links are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_package_return_link_mutation() from public,anon,authenticated;
drop trigger if exists own_package_return_links_immutable on own_business.order_shipment_package_returns;
create trigger own_package_return_links_immutable before update or delete
on own_business.order_shipment_package_returns for each row
execute function private.prevent_own_package_return_link_mutation();

create or replace function private.admin_create_own_package_rto_return(
 p_request_id uuid,p_order_id text,p_package_id uuid,p_expected_package_version bigint,
 p_reason text,p_evidence_reference text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_package own_business.order_shipment_packages%rowtype;
 v_shipment own_business.order_shipments%rowtype; v_items jsonb; v_return_id uuid;
 v_existing own_business.order_shipment_package_returns%rowtype;
 v_reason text:=btrim(coalesce(p_reason,'')); v_evidence text:=btrim(coalesce(p_evidence_reference,''));
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or nullif(btrim(coalesce(p_order_id,'')),'') is null or p_package_id is null or
   p_expected_package_version is null or p_expected_package_version<1 or
   length(v_reason) not between 3 and 2000 or length(v_evidence) not between 1 and 500 then
   raise exception 'Package RTO return details are invalid' using errcode='22023';
 end if;
 perform pg_advisory_xact_lock(hashtextextended('own:package_rto_return:'||p_package_id::text,0));
 select * into v_existing from own_business.order_shipment_package_returns where package_id=p_package_id;
 if found then
   if v_existing.request_id<>p_request_id or v_existing.reason<>v_reason or v_existing.evidence_reference<>v_evidence then
     raise exception 'RTO package already has a return record or request details changed' using errcode='23505';
   end if;
   return jsonb_build_object('return_id',v_existing.return_id,'idempotent_replay',true);
 end if;
 select * into v_package from own_business.order_shipment_packages
 where id=p_package_id and order_id=p_order_id for update;
 if not found or v_package.status<>'returned_to_origin' or v_package.version<>p_expected_package_version then
   raise exception 'Only the current returned-to-origin package can enter RTO return intake' using errcode='40001';
 end if;
 select * into v_shipment from own_business.order_shipments where id=v_package.shipment_id for share;
 select coalesce(jsonb_agg(jsonb_build_object(
   'order_item_id',pi.order_item_id,'returned_quantity',pi.quantity_snapshot)
   order by pi.order_item_id),'[]'::jsonb)
 into v_items from own_business.order_shipment_package_items pi where pi.package_id=p_package_id;
 if jsonb_array_length(v_items)=0 then
   raise exception 'Returned package has no frozen item allocation' using errcode='23514';
 end if;
 perform private.admin_create_own_customer_return(
   p_order_id,p_request_id,'Courier RTO: '||v_reason,v_evidence,v_items
 );
 select id into v_return_id from own_business.customer_returns
 where order_id=p_order_id and request_id=p_request_id and created_by=auth.uid();
 if v_return_id is null then raise exception 'RTO return case was not created' using errcode='P0001'; end if;
 insert into own_business.order_shipment_package_returns(
   package_id,order_id,return_id,request_id,reason,evidence_reference,created_by
 ) values(p_package_id,p_order_id,v_return_id,p_request_id,v_reason,v_evidence,auth.uid());
 return jsonb_build_object('return_id',v_return_id,'package_id',p_package_id,'idempotent_replay',false);
end $$;

create or replace function private.admin_list_own_order_shipment_packages(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then
   raise exception 'Own order not found' using errcode='P0002';
 end if;
 select jsonb_build_object(
  'packages',coalesce((select jsonb_agg(jsonb_build_object(
    'package_id',p.id,'package_number',p.package_number,'package_label',p.package_label,
    'tracking_reference',p.tracking_reference,'weight_grams',p.weight_grams,
    'length_mm',p.length_mm,'width_mm',p.width_mm,'height_mm',p.height_mm,
    'status',p.status,'version',p.version,'delivered_at',p.delivered_at,
    'delivery_proof_reference',p.delivery_proof_reference,'received_by',p.received_by,
    'returned_at',p.returned_at,
    'rto_return_id',(select pr.return_id from own_business.order_shipment_package_returns pr where pr.package_id=p.id),
    'items',coalesce((select jsonb_agg(jsonb_build_object(
      'order_item_id',pi.order_item_id,'product_id',pi.product_id,
      'product_title',pi.product_title_snapshot,'quantity',pi.quantity_snapshot,
      'unit_price',pi.unit_price_snapshot) order by pi.order_item_id)
      from own_business.order_shipment_package_items pi where pi.package_id=p.id),'[]'::jsonb),
    'attempts',coalesce((select jsonb_agg(jsonb_build_object(
      'attempt_id',a.id,'attempt_number',a.attempt_number,'outcome',a.outcome,
      'recipient_name',a.recipient_name,'evidence_reference',a.evidence_reference,
      'note',a.note,'reason',a.reason,'attempted_at',a.attempted_at)
      order by a.attempted_at desc,a.attempt_number desc)
      from own_business.order_shipment_package_attempts a where a.package_id=p.id),'[]'::jsonb)
   ) order by p.package_number) from own_business.order_shipment_packages p where p.order_id=p_order_id),'[]'::jsonb)
 ) into v_result;
 return v_result;
end $$;

revoke all on function private.admin_create_own_package_rto_return(uuid,text,uuid,bigint,text,text)
from public,anon,authenticated;
grant execute on function private.admin_create_own_package_rto_return(uuid,text,uuid,bigint,text,text)
to authenticated;

create or replace function public.admin_create_own_package_rto_return(
 p_request_id uuid,p_order_id text,p_package_id uuid,p_expected_package_version bigint,
 p_reason text,p_evidence_reference text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_create_own_package_rto_return($1,$2,$3,$4,$5,$6) $$;
revoke all on function public.admin_create_own_package_rto_return(uuid,text,uuid,bigint,text,text) from public,anon;
grant execute on function public.admin_create_own_package_rto_return(uuid,text,uuid,bigint,text,text) to authenticated;

comment on function public.admin_create_own_package_rto_return(uuid,text,uuid,bigint,text,text) is
'Creates an Own return/QC case from frozen contents of one returned-to-origin package; stock disposition and refund remain in the existing controlled return/QC/refund workflow.';
