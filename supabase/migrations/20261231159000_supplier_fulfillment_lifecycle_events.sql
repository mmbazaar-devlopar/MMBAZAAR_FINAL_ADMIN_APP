-- Immutable, supplier-scoped lifecycle history and guarded state transitions.
create table if not exists public.supplier_fulfillment_events (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  order_id text not null references public.orders(id) on delete restrict,
  supplier_id text not null references public.suppliers(id) on delete restrict,
  previous_status text not null,
  new_status text not null check (new_status in ('ordered','processing','shipped','delivered','cancelled','returned')),
  supplier_order_id text not null default '',
  courier text not null default '',
  tracking_id text not null default '',
  reason text not null default '',
  actor_id uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now()
);
create index if not exists supplier_fulfillment_events_order_idx
  on public.supplier_fulfillment_events(order_id,supplier_id,created_at desc,id desc);
alter table public.supplier_fulfillment_events enable row level security;
revoke all on public.supplier_fulfillment_events from public,anon,authenticated;

create or replace function private.prevent_supplier_fulfillment_event_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,pg_temp
as $$ begin raise exception 'Supplier fulfillment lifecycle events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_supplier_fulfillment_event_mutation() from public,anon,authenticated;
drop trigger if exists supplier_fulfillment_events_immutable on public.supplier_fulfillment_events;
create trigger supplier_fulfillment_events_immutable before update or delete
on public.supplier_fulfillment_events for each row
execute function private.prevent_supplier_fulfillment_event_mutation();

