-- Configurable, auditable settlement account-role mapping policy.
-- This registry never creates or posts a journal; Finance keeps manual journal and period controls.

create table if not exists own_business.settlement_account_mappings (
  id uuid primary key default gen_random_uuid(),
  settlement_type text not null check (settlement_type in ('cod_courier','bank','mobile_wallet')),
  provider text not null check (length(btrim(provider)) between 1 and 120),
  version integer not null check (version>0),
  settlement_asset_account_id uuid not null references own_business.chart_of_accounts(id) on delete restrict,
  collection_clearing_account_id uuid not null references own_business.chart_of_accounts(id) on delete restrict,
  provider_fee_expense_account_id uuid not null references own_business.chart_of_accounts(id) on delete restrict,
  variance_gain_account_id uuid not null references own_business.chart_of_accounts(id) on delete restrict,
  variance_loss_account_id uuid not null references own_business.chart_of_accounts(id) on delete restrict,
  effective_from date not null,
  effective_to date,
  status text not null default 'draft' check (status in ('draft','approved','rejected','retired')),
  reason text not null check (length(btrim(reason)) between 3 and 2000),
  created_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  approved_by uuid references auth.users(id),
  approved_at timestamptz,
  approval_reason text not null default '',
  rejected_by uuid references auth.users(id),
  rejected_at timestamptz,
  rejection_reason text not null default '',
  retired_by uuid references auth.users(id),
  retired_at timestamptz,
  retirement_reason text not null default '',
  updated_at timestamptz not null default now(),
  check (effective_to is null or effective_to>=effective_from),
  unique(settlement_type,provider,version)
);
create index if not exists own_settlement_account_mapping_approved_provider_idx
  on own_business.settlement_account_mappings(settlement_type,lower(provider),effective_from,effective_to)
  where status='approved';
create index if not exists own_settlement_account_mappings_provider_idx
  on own_business.settlement_account_mappings(settlement_type,lower(provider),version desc);

