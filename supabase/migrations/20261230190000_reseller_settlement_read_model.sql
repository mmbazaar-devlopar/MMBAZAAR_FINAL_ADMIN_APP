-- Read-only reseller settlement workspace. No payable confirmation or payout is performed here.
-- Financial recognition and money movement remain separate owner-approved operations.

create or replace function private.admin_get_reseller_settlement_overview()
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  v_resellers jsonb;
  v_payables jsonb;
  v_payouts jsonb;
  v_payable_count bigint;
  v_payout_count bigint;
begin
  if not private.can_manage_finance() then
    raise exception 'finance access required' using errcode='42501';
  end if;

  select count(*) into v_payable_count
  from public.reseller_margin_payables;

  select count(*) into v_payout_count
  from public.reseller_payouts;

  select coalesce(jsonb_agg(to_jsonb(q) order by q.business_name,q.reseller_id),'[]'::jsonb)
  into v_resellers
  from (
    select
      rp.user_id as reseller_id,
      coalesce(nullif(rp.business_name,''),rp.contact_phone,'রিসেলার') as business_name,
      rp.contact_phone,
      coalesce((
        select sum(p.margin_snapshot_amount)
        from public.reseller_margin_payables p
        where p.reseller_id=rp.user_id and not p.payable_confirmed
      ),0) as unconfirmed_margin_snapshot_total,
      coalesce((
        select sum(p.margin_snapshot_amount)
        from public.reseller_margin_payables p
        where p.reseller_id=rp.user_id and p.payable_confirmed
      ),0) as confirmed_payable_total,
      coalesce((
        select sum(a.amount)
        from public.reseller_payout_allocations a
        join public.reseller_margin_payables p on p.id=a.payable_id
        where p.reseller_id=rp.user_id and p.payable_confirmed
      ),0) as allocated_to_confirmed_payables,
      coalesce((
        select sum(greatest(p.margin_snapshot_amount-coalesce((
          select sum(a.amount)
          from public.reseller_payout_allocations a
          where a.payable_id=p.id
        ),0),0))
        from public.reseller_margin_payables p
        where p.reseller_id=rp.user_id and p.payable_confirmed
      ),0) as outstanding_confirmed_payable,
      coalesce((
        select sum(greatest(coalesce((
          select sum(a.amount) from public.reseller_payout_allocations a
          where a.payable_id=p.id
        ),0)-p.margin_snapshot_amount,0))
        from public.reseller_margin_payables p
        where p.reseller_id=rp.user_id and p.payable_confirmed
      ),0) as overallocated_confirmed_payable,
      coalesce((
        select sum(x.amount) from public.reseller_payouts x
        where x.reseller_id=rp.user_id
      ),0) as payout_recorded_total,
      coalesce((
        select sum(greatest(x.amount-coalesce((
          select sum(a.amount) from public.reseller_payout_allocations a
          where a.payout_id=x.id
        ),0),0))
        from public.reseller_payouts x where x.reseller_id=rp.user_id
      ),0) as payout_unallocated_total,
      (select count(*) from public.reseller_margin_payables p
       where p.reseller_id=rp.user_id) as payable_record_count,
      (select count(*) from public.reseller_payouts x
       where x.reseller_id=rp.user_id) as payout_record_count
    from public.reseller_profiles rp
    where exists(select 1 from public.reseller_margin_payables p where p.reseller_id=rp.user_id)
       or exists(select 1 from public.reseller_payouts x where x.reseller_id=rp.user_id)
  ) q;

  select coalesce(jsonb_agg(to_jsonb(q) order by q.created_at desc,q.id desc),'[]'::jsonb)
  into v_payables
  from (
    select p.id,p.order_id,p.reseller_id,p.margin_snapshot_amount,
      p.payable_confirmed,p.payable_confirmed_at,p.note,p.created_at,
      coalesce((select sum(a.amount) from public.reseller_payout_allocations a
        where a.payable_id=p.id),0) as allocated_amount,
      greatest(p.margin_snapshot_amount-coalesce((select sum(a.amount)
        from public.reseller_payout_allocations a where a.payable_id=p.id),0),0) as remaining_amount
    from public.reseller_margin_payables p
    order by p.created_at desc,p.id desc
    limit 500
  ) q;

  select coalesce(jsonb_agg(to_jsonb(q) order by q.paid_at desc,q.id desc),'[]'::jsonb)
  into v_payouts
  from (
    select x.id,x.reseller_id,x.amount,x.method,x.transaction_ref,x.paid_at,x.note,x.created_at,
      coalesce((select sum(a.amount) from public.reseller_payout_allocations a
        where a.payout_id=x.id),0) as allocated_amount,
      greatest(x.amount-coalesce((select sum(a.amount) from public.reseller_payout_allocations a
        where a.payout_id=x.id),0),0) as unallocated_amount
    from public.reseller_payouts x
    order by x.paid_at desc,x.id desc
    limit 500
  ) q;

  return jsonb_build_object(
    'resellers',v_resellers,
    'payables',v_payables,
    'payouts',v_payouts,
    'payable_record_count',v_payable_count,
    'payout_record_count',v_payout_count,
    'payables_truncated',v_payable_count>500,
    'payouts_truncated',v_payout_count>500,
    'generated_at',now()
  );
end
$$;

revoke all on function private.admin_get_reseller_settlement_overview() from public,anon,authenticated;

create or replace function public.admin_get_reseller_settlement_overview()
returns jsonb
language sql
stable
security definer
set search_path = 'pg_catalog','public','private','pg_temp'
as $$
  select private.admin_get_reseller_settlement_overview()
$$;

revoke all on function public.admin_get_reseller_settlement_overview() from public,anon;
grant execute on function public.admin_get_reseller_settlement_overview() to authenticated;
