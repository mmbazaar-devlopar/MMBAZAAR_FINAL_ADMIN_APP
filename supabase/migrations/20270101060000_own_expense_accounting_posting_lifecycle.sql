-- Own Business expense approval and journal-link lifecycle.
-- Existing expenses remain draft and are never auto-posted or mapped to accounts.
alter table own_business.expenses
  add column if not exists expense_date date,
  add column if not exists status text not null default 'draft'
    check (status in ('draft','submitted','approved','rejected','journal_created','posted','reversed')),
  add column if not exists journal_entry_id uuid
    references own_business.journal_entries(id) on delete restrict,
  add column if not exists submitted_by uuid references auth.users(id) on delete restrict,
  add column if not exists submitted_at timestamptz,
  add column if not exists reviewed_by uuid references auth.users(id) on delete restrict,
  add column if not exists reviewed_at timestamptz,
  add column if not exists review_reason text not null default '',
  add column if not exists updated_at timestamptz not null default now();

update own_business.expenses
set expense_date = created_at::date
where expense_date is null;
alter table own_business.expenses alter column expense_date set not null;

create unique index if not exists own_expenses_journal_entry_uidx
  on own_business.expenses(journal_entry_id) where journal_entry_id is not null;
create index if not exists own_expenses_status_date_idx
  on own_business.expenses(status, expense_date desc, created_at desc);

create table if not exists own_business.expense_events (
  id uuid primary key default gen_random_uuid(),
  expense_id uuid not null references own_business.expenses(id) on delete restrict,
  event_type text not null check (event_type in ('created','submitted','approved','rejected','journal_created','posted','reversed')),
  actor_id uuid references auth.users(id) on delete restrict,
  reason text not null default '',
  journal_entry_id uuid references own_business.journal_entries(id) on delete restrict,
  created_at timestamptz not null default now()
);
create index if not exists own_expense_events_history_idx
  on own_business.expense_events(expense_id, created_at desc, id desc);
alter table own_business.expense_events enable row level security;
revoke all on own_business.expense_events from public, anon, authenticated;

create or replace function private.admin_submit_own_expense(p_expense_id uuid, p_reason text)
returns void
language plpgsql security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_expense own_business.expenses%rowtype;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  if length(btrim(coalesce(p_reason,''))) < 4 then
    raise exception 'Submission reason is required' using errcode='22023';
  end if;
  select * into v_expense from own_business.expenses where id=p_expense_id for update;
  if not found or v_expense.status not in ('draft','rejected') then
    raise exception 'Only draft or rejected expenses can be submitted' using errcode='55000';
  end if;
  update own_business.expenses
    set status='submitted', submitted_by=auth.uid(), submitted_at=now(),
        reviewed_by=null, reviewed_at=null, review_reason='', updated_at=now()
    where id=p_expense_id;
  insert into own_business.expense_events(expense_id,event_type,actor_id,reason)
  values(p_expense_id,'submitted',auth.uid(),left(btrim(p_reason),2000));
end;
$$;

create or replace function private.admin_review_own_expense(
  p_expense_id uuid, p_decision text, p_reason text
) returns void
language plpgsql security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_expense own_business.expenses%rowtype;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  if p_decision not in ('approved','rejected') or length(btrim(coalesce(p_reason,''))) < 4 then
    raise exception 'A review decision and reason are required' using errcode='22023';
  end if;
  select * into v_expense from own_business.expenses where id=p_expense_id and status='submitted' for update;
  if not found then raise exception 'Expense is not awaiting review' using errcode='55000'; end if;
  if v_expense.recorded_by=auth.uid() or v_expense.submitted_by=auth.uid() then
    raise exception 'Expense submitter cannot review their own expense' using errcode='42501';
  end if;
  update own_business.expenses
    set status=p_decision, reviewed_by=auth.uid(), reviewed_at=now(),
        review_reason=left(btrim(p_reason),2000), updated_at=now()
    where id=p_expense_id;
  insert into own_business.expense_events(expense_id,event_type,actor_id,reason)
  values(p_expense_id,p_decision,auth.uid(),left(btrim(p_reason),2000));
