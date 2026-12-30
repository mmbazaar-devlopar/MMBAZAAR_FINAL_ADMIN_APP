-- Append-only evidence review/archive events and configurable retention metadata.
create table if not exists own_business.collection_statement_evidence_events (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check (request_fingerprint ~ '^[0-9a-f]{32}$'),
  evidence_id uuid not null references own_business.collection_statement_evidence(id) on delete restrict,
  event_type text not null check (event_type in ('accepted','rejected','archived','restored')),
  previous_status text not null check (previous_status in ('submitted','accepted','rejected','archived')),
  new_status text not null check (new_status in ('accepted','rejected','archived')),
  note text not null check (length(btrim(note)) between 4 and 2000),
  actor_id uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now()
);

create index if not exists own_statement_evidence_events_record_idx
  on own_business.collection_statement_evidence_events(evidence_id,created_at desc,id desc);

alter table own_business.collection_statement_evidence_events enable row level security;
revoke all on own_business.collection_statement_evidence_events from public,anon,authenticated;

create or replace function private.prevent_own_statement_evidence_event_mutation()
returns trigger language plpgsql
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ begin
  raise exception 'Statement evidence review events are immutable' using errcode='55000';
end $$;
revoke all on function private.prevent_own_statement_evidence_event_mutation() from public,anon,authenticated;

drop trigger if exists own_statement_evidence_events_immutable on own_business.collection_statement_evidence_events;
create trigger own_statement_evidence_events_immutable before update or delete
on own_business.collection_statement_evidence_events for each row
execute function private.prevent_own_statement_evidence_event_mutation();

create table if not exists own_business.statement_evidence_retention_policy (
  singleton boolean primary key default true check (singleton),
  retention_days integer not null check (retention_days between 1 and 36500),
  updated_at timestamptz not null default now(),
  updated_by uuid references auth.users(id) on delete set null,
  change_reason text not null check (length(btrim(change_reason)) between 10 and 2000)
);
alter table own_business.statement_evidence_retention_policy enable row level security;
revoke all on own_business.statement_evidence_retention_policy from public,anon,authenticated;

create table if not exists own_business.statement_evidence_retention_policy_events (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check (request_fingerprint ~ '^[0-9a-f]{32}$'),
  previous_retention_days integer,
  new_retention_days integer not null check (new_retention_days between 1 and 36500),
  reason text not null check (length(btrim(reason)) between 10 and 2000),
  actor_id uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now()
);
alter table own_business.statement_evidence_retention_policy_events enable row level security;
revoke all on own_business.statement_evidence_retention_policy_events from public,anon,authenticated;

create or replace function private.prevent_own_statement_retention_event_mutation()
returns trigger language plpgsql
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$ begin
  raise exception 'Statement evidence retention policy events are immutable' using errcode='55000';
end $$;
revoke all on function private.prevent_own_statement_retention_event_mutation() from public,anon,authenticated;

drop trigger if exists own_statement_retention_policy_events_immutable on own_business.statement_evidence_retention_policy_events;
create trigger own_statement_retention_policy_events_immutable before update or delete
on own_business.statement_evidence_retention_policy_events for each row
execute function private.prevent_own_statement_retention_event_mutation();

