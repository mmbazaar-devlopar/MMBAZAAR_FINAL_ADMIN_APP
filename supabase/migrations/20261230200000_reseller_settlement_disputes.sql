-- Reseller settlement dispute intake and finance review.
-- This workflow records claims and decisions only; it never changes payable amounts or moves money.

create table if not exists public.reseller_settlement_disputes (
  id uuid primary key default gen_random_uuid(),
  reseller_id uuid not null references public.reseller_profiles(user_id) on delete restrict,
  payable_id uuid references public.reseller_margin_payables(id) on delete restrict,
  payout_id uuid references public.reseller_payouts(id) on delete restrict,
  subject text not null check (length(btrim(subject)) between 4 and 160),
  description text not null check (length(btrim(description)) between 10 and 4000),
  status text not null default 'open'
    check (status in ('open','under_review','resolved','rejected','withdrawn')),
  resolution_note text not null default '',
  submitted_by uuid not null references auth.users(id),
  reviewed_by uuid references auth.users(id),
  reviewed_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint reseller_settlement_dispute_one_target
    check (num_nonnulls(payable_id,payout_id)=1),
  constraint reseller_settlement_dispute_review_state
    check (
      (status in ('resolved','rejected') and reviewed_at is not null and reviewed_by is not null and length(btrim(resolution_note)) >= 4)
      or (status not in ('resolved','rejected'))
    )
);

create unique index if not exists reseller_settlement_dispute_open_payable_uq
  on public.reseller_settlement_disputes(reseller_id,payable_id)
  where payable_id is not null and status in ('open','under_review');
create unique index if not exists reseller_settlement_dispute_open_payout_uq
  on public.reseller_settlement_disputes(reseller_id,payout_id)
  where payout_id is not null and status in ('open','under_review');
create index if not exists reseller_settlement_disputes_reseller_created_idx
  on public.reseller_settlement_disputes(reseller_id,created_at desc);
create index if not exists reseller_settlement_disputes_status_created_idx
  on public.reseller_settlement_disputes(status,created_at desc);