end;
$$;

create or replace function private.admin_create_own_expense_journal(
  p_expense_id uuid, p_period_id uuid, p_journal_date date,
  p_expense_account_id uuid, p_offset_account_id uuid, p_reason text
) returns uuid
language plpgsql security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_expense own_business.expenses%rowtype;
  v_period own_business.accounting_periods%rowtype;
  v_expense_account own_business.chart_of_accounts%rowtype;
  v_offset_account own_business.chart_of_accounts%rowtype;
  v_journal_id uuid := gen_random_uuid();
  v_journal_no text := 'JRN-EXP-' || to_char(clock_timestamp() at time zone 'UTC','YYYYMMDD') ||
    '-' || upper(substr(replace(gen_random_uuid()::text,'-',''),1,8));
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  if length(btrim(coalesce(p_reason,''))) < 10 then
    raise exception 'Journal creation reason must contain at least 10 characters' using errcode='22023';
  end if;
  select * into v_expense from own_business.expenses where id=p_expense_id for update;
  if not found or v_expense.status<>'approved' then
    raise exception 'Only an approved expense can create an accounting journal' using errcode='55000';
  end if;
  if v_expense.journal_entry_id is not null or exists (
    select 1 from own_business.journal_entries
    where source_type='own_expense' and source_id=p_expense_id::text
  ) then
    raise exception 'An accounting journal already exists for this expense' using errcode='23505';
  end if;
  select * into v_period from own_business.accounting_periods
  where id=p_period_id and status='open'
    and p_journal_date between starts_on and ends_on for update;
  if not found then raise exception 'An open accounting period containing the journal date is required' using errcode='55000'; end if;
  select * into v_expense_account from own_business.chart_of_accounts
  where id=p_expense_account_id and status='active' and account_type='expense';
  if not found then raise exception 'Select an active expense account' using errcode='22023'; end if;
  select * into v_offset_account from own_business.chart_of_accounts
  where id=p_offset_account_id and status='active' and account_type in ('asset','liability');
  if not found then raise exception 'Offset account must be an active asset or liability account' using errcode='22023'; end if;
  if p_expense_account_id=p_offset_account_id then
    raise exception 'Expense and offset accounts must be different' using errcode='22023';
  end if;

  insert into own_business.journal_entries(
    id,journal_no,period_id,journal_date,description,source_type,source_id,status,
    total_debit,total_credit,created_by
  ) values (
    v_journal_id,v_journal_no,v_period.id,p_journal_date,
    'Own expense: '||v_expense.title||' | '||left(btrim(p_reason),1000),
    'own_expense',v_expense.id::text,'draft',v_expense.amount,v_expense.amount,auth.uid()
  );
  insert into own_business.journal_lines(
    journal_entry_id,line_number,account_id,description,debit,credit
  ) values
    (v_journal_id,1,v_expense_account.id,v_expense.title,v_expense.amount,0),
    (v_journal_id,2,v_offset_account.id,'Expense settlement: '||v_expense.title,0,v_expense.amount);
  update own_business.expenses
    set journal_entry_id=v_journal_id,status='journal_created',updated_at=now()
    where id=v_expense.id and status='approved';
  if not found then raise exception 'Expense changed while journal was being created' using errcode='40001'; end if;
  insert into own_business.journal_events(journal_entry_id,event_type,actor_id,reason)
  values(v_journal_id,'created',auth.uid(),'Created from approved Own expense '||v_expense.id::text);
  insert into own_business.expense_events(expense_id,event_type,actor_id,reason,journal_entry_id)
  values(v_expense.id,'journal_created',auth.uid(),left(btrim(p_reason),2000),v_journal_id);
  return v_journal_id;
end;
$$;

