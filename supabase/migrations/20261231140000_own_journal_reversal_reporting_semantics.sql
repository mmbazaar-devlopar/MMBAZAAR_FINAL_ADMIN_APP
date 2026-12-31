-- A reversed journal remains part of posted history; its linked reversal nets the balance to zero.
drop index if exists own_business.own_journal_single_reversal_uidx;
create unique index own_journal_single_active_reversal_uidx
  on own_business.journal_entries(reversal_of)
  where reversal_of is not null and status in ('draft','submitted','approved','posted');

create or replace function private.admin_get_own_trial_balance(p_as_of date)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  return coalesce((select jsonb_agg(jsonb_build_object(
    'account_id',a.id,'account_code',a.account_code,'account_name',a.account_name,'account_type',a.account_type,
    'debit_total',x.debit_total,'credit_total',x.credit_total,
    'balance',case when a.account_type in ('asset','expense') then x.debit_total-x.credit_total else x.credit_total-x.debit_total end
  ) order by a.account_code)
  from own_business.chart_of_accounts a
  cross join lateral (
    select coalesce(sum(l.debit),0) debit_total,coalesce(sum(l.credit),0) credit_total
    from own_business.journal_lines l join own_business.journal_entries j on j.id=l.journal_entry_id
    where l.account_id=a.id and j.status in ('posted','reversed') and j.journal_date<=p_as_of
  ) x),'[]'::jsonb);
end;
$$;

create or replace function private.admin_get_own_general_ledger(
  p_account_id uuid,p_from date,p_to date,p_limit integer default 100
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_opening numeric(18,2); v_rows jsonb;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_to<p_from or p_limit not between 1 and 500 then raise exception 'Invalid ledger range' using errcode='22023'; end if;
  select coalesce(sum(case when a.account_type in ('asset','expense') then l.debit-l.credit else l.credit-l.debit end),0)
    into v_opening from own_business.journal_lines l
    join own_business.journal_entries j on j.id=l.journal_entry_id
    join own_business.chart_of_accounts a on a.id=l.account_id
    where l.account_id=p_account_id and j.status in ('posted','reversed') and j.journal_date<p_from;
  select coalesce(jsonb_agg(to_jsonb(x) order by x.journal_date,x.journal_no,x.line_number),'[]'::jsonb)
    into v_rows
  from (
    select j.journal_date,j.journal_no,j.id journal_entry_id,j.description,
      l.line_number,l.description line_description,l.debit,l.credit,
      v_opening+sum(case when a.account_type in ('asset','expense') then l.debit-l.credit else l.credit-l.debit end)
        over(order by j.journal_date,j.journal_no,l.line_number rows unbounded preceding) running_balance
    from own_business.journal_lines l
    join own_business.journal_entries j on j.id=l.journal_entry_id
    join own_business.chart_of_accounts a on a.id=l.account_id
    where l.account_id=p_account_id and j.status in ('posted','reversed') and j.journal_date between p_from and p_to
    order by j.journal_date,j.journal_no,l.line_number limit p_limit
  ) x;
  return jsonb_build_object('opening_balance',v_opening,'items',v_rows);
end;
$$;

create or replace function private.admin_get_own_profit_loss(p_from date,p_to date)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_to<p_from then raise exception 'Invalid report date range' using errcode='22023'; end if;
  return jsonb_build_object(
    'from_date',p_from,'to_date',p_to,
    'revenue',coalesce((select sum(l.credit-l.debit) from own_business.journal_lines l join own_business.journal_entries j on j.id=l.journal_entry_id join own_business.chart_of_accounts a on a.id=l.account_id where a.account_type='revenue' and j.status in ('posted','reversed') and j.journal_date between p_from and p_to),0),
    'expenses',coalesce((select sum(l.debit-l.credit) from own_business.journal_lines l join own_business.journal_entries j on j.id=l.journal_entry_id join own_business.chart_of_accounts a on a.id=l.account_id where a.account_type='expense' and j.status in ('posted','reversed') and j.journal_date between p_from and p_to),0)
  );
end;
$$;

create or replace function private.admin_get_own_balance_sheet(p_as_of date)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  return jsonb_build_object(
    'as_of',p_as_of,
    'assets',coalesce((select sum(l.debit-l.credit) from own_business.journal_lines l join own_business.journal_entries j on j.id=l.journal_entry_id join own_business.chart_of_accounts a on a.id=l.account_id where a.account_type='asset' and j.status in ('posted','reversed') and j.journal_date<=p_as_of),0),
    'liabilities',coalesce((select sum(l.credit-l.debit) from own_business.journal_lines l join own_business.journal_entries j on j.id=l.journal_entry_id join own_business.chart_of_accounts a on a.id=l.account_id where a.account_type='liability' and j.status in ('posted','reversed') and j.journal_date<=p_as_of),0),
    'equity',coalesce((select sum(l.credit-l.debit) from own_business.journal_lines l join own_business.journal_entries j on j.id=l.journal_entry_id join own_business.chart_of_accounts a on a.id=l.account_id where a.account_type='equity' and j.status in ('posted','reversed') and j.journal_date<=p_as_of),0)
  );
end;
$$;