create table if not exists public.reseller_settlement_dispute_events (
  id uuid primary key default gen_random_uuid(),
  dispute_id uuid not null references public.reseller_settlement_disputes(id) on delete restrict,
  event_type text not null check (event_type in ('submitted','review_started','resolved','rejected','withdrawn')),
  previous_status text not null default '',
  new_status text not null,
  note text not null default '',
  actor_id uuid not null references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists reseller_settlement_dispute_events_dispute_idx
  on public.reseller_settlement_dispute_events(dispute_id,created_at,id);

alter table public.reseller_settlement_disputes enable row level security;
alter table public.reseller_settlement_dispute_events enable row level security;

create policy reseller_settlement_disputes_read_owner_or_finance
on public.reseller_settlement_disputes for select to authenticated
using (reseller_id=private.current_reseller_id() or private.can_manage_finance());

create policy reseller_settlement_dispute_events_read_owner_or_finance
on public.reseller_settlement_dispute_events for select to authenticated
using (
  private.can_manage_finance() or exists (
    select 1 from public.reseller_settlement_disputes d
    where d.id=dispute_id and d.reseller_id=private.current_reseller_id()
  )
);

revoke all on public.reseller_settlement_disputes,public.reseller_settlement_dispute_events
from public,anon,authenticated;
grant select on public.reseller_settlement_disputes,public.reseller_settlement_dispute_events to authenticated;

create or replace function public.reseller_submit_settlement_dispute(
  p_payable_id uuid,
  p_payout_id uuid,
  p_subject text,
  p_description text
)
returns uuid
language plpgsql
security definer
set search_path = 'pg_catalog','public','private','pg_temp'
as $$
declare
  v_reseller_id uuid;
  v_id uuid;
begin
  v_reseller_id := private.current_reseller_id();
  if v_reseller_id is null then
    raise exception 'active reseller identity required' using errcode='42501';
  end if;
  if num_nonnulls(p_payable_id,p_payout_id) <> 1 then
    raise exception 'exactly one settlement record is required' using errcode='22023';
  end if;
  if length(btrim(coalesce(p_subject,''))) not between 4 and 160
     or length(btrim(coalesce(p_description,''))) not between 10 and 4000 then
    raise exception 'subject or description length is invalid' using errcode='22023';
  end if;

  if p_payable_id is not null and not exists (
    select 1 from public.reseller_margin_payables
    where id=p_payable_id and reseller_id=v_reseller_id
  ) then
    raise exception 'payable record not found' using errcode='P0002';
  end if;
  if p_payout_id is not null and not exists (
    select 1 from public.reseller_payouts
    where id=p_payout_id and reseller_id=v_reseller_id
  ) then
    raise exception 'payout record not found' using errcode='P0002';
  end if;

  insert into public.reseller_settlement_disputes(
    reseller_id,payable_id,payout_id,subject,description,submitted_by
  ) values (
    v_reseller_id,p_payable_id,p_payout_id,btrim(p_subject),btrim(p_description),(select auth.uid())
  ) returning id into v_id;

  insert into public.reseller_settlement_dispute_events(
    dispute_id,event_type,previous_status,new_status,note,actor_id
  ) values (v_id,'submitted','','open',btrim(p_description),(select auth.uid()));

  return v_id;
end
$$;

create or replace function public.admin_update_reseller_settlement_dispute(
  p_dispute_id uuid,
  p_expected_status text,
  p_new_status text,
  p_resolution_note text default ''
)
returns uuid
language plpgsql
security definer
set search_path = 'pg_catalog','public','private','pg_temp'
as $$
declare
  v_dispute public.reseller_settlement_disputes%rowtype;
  v_event text;
begin
  if not private.can_manage_finance() then
    raise exception 'finance access required' using errcode='42501';
  end if;

  select * into v_dispute
  from public.reseller_settlement_disputes
  where id=p_dispute_id
  for update;
  if not found then
    raise exception 'dispute not found' using errcode='P0002';
  end if;
  if v_dispute.status <> p_expected_status then
    raise exception 'dispute status changed; refresh before applying the decision' using errcode='40001';
  end if;
  if not (
    (v_dispute.status='open' and p_new_status in ('under_review','resolved','rejected'))
    or (v_dispute.status='under_review' and p_new_status in ('resolved','rejected'))
  ) then
    raise exception 'unsupported dispute status transition' using errcode='22023';
  end if;
  if p_new_status in ('resolved','rejected')
     and length(btrim(coalesce(p_resolution_note,''))) < 4 then
    raise exception 'a decision reason of at least four characters is required' using errcode='22023';
  end if;

  v_event := case p_new_status
    when 'under_review' then 'review_started'
    when 'resolved' then 'resolved'
    else 'rejected'
  end;

  update public.reseller_settlement_disputes
  set status=p_new_status,
      resolution_note=case when p_new_status in ('resolved','rejected') then btrim(p_resolution_note) else '' end,
      reviewed_by=case when p_new_status in ('resolved','rejected') then (select auth.uid()) else null end,
      reviewed_at=case when p_new_status in ('resolved','rejected') then now() else null end,
      updated_at=now()
  where id=p_dispute_id;

  insert into public.reseller_settlement_dispute_events(
    dispute_id,event_type,previous_status,new_status,note,actor_id
  ) values (
    p_dispute_id,v_event,v_dispute.status,p_new_status,
    case when p_new_status in ('resolved','rejected') then btrim(p_resolution_note) else '' end,
    (select auth.uid())
  );
  return p_dispute_id;
end
$$;

create or replace function public.reseller_withdraw_settlement_dispute(p_dispute_id uuid)
returns uuid
language plpgsql
security definer
set search_path = 'pg_catalog','public','private','pg_temp'
as $$
declare
  v_reseller_id uuid;
  v_old_status text;
begin
  v_reseller_id := private.current_reseller_id();
  if v_reseller_id is null then
    raise exception 'active reseller identity required' using errcode='42501';
  end if;
  update public.reseller_settlement_disputes
  set status='withdrawn',updated_at=now()
  where id=p_dispute_id and reseller_id=v_reseller_id and status='open'
  returning 'open' into v_old_status;
  if not found then
    raise exception 'only your open dispute can be withdrawn' using errcode='42501';
  end if;
  insert into public.reseller_settlement_dispute_events(
    dispute_id,event_type,previous_status,new_status,actor_id
  ) values (p_dispute_id,'withdrawn',v_old_status,'withdrawn',(select auth.uid()));
  return p_dispute_id;
end
$$;

create or replace function public.admin_get_reseller_settlement_disputes()
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  v_disputes jsonb;
  v_count bigint;
begin
  if not private.can_manage_finance() then
    raise exception 'finance access required' using errcode='42501';
  end if;
  select count(*) into v_count from public.reseller_settlement_disputes;
  select coalesce(jsonb_agg(to_jsonb(q) order by q.created_at desc,q.id desc),'[]'::jsonb)
  into v_disputes
  from (
    select d.id,d.reseller_id,d.payable_id,d.payout_id,d.subject,d.description,
      d.status,d.resolution_note,d.submitted_by,d.reviewed_by,d.reviewed_at,
      d.created_at,d.updated_at,
      coalesce((select jsonb_agg(to_jsonb(e) order by e.created_at,e.id)
        from public.reseller_settlement_dispute_events e where e.dispute_id=d.id),'[]'::jsonb) as events,
      coalesce(nullif(rp.business_name,''),rp.contact_phone,'রিসেলার') as reseller_name
    from public.reseller_settlement_disputes d
    join public.reseller_profiles rp on rp.user_id=d.reseller_id
    order by d.created_at desc,d.id desc
    limit 500
  ) q;
  return jsonb_build_object(
    'disputes',v_disputes,
    'record_count',v_count,
    'truncated',v_count>500,
    'generated_at',now()
  );
end
$$;

revoke all on function public.reseller_submit_settlement_dispute(uuid,uuid,text,text) from public,anon;
revoke all on function public.admin_update_reseller_settlement_dispute(uuid,text,text,text) from public,anon;
revoke all on function public.reseller_withdraw_settlement_dispute(uuid) from public,anon;
revoke all on function public.admin_get_reseller_settlement_disputes() from public,anon;
grant execute on function public.reseller_submit_settlement_dispute(uuid,uuid,text,text) to authenticated;
grant execute on function public.admin_update_reseller_settlement_dispute(uuid,text,text,text) to authenticated;
grant execute on function public.reseller_withdraw_settlement_dispute(uuid) to authenticated;
grant execute on function public.admin_get_reseller_settlement_disputes() to authenticated;

comment on table public.reseller_settlement_disputes is
'Reseller settlement claims and Finance review state. Decisions are audit-tracked and do not mutate payable or payout records.';
comment on table public.reseller_settlement_dispute_events is
'Append-only lifecycle events for reseller settlement disputes.';
