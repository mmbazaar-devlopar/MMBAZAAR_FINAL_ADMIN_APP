-- Append-only Own Business customer collection recording.
-- The order must be a complete all-Own basket; mixed/unclassified orders are rejected.
create or replace function private.admin_record_own_customer_collection(
  p_order_id text,
  p_amount numeric,
  p_method text,
  p_transaction_ref text default '',
  p_note text default ''
)
returns uuid
language plpgsql
security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare
  v_id uuid;
  v_method text := btrim(coalesce(p_method, ''));
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null then
    raise exception 'Order ID is required' using errcode = '22023';
  end if;
  if p_amount is null or p_amount <= 0 or p_amount <> round(p_amount, 2) then
    raise exception 'Collection amount must be positive with at most two decimals' using errcode = '22023';
  end if;
  if char_length(v_method) not between 1 and 50 then
    raise exception 'Payment method is required (maximum 50 characters)' using errcode = '22023';
  end if;
  if char_length(coalesce(p_transaction_ref, '')) > 200
     or char_length(coalesce(p_note, '')) > 2000 then
    raise exception 'Collection reference or note is too long' using errcode = '22023';
  end if;

  if not exists (
    select 1
    from public.orders o
    where o.id = p_order_id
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
    p_order_id, p_amount, v_method, btrim(coalesce(p_transaction_ref, '')),
    btrim(coalesce(p_note, '')), auth.uid()
  ) returning id into v_id;

  return v_id;
end;
$$;

revoke all on function private.admin_record_own_customer_collection(text,numeric,text,text,text)
from public, anon, authenticated;
grant execute on function private.admin_record_own_customer_collection(text,numeric,text,text,text)
to authenticated;

create or replace function public.admin_record_own_customer_collection(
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
as $$ select private.admin_record_own_customer_collection($1,$2,$3,$4,$5) $$;

revoke all on function public.admin_record_own_customer_collection(text,numeric,text,text,text)
from public, anon;
grant execute on function public.admin_record_own_customer_collection(text,numeric,text,text,text)
to authenticated;

comment on function private.admin_record_own_customer_collection(text,numeric,text,text,text) is
'Append-only actual Own Business customer receipt. It records cash received only after Admin entry, rejects mixed/unclassified orders, and does not mark paid/delivered or recognize revenue/profit.';
