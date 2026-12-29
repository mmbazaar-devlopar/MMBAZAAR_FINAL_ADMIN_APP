-- Supplier commission, receivable, remittance and prepaid delivery expense are separate.
-- No supplier COD is recorded as MM BAZAAR cash/revenue. Commission amount is supplied
-- only after the supplier-specific agreed basis is confirmed; this schema does not infer it.
create table if not exists public.supplier_earned_profit (
  id uuid primary key default gen_random_uuid(),
  supplier_id text not null references public.suppliers(id) on delete restrict,
  order_id text not null references public.orders(id) on delete restrict,
  order_item_index integer not null check (order_item_index >= 0),
  item_snapshot jsonb not null check (jsonb_typeof(item_snapshot) = 'object'),
  commission_basis text not null check (length(trim(commission_basis)) > 0),
  commission_rate numeric(8,4) check (commission_rate is null or commission_rate >= 0),
  commission_amount numeric(14,2) not null check (commission_amount > 0),
  due_confirmed boolean not null default false,
  due_confirmed_at timestamptz,
  confirmed_by uuid references auth.users(id),
  created_at timestamptz not null default now(),
  unique(supplier_id, order_id, order_item_index),
  check ((due_confirmed = false and due_confirmed_at is null) or (due_confirmed = true and due_confirmed_at is not null))
);
create index if not exists supplier_earned_profit_supplier_due_idx
  on public.supplier_earned_profit(supplier_id, due_confirmed, created_at desc);
create index if not exists supplier_earned_profit_order_idx
  on public.supplier_earned_profit(order_id);

