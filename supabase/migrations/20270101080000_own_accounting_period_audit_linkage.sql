-- Append-only Own Business accounting period audit linkage.
-- Captures period status transitions and reopen request lifecycle from this migration forward.
create table if not exists own_business.accounting_period_events (
  id uuid primary key default gen_random_uuid(),
  period_id uuid not null references own_business.accounting_periods(id) on delete restrict,
  event_type text not null check (event_type in (
    'period_created','period_locked','period_reopened',
    'reopen_requested','reopen_approved','reopen_rejected'
  )),
  actor_id uuid references auth.users(id) on delete set null,
  source_table text not null,
  source_record_id uuid not null,
  previous_status text not null default '',
  new_status text not null default '',
  reason text not null default '',
  occurred_at timestamptz not null default statement_timestamp()
);
create index if not exists own_accounting_period_events_period_time_idx
  on own_business.accounting_period_events(period_id, occurred_at desc, id desc);
create index if not exists own_accounting_period_events_source_idx
  on own_business.accounting_period_events(source_table, source_record_id);
alter table own_business.accounting_period_events enable row level security;
revoke all on own_business.accounting_period_events from public, anon, authenticated;

create or replace function private.prevent_own_accounting_period_event_mutation()
returns trigger
language plpgsql
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  raise exception 'Accounting period audit events are append-only' using errcode='55000';
end;
$$;

drop trigger if exists own_accounting_period_events_immutable on own_business.accounting_period_events;
create trigger own_accounting_period_events_immutable
before update or delete on own_business.accounting_period_events
for each row execute function private.prevent_own_accounting_period_event_mutation();

create or replace function private.capture_own_accounting_period_event()
returns trigger
language plpgsql
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if tg_op = 'INSERT' then
    insert into own_business.accounting_period_events(
      period_id,event_type,actor_id,source_table,source_record_id,
      previous_status,new_status,reason
    ) values (
      new.id,'period_created',auth.uid(),'accounting_periods',new.id,
      '',new.status,coalesce(new.lock_reason,'')
    );
    return new;
  end if;

  if old.status is distinct from new.status
     and (new.status='locked' or (old.status='locked' and new.status='open')) then
    insert into own_business.accounting_period_events(
      period_id,event_type,actor_id,source_table,source_record_id,
      previous_status,new_status,reason
    ) values (
      new.id,
      case
        when new.status='locked' then 'period_locked'
        when old.status='locked' and new.status='open' then 'period_reopened'
        else 'period_reopened'
      end,
      auth.uid(),'accounting_periods',new.id,
      old.status,new.status,coalesce(new.lock_reason,'')
    );
  end if;
  return new;
end;
$$;

-- Keep the event vocabulary constrained to actual lifecycle transitions.
alter table own_business.accounting_period_events
  drop constraint if exists accounting_period_events_event_type_check;
alter table own_business.accounting_period_events
  add constraint accounting_period_events_event_type_check check (event_type in (
    'period_created','period_locked','period_reopened',
    'reopen_requested','reopen_approved','reopen_rejected'
  ));

drop trigger if exists own_accounting_period_audit_capture on own_business.accounting_periods;
create trigger own_accounting_period_audit_capture
after insert or update of status on own_business.accounting_periods
for each row execute function private.capture_own_accounting_period_event();

create or replace function private.capture_own_period_reopen_request_event()
returns trigger
language plpgsql
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if tg_op='INSERT' then
    insert into own_business.accounting_period_events(
      period_id,event_type,actor_id,source_table,source_record_id,
      previous_status,new_status,reason
    ) values (
      new.period_id,'reopen_requested',coalesce(auth.uid(),new.requested_by),
      'accounting_period_reopen_requests',new.id,'',new.status,new.reason
    );
    return new;
  end if;

  if old.status is distinct from new.status then
    insert into own_business.accounting_period_events(
      period_id,event_type,actor_id,source_table,source_record_id,
      previous_status,new_status,reason
    ) values (
      new.period_id,
      case new.status
        when 'approved' then 'reopen_approved'
        when 'rejected' then 'reopen_rejected'
        else 'reopen_requested'
      end,
      coalesce(auth.uid(),new.reviewed_by,new.requested_by),
      'accounting_period_reopen_requests',new.id,
      old.status,new.status,
      case when new.review_reason<>'' then new.review_reason else new.reason end
    );
  end if;
  return new;
end;
$$;

drop trigger if exists own_accounting_period_reopen_audit_capture
  on own_business.accounting_period_reopen_requests;
create trigger own_accounting_period_reopen_audit_capture
after insert or update of status on own_business.accounting_period_reopen_requests
for each row execute function private.capture_own_period_reopen_request_event();

create or replace function private.admin_get_own_accounting_period_audit(p_limit integer default 300)
returns jsonb
language plpgsql
stable
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  if p_limit not between 1 and 500 then
    raise exception 'Invalid accounting period audit limit' using errcode='22023';
  end if;

  return coalesce((
    select jsonb_agg(to_jsonb(events) order by events.occurred_at desc,events.id desc)
    from (
      select e.id,e.period_id,p.period_code,p.period_name,e.event_type,e.actor_id,
        e.source_table,e.source_record_id,e.previous_status,e.new_status,e.reason,e.occurred_at
      from own_business.accounting_period_events e
      join own_business.accounting_periods p on p.id=e.period_id
      order by e.occurred_at desc,e.id desc
      limit p_limit
    ) events
  ),'[]'::jsonb);
end;
$$;

revoke all on function private.admin_get_own_accounting_period_audit(integer)
  from public,anon,authenticated;
grant execute on function private.admin_get_own_accounting_period_audit(integer)
  to authenticated;

create or replace function public.admin_get_own_accounting_period_audit(p_limit integer default 300)
returns jsonb
language sql
stable
security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_accounting_period_audit($1) $$;

revoke all on function public.admin_get_own_accounting_period_audit(integer)
  from public,anon;
grant execute on function public.admin_get_own_accounting_period_audit(integer)
  to authenticated;
