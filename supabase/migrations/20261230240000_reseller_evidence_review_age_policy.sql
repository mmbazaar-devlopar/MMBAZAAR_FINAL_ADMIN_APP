-- Configurable evidence review-age policy with an audited change history.
-- This is a manual review trigger, not a legal retention schedule or deletion policy.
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

alter table public.reseller_payout_evidence_review_policy enable row level security;
alter table public.reseller_payout_evidence_review_policy_events enable row level security;
revoke all on public.reseller_payout_evidence_review_policy from public,anon,authenticated;
revoke all on public.reseller_payout_evidence_review_policy_events from public,anon,authenticated;

create index if not exists reseller_payout_evidence_review_age_idx
  on public.reseller_payout_evidence(created_at,id)
  where archived_at is null;

drop function if exists public.admin_get_reseller_payout_evidence_review_policy();
create function public.admin_get_reseller_payout_evidence_review_policy(
  p_offset integer default 0,
  p_limit integer default 50,
  p_status text default 'all',
  p_search text default ''
) returns jsonb
language plpgsql stable security definer
set search_path='pg_catalog','public','private','pg_temp'
as $$
declare
  v_policy public.reseller_payout_evidence_review_policy%rowtype;
  v_configured boolean := false;
  v_due bigint := 0;
  v_queue jsonb := '[]'::jsonb;
  v_events jsonb := '[]'::jsonb;
  v_offset integer := greatest(coalesce(p_offset,0),0);
  v_limit integer := least(greatest(coalesce(p_limit,50),1),100);
  v_status text := lower(coalesce(nullif(btrim(p_status),''),'all'));
  v_search text := lower(btrim(coalesce(p_search,'')));
begin
  if not private.can_manage_finance() then
    raise exception 'finance access required' using errcode='42501';
  end if;
  if v_status not in ('all','submitted','accepted','rejected') then
    raise exception 'unsupported evidence review status' using errcode='22023';
  end if;

  select * into v_policy
  from public.reseller_payout_evidence_review_policy
  where singleton=true;
  v_configured := found;

  if v_configured then
    select count(*) into v_due
    from public.reseller_payout_evidence e
    join public.reseller_profiles r on r.user_id=e.reseller_id
    where e.archived_at is null
      and e.created_at <= now() - make_interval(days => v_policy.review_after_days)
      and (v_status='all' or e.status=v_status)
      and (
        v_search=''
        or lower(e.id::text) like '%'||v_search||'%'
        or lower(e.payout_id::text) like '%'||v_search||'%'
        or lower(e.reseller_id::text) like '%'||v_search||'%'
        or lower(coalesce(r.business_name,'')) like '%'||v_search||'%'
        or lower(coalesce(r.contact_phone,'')) like '%'||v_search||'%'
        or lower(e.evidence_type) like '%'||v_search||'%'
        or lower(e.reference_value) like '%'||v_search||'%'
      );

    select coalesce(jsonb_agg(to_jsonb(q) order by q.created_at asc,q.id asc),'[]'::jsonb)
    into v_queue
    from (
      select e.id,e.payout_id,e.reseller_id,
        coalesce(nullif(r.business_name,''),r.contact_phone,'রিসেলার') reseller_name,
        e.evidence_type,e.status,e.created_at,
        floor(extract(epoch from (now()-e.created_at))/86400)::integer age_days
      from public.reseller_payout_evidence e
      join public.reseller_profiles r on r.user_id=e.reseller_id
      where e.archived_at is null
        and e.created_at <= now() - make_interval(days => v_policy.review_after_days)
        and (v_status='all' or e.status=v_status)
        and (
          v_search=''
          or lower(e.id::text) like '%'||v_search||'%'
          or lower(e.payout_id::text) like '%'||v_search||'%'
          or lower(e.reseller_id::text) like '%'||v_search||'%'
          or lower(coalesce(r.business_name,'')) like '%'||v_search||'%'
          or lower(coalesce(r.contact_phone,'')) like '%'||v_search||'%'
          or lower(e.evidence_type) like '%'||v_search||'%'
          or lower(e.reference_value) like '%'||v_search||'%'
        )
      order by e.created_at asc,e.id asc
      limit v_limit offset v_offset
    ) q;
  end if;

  select coalesce(jsonb_agg(to_jsonb(h) order by h.created_at desc,h.id desc),'[]'::jsonb)
  into v_events
  from (
    select id,previous_review_after_days,new_review_after_days,reason,actor_id,created_at
    from public.reseller_payout_evidence_review_policy_events
    order by created_at desc,id desc
    limit 20
  ) h;

  return jsonb_build_object(
    'configured',v_configured,
    'review_after_days',case when v_configured then v_policy.review_after_days else null end,
    'review_due_count',v_due,
    'review_queue',v_queue,
    'policy_events',v_events,
    'review_queue_offset',v_offset,
    'review_queue_limit',v_limit,
    'review_queue_has_more',(v_offset + jsonb_array_length(v_queue)) < v_due,
    'review_status_filter',v_status,
    'review_search',v_search,
    'updated_at',v_policy.updated_at,
    'updated_by',v_policy.updated_by,
    'change_reason',v_policy.change_reason,
    'generated_at',now(),
    'policy_notice','Age threshold triggers manual evidence review only. It is not a legal retention period and does not delete or archive evidence.'
  );
end $$;

create or replace function public.admin_set_reseller_payout_evidence_review_policy(
  p_review_after_days integer,
  p_reason text
) returns jsonb
language plpgsql security definer
set search_path='pg_catalog','public','private','pg_temp'
as $$
declare
  v_row public.reseller_payout_evidence_review_policy%rowtype;
  v_previous integer;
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

  select review_after_days into v_previous
  from public.reseller_payout_evidence_review_policy
  where singleton=true;

  insert into public.reseller_payout_evidence_review_policy(
    singleton,review_after_days,updated_at,updated_by,change_reason
  ) values(true,p_review_after_days,now(),(select auth.uid()),btrim(p_reason))
  on conflict(singleton) do update set
    review_after_days=excluded.review_after_days,
    updated_at=excluded.updated_at,
    updated_by=excluded.updated_by,
    change_reason=excluded.change_reason
  returning * into v_row;

  insert into public.reseller_payout_evidence_review_policy_events(
    previous_review_after_days,new_review_after_days,reason,actor_id
  ) values(v_previous,v_row.review_after_days,v_row.change_reason,(select auth.uid()));

  return jsonb_build_object(
    'configured',true,
    'review_after_days',v_row.review_after_days,
    'updated_at',v_row.updated_at,
    'updated_by',v_row.updated_by,
    'change_reason',v_row.change_reason
  );
end $$;

revoke all on function public.admin_get_reseller_payout_evidence_review_policy(integer,integer,text,text) from public,anon;
revoke all on function public.admin_set_reseller_payout_evidence_review_policy(integer,text) from public,anon;
grant execute on function public.admin_get_reseller_payout_evidence_review_policy(integer,integer,text,text) to authenticated;
grant execute on function public.admin_set_reseller_payout_evidence_review_policy(integer,text) to authenticated;

comment on table public.reseller_payout_evidence_review_policy is
'Finance-configured manual review-age threshold only. It does not define legal retention or permit automatic archive/deletion.';