create table if not exists public.supplier_remittances (
  id uuid primary key default gen_random_uuid(),
  supplier_id text not null references public.suppliers(id) on delete restrict,
  amount numeric(14,2) not null check (amount > 0),
  method text not null check (method in ('bkash','nagad','cash')),
  transaction_ref text not null default '',
  note text not null default '',
  received_at timestamptz not null default now(),
  created_by uuid references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists supplier_remittances_supplier_received_idx
  on public.supplier_remittances(supplier_id, received_at desc);

create table if not exists public.supplier_remittance_allocations (
  id uuid primary key default gen_random_uuid(),
  remittance_id uuid not null references public.supplier_remittances(id) on delete restrict,
  earned_profit_id uuid not null references public.supplier_earned_profit(id) on delete restrict,
  amount numeric(14,2) not null check (amount > 0),
  allocated_by uuid references auth.users(id),
  allocated_at timestamptz not null default now(),
  unique(remittance_id, earned_profit_id)
);
create index if not exists supplier_remittance_allocations_profit_idx
  on public.supplier_remittance_allocations(earned_profit_id);

create table if not exists public.supplier_delivery_expenses (
  id uuid primary key default gen_random_uuid(),
  supplier_id text not null references public.suppliers(id) on delete restrict,
  order_id text not null references public.orders(id) on delete restrict,
  amount numeric(14,2) not null check (amount > 0),
  payment_method text not null default '',
  transaction_ref text not null default '',
  note text not null default '',
  paid_at timestamptz not null default now(),
  recorded_by uuid references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists supplier_delivery_expenses_supplier_paid_idx
  on public.supplier_delivery_expenses(supplier_id, paid_at desc);
create index if not exists supplier_delivery_expenses_order_idx
  on public.supplier_delivery_expenses(order_id);

alter table public.supplier_earned_profit enable row level security;
alter table public.supplier_remittances enable row level security;
alter table public.supplier_remittance_allocations enable row level security;
alter table public.supplier_delivery_expenses enable row level security;

create policy supplier_earned_profit_finance_read on public.supplier_earned_profit
for select to authenticated using (private.can_manage_finance());
create policy supplier_remittances_finance_read on public.supplier_remittances
for select to authenticated using (private.can_manage_finance());
create policy supplier_remittance_allocations_finance_read on public.supplier_remittance_allocations
for select to authenticated using (private.can_manage_finance());
create policy supplier_delivery_expenses_finance_read on public.supplier_delivery_expenses
for select to authenticated using (private.can_manage_finance());

revoke all on public.supplier_earned_profit, public.supplier_remittances,
  public.supplier_remittance_allocations, public.supplier_delivery_expenses
from public, anon, authenticated;
grant select on public.supplier_earned_profit, public.supplier_remittances,
  public.supplier_remittance_allocations, public.supplier_delivery_expenses
to authenticated;

create or replace function private.admin_confirm_supplier_earned_profit_impl(
  p_supplier_id text,
  p_order_id text,
  p_order_item_index integer,
  p_commission_basis text,
  p_commission_rate numeric,
  p_commission_amount numeric,
  p_item_snapshot jsonb default null
) returns uuid
language plpgsql security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare
  v_order public.orders%rowtype;
  v_item jsonb;
  v_id uuid;
begin
  if not private.can_manage_finance() then raise exception 'অনুমতি নেই'; end if;
  if p_order_item_index is null or p_order_item_index < 0
     or nullif(trim(coalesce(p_commission_basis,'')), '') is null
     or p_commission_amount is null or p_commission_amount <= 0
     or (p_commission_rate is not null and p_commission_rate < 0) then
    raise exception 'কমিশনের যাচাইকৃত তথ্য সঠিকভাবে দিন';
  end if;
  select * into v_order from public.orders where id=p_order_id for update;
  if not found then raise exception 'অর্ডার পাওয়া যায়নি'; end if;
  if v_order.status not in ('delivered','completed') then
    raise exception 'অর্ডার Delivered না হওয়া পর্যন্ত কমিশন Earned Profit হিসেবে নিশ্চিত করা যাবে না';
  end if;
  v_item := v_order.items -> p_order_item_index;
  if v_item is null or v_item = 'null'::jsonb
     or v_item->>'supplierId' is distinct from p_supplier_id then
    raise exception 'নির্বাচিত অর্ডার আইটেমটি এই সাপ্লায়ারের নয়';
  end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id and business_rules_status='configured') then
    raise exception 'এই সাপ্লায়ারের কমিশন চুক্তি/নিয়ম কনফিগার করা হয়নি';
  end if;
  insert into public.supplier_earned_profit(
    supplier_id,order_id,order_item_index,item_snapshot,commission_basis,commission_rate,
    commission_amount,due_confirmed,due_confirmed_at,confirmed_by
  ) values (
    p_supplier_id,p_order_id,p_order_item_index,coalesce(p_item_snapshot,v_item),
    trim(p_commission_basis),p_commission_rate,p_commission_amount,true,now(),auth.uid()
  ) returning id into v_id;
  return v_id;
exception when unique_violation then
  raise exception 'এই অর্ডার আইটেমের কমিশন আগেই নিশ্চিত করা হয়েছে';
end;
$$;

create or replace function private.admin_record_supplier_remittance_impl(
  p_supplier_id text,p_amount numeric,p_method text,p_transaction_ref text default '',p_note text default ''
) returns uuid
language plpgsql security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare v_id uuid;
begin
  if not private.can_manage_finance() then raise exception 'অনুমতি নেই'; end if;
  if p_amount is null or p_amount <= 0 or p_method not in ('bkash','nagad','cash') then
    raise exception 'রেমিট্যান্সের পরিমাণ ও পদ্ধতি সঠিকভাবে দিন';
  end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id) then
    raise exception 'সাপ্লায়ার পাওয়া যায়নি';
  end if;
  insert into public.supplier_remittances(supplier_id,amount,method,transaction_ref,note,created_by)
  values(p_supplier_id,p_amount,p_method,left(coalesce(p_transaction_ref,''),200),
    left(coalesce(p_note,''),2000),auth.uid())
  returning id into v_id;
  return v_id;
end;
$$;

create or replace function private.admin_allocate_supplier_remittance_impl(
  p_remittance_id uuid,p_earned_profit_id uuid,p_amount numeric
) returns uuid
language plpgsql security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare
  v_remittance public.supplier_remittances%rowtype;
  v_profit public.supplier_earned_profit%rowtype;
  v_remittance_allocated numeric(14,2);
  v_profit_allocated numeric(14,2);
  v_id uuid;
