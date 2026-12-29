-- Request-level idempotency for Own Business customer receipts.
-- A retry with the same request ID and identical payload returns the original receipt.
-- Reusing a request ID with a different actor or payload is rejected.
create table if not exists own_business.customer_collection_requests (
  request_id uuid primary key,
  actor_id uuid not null,
  order_id text not null,
  amount numeric(14,2) not null check (amount > 0),
  method text not null,
  transaction_ref text not null default '',
  note text not null default '',
  collection_id uuid,
  created_at timestamptz not null default now()
);

alter table own_business.customer_collection_requests enable row level security;
revoke all on table own_business.customer_collection_requests from public, anon, authenticated;

create or replace function private.admin_record_own_customer_collection(
  p_request_id uuid,
  p_order_id text,
  p_amount numeric,
  p_method text,
  p_transaction_ref text default '',
  p_note text default ''
)
returns uuid
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_id uuid;
  v_method text := btrim(coalesce(p_method, ''));
  v_order_id text := btrim(coalesce(p_order_id, ''));
  v_reference text := btrim(coalesce(p_transaction_ref, ''));
  v_note text := btrim(coalesce(p_note, ''));
  v_inserted integer;
  v_existing own_business.customer_collection_requests%rowtype;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if p_request_id is null then
    raise exception 'Collection request ID is required' using errcode = '22023';
  end if;
  if v_order_id = '' then
    raise exception 'Order ID is required' using errcode = '22023';
  end if;
  if p_amount is null or p_amount <= 0 or p_amount <> round(p_amount, 2) then
    raise exception 'Collection amount must be positive with at most two decimals' using errcode = '22023';
  end if;
  if char_length(v_method) not between 1 and 50 then
    raise exception 'Payment method is required (maximum 50 characters)' using errcode = '22023';
  end if;
  if char_length(v_reference) > 200 or char_length(v_note) > 2000 then
    raise exception 'Collection reference or note is too long' using errcode = '22023';
  end if;

  insert into own_business.customer_collection_requests(
    request_id, actor_id, order_id, amount, method, transaction_ref, note
  ) values (
    p_request_id, auth.uid(), v_order_id, p_amount, v_method, v_reference, v_note
  ) on conflict (request_id) do nothing;
  get diagnostics v_inserted = row_count;

  if v_inserted = 0 then
    select * into v_existing
    from own_business.customer_collection_requests
    where request_id = p_request_id
    for update;

    if v_existing.actor_id <> auth.uid()
       or v_existing.order_id <> v_order_id
       or v_existing.amount <> p_amount
       or v_existing.method <> v_method
       or v_existing.transaction_ref <> v_reference
       or v_existing.note <> v_note then
      raise exception 'Collection request ID was already used for a different receipt' using errcode = '22023';
    end if;
    if v_existing.collection_id is null then
      raise exception 'Collection request is incomplete; reconcile the ledger before retrying' using errcode = '40001';
    end if;
    return v_existing.collection_id;
  end if;

  if not exists (
    select 1
    from public.orders o
    where o.id = v_order_id
      and jsonb_typeof(o.items) = 'array'
      and jsonb_array_length(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) > 0
      and not exists (
        select 1
        from jsonb_array_elements(case when jsonb_typeof(o.items) = 'array' then o.items else '[]'::jsonb end) item
        where jsonb_typeof(item) <> 'object'
           or nullif(btrim(item->>'id'), '') is null
           or not exists (
             select 1 from public.products p
             where p.id = item->>'id' and p.supplier_id = 'own'
           )
      )
  ) then
    raise exception 'Only a complete Own Business order can receive an Own collection' using errcode = 'P0002';
  end if;

  insert into own_business.customer_collections(
    order_id, amount, method, transaction_ref, note, recorded_by
  ) values (
    v_order_id, p_amount, v_method, v_reference, v_note, auth.uid()
  ) returning id into v_id;

  update own_business.customer_collection_requests
  set collection_id = v_id
  where request_id = p_request_id;

  return v_id;
end;
$$;

revoke all on function private.admin_record_own_customer_collection(uuid,text,numeric,text,text,text)
from public, anon, authenticated;
grant execute on function private.admin_record_own_customer_collection(uuid,text,numeric,text,text,text)
to authenticated;

create or replace function public.admin_record_own_customer_collection(
  p_request_id uuid,
  p_order_id text,
  p_amount numeric,
  p_method text,
  p_transaction_ref text default '',
  p_note text default ''
)
returns uuid
language sql
security invoker
set search_path = pg_catalog, public, private, pg_temp
as $$
  select private.admin_record_own_customer_collection($1,$2,$3,$4,$5,$6)
$$;

revoke all on function public.admin_record_own_customer_collection(uuid,text,numeric,text,text,text)
from public, anon;
grant execute on function public.admin_record_own_customer_collection(uuid,text,numeric,text,text,text)
to authenticated;

comment on function public.admin_record_own_customer_collection(uuid,text,numeric,text,text,text) is
'Idempotent append-only Own Business customer receipt. Same request ID and payload returns the original receipt; mismatched reuse is rejected.';
