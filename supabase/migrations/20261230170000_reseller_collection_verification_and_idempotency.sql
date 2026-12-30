-- Reseller customer collection verification and idempotent review ledger.
-- Additive only: existing collection rows remain intact and are backfilled as pending.
-- No payment provider is assumed; an Admin must inspect evidence before reconciliation.

alter table reseller_business.customer_collection_events
  add column if not exists client_request_id uuid;

update reseller_business.customer_collection_events
set client_request_id = gen_random_uuid()
where client_request_id is null;

alter table reseller_business.customer_collection_events
  alter column client_request_id set default gen_random_uuid(),
  alter column client_request_id set not null;

create unique index if not exists reseller_collection_request_id_uidx
  on reseller_business.customer_collection_events(client_request_id);

create table if not exists reseller_business.customer_collection_reviews (
  id uuid primary key default gen_random_uuid(),
  collection_event_id uuid not null
    references reseller_business.customer_collection_events(id) on delete restrict,
  client_request_id uuid not null unique,
  decision text not null check (decision in ('reconciled','rejected')),
  evidence_note text not null check (length(btrim(evidence_note)) between 3 and 2000),
  reviewed_at timestamptz not null default now(),
  reviewed_by uuid not null references auth.users(id),
  created_at timestamptz not null default now()
);

create index if not exists reseller_collection_reviews_event_idx
  on reseller_business.customer_collection_reviews(collection_event_id,reviewed_at desc,id);

alter table reseller_business.customer_collection_reviews enable row level security;
revoke all on reseller_business.customer_collection_reviews from public,anon,authenticated;

create or replace function private.prevent_reseller_collection_review_mutation()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  raise exception 'collection review history is append-only';
end
$$;

drop trigger if exists reseller_collection_reviews_immutable
  on reseller_business.customer_collection_reviews;
create trigger reseller_collection_reviews_immutable
  before update or delete on reseller_business.customer_collection_reviews
  for each row execute function private.prevent_reseller_collection_review_mutation();

-- Remove the legacy five-argument wrappers so calls use the idempotent
-- six-argument contract (the request id has a server default for old clients).
drop function if exists public.admin_record_reseller_customer_collection(uuid,numeric,text,text,text);
drop function if exists private.admin_record_reseller_customer_collection(uuid,numeric,text,text,text);

