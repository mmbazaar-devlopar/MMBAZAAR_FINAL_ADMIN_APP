-- Permit a later partial remittance allocation to top up the same commission/remittance pair.
-- The row locks and remaining-balance checks prevent concurrent over-allocation.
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
  on conflict(remittance_id,earned_profit_id) do update
    set amount=public.supplier_remittance_allocations.amount+excluded.amount,
        allocated_by=excluded.allocated_by,
        allocated_at=now()
  returning id into v_id;
  return v_id;
end;
$$;
