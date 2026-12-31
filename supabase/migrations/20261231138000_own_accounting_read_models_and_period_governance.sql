-- Accounting read models, controlled period reopening and safe account archival.
create table if not exists own_business.accounting_period_reopen_requests (
  id uuid primary key default gen_random_uuid(),
  period_id uuid not null references own_business.accounting_periods(id) on delete restrict,
  status text not null default 'submitted' check (status in ('submitted','approved','rejected')),
  reason text not null,
  requested_by uuid not null references auth.users(id),
  reviewed_by uuid references auth.users(id),
  reviewed_at timestamptz,
  review_reason text not null default '',
  created_at timestamptz not null default now()
);
create unique index if not exists own_accounting_period_open_reopen_request_uidx
  on own_business.accounting_period_reopen_requests(period_id) where status='submitted';
alter table own_business.accounting_period_reopen_requests enable row level security;
revoke all on own_business.accounting_period_reopen_requests from public,anon,authenticated;

create or replace function private.admin_set_own_accounting_period_lock(
  p_period_id uuid,p_locked boolean,p_reason text
) returns void
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_period own_business.accounting_periods%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if length(btrim(coalesce(p_reason,'')))<10 then raise exception 'Period lock reason is required' using errcode='22023'; end if;
  if not p_locked then
    raise exception 'Use the controlled period reopen request and approval workflow' using errcode='55000';
  end if;
  select * into v_period from own_business.accounting_periods where id=p_period_id for update;
  if not found then raise exception 'Accounting period not found' using errcode='P0002'; end if;
  if exists(select 1 from own_business.journal_entries where period_id=p_period_id and status in ('submitted','approved')) then
    raise exception 'Pending journal review or posting must be resolved before period lock' using errcode='55000';
  end if;
  update own_business.accounting_periods set status='locked',locked_by=auth.uid(),locked_at=now(),
    lock_reason=left(p_reason,2000) where id=p_period_id;
end;
$$;

