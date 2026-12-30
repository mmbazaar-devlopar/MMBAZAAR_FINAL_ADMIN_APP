-- Supplier delivery expense is a posted financial event: append-only and idempotent.
alter table public.supplier_delivery_expenses
  add column if not exists request_id uuid;
alter table public.supplier_delivery_expenses
  add column if not exists request_fingerprint text;

update public.supplier_delivery_expenses
set request_id=coalesce(request_id,gen_random_uuid()),
    request_fingerprint=coalesce(nullif(request_fingerprint,''),md5('legacy|'||id::text))
where request_id is null or request_fingerprint is null or request_fingerprint='';

alter table public.supplier_delivery_expenses
  alter column request_id set default gen_random_uuid(),
  alter column request_id set not null,
  alter column request_fingerprint set not null;

create unique index if not exists supplier_delivery_expenses_request_id_unique
  on public.supplier_delivery_expenses(request_id);

create or replace function private.prevent_supplier_delivery_expense_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,pg_temp
as $$ begin
  raise exception 'Supplier delivery expense records are immutable; record a correction through an approved adjustment workflow' using errcode='55000';
end $$;
revoke all on function private.prevent_supplier_delivery_expense_mutation() from public,anon,authenticated;

drop trigger if exists supplier_delivery_expenses_immutable on public.supplier_delivery_expenses;
create trigger supplier_delivery_expenses_immutable before update or delete
on public.supplier_delivery_expenses for each row
execute function private.prevent_supplier_delivery_expense_mutation();

create or replace function private.admin_record_supplier_delivery_expense_v2_impl(
  p_request_id uuid,
  p_supplier_id text,
  p_order_id text,
  p_amount numeric,
  p_payment_method text default '',
  p_transaction_ref text default '',
  p_note text default ''
)
returns uuid
language plpgsql
security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_order public.orders%rowtype;
  v_method text:=btrim(coalesce(p_payment_method,''));
  v_reference text:=btrim(coalesce(p_transaction_ref,''));
  v_note text:=btrim(coalesce(p_note,''));
  v_fingerprint text;
  v_existing public.supplier_delivery_expenses%rowtype;
  v_id uuid;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_request_id is null or nullif(btrim(coalesce(p_supplier_id,'')),'') is null
     or nullif(btrim(coalesce(p_order_id,'')),'') is null
     or p_amount is null or p_amount<=0 or p_amount::text !~ '^[0-9]+(\\.[0-9]{1,2})?$'
     or length(v_method)>80 or length(v_reference)>200 or length(v_note)>2000 then
    raise exception 'Supplier delivery expense details are invalid' using errcode='22023';
  end if;
  select * into v_order from public.orders where id=p_order_id;
  if not found then raise exception 'Order not found' using errcode='P0002'; end if;
  if not exists(
    select 1 from jsonb_array_elements(coalesce(v_order.items,'[]'::jsonb)) item
    where item->>'supplierId'=p_supplier_id
  ) then
    raise exception 'Order has no item attributed to this supplier' using errcode='22023';
  end if;

  v_fingerprint:=md5(concat_ws('|',p_supplier_id,p_order_id,p_amount::numeric(14,2)::text,
    v_method,v_reference,v_note));
  select * into v_existing from public.supplier_delivery_expenses
  where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Supplier delivery expense request ID reused with different payload' using errcode='23505';
    end if;
    return v_existing.id;
  end if;

  insert into public.supplier_delivery_expenses(
    request_id,request_fingerprint,supplier_id,order_id,amount,
    payment_method,transaction_ref,note,recorded_by
  ) values(
    p_request_id,v_fingerprint,p_supplier_id,p_order_id,p_amount,
    v_method,v_reference,v_note,auth.uid()
  )
  on conflict(request_id) do nothing
  returning id into v_id;

  if v_id is null then
    select * into v_existing from public.supplier_delivery_expenses
    where request_id=p_request_id for update;
    if not found or v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Supplier delivery expense request conflict' using errcode='23505';
    end if;
    return v_existing.id;
  end if;
  return v_id;
end;
$$;

revoke all on function private.admin_record_supplier_delivery_expense_v2_impl(uuid,text,text,numeric,text,text,text)
  from public,anon,authenticated;
grant execute on function private.admin_record_supplier_delivery_expense_v2_impl(uuid,text,text,numeric,text,text,text)
  to authenticated;

create or replace function public.admin_record_supplier_delivery_expense_v2(
  p_request_id uuid,p_supplier_id text,p_order_id text,p_amount numeric,
  p_payment_method text default '',p_transaction_ref text default '',p_note text default ''
)
returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_record_supplier_delivery_expense_v2_impl(
  p_request_id,p_supplier_id,p_order_id,p_amount,p_payment_method,p_transaction_ref,p_note
) $$;

revoke all on function public.admin_record_supplier_delivery_expense_v2(uuid,text,text,numeric,text,text,text)
  from public,anon;
grant execute on function public.admin_record_supplier_delivery_expense_v2(uuid,text,text,numeric,text,text,text)
  to authenticated;

-- Disable the legacy non-idempotent write entry point; existing read and other finance RPCs remain unchanged.
revoke all on function public.admin_record_supplier_delivery_expense(text,text,numeric,text,text,text)
  from public,anon,authenticated;
revoke all on function private.admin_record_supplier_delivery_expense_impl(text,text,numeric,text,text,text)
  from public,anon,authenticated;
