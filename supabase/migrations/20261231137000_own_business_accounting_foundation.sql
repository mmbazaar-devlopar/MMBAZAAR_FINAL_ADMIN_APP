-- Own Business accounting foundation. No account mapping or automatic posting is assumed.
create table if not exists own_business.chart_of_accounts (
  id uuid primary key default gen_random_uuid(),
  account_code text not null unique,
  account_name text not null,
  account_type text not null check (account_type in ('asset','liability','equity','revenue','expense')),
  parent_account_id uuid references own_business.chart_of_accounts(id) on delete restrict,
  is_control_account boolean not null default false,
  is_system_account boolean not null default false,
  status text not null default 'active' check (status in ('active','archived')),
  description text not null default '',
  created_by uuid not null references auth.users(id),
  updated_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  check (parent_account_id is null or parent_account_id<>id)
);
create index if not exists own_chart_accounts_type_status_idx
  on own_business.chart_of_accounts(account_type,status,account_code);

create table if not exists own_business.accounting_periods (
  id uuid primary key default gen_random_uuid(),
  period_code text not null unique,
  period_name text not null,
  starts_on date not null,
  ends_on date not null,
  status text not null default 'open' check (status in ('open','locked')),
  locked_by uuid references auth.users(id),
  locked_at timestamptz,
  lock_reason text not null default '',
  created_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  check (ends_on>=starts_on)
);
create index if not exists own_accounting_periods_dates_idx
  on own_business.accounting_periods(starts_on,ends_on,status);

create table if not exists own_business.journal_entries (
  id uuid primary key default gen_random_uuid(),
  journal_no text not null unique,
  period_id uuid not null references own_business.accounting_periods(id) on delete restrict,
  journal_date date not null,
  description text not null,
  source_type text not null default '',
  source_id text not null default '',
  status text not null default 'draft'
    check (status in ('draft','submitted','approved','rejected','posted','reversed')),
  total_debit numeric(18,2) not null default 0 check (total_debit>=0),
  total_credit numeric(18,2) not null default 0 check (total_credit>=0),
  created_by uuid not null references auth.users(id),
  submitted_by uuid references auth.users(id),
  submitted_at timestamptz,
  reviewed_by uuid references auth.users(id),
  reviewed_at timestamptz,
  review_note text not null default '',
  posted_by uuid references auth.users(id),
  posted_at timestamptz,
  reversal_of uuid references own_business.journal_entries(id) on delete restrict,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  check (total_debit=total_credit)
);
create unique index if not exists own_journal_source_unique_idx
  on own_business.journal_entries(source_type,source_id)
  where source_type<>'' and source_id<>'';
create index if not exists own_journal_period_date_idx
  on own_business.journal_entries(period_id,journal_date,status);

create table if not exists own_business.journal_lines (
  id uuid primary key default gen_random_uuid(),
  journal_entry_id uuid not null references own_business.journal_entries(id) on delete restrict,
  line_number integer not null check (line_number>0),
  account_id uuid not null references own_business.chart_of_accounts(id) on delete restrict,
  description text not null default '',
  debit numeric(18,2) not null default 0 check (debit>=0),
  credit numeric(18,2) not null default 0 check (credit>=0),
  cost_center text not null default '',
  created_at timestamptz not null default now(),
  unique(journal_entry_id,line_number),
  check ((debit>0 and credit=0) or (credit>0 and debit=0))
);
create index if not exists own_journal_lines_account_idx
  on own_business.journal_lines(account_id,journal_entry_id);

create table if not exists own_business.journal_events (
  id uuid primary key default gen_random_uuid(),
  journal_entry_id uuid not null references own_business.journal_entries(id) on delete restrict,
  event_type text not null check (event_type in ('created','submitted','approved','rejected','posted','reversed')),
  actor_id uuid references auth.users(id),
  reason text not null default '',
  created_at timestamptz not null default now()
);
create index if not exists own_journal_events_entry_idx
  on own_business.journal_events(journal_entry_id,created_at desc);

alter table own_business.chart_of_accounts enable row level security;
alter table own_business.accounting_periods enable row level security;
alter table own_business.journal_entries enable row level security;
alter table own_business.journal_lines enable row level security;
alter table own_business.journal_events enable row level security;
revoke all on own_business.chart_of_accounts,own_business.accounting_periods,
  own_business.journal_entries,own_business.journal_lines,own_business.journal_events
from public,anon,authenticated;