create or replace function private.admin_request_own_accounting_period_reopen(
  p_period_id uuid,p_reason text
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=gen_random_uuid();
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if length(btrim(coalesce(p_reason,'')))<10 then raise exception 'Reopen reason must contain at least 10 characters' using errcode='22023'; end if;
  if not exists(select 1 from own_business.accounting_periods where id=p_period_id and status='locked') then
    raise exception 'Only a locked accounting period can be reopened' using errcode='55000';
  end if;
  insert into own_business.accounting_period_reopen_requests(id,period_id,reason,requested_by)
  values(v_id,p_period_id,left(p_reason,2000),auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_review_own_accounting_period_reopen(
  p_request_id uuid,p_decision text,p_reason text
) returns void
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_request own_business.accounting_period_reopen_requests%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_decision not in ('approved','rejected') or length(btrim(coalesce(p_reason,'')))<4 then
    raise exception 'Reopen decision and reason are required' using errcode='22023';
  end if;
  select * into v_request from own_business.accounting_period_reopen_requests where id=p_request_id and status='submitted' for update;
  if not found then raise exception 'Reopen request is not pending' using errcode='55000'; end if;
  if v_request.requested_by=auth.uid() then raise exception 'Requester cannot approve their own period reopen' using errcode='42501'; end if;
  update own_business.accounting_period_reopen_requests set status=p_decision,reviewed_by=auth.uid(),
    reviewed_at=now(),review_reason=left(p_reason,2000) where id=p_request_id;
  if p_decision='approved' then
    update own_business.accounting_periods set status='open',locked_by=null,locked_at=null,
      lock_reason=left('Reopened under approval '||p_request_id::text||': '||p_reason,2000)
    where id=v_request.period_id and status='locked';
    if not found then raise exception 'Accounting period changed before reopen approval' using errcode='40001'; end if;
  end if;
end;
$$;

create or replace function private.admin_archive_own_chart_account(p_account_id uuid,p_reason text)
returns void language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if length(btrim(coalesce(p_reason,'')))<4 then raise exception 'Archive reason is required' using errcode='22023'; end if;
  if exists(select 1 from own_business.journal_lines where account_id=p_account_id) then
    raise exception 'Account with journal history cannot be archived' using errcode='55000';
  end if;
  update own_business.chart_of_accounts set status='archived',updated_by=auth.uid(),updated_at=now(),
    description=left(description||E'\nArchived: '||p_reason,2000)
  where id=p_account_id and is_system_account=false and status='active';
  if not found then raise exception 'Account is not archivable' using errcode='P0002'; end if;
end;
$$;

create or replace function private.admin_get_own_accounting_periods()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  return coalesce((select jsonb_agg(to_jsonb(p) order by p.starts_on desc)
    from own_business.accounting_periods p),'[]'::jsonb);
end;
$$;

create or replace function private.admin_get_own_journal_entries(p_status text default 'all',p_offset integer default 0,p_limit integer default 50)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_status not in ('all','draft','submitted','approved','rejected','posted','reversed')
     or p_offset<0 or p_limit not between 1 and 100 then raise exception 'Invalid journal page request' using errcode='22023'; end if;
  return jsonb_build_object(
    'items',coalesce((select jsonb_agg(to_jsonb(j) order by j.journal_date desc,j.created_at desc)
      from (select * from own_business.journal_entries where p_status='all' or status=p_status
        order by journal_date desc,created_at desc offset p_offset limit p_limit) j),'[]'::jsonb),
    'total_count',(select count(*) from own_business.journal_entries where p_status='all' or status=p_status)
  );
end;
$$;

create or replace function private.admin_get_own_journal_detail(p_journal_entry_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  select to_jsonb(j)||jsonb_build_object(
    'lines',coalesce((select jsonb_agg(jsonb_build_object('id',l.id,'line_number',l.line_number,
      'account_id',l.account_id,'account_code',a.account_code,'account_name',a.account_name,
      'description',l.description,'debit',l.debit,'credit',l.credit,'cost_center',l.cost_center)
      order by l.line_number)
      from own_business.journal_lines l join own_business.chart_of_accounts a on a.id=l.account_id
      where l.journal_entry_id=j.id),'[]'::jsonb),
    'events',coalesce((select jsonb_agg(to_jsonb(e) order by e.created_at desc)
      from own_business.journal_events e where e.journal_entry_id=j.id),'[]'::jsonb)
  ) into v_result from own_business.journal_entries j where j.id=p_journal_entry_id;
  if v_result is null then raise exception 'Journal entry not found' using errcode='P0002'; end if;
  return v_result;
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
    where l.account_id=p_account_id and j.status='posted' and j.journal_date<p_from;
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
    where l.account_id=p_account_id and j.status='posted' and j.journal_date between p_from and p_to
    order by j.journal_date,j.journal_no,l.line_number limit p_limit
  ) x;
  return jsonb_build_object('opening_balance',v_opening,'items',v_rows);
end;
$$;

revoke all on function private.admin_request_own_accounting_period_reopen(uuid,text),
  private.admin_review_own_accounting_period_reopen(uuid,text,text),
  private.admin_archive_own_chart_account(uuid,text),private.admin_get_own_accounting_periods(),
  private.admin_get_own_journal_entries(text,integer,integer),private.admin_get_own_journal_detail(uuid)
from public,anon,authenticated;
grant execute on function private.admin_request_own_accounting_period_reopen(uuid,text),
  private.admin_review_own_accounting_period_reopen(uuid,text,text),
  private.admin_archive_own_chart_account(uuid,text),private.admin_get_own_accounting_periods(),
  private.admin_get_own_journal_entries(text,integer,integer),private.admin_get_own_journal_detail(uuid)
to authenticated;

create or replace function public.admin_request_own_accounting_period_reopen(p_period_id uuid,p_reason text)
returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_request_own_accounting_period_reopen($1,$2) $$;
create or replace function public.admin_review_own_accounting_period_reopen(p_request_id uuid,p_decision text,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_review_own_accounting_period_reopen($1,$2,$3) $$;
create or replace function public.admin_archive_own_chart_account(p_account_id uuid,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_archive_own_chart_account($1,$2) $$;
create or replace function public.admin_get_own_accounting_periods()
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_accounting_periods() $$;
create or replace function public.admin_get_own_journal_entries(p_status text default 'all',p_offset integer default 0,p_limit integer default 50)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_journal_entries($1,$2,$3) $$;
create or replace function public.admin_get_own_journal_detail(p_journal_entry_id uuid)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_journal_detail($1) $$;

revoke all on function public.admin_request_own_accounting_period_reopen(uuid,text),
  public.admin_review_own_accounting_period_reopen(uuid,text,text),
  public.admin_archive_own_chart_account(uuid,text),public.admin_get_own_accounting_periods(),
  public.admin_get_own_journal_entries(text,integer,integer),public.admin_get_own_journal_detail(uuid)
from public,anon;
grant execute on function public.admin_request_own_accounting_period_reopen(uuid,text),
  public.admin_review_own_accounting_period_reopen(uuid,text,text),
  public.admin_archive_own_chart_account(uuid,text),public.admin_get_own_accounting_periods(),
  public.admin_get_own_journal_entries(text,integer,integer),public.admin_get_own_journal_detail(uuid)
to authenticated;