create or replace function private.admin_transition_supplier_fulfillment(
  p_request_id uuid,p_order_id text,p_supplier_id text,p_new_status text,
  p_supplier_order_id text,p_courier text,p_tracking_id text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_existing_event public.supplier_fulfillment_events%rowtype;
  v_current text:='not_ordered';
  v_next text:=lower(btrim(coalesce(p_new_status,'')));
  v_order_status text;
  v_event_id uuid;
  v_order_id text:=btrim(coalesce(p_order_id,''));
  v_supplier_id text:=btrim(coalesce(p_supplier_id,''));
  v_supplier_order_id text:=left(btrim(coalesce(p_supplier_order_id,'')),200);
  v_courier text:=left(btrim(coalesce(p_courier,'')),100);
  v_tracking text:=left(btrim(coalesce(p_tracking_id,'')),200);
  v_reason text:=left(btrim(coalesce(p_reason,'')),2000);
begin
  if not private.can_manage_orders() then raise exception 'Supplier order lifecycle permission required' using errcode='42501'; end if;
  if p_request_id is null or v_order_id !~ '^[A-Za-z0-9_-]{1,128}$'
    or v_supplier_id !~ '^[A-Za-z0-9_-]{1,128}$'
    or v_next not in ('ordered','processing','shipped','delivered','cancelled','returned')
    or length(coalesce(p_supplier_order_id,''))>200
    or length(coalesce(p_courier,''))>100
    or length(coalesce(p_tracking_id,''))>200
    or length(coalesce(p_reason,''))>2000 then
    raise exception 'Supplier order lifecycle payload is invalid' using errcode='22023';
  end if;

  select * into v_existing_event from public.supplier_fulfillment_events where request_id=p_request_id;
  if found then
    if v_existing_event.order_id<>v_order_id or v_existing_event.supplier_id<>v_supplier_id
      or v_existing_event.new_status<>v_next or v_existing_event.supplier_order_id<>v_supplier_order_id
      or v_existing_event.courier<>v_courier or v_existing_event.tracking_id<>v_tracking
      or v_existing_event.reason<>v_reason then
      raise exception 'Supplier lifecycle request ID reused with different payload' using errcode='23505';
    end if;
    return to_jsonb(v_existing_event);
  end if;

  if not exists(select 1 from public.suppliers where id=v_supplier_id) then
    raise exception 'Supplier not found' using errcode='P0002';
  end if;
  if not exists(
    select 1 from public.orders o
    cross join lateral jsonb_array_elements(
      case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end
    ) item
    left join public.products p on p.id=item->>'id'
    where o.id=v_order_id and coalesce(
      nullif(item->>'supplierId',''),nullif(item->>'supplier_id',''),p.supplier_id
    )=v_supplier_id
  ) then
    raise exception 'Order-time supplier attribution does not authorize this supplier order' using errcode='42501';
  end if;

  select lower(o.status) into v_order_status
    from public.orders o where o.id=v_order_id for update;
  if not found then raise exception 'Customer order not found' using errcode='P0002'; end if;
  select lower(f.supplier_order_status) into v_current
    from public.order_supplier_fulfillment_by_supplier f
    where f.order_id=v_order_id and f.supplier_id=v_supplier_id
    for update;
  if not found then v_current:='not_ordered'; end if;

  -- Re-read the idempotency key after acquiring the order/fulfilment locks.
  select * into v_existing_event from public.supplier_fulfillment_events where request_id=p_request_id;
  if found then
    if v_existing_event.order_id<>v_order_id or v_existing_event.supplier_id<>v_supplier_id
      or v_existing_event.new_status<>v_next or v_existing_event.supplier_order_id<>v_supplier_order_id
      or v_existing_event.courier<>v_courier or v_existing_event.tracking_id<>v_tracking
      or v_existing_event.reason<>v_reason then
      raise exception 'Supplier lifecycle request ID reused with different payload' using errcode='23505';
    end if;
    return to_jsonb(v_existing_event);
  end if;

  if not (
    (v_current='not_ordered' and v_next in ('ordered','cancelled')) or
    (v_current='ordered' and v_next in ('processing','cancelled')) or
    (v_current='processing' and v_next in ('shipped','cancelled')) or
    (v_current='shipped' and v_next in ('delivered','returned')) or
    (v_current='delivered' and v_next='returned')
  ) then
    raise exception 'Supplier order lifecycle transition % -> % is not allowed',v_current,v_next using errcode='55000';
  end if;

  if v_next in ('ordered','processing','shipped','delivered','returned') and v_supplier_order_id='' then
    raise exception 'Supplier order ID is required for this lifecycle status' using errcode='22023';
  end if;
  if v_next='shipped' and (v_courier='' or v_tracking='') then
    raise exception 'Courier and tracking ID are required before shipment' using errcode='22023';
  end if;
  if v_next in ('cancelled','returned') and length(v_reason)<8 then
    raise exception 'Cancellation or return reason must contain at least 8 characters' using errcode='22023';
  end if;
  if v_next in ('ordered','processing','shipped','delivered')
    and v_order_status in ('cancelled','canceled','returned','refunded') then
    raise exception 'Terminal customer order cannot advance supplier fulfilment' using errcode='55000';
  end if;
  if v_next='delivered' and not exists(
    select 1 from public.supplier_fulfillment_evidence
    where order_id=v_order_id and supplier_id=v_supplier_id and evidence_type='delivery_proof'
  ) then
    raise exception 'Verified delivery proof is required before marking supplier order delivered' using errcode='55000';
  end if;
  if v_next='returned' and not exists(
    select 1 from public.supplier_fulfillment_evidence
    where order_id=v_order_id and supplier_id=v_supplier_id and evidence_type='return_proof'
  ) then
    raise exception 'Verified return proof is required before marking supplier order returned' using errcode='55000';
  end if;

  insert into public.order_supplier_fulfillment_by_supplier(
    order_id,supplier_id,supplier_order_id,supplier_order_status,
    supplier_courier,supplier_tracking_id,supplier_order_note,updated_at
  ) values(
    v_order_id,v_supplier_id,v_supplier_order_id,v_next,v_courier,v_tracking,v_reason,now()
  )
  on conflict(order_id,supplier_id) do update set
    supplier_order_id=excluded.supplier_order_id,
    supplier_order_status=excluded.supplier_order_status,
    supplier_courier=excluded.supplier_courier,
    supplier_tracking_id=excluded.supplier_tracking_id,
    supplier_order_note=excluded.supplier_order_note,
    updated_at=now();

  insert into public.supplier_fulfillment_events(
    request_id,order_id,supplier_id,previous_status,new_status,
    supplier_order_id,courier,tracking_id,reason,actor_id
  ) values(
    p_request_id,v_order_id,v_supplier_id,v_current,v_next,
    v_supplier_order_id,v_courier,v_tracking,v_reason,auth.uid()
  ) returning id into v_event_id;
  select * into v_existing_event from public.supplier_fulfillment_events where id=v_event_id;
  return to_jsonb(v_existing_event);
end;
$$;

create or replace function private.admin_get_supplier_fulfillment_events(p_order_id text,p_supplier_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_orders() then raise exception 'Supplier order history permission required' using errcode='42501'; end if;
  if not exists(
    select 1 from public.orders o
    cross join lateral jsonb_array_elements(
      case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end
    ) item
    left join public.products p on p.id=item->>'id'
    where o.id=p_order_id and coalesce(
      nullif(item->>'supplierId',''),nullif(item->>'supplier_id',''),p.supplier_id
    )=p_supplier_id
  ) then raise exception 'Supplier order scope denied' using errcode='42501'; end if;
  select coalesce(jsonb_agg(to_jsonb(e) order by e.created_at,e.id),'[]'::jsonb)
    into v_result
  from public.supplier_fulfillment_events e
  where e.order_id=p_order_id and e.supplier_id=p_supplier_id;
  return v_result;
end;
$$;

-- Retire the legacy status-writing RPC; current Android clients use metadata-only tracking updates
-- plus the guarded transition RPC above.
revoke all on function public.admin_save_supplier_fulfillment_for_supplier(text,text,text,text,text,text,text)
  from public,anon,authenticated;
revoke all on function private.admin_save_supplier_fulfillment_for_supplier(text,text,text,text,text,text,text)
  from public,anon,authenticated;

revoke all on function private.admin_transition_supplier_fulfillment(uuid,text,text,text,text,text,text,text),
  private.admin_get_supplier_fulfillment_events(text,text) from public,anon;
grant execute on function private.admin_transition_supplier_fulfillment(uuid,text,text,text,text,text,text,text),
  private.admin_get_supplier_fulfillment_events(text,text) to authenticated;

create or replace function public.admin_transition_supplier_fulfillment(
  p_request_id uuid,p_order_id text,p_supplier_id text,p_new_status text,
  p_supplier_order_id text,p_courier text,p_tracking_id text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_transition_supplier_fulfillment($1,$2,$3,$4,$5,$6,$7,$8) $$;

create or replace function public.admin_get_supplier_fulfillment_events(p_order_id text,p_supplier_id text)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_supplier_fulfillment_events($1,$2) $$;

revoke all on function public.admin_transition_supplier_fulfillment(uuid,text,text,text,text,text,text,text),
  public.admin_get_supplier_fulfillment_events(text,text) from public,anon;
grant execute on function public.admin_transition_supplier_fulfillment(uuid,text,text,text,text,text,text,text),
  public.admin_get_supplier_fulfillment_events(text,text) to authenticated;

comment on table public.supplier_fulfillment_events is
  'Append-only per-supplier lifecycle history for supplier-attributed customer order items; does not mutate Own/customer order lifecycle or finance ledgers.';