create or replace function private.admin_save_own_chart_account(
  p_account_id uuid default null,p_account_code text default '',p_account_name text default '',
  p_account_type text default 'asset',p_parent_account_id uuid default null,
  p_is_control_account boolean default false,p_description text default ''
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=coalesce(p_account_id,gen_random_uuid()); v_parent own_business.chart_of_accounts%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if nullif(btrim(p_account_code),'') is null or length(p_account_code)>40
     or nullif(btrim(p_account_name),'') is null or length(p_account_name)>200 then
    raise exception 'Account code and name are required' using errcode='22023';
  end if;
  if p_account_type not in ('asset','liability','equity','revenue','expense') then raise exception 'Invalid account type' using errcode='22023'; end if;
  if p_parent_account_id is not null then
    select * into v_parent from own_business.chart_of_accounts where id=p_parent_account_id and status='active';
    if not found or v_parent.account_type<>p_account_type then raise exception 'Parent account must be active and have the same account type' using errcode='22023'; end if;
  end if;
  if p_account_id is null then
    insert into own_business.chart_of_accounts(id,account_code,account_name,account_type,parent_account_id,is_control_account,description,created_by,updated_by)
    values(v_id,upper(btrim(p_account_code)),btrim(p_account_name),p_account_type,p_parent_account_id,
      coalesce(p_is_control_account,false),left(coalesce(p_description,''),2000),auth.uid(),auth.uid());
  else
    update own_business.chart_of_accounts set account_code=upper(btrim(p_account_code)),
      account_name=btrim(p_account_name),account_type=p_account_type,parent_account_id=p_parent_account_id,
      is_control_account=coalesce(p_is_control_account,false),description=left(coalesce(p_description,''),2000),
      updated_by=auth.uid(),updated_at=now()
    where id=p_account_id and is_system_account=false and status='active';
    if not found then raise exception 'Account is not editable' using errcode='P0002'; end if;
  end if;
  return v_id;
end;
$$;

create or replace function private.admin_get_own_chart_accounts()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  return coalesce((select jsonb_agg(to_jsonb(a) order by a.account_code)
    from own_business.chart_of_accounts a),'[]'::jsonb);
end;
$$;

create or replace function private.admin_create_own_accounting_period(
  p_period_code text,p_period_name text,p_starts_on date,p_ends_on date
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=gen_random_uuid();
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if nullif(btrim(p_period_code),'') is null or nullif(btrim(p_period_name),'') is null
     or p_ends_on<p_starts_on then raise exception 'Invalid accounting period' using errcode='22023'; end if;
  if exists(select 1 from own_business.accounting_periods p
    where daterange(p.starts_on,p.ends_on,'[]') && daterange(p_starts_on,p_ends_on,'[]')) then
    raise exception 'Accounting period overlaps an existing period' using errcode='23P01';
  end if;
  insert into own_business.accounting_periods(id,period_code,period_name,starts_on,ends_on,created_by)
  values(v_id,upper(btrim(p_period_code)),btrim(p_period_name),p_starts_on,p_ends_on,auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_set_own_accounting_period_lock(
  p_period_id uuid,p_locked boolean,p_reason text
) returns void
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_period own_business.accounting_periods%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if length(btrim(coalesce(p_reason,'')))<10 then raise exception 'Period lock/reopen reason is required' using errcode='22023'; end if;
  select * into v_period from own_business.accounting_periods where id=p_period_id for update;
  if not found then raise exception 'Accounting period not found' using errcode='P0002'; end if;
  if p_locked then
    update own_business.accounting_periods set status='locked',locked_by=auth.uid(),locked_at=now(),
      lock_reason=left(p_reason,2000) where id=p_period_id;
  else
    if exists(select 1 from own_business.journal_entries where period_id=p_period_id and status='submitted') then
      raise exception 'Pending journal review must be resolved before reopening' using errcode='55000';
    end if;
    update own_business.accounting_periods set status='open',locked_by=null,locked_at=null,
      lock_reason=left('Reopened: '||p_reason,2000) where id=p_period_id;
  end if;
end;
$$;

create or replace function private.admin_create_own_journal_entry(
  p_period_id uuid,p_journal_date date,p_description text,p_lines jsonb,
  p_source_type text default '',p_source_id text default ''
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_id uuid:=gen_random_uuid();
  v_no text:='JRN-'||to_char(clock_timestamp() at time zone 'UTC','YYYYMMDD')||'-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,8));
  v_period own_business.accounting_periods%rowtype;
  v_item jsonb; v_account own_business.chart_of_accounts%rowtype;
  v_debit numeric(18,2):=0; v_credit numeric(18,2):=0;
  v_line integer:=0; v_d numeric(18,2); v_c numeric(18,2);
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if nullif(btrim(p_description),'') is null or length(p_description)>2000 then raise exception 'Journal description is required' using errcode='22023'; end if;
  if jsonb_typeof(p_lines)<>'array' or jsonb_array_length(p_lines)<2 or jsonb_array_length(p_lines)>100 then
    raise exception 'Journal must contain between 2 and 100 lines' using errcode='22023';
  end if;
  select * into v_period from own_business.accounting_periods where id=p_period_id and status='open'
    and p_journal_date between starts_on and ends_on for update;
  if not found then raise exception 'An open accounting period containing the journal date is required' using errcode='55000'; end if;
  insert into own_business.journal_entries(id,journal_no,period_id,journal_date,description,source_type,source_id,created_by)
  values(v_id,v_no,p_period_id,p_journal_date,btrim(p_description),left(coalesce(p_source_type,''),80),left(coalesce(p_source_id,''),200),auth.uid());
  for v_item in select value from jsonb_array_elements(p_lines) loop
    v_line:=v_line+1;
    select * into v_account from own_business.chart_of_accounts
      where id=(v_item->>'account_id')::uuid and status='active';
    if not found then raise exception 'Journal account is not active' using errcode='P0002'; end if;
    v_d:=round(coalesce((v_item->>'debit')::numeric,0),2);
    v_c:=round(coalesce((v_item->>'credit')::numeric,0),2);
    if v_d<0 or v_c<0 or (v_d>0 and v_c>0) or (v_d=0 and v_c=0) then
      raise exception 'Each journal line must contain either a positive debit or positive credit' using errcode='22023';
    end if;
    insert into own_business.journal_lines(journal_entry_id,line_number,account_id,description,debit,credit,cost_center)
    values(v_id,v_line,v_account.id,left(coalesce(v_item->>'description',''),500),v_d,v_c,left(coalesce(v_item->>'cost_center',''),80));
    v_debit:=v_debit+v_d; v_credit:=v_credit+v_c;
  end loop;
  if v_debit<=0 or v_debit<>v_credit then raise exception 'Journal debit and credit totals must balance exactly' using errcode='22023'; end if;
  update own_business.journal_entries set total_debit=v_debit,total_credit=v_credit where id=v_id;
  insert into own_business.journal_events(journal_entry_id,event_type,actor_id)
  values(v_id,'created',auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_submit_own_journal_entry(p_journal_entry_id uuid)
returns void language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_entry own_business.journal_entries%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  select * into v_entry from own_business.journal_entries where id=p_journal_entry_id for update;
  if not found or v_entry.status<>'draft' or v_entry.total_debit<=0 or v_entry.total_debit<>v_entry.total_credit then
    raise exception 'Only a balanced draft journal can be submitted' using errcode='55000';
  end if;
  update own_business.journal_entries set status='submitted',submitted_by=auth.uid(),submitted_at=now(),updated_at=now()
  where id=p_journal_entry_id;
  insert into own_business.journal_events(journal_entry_id,event_type,actor_id) values(p_journal_entry_id,'submitted',auth.uid());
end;
$$;

create or replace function private.admin_review_own_journal_entry(
  p_journal_entry_id uuid,p_decision text,p_reason text
) returns void
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_entry own_business.journal_entries%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_decision not in ('approved','rejected') or length(btrim(coalesce(p_reason,'')))<4 then
    raise exception 'Valid journal decision and reason are required' using errcode='22023';
  end if;
  select * into v_entry from own_business.journal_entries where id=p_journal_entry_id for update;
  if not found or v_entry.status<>'submitted' then raise exception 'Journal is not awaiting review' using errcode='55000'; end if;
  if v_entry.created_by=auth.uid() then raise exception 'Journal creator cannot review their own entry' using errcode='42501'; end if;
  update own_business.journal_entries set status=p_decision,reviewed_by=auth.uid(),reviewed_at=now(),
    review_note=left(p_reason,2000),updated_at=now() where id=p_journal_entry_id;
  insert into own_business.journal_events(journal_entry_id,event_type,actor_id,reason)
  values(p_journal_entry_id,p_decision,auth.uid(),left(p_reason,2000));
end;
$$;

create or replace function private.admin_post_own_journal_entry(p_journal_entry_id uuid)
returns void language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_entry own_business.journal_entries%rowtype; v_period own_business.accounting_periods%rowtype; v_debit numeric(18,2); v_credit numeric(18,2);
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  select * into v_entry from own_business.journal_entries where id=p_journal_entry_id for update;
  if not found or v_entry.status<>'approved' then raise exception 'Only an approved journal can be posted' using errcode='55000'; end if;
  select * into v_period from own_business.accounting_periods where id=v_entry.period_id and status='open' for update;
  if not found or v_entry.journal_date not between v_period.starts_on and v_period.ends_on then
    raise exception 'Journal accounting period is locked or invalid' using errcode='55000';
  end if;
  select coalesce(sum(debit),0),coalesce(sum(credit),0) into v_debit,v_credit
    from own_business.journal_lines where journal_entry_id=p_journal_entry_id;
  if v_debit<=0 or v_debit<>v_credit or v_debit<>v_entry.total_debit then
    raise exception 'Journal lines no longer balance to the approved totals' using errcode='23514';
  end if;
  update own_business.journal_entries set status='posted',posted_by=auth.uid(),posted_at=now(),updated_at=now()
  where id=p_journal_entry_id;
  insert into own_business.journal_events(journal_entry_id,event_type,actor_id)
  values(p_journal_entry_id,'posted',auth.uid());
end;
$$;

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
    where l.account_id=a.id and j.status='posted' and j.journal_date<=p_as_of
  ) x),'[]'::jsonb);
end;
$$;

create or replace function private.admin_get_own_general_ledger(
  p_account_id uuid,p_from date,p_to date,p_limit integer default 100
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_to<p_from or p_limit not between 1 and 500 then raise exception 'Invalid ledger range' using errcode='22023'; end if;
  return coalesce((select jsonb_agg(to_jsonb(x) order by x.journal_date,x.journal_no,x.line_number)
    from (
      select j.journal_date,j.journal_no,j.id journal_entry_id,j.description,
        l.line_number,l.description line_description,l.debit,l.credit,
        sum(case when a.account_type in ('asset','expense') then l.debit-l.credit else l.credit-l.debit end)
          over(order by j.journal_date,j.journal_no,l.line_number rows unbounded preceding) running_balance
      from own_business.journal_lines l
      join own_business.journal_entries j on j.id=l.journal_entry_id
      join own_business.chart_of_accounts a on a.id=l.account_id
      where l.account_id=p_account_id and j.status='posted' and j.journal_date between p_from and p_to
      order by j.journal_date,j.journal_no,l.line_number limit p_limit
    ) x),'[]'::jsonb);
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
    'revenue',coalesce((select sum(l.credit-l.debit) from own_business.journal_lines l join own_business.journal_entries j on j.id=l.journal_entry_id join own_business.chart_of_accounts a on a.id=l.account_id where a.account_type='revenue' and j.status='posted' and j.journal_date between p_from and p_to),0),
    'expenses',coalesce((select sum(l.debit-l.credit) from own_business.journal_lines l join own_business.journal_entries j on j.id=l.journal_entry_id join own_business.chart_of_accounts a on a.id=l.account_id where a.account_type='expense' and j.status='posted' and j.journal_date between p_from and p_to),0)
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
    'assets',coalesce((select sum(l.debit-l.credit) from own_business.journal_lines l join own_business.journal_entries j on j.id=l.journal_entry_id join own_business.chart_of_accounts a on a.id=l.account_id where a.account_type='asset' and j.status='posted' and j.journal_date<=p_as_of),0),
    'liabilities',coalesce((select sum(l.credit-l.debit) from own_business.journal_lines l join own_business.journal_entries j on j.id=l.journal_entry_id join own_business.chart_of_accounts a on a.id=l.account_id where a.account_type='liability' and j.status='posted' and j.journal_date<=p_as_of),0),
    'equity',coalesce((select sum(l.credit-l.debit) from own_business.journal_lines l join own_business.journal_entries j on j.id=l.journal_entry_id join own_business.chart_of_accounts a on a.id=l.account_id where a.account_type='equity' and j.status='posted' and j.journal_date<=p_as_of),0)
  );
end;
$$;

revoke all on function private.admin_save_own_chart_account(uuid,text,text,text,uuid,boolean,text),
  private.admin_get_own_chart_accounts(),private.admin_create_own_accounting_period(text,text,date,date),
  private.admin_set_own_accounting_period_lock(uuid,boolean,text),
  private.admin_create_own_journal_entry(uuid,date,text,jsonb,text,text),
  private.admin_submit_own_journal_entry(uuid),private.admin_review_own_journal_entry(uuid,text,text),
  private.admin_post_own_journal_entry(uuid),private.admin_get_own_trial_balance(date),
  private.admin_get_own_general_ledger(uuid,date,date,integer),
  private.admin_get_own_profit_loss(date,date),private.admin_get_own_balance_sheet(date)
from public,anon,authenticated;
grant execute on function private.admin_save_own_chart_account(uuid,text,text,text,uuid,boolean,text),
  private.admin_get_own_chart_accounts(),private.admin_create_own_accounting_period(text,text,date,date),
  private.admin_set_own_accounting_period_lock(uuid,boolean,text),
  private.admin_create_own_journal_entry(uuid,date,text,jsonb,text,text),
  private.admin_submit_own_journal_entry(uuid),private.admin_review_own_journal_entry(uuid,text,text),
  private.admin_post_own_journal_entry(uuid),private.admin_get_own_trial_balance(date),
  private.admin_get_own_general_ledger(uuid,date,date,integer),
  private.admin_get_own_profit_loss(date,date),private.admin_get_own_balance_sheet(date)
to authenticated;

create or replace function public.admin_save_own_chart_account(p_account_id uuid default null,p_account_code text default '',p_account_name text default '',p_account_type text default 'asset',p_parent_account_id uuid default null,p_is_control_account boolean default false,p_description text default '')
returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_save_own_chart_account($1,$2,$3,$4,$5,$6,$7) $$;
create or replace function public.admin_get_own_chart_accounts()
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_chart_accounts() $$;
create or replace function public.admin_create_own_accounting_period(p_period_code text,p_period_name text,p_starts_on date,p_ends_on date)
returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_own_accounting_period($1,$2,$3,$4) $$;
create or replace function public.admin_set_own_accounting_period_lock(p_period_id uuid,p_locked boolean,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_set_own_accounting_period_lock($1,$2,$3) $$;
create or replace function public.admin_create_own_journal_entry(p_period_id uuid,p_journal_date date,p_description text,p_lines jsonb,p_source_type text default '',p_source_id text default '')
returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_own_journal_entry($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_submit_own_journal_entry(p_journal_entry_id uuid)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_submit_own_journal_entry($1) $$;
create or replace function public.admin_review_own_journal_entry(p_journal_entry_id uuid,p_decision text,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_review_own_journal_entry($1,$2,$3) $$;
create or replace function public.admin_post_own_journal_entry(p_journal_entry_id uuid)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_post_own_journal_entry($1) $$;
create or replace function public.admin_get_own_trial_balance(p_as_of date)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_trial_balance($1) $$;
create or replace function public.admin_get_own_general_ledger(p_account_id uuid,p_from date,p_to date,p_limit integer default 100)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_general_ledger($1,$2,$3,$4) $$;
create or replace function public.admin_get_own_profit_loss(p_from date,p_to date)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_profit_loss($1,$2) $$;
create or replace function public.admin_get_own_balance_sheet(p_as_of date)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_balance_sheet($1) $$;

revoke all on function public.admin_save_own_chart_account(uuid,text,text,text,uuid,boolean,text),
  public.admin_get_own_chart_accounts(),public.admin_create_own_accounting_period(text,text,date,date),
  public.admin_set_own_accounting_period_lock(uuid,boolean,text),
  public.admin_create_own_journal_entry(uuid,date,text,jsonb,text,text),
  public.admin_submit_own_journal_entry(uuid),public.admin_review_own_journal_entry(uuid,text,text),
  public.admin_post_own_journal_entry(uuid),public.admin_get_own_trial_balance(date),
  public.admin_get_own_general_ledger(uuid,date,date,integer),
  public.admin_get_own_profit_loss(date,date),public.admin_get_own_balance_sheet(date)
from public,anon;
grant execute on function public.admin_save_own_chart_account(uuid,text,text,text,uuid,boolean,text),
  public.admin_get_own_chart_accounts(),public.admin_create_own_accounting_period(text,text,date,date),
  public.admin_set_own_accounting_period_lock(uuid,boolean,text),
  public.admin_create_own_journal_entry(uuid,date,text,jsonb,text,text),
  public.admin_submit_own_journal_entry(uuid),public.admin_review_own_journal_entry(uuid,text,text),
  public.admin_post_own_journal_entry(uuid),public.admin_get_own_trial_balance(date),
  public.admin_get_own_general_ledger(uuid,date,date,integer),
  public.admin_get_own_profit_loss(date,date),public.admin_get_own_balance_sheet(date)
to authenticated;

comment on table own_business.chart_of_accounts is 'Own Business chart of accounts; no default accounts or implicit mapping are seeded.';
comment on table own_business.journal_entries is 'Own Business balanced double-entry journal; posted entries are immutable through client-facing RPCs.';
comment on table own_business.journal_lines is 'Own Business debit/credit journal lines; only posted entries feed financial statements.';
