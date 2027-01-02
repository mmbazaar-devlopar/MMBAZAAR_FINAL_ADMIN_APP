-- Own Business approved expense journal creation is retry-safe and source-fingerprinted.
-- The existing approval gate and manual chart-account mapping remain authoritative.

create or replace function private.admin_create_own_expense_journal(
  p_expense_id uuid,
  p_period_id uuid,
  p_journal_date date,
  p_expense_account_id uuid,
  p_offset_account_id uuid,
  p_reason text
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_expense own_business.expenses%rowtype;
  v_period own_business.accounting_periods%rowtype;
  v_expense_account own_business.chart_of_accounts%rowtype;
  v_offset_account own_business.chart_of_accounts%rowtype;
  v_existing own_business.journal_entries%rowtype;
  v_fingerprint text;
  v_journal_id uuid:=gen_random_uuid();
  v_journal_no text:='JRN-EXP-'||to_char(clock_timestamp() at time zone 'UTC','YYYYMMDD')||
    '-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,8));
  v_reason text:=btrim(coalesce(p_reason,''));
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  if p_expense_id is null or p_period_id is null or p_journal_date is null
     or p_expense_account_id is null or p_offset_account_id is null
     or length(v_reason)<10 or length(v_reason)>2000 then
    raise exception 'Expense journal details and a 10–2,000 character reason are required' using errcode='22023';
  end if;
  if p_expense_account_id=p_offset_account_id then
    raise exception 'Expense and offset accounts must be different' using errcode='22023';
  end if;

  select * into v_expense from own_business.expenses where id=p_expense_id for update;
  if not found then raise exception 'Own expense not found' using errcode='P0002'; end if;

  v_fingerprint:=md5(jsonb_build_object(
    'expense_id',p_expense_id,
    'period_id',p_period_id,
    'journal_date',p_journal_date,
    'expense_account_id',p_expense_account_id,
    'offset_account_id',p_offset_account_id,
    'reason',v_reason,
    'expense_amount',v_expense.amount,
    'expense_title',v_expense.title
  )::text);

  select * into v_existing
  from own_business.journal_entries
  where source_type='own_expense' and source_id=p_expense_id::text
  for update;

  if found then
    if v_existing.source_payload_fingerprint is not null
       and v_existing.source_payload_fingerprint=v_fingerprint then
      if v_expense.journal_entry_id is null then
        update own_business.expenses
        set journal_entry_id=v_existing.id,status='journal_created',updated_at=now()
        where id=p_expense_id and journal_entry_id is null;
      end if;
      return v_existing.id;
    end if;
    raise exception 'An expense journal already exists with a different or legacy payload; open the existing journal before retrying'
      using errcode='23505';
  end if;

  if v_expense.status<>'approved' or v_expense.journal_entry_id is not null then
    raise exception 'Only an approved expense without an existing journal can create a journal draft'
      using errcode='55000';
  end if;

  select * into v_period from own_business.accounting_periods
  where id=p_period_id and status='open' and p_journal_date between starts_on and ends_on
  for update;
  if not found then
    raise exception 'An open accounting period containing the journal date is required'
      using errcode='55000';
  end if;
  select * into v_expense_account from own_business.chart_of_accounts
  where id=p_expense_account_id and status='active' and account_type='expense';
  if not found then raise exception 'Select an active expense account' using errcode='22023'; end if;
  select * into v_offset_account from own_business.chart_of_accounts
  where id=p_offset_account_id and status='active' and account_type in ('asset','liability');
  if not found then raise exception 'Offset account must be an active asset or liability account' using errcode='22023'; end if;

  insert into own_business.journal_entries(
    id,journal_no,period_id,journal_date,description,source_type,source_id,status,
    total_debit,total_credit,created_by,source_payload_fingerprint
  ) values (
    v_journal_id,v_journal_no,v_period.id,p_journal_date,
    'Own expense: '||v_expense.title||' | '||left(v_reason,1000),
    'own_expense',v_expense.id::text,'draft',v_expense.amount,v_expense.amount,auth.uid(),v_fingerprint
  );
  insert into own_business.journal_lines(
    journal_entry_id,line_number,account_id,description,debit,credit
  ) values
    (v_journal_id,1,v_expense_account.id,v_expense.title,v_expense.amount,0),
    (v_journal_id,2,v_offset_account.id,'Expense offset: '||v_expense.title,0,v_expense.amount);

  update own_business.expenses
  set journal_entry_id=v_journal_id,status='journal_created',updated_at=now()
  where id=v_expense.id and status='approved' and journal_entry_id is null;
  if not found then raise exception 'Expense changed while journal was being created' using errcode='40001'; end if;

  insert into own_business.journal_events(journal_entry_id,event_type,actor_id,reason)
  values(v_journal_id,'created',auth.uid(),'Created from approved Own expense '||v_expense.id::text);
  insert into own_business.journal_events(journal_entry_id,event_type,actor_id,reason)
  values(v_journal_id,'source_linked',auth.uid(),'source_type=own_expense; source_id='||v_expense.id::text);
  insert into own_business.expense_events(expense_id,event_type,actor_id,reason,journal_entry_id)
  values(v_expense.id,'journal_created',auth.uid(),left(v_reason,2000),v_journal_id);
  return v_journal_id;
end;
$$;

revoke all on function private.admin_create_own_expense_journal(uuid,uuid,date,uuid,uuid,text)
from public,anon,authenticated;
grant execute on function private.admin_create_own_expense_journal(uuid,uuid,date,uuid,uuid,text)
to authenticated;

comment on function private.admin_create_own_expense_journal(uuid,uuid,date,uuid,uuid,text) is
'Finance-authorized journal draft creation for approved Own expenses only. Exact source/payload retries return the original journal; changed payloads are rejected. Retains open-period, active expense/offset account, immutable expense lifecycle and no-auto-post controls.';