create or replace function private.admin_change_own_statement_evidence_status(
  p_request_id uuid,
  p_evidence_id uuid,
  p_expected_status text,
  p_action text,
  p_reason text
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_reason text := btrim(coalesce(p_reason,''));
  v_fingerprint text;
  v_existing own_business.collection_statement_evidence_events%rowtype;
  v_evidence own_business.collection_statement_evidence%rowtype;
  v_current_status text;
  v_next_status text;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  if p_request_id is null or p_evidence_id is null or
     p_action not in ('accepted','rejected','archived','restored') or
     p_expected_status not in ('submitted','accepted','rejected','archived') or
     length(v_reason) < case when p_action in ('archived','restored') then 10 else 4 end
     or length(v_reason)>2000 then
    raise exception 'Evidence decision request is invalid' using errcode='22023';
  end if;

  v_fingerprint := md5(concat_ws('|',p_evidence_id::text,p_expected_status,p_action,v_reason));
  select * into v_existing from own_business.collection_statement_evidence_events
  where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Evidence decision request ID reused with different payload' using errcode='23505';
    end if;
    return jsonb_build_object('evidence_id',p_evidence_id,'status',v_existing.new_status);
  end if;

  select * into v_evidence
  from own_business.collection_statement_evidence e
  where e.id=p_evidence_id
  for update;
  if not found then raise exception 'Statement evidence not found' using errcode='P0002'; end if;

  select e.new_status into v_current_status
  from own_business.collection_statement_evidence_events e
  where e.evidence_id=p_evidence_id
  order by e.created_at desc,e.id desc
  limit 1;
  v_current_status := coalesce(v_current_status,'submitted');
  if v_current_status<>p_expected_status then
    raise exception 'Evidence status changed; refresh before retry' using errcode='40001';
  end if;

  if p_action in ('accepted','rejected') then
    if v_current_status<>'submitted' then
      raise exception 'Only submitted evidence can be reviewed' using errcode='22023';
    end if;
    v_next_status := p_action;
  elsif p_action='archived' then
    if v_current_status not in ('accepted','rejected') then
      raise exception 'Only reviewed evidence can be archived' using errcode='22023';
    end if;
    v_next_status := 'archived';
  else
    if v_current_status<>'archived' then
      raise exception 'Only archived evidence can be restored' using errcode='22023';
    end if;
    select e.previous_status into v_next_status
    from own_business.collection_statement_evidence_events e
    where e.evidence_id=p_evidence_id and e.event_type='archived'
    order by e.created_at desc,e.id desc
    limit 1;
    if v_next_status not in ('accepted','rejected') then
      raise exception 'Archived evidence has no restorable review state' using errcode='22023';
    end if;
  end if;

  insert into own_business.collection_statement_evidence_events(
    request_id,request_fingerprint,evidence_id,event_type,
    previous_status,new_status,note,actor_id
  ) values (
    p_request_id,v_fingerprint,p_evidence_id,p_action,
    v_current_status,v_next_status,v_reason,auth.uid()
  );

  return jsonb_build_object('evidence_id',p_evidence_id,'status',v_next_status);
end;
$$;

revoke all on function private.admin_change_own_statement_evidence_status(uuid,uuid,text,text,text)
  from public,anon,authenticated;
grant execute on function private.admin_change_own_statement_evidence_status(uuid,uuid,text,text,text)
  to authenticated;

create or replace function public.admin_review_own_statement_evidence(
  p_request_id uuid,p_evidence_id uuid,p_expected_status text,p_decision text,p_reason text
)
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_change_own_statement_evidence_status(
  p_request_id,p_evidence_id,p_expected_status,p_decision,p_reason
) $$;

create or replace function public.admin_archive_own_statement_evidence(
  p_request_id uuid,p_evidence_id uuid,p_expected_status text,p_reason text
)
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_change_own_statement_evidence_status(
  p_request_id,p_evidence_id,p_expected_status,'archived',p_reason
) $$;

create or replace function public.admin_restore_own_statement_evidence(
  p_request_id uuid,p_evidence_id uuid,p_reason text
)
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_change_own_statement_evidence_status(
  p_request_id,p_evidence_id,'archived','restored',p_reason
) $$;

revoke all on function public.admin_review_own_statement_evidence(uuid,uuid,text,text,text),
  public.admin_archive_own_statement_evidence(uuid,uuid,text,text),
  public.admin_restore_own_statement_evidence(uuid,uuid,text) from public,anon;
grant execute on function public.admin_review_own_statement_evidence(uuid,uuid,text,text,text),
  public.admin_archive_own_statement_evidence(uuid,uuid,text,text),
  public.admin_restore_own_statement_evidence(uuid,uuid,text) to authenticated;

create or replace function public.admin_set_own_statement_evidence_retention_policy(
  p_request_id uuid,p_retention_days integer,p_reason text
)
returns jsonb
language plpgsql
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_reason text := btrim(coalesce(p_reason,''));
  v_previous integer;
  v_fingerprint text;
  v_existing own_business.statement_evidence_retention_policy_events%rowtype;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  if p_request_id is null or p_retention_days not between 1 and 36500
     or length(v_reason) not between 10 and 2000 then
    raise exception 'Retention policy request is invalid' using errcode='22023';
  end if;
  v_fingerprint := md5(p_retention_days::text||'|'||v_reason);
  select * into v_existing from own_business.statement_evidence_retention_policy_events
  where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Retention policy request ID reused with different payload' using errcode='23505';
    end if;
    return jsonb_build_object('retention_days',v_existing.new_retention_days,'updated_at',v_existing.created_at);
  end if;

  select retention_days into v_previous
  from own_business.statement_evidence_retention_policy
  where singleton=true
  for update;

  insert into own_business.statement_evidence_retention_policy(
    singleton,retention_days,updated_at,updated_by,change_reason
  ) values(true,p_retention_days,now(),auth.uid(),v_reason)
  on conflict(singleton) do update set
    retention_days=excluded.retention_days,
    updated_at=excluded.updated_at,
    updated_by=excluded.updated_by,
    change_reason=excluded.change_reason;

  insert into own_business.statement_evidence_retention_policy_events(
    request_id,request_fingerprint,previous_retention_days,new_retention_days,reason,actor_id
  ) values(p_request_id,v_fingerprint,v_previous,p_retention_days,v_reason,auth.uid());

  return jsonb_build_object('retention_days',p_retention_days,'updated_at',now());
end;
$$;

create or replace function public.admin_get_own_statement_evidence_retention_policy()
returns jsonb
language plpgsql
stable
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_policy jsonb; v_events jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  select to_jsonb(p) into v_policy
  from own_business.statement_evidence_retention_policy p
  where singleton=true;
  select coalesce(jsonb_agg(jsonb_build_object(
    'event_id',e.id,'previous_retention_days',e.previous_retention_days,
    'new_retention_days',e.new_retention_days,'reason',e.reason,
    'actor_id',e.actor_id,'created_at',e.created_at
  ) order by e.created_at desc,e.id desc),'[]'::jsonb)
  into v_events
  from own_business.statement_evidence_retention_policy_events e;
  return jsonb_build_object(
    'configured',v_policy is not null,
    'retention_days',case when v_policy is null then null else v_policy->'retention_days' end,
    'updated_at',case when v_policy is null then null else v_policy->'updated_at' end,
    'updated_by',case when v_policy is null then null else v_policy->'updated_by' end,
    'change_reason',case when v_policy is null then null else v_policy->'change_reason' end,
    'events',v_events,
    'automatic_deletion_enabled',false
  );
end;
$$;

revoke all on function public.admin_set_own_statement_evidence_retention_policy(uuid,integer,text),
  public.admin_get_own_statement_evidence_retention_policy() from public,anon;
grant execute on function public.admin_set_own_statement_evidence_retention_policy(uuid,integer,text),
  public.admin_get_own_statement_evidence_retention_policy() to authenticated;

create or replace function public.admin_get_own_statement_evidence(p_import_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  select coalesce(jsonb_agg(jsonb_build_object(
    'evidence_id',e.id,'import_id',e.import_id,
    'collision_group_fingerprint',e.collision_group_fingerprint,
    'evidence_type',e.evidence_type,'file_name',e.file_name,
    'mime_type',e.mime_type,'byte_size',e.byte_size,'sha256',e.sha256,
    'storage_object_path',e.storage_object_path,'description',e.description,
    'sha256_verified_at',e.sha256_verified_at,'submitted_by',e.submitted_by,
    'created_at',e.created_at,
    'status',coalesce((
      select ev.new_status from own_business.collection_statement_evidence_events ev
      where ev.evidence_id=e.id order by ev.created_at desc,ev.id desc limit 1
    ),'submitted'),
    'archived_at',(
      select ev.created_at from own_business.collection_statement_evidence_events ev
      where ev.evidence_id=e.id and ev.event_type='archived'
      order by ev.created_at desc,ev.id desc limit 1
    ),
    'events',coalesce((
      select jsonb_agg(jsonb_build_object(
        'event_id',ev.id,'event_type',ev.event_type,
        'previous_status',ev.previous_status,'new_status',ev.new_status,
        'note',ev.note,'actor_id',ev.actor_id,'created_at',ev.created_at
      ) order by ev.created_at,ev.id)
      from own_business.collection_statement_evidence_events ev
      where ev.evidence_id=e.id
    ),'[]'::jsonb)
  ) order by e.created_at desc,e.id desc),'[]'::jsonb)
  into v_rows
  from own_business.collection_statement_evidence e
  where e.import_id=p_import_id;
  return jsonb_build_object('import_id',p_import_id,'evidence',v_rows);
end;
$$;

revoke all on function public.admin_get_own_statement_evidence(uuid) from public,anon;
grant execute on function public.admin_get_own_statement_evidence(uuid) to authenticated;