begin
  if not private.can_manage_finance() then raise exception 'অনুমতি নেই'; end if;
  if p_amount is null or p_amount <= 0 then raise exception 'বরাদ্দের পরিমাণ শূন্যের বেশি হতে হবে'; end if;
  select * into v_remittance from public.supplier_remittances where id=p_remittance_id for update;
  if not found then raise exception 'রেমিট্যান্স পাওয়া যায়নি'; end if;
  select * into v_profit from public.supplier_earned_profit where id=p_earned_profit_id for update;
  if not found or not v_profit.due_confirmed then raise exception 'নিশ্চিত Earned Profit পাওয়া যায়নি'; end if;
  if v_remittance.supplier_id <> v_profit.supplier_id then
    raise exception 'ভিন্ন সাপ্লায়ারের রেমিট্যান্স বরাদ্দ করা যাবে না';
  end if;
  select coalesce(sum(amount),0) into v_remittance_allocated
  from public.supplier_remittance_allocations where remittance_id=p_remittance_id;
  select coalesce(sum(amount),0) into v_profit_allocated
  from public.supplier_remittance_allocations where earned_profit_id=p_earned_profit_id;
  if v_remittance_allocated + p_amount > v_remittance.amount then
    raise exception 'রেমিট্যান্সের অবশিষ্ট টাকার বেশি বরাদ্দ করা যাবে না';
  end if;
  if v_profit_allocated + p_amount > v_profit.commission_amount then
    raise exception 'সাপ্লায়ারের পাওনার অবশিষ্ট টাকার বেশি বরাদ্দ করা যাবে না';
  end if;
  insert into public.supplier_remittance_allocations(remittance_id,earned_profit_id,amount,allocated_by)
  values(p_remittance_id,p_earned_profit_id,p_amount,auth.uid())
  returning id into v_id;
  return v_id;
exception when unique_violation then
  raise exception 'এই রেমিট্যান্স ও কমিশন রেকর্ডের জন্য বরাদ্দ আগে থেকেই আছে; বিদ্যমান বরাদ্দ আপডেট করুন';
end;
$$;

create or replace function private.admin_record_supplier_delivery_expense_impl(
  p_supplier_id text,p_order_id text,p_amount numeric,p_payment_method text default '',
  p_transaction_ref text default '',p_note text default ''
) returns uuid
language plpgsql security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare v_id uuid; v_order public.orders%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'অনুমতি নেই'; end if;
  if p_amount is null or p_amount <= 0 then raise exception 'ডেলিভারি খরচ শূন্যের বেশি হতে হবে'; end if;
  select * into v_order from public.orders where id=p_order_id;
  if not found then raise exception 'অর্ডার পাওয়া যায়নি'; end if;
  if not exists(
    select 1 from jsonb_array_elements(coalesce(v_order.items,'[]'::jsonb)) item
    where item->>'supplierId'=p_supplier_id
  ) then raise exception 'অর্ডারে এই সাপ্লায়ারের পণ্য নেই'; end if;
  insert into public.supplier_delivery_expenses(
    supplier_id,order_id,amount,payment_method,transaction_ref,note,recorded_by
  ) values(
    p_supplier_id,p_order_id,p_amount,left(coalesce(p_payment_method,''),80),
    left(coalesce(p_transaction_ref,''),200),left(coalesce(p_note,''),2000),auth.uid()
  ) returning id into v_id;
  return v_id;
end;
$$;

create or replace function private.admin_get_supplier_financial_summary_impl(p_supplier_id text)
returns jsonb
language plpgsql stable security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_finance() then raise exception 'অনুমতি নেই'; end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id) then raise exception 'সাপ্লায়ার পাওয়া যায়নি'; end if;
  select jsonb_build_object(
    'earned_profit_total',coalesce((select sum(commission_amount) from public.supplier_earned_profit where supplier_id=p_supplier_id and due_confirmed),0),
    'remittance_cash_received',coalesce((select sum(amount) from public.supplier_remittances where supplier_id=p_supplier_id),0),
    'remittance_allocated',coalesce((select sum(a.amount) from public.supplier_remittance_allocations a join public.supplier_remittances r on r.id=a.remittance_id where r.supplier_id=p_supplier_id),0),
    'supplier_receivable',coalesce((select sum(e.commission_amount) from public.supplier_earned_profit e where e.supplier_id=p_supplier_id and e.due_confirmed),0)
      - coalesce((select sum(a.amount) from public.supplier_remittance_allocations a join public.supplier_earned_profit e on e.id=a.earned_profit_id where e.supplier_id=p_supplier_id),0),
    'unallocated_remittance',coalesce((select sum(r.amount) from public.supplier_remittances r where r.supplier_id=p_supplier_id),0)
      - coalesce((select sum(a.amount) from public.supplier_remittance_allocations a join public.supplier_remittances r on r.id=a.remittance_id where r.supplier_id=p_supplier_id),0),
    'prepaid_delivery_expense',coalesce((select sum(amount) from public.supplier_delivery_expenses where supplier_id=p_supplier_id),0)
  ) into v_result;
  return v_result;
