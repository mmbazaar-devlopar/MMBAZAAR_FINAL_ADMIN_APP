-- Configurable evidence review-age policy. This is an administrative review trigger,
-- not a legal retention schedule and never authorizes automatic deletion.
create table if not exists public.reseller_payout_evidence_review_policy (
  singleton boolean primary key default true check (singleton),
  review_after_days integer not null check (review_after_days between 1 and 36500),
  updated_at timestamptz not null default now(),
  updated_by uuid not null references auth.users(id),
  change_reason text not null check (length(btrim(change_reason)) >= 10)
);

create table if not exists public.reseller_payout_evidence_review_policy_events (
  id uuid primary key default gen_random_uuid(),
  previous_review_after_days integer,
  new_review_after_days integer not null check (new_review_after_days between 1 and 36500),
  reason text not null check (length(btrim(reason)) >= 10),
  actor_id uuid not null references auth.users(id),
  created_at timestamptz not null default now()
);
alter table public.reseller_payout_evidence_review_policy_events enable row level security;
revoke all on public.reseller_payout_evidence_review_policy_events from public,anon,authenticated;

alter table public.reseller_payout_evidence_review_policy enable row level security;
revoke all on public.reseller_payout_evidence_review_policy from public, anon, authenticated;

create or replace function public.admin_get_reseller_payout_evidence_review_policy()
returns jsonb language plpgsql stable security definer
set search_path='pg_catalog','public','private','pg_temp'
as $$
declare v_policy public.reseller_payout_evidence_review_policy%rowtype;
        v_due bigint := 0;\n        v_queue jsonb := '[]'::jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'finance access required' using errcode='42501';
  end if;
  select * into v_policy from public.reseller_payout_evidence_review_policy where singleton=true;
  if found then
    select count(*) into v_due
    from public.reseller_payout_evidence e
    where e.archived_at is null
      and e.created_at <= now() - make_interval(days => v_policy.review_after_days);
  end if;
  return jsonb_build_object(
    'configured', v_policy.singleton is true,
    'review_after_days', case when v_policy.singleton is true then v_policy.review_after_days else null end,
    'review_due_count', v_due,\n    'review_queue', v_queue,
    'updated_at', v_policy.updated_at,
    'updated_by', v_policy.updated_by,
    'change_reason', v_policy.change_reason,
    'generated_at', now(),
    'policy_notice', 'Age threshold triggers manual evidence review only. It is not a legal retention period and does not delete or archive evidence.'
  );
end $$;

create or replace function public.admin_set_reseller_payout_evidence_review_policy(
  p_review_after_days integer,
  p_reason text
) returns jsonb
language plpgsql security definer
set search_path='pg_catalog','public','private','pg_temp'
as $$
declare v_row public.reseller_payout_evidence_review_policy%rowtype;\n        v_previous integer;
begin
  if not private.can_manage_finance() then
    raise exception 'finance access required' using errcode='42501';
  end if;
  if p_review_after_days is null or p_review_after_days not between 1 and 36500 then
    raise exception 'review age must be between 1 and 36500 days' using errcode='22023';
  end if;
  if length(btrim(coalesce(p_reason,''))) < 10 then
    raise exception 'policy change reason must contain at least 10 characters' using errcode='22023';
  end if;
  select review_after_days into v_previous from public.reseller_payout_evidence_review_policy where singleton=true;\n  insert into public.reseller_payout_evidence_review_policy(
    singleton,review_after_days,updated_at,updated_by,change_reason
  ) values(true,p_review_after_days,now(),(select auth.uid()),btrim(p_reason))
  on conflict(singleton) do update set
    review_after_days=excluded.review_after_days,
    updated_at=excluded.updated_at,
    updated_by=excluded.updated_by,
    change_reason=excluded.change_reason
  returning * into v_row;
  return jsonb_build_object(
    'configured',true,
    'review_after_days',v_row.review_after_days,
    'updated_at',v_row.updated_at,
    'updated_by',v_row.updated_by,
    'change_reason',v_row.change_reason
  );
end $$;

revoke all on function public.admin_get_reseller_payout_evidence_review_policy() from public,anon;
revoke all on function public.admin_set_reseller_payout_evidence_review_policy(integer,text) from public,anon;
grant execute on function public.admin_get_reseller_payout_evidence_review_policy() to authenticated;
grant execute on function public.admin_set_reseller_payout_evidence_review_policy(integer,text) to authenticated;

comment on table public.reseller_payout_evidence_review_policy is
'Finance-configured manual review-age threshold only. It does not define legal retention or permit automatic archive/deletion.';