create or replace function private.admin_get_own_expense_history(p_expense_id uuid)
returns jsonb
language plpgsql stable security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  select to_jsonb(e) || jsonb_build_object(
    'events',coalesce((
      select jsonb_agg(to_jsonb(ev) order by ev.created_at desc,ev.id desc)
      from own_business.expense_events ev where ev.expense_id=e.id
    ),'[]'::jsonb),
    'journal',case when e.journal_entry_id is null then null else (
      select to_jsonb(j) from own_business.journal_entries j where j.id=e.journal_entry_id
    ) end
  ) into v_result
  from own_business.expenses e where e.id=p_expense_id;
  if v_result is null then raise exception 'Expense not found' using errcode='P0002'; end if;
  return v_result;
end;
$$;

create or replace function private.sync_own_expense_journal_status()
returns trigger
language plpgsql security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_expense_id uuid;
begin
  if new.status is distinct from old.status and new.status in ('posted','reversed')
     and new.source_type='own_expense' then
    begin
      v_expense_id := new.source_id::uuid;
    exception when invalid_text_representation then
      return new;
    end;
    update own_business.expenses
      set status=case when new.status='posted' then 'posted' else 'reversed' end,
          updated_at=now()
      where id=v_expense_id and journal_entry_id=new.id
        and status in ('journal_created','posted');
    if found then
      insert into own_business.expense_events(expense_id,event_type,actor_id,reason,journal_entry_id)
      values(v_expense_id,new.status,coalesce(new.posted_by,auth.uid()),
        case when new.status='posted' then 'Linked accounting journal posted' else 'Linked accounting journal reversed' end,new.id);
    end if;
  end if;
  return new;
end;
$$;
drop trigger if exists own_expense_journal_status_sync on own_business.journal_entries;
create trigger own_expense_journal_status_sync
after update of status on own_business.journal_entries
for each row execute function private.sync_own_expense_journal_status();

create or replace function private.prevent_own_expense_event_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,own_business,pg_temp
as $$
begin
  raise exception 'Expense history is append-only' using errcode='55000';
end;
$$;
drop trigger if exists own_expense_events_immutable on own_business.expense_events;
create trigger own_expense_events_immutable
before update or delete on own_business.expense_events
for each row execute function private.prevent_own_expense_event_mutation();

revoke all on function private.admin_submit_own_expense(uuid,text),
  private.admin_review_own_expense(uuid,text,text),
  private.admin_create_own_expense_journal(uuid,uuid,date,uuid,uuid,text),
  private.admin_get_own_expense_history(uuid)
from public,anon,authenticated;
grant execute on function private.admin_submit_own_expense(uuid,text),
  private.admin_review_own_expense(uuid,text,text),
  private.admin_create_own_expense_journal(uuid,uuid,date,uuid,uuid,text),
  private.admin_get_own_expense_history(uuid)
to authenticated;

create or replace function public.admin_submit_own_expense(p_expense_id uuid,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_submit_own_expense($1,$2) $$;
create or replace function public.admin_review_own_expense(p_expense_id uuid,p_decision text,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_review_own_expense($1,$2,$3) $$;
create or replace function public.admin_create_own_expense_journal(
  p_expense_id uuid,p_period_id uuid,p_journal_date date,p_expense_account_id uuid,
  p_offset_account_id uuid,p_reason text
) returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_own_expense_journal($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_get_own_expense_history(p_expense_id uuid)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_expense_history($1) $$;

revoke all on function public.admin_submit_own_expense(uuid,text),
  public.admin_review_own_expense(uuid,text,text),
  public.admin_create_own_expense_journal(uuid,uuid,date,uuid,uuid,text),
  public.admin_get_own_expense_history(uuid)
from public,anon;
grant execute on function public.admin_submit_own_expense(uuid,text),
  public.admin_review_own_expense(uuid,text,text),
  public.admin_create_own_expense_journal(uuid,uuid,date,uuid,uuid,text),
  public.admin_get_own_expense_history(uuid)
to authenticated;

comment on column own_business.expenses.journal_entry_id is
'Unique accounting journal link for this Own expense; only the expense workflow may establish it.';
comment on table own_business.expense_events is
'Append-only Own Business expense lifecycle history. Supplier and Reseller expenses are excluded.';