end;
$$;

revoke all on function private.admin_confirm_supplier_earned_profit_impl(text,text,integer,text,numeric,numeric,jsonb),
  private.admin_record_supplier_remittance_impl(text,numeric,text,text,text),
  private.admin_allocate_supplier_remittance_impl(uuid,uuid,numeric),
  private.admin_record_supplier_delivery_expense_impl(text,text,numeric,text,text,text),
  private.admin_get_supplier_financial_summary_impl(text)
from public, anon;
grant execute on function private.admin_confirm_supplier_earned_profit_impl(text,text,integer,text,numeric,numeric,jsonb),
  private.admin_record_supplier_remittance_impl(text,numeric,text,text,text),
  private.admin_allocate_supplier_remittance_impl(uuid,uuid,numeric),
  private.admin_record_supplier_delivery_expense_impl(text,text,numeric,text,text,text),
  private.admin_get_supplier_financial_summary_impl(text)
to authenticated;

create or replace function public.admin_confirm_supplier_earned_profit(
  p_supplier_id text,p_order_id text,p_order_item_index integer,p_commission_basis text,
  p_commission_rate numeric,p_commission_amount numeric,p_item_snapshot jsonb default null
) returns uuid language sql security invoker
set search_path = public, private, pg_temp
as $$ select private.admin_confirm_supplier_earned_profit_impl($1,$2,$3,$4,$5,$6,$7) $$;

create or replace function public.admin_record_supplier_remittance(
  p_supplier_id text,p_amount numeric,p_method text,p_transaction_ref text default '',p_note text default ''
) returns uuid language sql security invoker
set search_path = public, private, pg_temp
as $$ select private.admin_record_supplier_remittance_impl($1,$2,$3,$4,$5) $$;

create or replace function public.admin_allocate_supplier_remittance(
  p_remittance_id uuid,p_earned_profit_id uuid,p_amount numeric
) returns uuid language sql security invoker
set search_path = public, private, pg_temp
as $$ select private.admin_allocate_supplier_remittance_impl($1,$2,$3) $$;

create or replace function public.admin_record_supplier_delivery_expense(
  p_supplier_id text,p_order_id text,p_amount numeric,p_payment_method text default '',
  p_transaction_ref text default '',p_note text default ''
) returns uuid language sql security invoker
set search_path = public, private, pg_temp
as $$ select private.admin_record_supplier_delivery_expense_impl($1,$2,$3,$4,$5,$6) $$;

create or replace function public.admin_get_supplier_financial_summary(p_supplier_id text)
returns jsonb language sql stable security invoker
set search_path = public, private, pg_temp
as $$ select private.admin_get_supplier_financial_summary_impl($1) $$;

revoke all on function public.admin_confirm_supplier_earned_profit(text,text,integer,text,numeric,numeric,jsonb),
  public.admin_record_supplier_remittance(text,numeric,text,text,text),
  public.admin_allocate_supplier_remittance(uuid,uuid,numeric),
  public.admin_record_supplier_delivery_expense(text,text,numeric,text,text,text),
  public.admin_get_supplier_financial_summary(text)
from public, anon;
grant execute on function public.admin_confirm_supplier_earned_profit(text,text,integer,text,numeric,numeric,jsonb),
  public.admin_record_supplier_remittance(text,numeric,text,text,text),
  public.admin_allocate_supplier_remittance(uuid,uuid,numeric),
  public.admin_record_supplier_delivery_expense(text,text,numeric,text,text,text),
  public.admin_get_supplier_financial_summary(text)
to authenticated;

comment on table public.supplier_earned_profit is
'Only delivered supplier order-item commissions confirmed due under that supplier-specific agreement are recognized here.';
comment on table public.supplier_remittances is
'Actual cash remitted by supplier to MM BAZAAR. This is Cash Received, not new profit.';
comment on table public.supplier_remittance_allocations is
'Explicit traceable allocation of received remittance against confirmed earned commission; unallocated amounts remain unmatched.';
comment on table public.supplier_delivery_expenses is
'MM BAZAAR prepaid supplier delivery charges, kept separate from supplier profit and customer COD.';