create table if not exists own_business.settlement_account_mapping_events (
  id uuid primary key default gen_random_uuid(),
  mapping_id uuid not null references own_business.settlement_account_mappings(id) on delete restrict,
  event_type text not null check (event_type in ('mapping_created','mapping_approved','mapping_rejected','mapping_retired')),
  previous_status text,
  next_status text not null,
  reason text not null,
  evidence jsonb not null default '{}'::jsonb,
  actor_id uuid not null references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists own_settlement_account_mapping_events_idx
  on own_business.settlement_account_mapping_events(mapping_id,created_at desc,id desc);

alter table own_business.settlement_account_mappings enable row level security;
alter table own_business.settlement_account_mapping_events enable row level security;
revoke all on own_business.settlement_account_mappings,own_business.settlement_account_mapping_events
from public,anon,authenticated;

create or replace function private.guard_own_settlement_account_mapping()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if tg_op='DELETE' then
    raise exception 'Settlement account mappings cannot be deleted' using errcode='55000';
  end if;
  if new.id is distinct from old.id
     or new.settlement_type is distinct from old.settlement_type
     or new.provider is distinct from old.provider
     or new.version is distinct from old.version
     or new.settlement_asset_account_id is distinct from old.settlement_asset_account_id
     or new.collection_clearing_account_id is distinct from old.collection_clearing_account_id
     or new.provider_fee_expense_account_id is distinct from old.provider_fee_expense_account_id
     or new.variance_gain_account_id is distinct from old.variance_gain_account_id
     or new.variance_loss_account_id is distinct from old.variance_loss_account_id
     or new.effective_from is distinct from old.effective_from
     or new.effective_to is distinct from old.effective_to
     or new.reason is distinct from old.reason
     or new.created_by is distinct from old.created_by
     or new.created_at is distinct from old.created_at then
    raise exception 'Settlement mapping version and account-role configuration are immutable'
      using errcode='55000';
  end if;
  if not (
    (old.status='draft' and new.status in ('approved','rejected'))
    or (old.status='approved' and new.status='retired')
  ) then
    raise exception 'Settlement mapping status transition is not allowed' using errcode='55000';
  end if;
  if old.status='draft' and new.status='approved' then
    if new.approved_by is null or new.approved_at is null or length(btrim(new.approval_reason))<3
       or new.rejected_by is not null or new.rejected_at is not null then
      raise exception 'Approved settlement mapping requires reviewer, timestamp and reason'
        using errcode='23514';
    end if;
  elsif old.status='draft' and new.status='rejected' then
    if new.rejected_by is null or new.rejected_at is null or length(btrim(new.rejection_reason))<3
       or new.approved_by is not null or new.approved_at is not null then
      raise exception 'Rejected settlement mapping requires reviewer, timestamp and reason'
        using errcode='23514';
    end if;
  elsif old.status='approved' and new.status='retired' then
    if new.retired_by is null or new.retired_at is null or length(btrim(new.retirement_reason))<3
       or new.approved_by is distinct from old.approved_by
       or new.approved_at is distinct from old.approved_at
       or new.approval_reason is distinct from old.approval_reason then
      raise exception 'Retired settlement mapping requires retirement reviewer and reason'
        using errcode='23514';
    end if;
  end if;
  return new;
end;
$$;
revoke all on function private.guard_own_settlement_account_mapping()
from public,anon,authenticated;
drop trigger if exists own_settlement_account_mapping_guard
  on own_business.settlement_account_mappings;
create trigger own_settlement_account_mapping_guard
before update or delete on own_business.settlement_account_mappings
for each row execute function private.guard_own_settlement_account_mapping();

create or replace function private.guard_own_settlement_mapping_account_archive()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $
begin
  if old.status='active' and new.status<>'active' and exists (
    select 1 from own_business.settlement_account_mappings m
    where m.status='approved'
      and old.id in (
        m.settlement_asset_account_id,m.collection_clearing_account_id,
        m.provider_fee_expense_account_id,m.variance_gain_account_id,m.variance_loss_account_id
      )
  ) then
    raise exception 'Retire every approved settlement mapping using this account before archiving it'
      using errcode='55000';
  end if;
  return new;
end;
$;
revoke all on function private.guard_own_settlement_mapping_account_archive()
from public,anon,authenticated;
drop trigger if exists own_settlement_mapping_account_archive_guard
  on own_business.chart_of_accounts;
create trigger own_settlement_mapping_account_archive_guard
before update of status on own_business.chart_of_accounts
for each row execute function private.guard_own_settlement_mapping_account_archive();

create or replace function private.prevent_own_settlement_account_mapping_event_mutation()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  raise exception 'Settlement mapping events are append-only' using errcode='55000';
end;
$$;
revoke all on function private.prevent_own_settlement_account_mapping_event_mutation()
from public,anon,authenticated;
drop trigger if exists own_settlement_account_mapping_events_immutable
  on own_business.settlement_account_mapping_events;
create trigger own_settlement_account_mapping_events_immutable
before update or delete on own_business.settlement_account_mapping_events
for each row execute function private.prevent_own_settlement_account_mapping_event_mutation();

create or replace function private.admin_create_own_settlement_account_mapping(
  p_settlement_type text,p_provider text,
  p_settlement_asset_account_id uuid,p_collection_clearing_account_id uuid,
  p_provider_fee_expense_account_id uuid,p_variance_gain_account_id uuid,
  p_variance_loss_account_id uuid,p_effective_from date,p_effective_to date,p_reason text
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_type text:=lower(btrim(coalesce(p_settlement_type,'')));
  v_provider text:=btrim(coalesce(p_provider,''));
  v_reason text:=btrim(coalesce(p_reason,''));
  v_version integer;
  v_id uuid;
  v_account_id uuid;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  if v_type not in ('cod_courier','bank','mobile_wallet')
     or length(v_provider) not between 1 and 120
     or p_settlement_asset_account_id is null or p_collection_clearing_account_id is null
     or p_provider_fee_expense_account_id is null or p_variance_gain_account_id is null
     or p_variance_loss_account_id is null or p_effective_from is null
     or (p_effective_to is not null and p_effective_to<p_effective_from)
     or length(v_reason) not between 3 and 2000 then
    raise exception 'Settlement type, provider, five account roles, effective date and reason are required'
      using errcode='22023';
  end if;
  perform pg_advisory_xact_lock(hashtextextended(v_type||'|'||lower(v_provider),0));
  foreach v_account_id in array array[
    p_settlement_asset_account_id,p_collection_clearing_account_id,
    p_provider_fee_expense_account_id,p_variance_gain_account_id,p_variance_loss_account_id
  ] loop
    perform 1 from own_business.chart_of_accounts
    where id=v_account_id and status='active' for share;
    if not found then
      raise exception 'Every mapped chart account must exist and be active' using errcode='22023';
    end if;
  end loop;
  select coalesce(max(version),0)+1 into v_version
  from own_business.settlement_account_mappings
  where settlement_type=v_type and lower(provider)=lower(v_provider);

  insert into own_business.settlement_account_mappings(
    settlement_type,provider,version,settlement_asset_account_id,
    collection_clearing_account_id,provider_fee_expense_account_id,
    variance_gain_account_id,variance_loss_account_id,
    effective_from,effective_to,status,reason,created_by
  ) values (
    v_type,v_provider,v_version,p_settlement_asset_account_id,
    p_collection_clearing_account_id,p_provider_fee_expense_account_id,
    p_variance_gain_account_id,p_variance_loss_account_id,
    p_effective_from,p_effective_to,'draft',v_reason,auth.uid()
  ) returning id into v_id;
  insert into own_business.settlement_account_mapping_events(
    mapping_id,event_type,previous_status,next_status,reason,evidence,actor_id
  ) values (v_id,'mapping_created',null,'draft',v_reason,
    jsonb_build_object('settlement_type',v_type,'provider',v_provider,'version',v_version,
      'settlement_asset_account_id',p_settlement_asset_account_id,
      'collection_clearing_account_id',p_collection_clearing_account_id,
      'provider_fee_expense_account_id',p_provider_fee_expense_account_id,
      'variance_gain_account_id',p_variance_gain_account_id,
      'variance_loss_account_id',p_variance_loss_account_id),auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_review_own_settlement_account_mapping(
  p_mapping_id uuid,p_decision text,p_reason text
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_mapping own_business.settlement_account_mappings%rowtype;
  v_decision text:=lower(btrim(coalesce(p_decision,'')));
  v_reason text:=btrim(coalesce(p_reason,''));
  v_event_id uuid;
  v_account_id uuid;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  if p_mapping_id is null or v_decision not in ('approve','reject')
     or length(v_reason) not between 3 and 2000 then
    raise exception 'Mapping decision and review reason are required' using errcode='22023';
  end if;
  select * into v_mapping from own_business.settlement_account_mappings
  where id=p_mapping_id for update;
  if not found then raise exception 'Settlement account mapping not found' using errcode='P0002'; end if;
  if v_mapping.status<>'draft' then
    raise exception 'Only draft settlement account mappings can be reviewed' using errcode='55000';
  end if;
  if v_mapping.created_by=auth.uid() then
    raise exception 'Mapping creator cannot approve or reject their own mapping' using errcode='42501';
  end if;
  if v_decision='approve' then
    foreach v_account_id in array array[
      v_mapping.settlement_asset_account_id,v_mapping.collection_clearing_account_id,
      v_mapping.provider_fee_expense_account_id,v_mapping.variance_gain_account_id,
      v_mapping.variance_loss_account_id
    ] loop
      perform 1 from own_business.chart_of_accounts
      where id=v_account_id and status='active' for share;
      if not found then
        raise exception 'Mapped chart account is no longer active' using errcode='55000';
      end if;
    end loop;
    if exists (
      select 1 from own_business.settlement_account_mappings m
      where m.id<>v_mapping.id and m.status='approved'
        and m.settlement_type=v_mapping.settlement_type
        and lower(m.provider)=lower(v_mapping.provider)
        and daterange(m.effective_from,coalesce(m.effective_to+1,'infinity'::date),'[)')
          && daterange(v_mapping.effective_from,coalesce(v_mapping.effective_to+1,'infinity'::date),'[)')
    ) then
      raise exception 'An approved mapping already covers an overlapping effective date range for this provider'
        using errcode='23505';
    end if;
    update own_business.settlement_account_mappings set
      status='approved',approved_by=auth.uid(),approved_at=now(),
      approval_reason=v_reason,updated_at=now()
    where id=p_mapping_id;
  else
    update own_business.settlement_account_mappings set
      status='rejected',rejected_by=auth.uid(),rejected_at=now(),
      rejection_reason=v_reason,updated_at=now()
    where id=p_mapping_id;
  end if;
  insert into own_business.settlement_account_mapping_events(
    mapping_id,event_type,previous_status,next_status,reason,actor_id
  ) values (p_mapping_id,case when v_decision='approve' then 'mapping_approved' else 'mapping_rejected' end,
    'draft',case when v_decision='approve' then 'approved' else 'rejected' end,v_reason,auth.uid())
  returning id into v_event_id;
  return v_event_id;
end;
$$;

create or replace function private.admin_retire_own_settlement_account_mapping(
  p_mapping_id uuid,p_reason text
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_mapping own_business.settlement_account_mappings%rowtype;
  v_reason text:=btrim(coalesce(p_reason,''));
  v_event_id uuid;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  if p_mapping_id is null or length(v_reason) not between 3 and 2000 then
    raise exception 'Mapping retirement reason is required' using errcode='22023';
  end if;
  select * into v_mapping from own_business.settlement_account_mappings
  where id=p_mapping_id for update;
  if not found then raise exception 'Settlement account mapping not found' using errcode='P0002'; end if;
  if v_mapping.status<>'approved' then
    raise exception 'Only approved settlement account mappings can be retired' using errcode='55000';
  end if;
  update own_business.settlement_account_mappings set
    status='retired',retired_by=auth.uid(),retired_at=now(),
    retirement_reason=v_reason,updated_at=now()
  where id=p_mapping_id;
  insert into own_business.settlement_account_mapping_events(
    mapping_id,event_type,previous_status,next_status,reason,actor_id
  ) values (p_mapping_id,'mapping_retired','approved','retired',v_reason,auth.uid())
  returning id into v_event_id;
  return v_event_id;
end;
$$;

create or replace function private.admin_get_own_settlement_account_mappings(p_limit integer default 100)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  if p_limit is null or p_limit not between 1 and 200 then
    raise exception 'Invalid settlement mapping page limit' using errcode='22023';
  end if;
  select coalesce(jsonb_agg(to_jsonb(q) order by q.settlement_type,q.provider,q.version desc),'[]'::jsonb)
  into v_rows
  from (
    select m.*,
      sa.account_code settlement_asset_account_code,sa.account_name settlement_asset_account_name,
      cc.account_code collection_clearing_account_code,cc.account_name collection_clearing_account_name,
      fe.account_code provider_fee_expense_account_code,fe.account_name provider_fee_expense_account_name,
      vg.account_code variance_gain_account_code,vg.account_name variance_gain_account_name,
      vl.account_code variance_loss_account_code,vl.account_name variance_loss_account_name,
      coalesce((
        select jsonb_agg(to_jsonb(e) order by e.created_at asc,e.id asc)
        from (
          select * from own_business.settlement_account_mapping_events
          where mapping_id=m.id order by created_at desc,id desc limit 50
        ) e
      ),'[]'::jsonb) events
    from own_business.settlement_account_mappings m
    join own_business.chart_of_accounts sa on sa.id=m.settlement_asset_account_id
    join own_business.chart_of_accounts cc on cc.id=m.collection_clearing_account_id
    join own_business.chart_of_accounts fe on fe.id=m.provider_fee_expense_account_id
    join own_business.chart_of_accounts vg on vg.id=m.variance_gain_account_id
    join own_business.chart_of_accounts vl on vl.id=m.variance_loss_account_id
    order by m.created_at desc,m.id desc limit p_limit
  ) q;
  return v_rows;
end;
$$;

revoke all on function private.admin_create_own_settlement_account_mapping(text,text,uuid,uuid,uuid,uuid,uuid,date,date,text),
  private.admin_review_own_settlement_account_mapping(uuid,text,text),
  private.admin_retire_own_settlement_account_mapping(uuid,text),
  private.admin_get_own_settlement_account_mappings(integer)
from public,anon,authenticated;
grant execute on function private.admin_create_own_settlement_account_mapping(text,text,uuid,uuid,uuid,uuid,uuid,date,date,text),
  private.admin_review_own_settlement_account_mapping(uuid,text,text),
  private.admin_retire_own_settlement_account_mapping(uuid,text),
  private.admin_get_own_settlement_account_mappings(integer)
to authenticated;

create or replace function public.admin_create_own_settlement_account_mapping(
  p_settlement_type text,p_provider text,p_settlement_asset_account_id uuid,
  p_collection_clearing_account_id uuid,p_provider_fee_expense_account_id uuid,
  p_variance_gain_account_id uuid,p_variance_loss_account_id uuid,
  p_effective_from date,p_effective_to date,p_reason text
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_own_settlement_account_mapping($1,$2,$3,$4,$5,$6,$7,$8,$9,$10) $$;
create or replace function public.admin_review_own_settlement_account_mapping(
  p_mapping_id uuid,p_decision text,p_reason text
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_review_own_settlement_account_mapping($1,$2,$3) $$;
create or replace function public.admin_retire_own_settlement_account_mapping(
  p_mapping_id uuid,p_reason text
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_retire_own_settlement_account_mapping($1,$2) $$;
create or replace function public.admin_get_own_settlement_account_mappings(p_limit integer default 100)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_settlement_account_mappings($1) $$;

revoke all on function public.admin_create_own_settlement_account_mapping(text,text,uuid,uuid,uuid,uuid,uuid,date,date,text),
  public.admin_review_own_settlement_account_mapping(uuid,text,text),
  public.admin_retire_own_settlement_account_mapping(uuid,text),
  public.admin_get_own_settlement_account_mappings(integer)
from public,anon;
grant execute on function public.admin_create_own_settlement_account_mapping(text,text,uuid,uuid,uuid,uuid,uuid,date,date,text),
  public.admin_review_own_settlement_account_mapping(uuid,text,text),
  public.admin_retire_own_settlement_account_mapping(uuid,text),
  public.admin_get_own_settlement_account_mappings(integer)
to authenticated;

comment on table own_business.settlement_account_mappings is
'Versioned Finance-approved role mapping for COD courier, bank and mobile-wallet settlement sources. Configuration only; it never creates or posts journals.';
comment on table own_business.settlement_account_mapping_events is
'Append-only audit trail for settlement account mapping creation, approval, rejection and retirement.';