create or replace function private.admin_record_reseller_customer_collection(
  p_order_id uuid,
  p_amount numeric,
  p_payment_method text,
  p_reference text default '',
  p_note text default '',
  p_client_request_id uuid default gen_random_uuid()
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_id uuid;
  v_method text := nullif(btrim(coalesce(p_payment_method,'')),'');
  v_existing reseller_business.customer_collection_events%rowtype;
begin
  if not private.is_admin() then
    raise exception 'admin access required' using errcode='42501';
  end if;
  if p_order_id is null or not exists(
    select 1 from reseller_business.orders where id=p_order_id
  ) then
    raise exception 'reseller order not found';
  end if;
  if p_amount is null or p_amount<=0 then
    raise exception 'collected amount must be greater than zero';
  end if;
  if v_method is null or length(v_method)>80 then
    raise exception 'payment method is required';
  end if;
  if p_client_request_id is null then
    raise exception 'collection request id is required';
  end if;
  if length(coalesce(p_reference,''))>200 or length(coalesce(p_note,''))>2000 then
    raise exception 'collection reference or note is too long';
  end if;

  insert into reseller_business.customer_collection_events(
    order_id,amount,payment_method,reference,note,received_at,recorded_by,client_request_id
  ) values(
    p_order_id,round(p_amount,2),v_method,
    coalesce(p_reference,''),coalesce(p_note,''),now(),auth.uid(),p_client_request_id
  )
  on conflict(client_request_id) do nothing
  returning id into v_id;

  if v_id is not null then return v_id; end if;

  select * into v_existing
  from reseller_business.customer_collection_events
  where client_request_id=p_client_request_id;

  if not found
     or v_existing.order_id<>p_order_id
     or v_existing.amount<>round(p_amount,2)
     or v_existing.payment_method<>v_method
     or v_existing.reference<>coalesce(p_reference,'')
     or v_existing.note<>coalesce(p_note,'') then
    raise exception 'collection request id was already used with different data'
      using errcode='23505';
  end if;

  return v_existing.id;
end
$$;

create or replace function public.admin_record_reseller_customer_collection(
  p_order_id uuid,
  p_amount numeric,
  p_payment_method text,
  p_reference text default '',
  p_note text default '',
  p_client_request_id uuid default gen_random_uuid()
)
returns uuid
language sql
security definer
set search_path = 'pg_catalog','public','private','pg_temp'
as $$
  select private.admin_record_reseller_customer_collection($1,$2,$3,$4,$5,$6)
$$;

revoke all on function private.admin_record_reseller_customer_collection(uuid,numeric,text,text,text,uuid)
  from public,anon,authenticated;
revoke all on function public.admin_record_reseller_customer_collection(uuid,numeric,text,text,text,uuid)
  from public,anon;
grant execute on function public.admin_record_reseller_customer_collection(uuid,numeric,text,text,text,uuid)
  to authenticated;

create or replace function private.admin_review_reseller_customer_collection(
  p_collection_event_id uuid,
  p_decision text,
  p_evidence_note text,
  p_client_request_id uuid
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_review_id uuid;
  v_existing reseller_business.customer_collection_reviews%rowtype;
  v_latest reseller_business.customer_collection_reviews%rowtype;
  v_note text := nullif(btrim(coalesce(p_evidence_note,'')),'');
begin
  if not private.is_admin() then
    raise exception 'admin access required' using errcode='42501';
  end if;
  if p_collection_event_id is null or not exists(
    select 1 from reseller_business.customer_collection_events
    where id=p_collection_event_id
  ) then
    raise exception 'collection event not found';
  end if;
  if p_decision not in ('reconciled','rejected') then
    raise exception 'decision must be reconciled or rejected';
  end if;
  if v_note is null or length(v_note) not between 3 and 2000 then
    raise exception 'evidence review note is required';
  end if;
  if p_client_request_id is null then
    raise exception 'review request id is required';
  end if;

  -- Serialize retries that reuse the same request UUID, including requests
  -- racing against a different collection event. Recheck the ledger only after
  -- acquiring this transaction-scoped lock so payload mismatches cannot slip
  -- through the pre-lock read.
  perform pg_catalog.pg_advisory_xact_lock(
    pg_catalog.hashtextextended(p_client_request_id::text, 0)
  );

  select * into v_existing
  from reseller_business.customer_collection_reviews
  where client_request_id=p_client_request_id;
  if found then
    if v_existing.collection_event_id<>p_collection_event_id
       or v_existing.decision<>p_decision
       or v_existing.evidence_note<>v_note then
      raise exception 'review request id was already used with different data'
        using errcode='23505';
    end if;
    return v_existing.id;
  end if;

  perform 1 from reseller_business.customer_collection_events
  where id=p_collection_event_id for update;

  select * into v_latest
  from reseller_business.customer_collection_reviews
  where collection_event_id=p_collection_event_id
  order by reviewed_at desc,id desc
  limit 1;

  if found then
    -- A retry of the original request was handled above by request UUID.
    -- A different request must not silently discard its evidence note, even
    -- when it repeats the same decision.
    raise exception 'collection has already received a final review decision';
  end if;

  insert into reseller_business.customer_collection_reviews(
    collection_event_id,client_request_id,decision,evidence_note,reviewed_at,reviewed_by
  ) values(
    p_collection_event_id,p_client_request_id,p_decision,v_note,now(),auth.uid()
  ) returning id into v_review_id;

  return v_review_id;
end
$$;

revoke all on function private.admin_review_reseller_customer_collection(uuid,text,text,uuid)
  from public,anon,authenticated;

create or replace function public.admin_review_reseller_customer_collection(
  p_collection_event_id uuid,
  p_decision text,
  p_evidence_note text,
  p_client_request_id uuid
)
returns uuid
language sql
security definer
set search_path = 'pg_catalog','public','private','pg_temp'
as $$
  select private.admin_review_reseller_customer_collection($1,$2,$3,$4)
$$;

revoke all on function public.admin_review_reseller_customer_collection(uuid,text,text,uuid)
  from public,anon;
grant execute on function public.admin_review_reseller_customer_collection(uuid,text,text,uuid)
  to authenticated;

create or replace function private.admin_get_reseller_orders(
  p_search text default null,
  p_limit integer default 50,
  p_offset integer default 0
)
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  v_search text := nullif(btrim(coalesce(p_search,'')),'');
  v_limit integer := greatest(1,least(coalesce(p_limit,50),100));
  v_offset integer := greatest(coalesce(p_offset,0),0);
  v_total bigint;
  v_items jsonb;
begin
  if not private.is_admin() then
    raise exception 'admin access required' using errcode='42501';
  end if;

  select count(*) into v_total
  from reseller_business.orders o
  join reseller_business.resellers r on r.id=o.reseller_id
  where v_search is null
     or o.id::text ilike '%'||v_search||'%'
     or o.customer_name ilike '%'||v_search||'%'
     or o.customer_phone ilike '%'||v_search||'%'
     or r.display_name ilike '%'||v_search||'%'
     or r.phone ilike '%'||v_search||'%';

  select coalesce(jsonb_agg(to_jsonb(q) order by q.created_at desc),'[]'::jsonb)
  into v_items
  from (
    select
      o.id,o.reseller_id,r.display_name as reseller_name,r.phone as reseller_phone,
      o.submitted_via,o.customer_name,o.customer_phone,o.delivery_address,
      o.customer_note,o.product_subtotal,o.delivery_charge_scope_snapshot,
      o.status,o.submitted_at,o.created_at,
      coalesce((
        select jsonb_agg(jsonb_build_object(
          'id',i.id,'catalogue_product_id',i.catalogue_product_id,
          'source_sector',i.source_sector,'source_product_id',i.source_product_id,
          'source_supplier_id',i.source_supplier_id,'product_title',i.product_title_snapshot,
          'quantity',i.quantity,'source_base_price_snapshot',i.source_base_price_snapshot,
          'reseller_markup_percent_snapshot',i.reseller_markup_percent_snapshot,
          'customer_price_snapshot',i.customer_price_snapshot,
          'delivery_charge_snapshot',i.delivery_charge_snapshot,
          'product_subtotal_snapshot',i.product_subtotal_snapshot
        ) order by i.created_at,i.id)
        from reseller_business.order_items i where i.order_id=o.id
      ),'[]'::jsonb) as items,
      coalesce((
        select sum(c.amount) from reseller_business.customer_collection_events c
        where c.order_id=o.id
      ),0) as customer_collected_total,
      coalesce((
        select sum(c.amount)
        from reseller_business.customer_collection_events c
        join lateral (
          select cr.decision
          from reseller_business.customer_collection_reviews cr
          where cr.collection_event_id=c.id
          order by cr.reviewed_at desc,cr.id desc limit 1
        ) rv on true
        where c.order_id=o.id and rv.decision='reconciled'
      ),0) as customer_reconciled_total,
      coalesce((
        select jsonb_agg(jsonb_build_object(
          'id',c.id,'amount',c.amount,'payment_method',c.payment_method,
          'reference',c.reference,'note',c.note,'received_at',c.received_at,
          'verification_status',coalesce(rv.decision,'pending_verification'),
          'reviewed_at',rv.reviewed_at,'reviewed_by',rv.reviewed_by,
          'verification_note',rv.evidence_note
        ) order by c.received_at desc,c.id)
        from reseller_business.customer_collection_events c
        left join lateral (
          select cr.decision,cr.reviewed_at,cr.reviewed_by,cr.evidence_note
          from reseller_business.customer_collection_reviews cr
          where cr.collection_event_id=c.id
          order by cr.reviewed_at desc,cr.id desc limit 1
        ) rv on true
        where c.order_id=o.id
      ),'[]'::jsonb) as collections
    from reseller_business.orders o
    join reseller_business.resellers r on r.id=o.reseller_id
    where v_search is null
       or o.id::text ilike '%'||v_search||'%'
       or o.customer_name ilike '%'||v_search||'%'
       or o.customer_phone ilike '%'||v_search||'%'
       or r.display_name ilike '%'||v_search||'%'
       or r.phone ilike '%'||v_search||'%'
    order by o.created_at desc,o.id desc
    limit v_limit offset v_offset
  ) q;

  return jsonb_build_object('items',v_items,'total_count',v_total,'limit',v_limit,'offset',v_offset);
end
$$;

create or replace function public.admin_get_reseller_orders(
  p_search text default null,
  p_limit integer default 50,
  p_offset integer default 0
)
returns jsonb
language sql
security definer
set search_path = 'pg_catalog','public','private','pg_temp'
as $$ select private.admin_get_reseller_orders($1,$2,$3) $$;

revoke all on function private.admin_get_reseller_orders(text,integer,integer)
  from public,anon,authenticated;
revoke all on function public.admin_get_reseller_orders(text,integer,integer)
  from public,anon;
grant execute on function public.admin_get_reseller_orders(text,integer,integer)
  to authenticated;
