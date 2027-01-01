-- Own Business campaign planning calendar and independent approval workflow.
-- Planned budget is an informational proposal only; this feature does not authorize or record spend.

create table if not exists own_business.marketing_campaigns (
  id uuid primary key default gen_random_uuid(),
  campaign_code text not null,
  name text not null,
  objective text not null,
  channels text[] not null default '{}',
  owner_id uuid not null references auth.users(id) on delete restrict,
  starts_at timestamptz not null,
  ends_at timestamptz not null,
  planned_budget_minor bigint,
  budget_currency text,
  landing_page_url text not null default '',
  notes text not null default '',
  status text not null default 'draft'
    check (status in ('draft','submitted','approved','rejected','active','paused','completed','archived')),
  version bigint not null default 1 check (version > 0),
  created_by uuid not null references auth.users(id) on delete restrict,
  updated_by uuid not null references auth.users(id) on delete restrict,
  submitted_by uuid references auth.users(id) on delete restrict,
  submitted_at timestamptz,
  reviewed_by uuid references auth.users(id) on delete restrict,
  reviewed_at timestamptz,
  review_reason text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint own_marketing_campaign_date_range check (starts_at < ends_at),
  constraint own_marketing_campaign_budget check (
    (planned_budget_minor is null and budget_currency is null)
    or (planned_budget_minor >= 0 and budget_currency ~ '^[A-Z]{3}$')
  ),
  constraint own_marketing_campaign_code check (campaign_code = upper(btrim(campaign_code))
    and length(campaign_code) between 2 and 48),
  constraint own_marketing_campaign_name check (length(btrim(name)) between 3 and 160),
  constraint own_marketing_campaign_objective check (length(btrim(objective)) between 5 and 2000),
  constraint own_marketing_campaign_notes check (length(notes) <= 4000),
  constraint own_marketing_campaign_landing_url check (
    landing_page_url = '' or
    (length(landing_page_url) <= 1000 and landing_page_url ~* '^https://[^[:space:]]+$')
  )
);
create unique index if not exists own_marketing_campaign_code_uidx
  on own_business.marketing_campaigns (lower(campaign_code));
create index if not exists own_marketing_campaign_calendar_idx
  on own_business.marketing_campaigns (starts_at, ends_at, status, id);
create index if not exists own_marketing_campaign_owner_idx
  on own_business.marketing_campaigns (owner_id, created_at desc);

create table if not exists own_business.marketing_campaign_events (
  id uuid primary key default gen_random_uuid(),
  campaign_id uuid not null references own_business.marketing_campaigns(id) on delete restrict,
  event_type text not null check (event_type in (
    'created','updated','submitted','approved','rejected','activated','paused','completed','archived'
  )),
  from_status text not null default '',
  to_status text not null default '',
  reason text not null default '',
  actor_id uuid references auth.users(id) on delete restrict,
  payload jsonb not null default '{}'::jsonb check (jsonb_typeof(payload) = 'object'),
  created_at timestamptz not null default now()
);
create index if not exists own_marketing_campaign_events_idx
  on own_business.marketing_campaign_events (campaign_id, created_at desc, id desc);

create table if not exists own_business.marketing_campaign_requests (
  request_id uuid primary key,
  request_fingerprint text not null,
  campaign_id uuid not null references own_business.marketing_campaigns(id) on delete restrict,
  created_by uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now()
);

alter table own_business.marketing_campaigns enable row level security;
alter table own_business.marketing_campaign_events enable row level security;
alter table own_business.marketing_campaign_requests enable row level security;
revoke all on own_business.marketing_campaigns, own_business.marketing_campaign_events,
  own_business.marketing_campaign_requests from public, anon, authenticated;

create or replace function private.prevent_own_marketing_campaign_event_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  raise exception 'Marketing campaign events are append-only' using errcode='55000';
end $$;
drop trigger if exists own_marketing_campaign_events_immutable on own_business.marketing_campaign_events;
create trigger own_marketing_campaign_events_immutable
  before update or delete on own_business.marketing_campaign_events
  for each row execute function private.prevent_own_marketing_campaign_event_mutation();

create or replace function private.prevent_own_marketing_campaign_request_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  raise exception 'Marketing campaign request records are immutable' using errcode='55000';
end $$;
drop trigger if exists own_marketing_campaign_requests_immutable on own_business.marketing_campaign_requests;
create trigger own_marketing_campaign_requests_immutable
  before update or delete on own_business.marketing_campaign_requests
  for each row execute function private.prevent_own_marketing_campaign_request_mutation();

create or replace function private.guard_own_marketing_campaign_update()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if new.id is distinct from old.id
    or new.campaign_code is distinct from old.campaign_code and old.status not in ('draft','rejected')
    or new.created_by is distinct from old.created_by
    or new.created_at is distinct from old.created_at then
    raise exception 'Campaign identity and approved campaign code are immutable' using errcode='55000';
  end if;
  if new.version <> old.version + 1 then
    raise exception 'Campaign version must increment exactly once' using errcode='55000';
  end if;
  if new.status is distinct from old.status and not (
    (old.status in ('draft','rejected') and new.status in ('draft','submitted'))
    or (old.status='submitted' and new.status in ('approved','rejected'))
    or (old.status='approved' and new.status in ('active','archived'))
    or (old.status='active' and new.status in ('paused','completed'))
    or (old.status='paused' and new.status in ('active','completed'))
    or (old.status='completed' and new.status='archived')
  ) then
    raise exception 'Invalid marketing campaign state transition' using errcode='55000';
  end if;
  return new;
end $$;
drop trigger if exists own_marketing_campaign_guard on own_business.marketing_campaigns;
create trigger own_marketing_campaign_guard before update on own_business.marketing_campaigns
  for each row execute function private.guard_own_marketing_campaign_update();

create or replace function private.admin_search_own_marketing_campaigns(
  p_query text default '', p_status text default 'all',
  p_from timestamptz default null, p_to timestamptz default null,
  p_offset integer default 0, p_limit integer default 50
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_items jsonb; v_total integer; v_query text:=btrim(coalesce(p_query,''));
begin
  if not private.can_manage_orders() then raise exception 'Marketing management permission required' using errcode='42501'; end if;
  if length(v_query)>120 or p_status not in ('all','draft','submitted','approved','rejected','active','paused','completed','archived')
    or p_offset<0 or p_limit not between 1 and 100 or (p_from is not null and p_to is not null and p_from>=p_to) then
    raise exception 'Invalid marketing campaign search request' using errcode='22023';
  end if;
  select count(*)::integer into v_total
  from own_business.marketing_campaigns c
  where (p_status='all' or c.status=p_status)
    and (p_from is null or c.ends_at>=p_from)
    and (p_to is null or c.starts_at<=p_to)
    and (v_query='' or c.campaign_code ilike '%'||v_query||'%' or c.name ilike '%'||v_query||'%' or c.objective ilike '%'||v_query||'%');
  select coalesce(jsonb_agg(to_jsonb(q) order by q.starts_at,q.id),'[]'::jsonb) into v_items
  from (
    select c.id,c.campaign_code,c.name,c.objective,c.channels,c.owner_id,c.starts_at,c.ends_at,
      c.planned_budget_minor,c.budget_currency,c.landing_page_url,c.status,c.version,c.created_at,c.updated_at,
      c.submitted_at,c.reviewed_at,c.review_reason
    from own_business.marketing_campaigns c
    where (p_status='all' or c.status=p_status)
      and (p_from is null or c.ends_at>=p_from)
      and (p_to is null or c.starts_at<=p_to)
      and (v_query='' or c.campaign_code ilike '%'||v_query||'%' or c.name ilike '%'||v_query||'%' or c.objective ilike '%'||v_query||'%')
    order by c.starts_at,c.id offset p_offset limit p_limit
  ) q;
  return jsonb_build_object('items',v_items,'total_count',v_total,'has_more',p_offset+p_limit<v_total);
end $$;

create or replace function private.admin_get_own_marketing_campaign(p_campaign_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_orders() then raise exception 'Marketing management permission required' using errcode='42501'; end if;
  select to_jsonb(c) || jsonb_build_object(
    'events',coalesce((select jsonb_agg(to_jsonb(e) order by e.created_at desc,e.id desc)
      from (select * from own_business.marketing_campaign_events x
        where x.campaign_id=c.id order by x.created_at desc,x.id desc limit 50) e),'[]'::jsonb),
    'event_total_count',(select count(*)::integer from own_business.marketing_campaign_events e where e.campaign_id=c.id),
    'event_history_truncated',(select count(*)>50 from own_business.marketing_campaign_events e where e.campaign_id=c.id)
  ) into v_result
  from own_business.marketing_campaigns c where c.id=p_campaign_id;
  if v_result is null then raise exception 'Marketing campaign not found' using errcode='P0002'; end if;
  return v_result;
end $$;

create or replace function private.admin_save_own_marketing_campaign(
  p_request_id uuid,p_campaign_id uuid,p_expected_version bigint,
  p_campaign_code text,p_name text,p_objective text,p_channels text[],p_owner_id uuid,
  p_starts_at timestamptz,p_ends_at timestamptz,p_planned_budget_minor bigint,
  p_budget_currency text,p_landing_page_url text,p_notes text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_id uuid:=coalesce(p_campaign_id,gen_random_uuid());
  v_existing own_business.marketing_campaigns%rowtype;
  v_request own_business.marketing_campaign_requests%rowtype;
  v_code text:=upper(btrim(coalesce(p_campaign_code,'')));
  v_name text:=btrim(coalesce(p_name,''));
  v_objective text:=btrim(coalesce(p_objective,''));
  v_channels text[]:=coalesce(p_channels,'{}'::text[]);
  v_currency text:=upper(btrim(coalesce(p_budget_currency,'')));
  v_url text:=btrim(coalesce(p_landing_page_url,''));
  v_notes text:=btrim(coalesce(p_notes,''));
  v_fingerprint text;
begin
  if not private.can_manage_orders() then raise exception 'Marketing management permission required' using errcode='42501'; end if;
  if p_request_id is null or p_owner_id is null or p_starts_at is null or p_ends_at is null
    or p_starts_at>=p_ends_at or length(v_code) not between 2 and 48
    or length(v_name) not between 3 and 160 or length(v_objective) not between 5 and 2000
    or cardinality(v_channels) not between 1 and 5
    or exists(select 1 from unnest(v_channels) x where x not in ('website','app','social','messaging','offline'))
    or (p_planned_budget_minor is null and v_currency<>'')
    or (p_planned_budget_minor is not null and (p_planned_budget_minor<0 or v_currency !~ '^[A-Z]{3}$'))
    or length(v_url)>1000 or (v_url<>'' and v_url !~* '^https://[^[:space:]]+$')
    or length(v_notes)>4000 then
    raise exception 'Marketing campaign draft is invalid' using errcode='22023';
  end if;
  v_fingerprint:=md5(jsonb_build_object(
    'campaign_id',p_campaign_id,'expected_version',p_expected_version,'code',v_code,'name',v_name,
    'objective',v_objective,'channels',to_jsonb(v_channels),'owner_id',p_owner_id,
    'starts_at',p_starts_at,'ends_at',p_ends_at,'budget_minor',p_planned_budget_minor,
    'budget_currency',nullif(v_currency,''),'landing_page_url',v_url,'notes',v_notes,
    'actor_id',auth.uid()
  )::text);
  perform pg_advisory_xact_lock(hashtextextended('own:marketing-campaign-request:'||p_request_id::text,0));
  select * into v_request from own_business.marketing_campaign_requests where request_id=p_request_id;
  if found then
    if v_request.request_fingerprint<>v_fingerprint then
      raise exception 'Campaign request ID reused with different details' using errcode='23505';
    end if;
    return private.admin_get_own_marketing_campaign(v_request.campaign_id);
  end if;
  if p_campaign_id is null then
    insert into own_business.marketing_campaigns(
      id,campaign_code,name,objective,channels,owner_id,starts_at,ends_at,
      planned_budget_minor,budget_currency,landing_page_url,notes,created_by,updated_by
    ) values (
      v_id,v_code,v_name,v_objective,v_channels,p_owner_id,p_starts_at,p_ends_at,
      p_planned_budget_minor,nullif(v_currency,''),v_url,v_notes,auth.uid(),auth.uid()
    );
    insert into own_business.marketing_campaign_events(campaign_id,event_type,to_status,reason,actor_id,payload)
    values(v_id,'created','draft','Campaign draft created',auth.uid(),
      jsonb_build_object('channels',to_jsonb(v_channels),'budget_is_proposal_only',true));
  else
    select * into v_existing from own_business.marketing_campaigns where id=p_campaign_id for update;
    if not found or v_existing.status not in ('draft','rejected') then
      raise exception 'Only draft or rejected campaigns can be edited' using errcode='55000';
    end if;
    if p_expected_version is null or p_expected_version<>v_existing.version then
      raise exception 'Campaign changed; reload before saving' using errcode='40001';
    end if;
    update own_business.marketing_campaigns set
      campaign_code=v_code,name=v_name,objective=v_objective,channels=v_channels,owner_id=p_owner_id,
      starts_at=p_starts_at,ends_at=p_ends_at,planned_budget_minor=p_planned_budget_minor,
      budget_currency=nullif(v_currency,''),landing_page_url=v_url,notes=v_notes,
      status='draft',submitted_by=null,submitted_at=null,reviewed_by=null,reviewed_at=null,review_reason='',
      updated_by=auth.uid(),updated_at=now(),version=version+1
    where id=p_campaign_id;
    insert into own_business.marketing_campaign_events(campaign_id,event_type,from_status,to_status,reason,actor_id,payload)
    values(p_campaign_id,'updated',v_existing.status,'draft','Campaign draft updated',auth.uid(),
      jsonb_build_object('previous_version',v_existing.version,'new_version',v_existing.version+1));
  end if;
  insert into own_business.marketing_campaign_requests(request_id,request_fingerprint,campaign_id,created_by)
  values(p_request_id,v_fingerprint,v_id,auth.uid());
  return private.admin_get_own_marketing_campaign(v_id);
end $$;

create or replace function private.admin_submit_own_marketing_campaign(
  p_campaign_id uuid,p_expected_version bigint,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_row own_business.marketing_campaigns%rowtype; v_reason text:=btrim(coalesce(p_reason,''));
begin
  if not private.can_manage_orders() then raise exception 'Marketing management permission required' using errcode='42501'; end if;
  if p_campaign_id is null or p_expected_version is null or length(v_reason) not between 4 and 1000 then
    raise exception 'Campaign submission reason is required' using errcode='22023';
  end if;
  select * into v_row from own_business.marketing_campaigns where id=p_campaign_id for update;
  if not found or v_row.status not in ('draft','rejected') then
    raise exception 'Only draft or rejected campaigns can be submitted' using errcode='55000';
  end if;
  if v_row.version<>p_expected_version then raise exception 'Campaign changed; reload before submitting' using errcode='40001'; end if;
  if v_row.owner_id is null or v_row.starts_at>=v_row.ends_at or cardinality(v_row.channels)=0 then
    raise exception 'Campaign owner, channels and date range are required' using errcode='22023';
  end if;
  update own_business.marketing_campaigns set status='submitted',submitted_by=auth.uid(),
    submitted_at=now(),reviewed_by=null,reviewed_at=null,review_reason='',
    updated_by=auth.uid(),updated_at=now(),version=version+1 where id=p_campaign_id;
  insert into own_business.marketing_campaign_events(campaign_id,event_type,from_status,to_status,reason,actor_id,payload)
  values(p_campaign_id,'submitted',v_row.status,'submitted',v_reason,auth.uid(),
    jsonb_build_object('version',v_row.version+1,'budget_is_proposal_only',true));
  return private.admin_get_own_marketing_campaign(p_campaign_id);
end $$;

create or replace function private.admin_review_own_marketing_campaign(
  p_campaign_id uuid,p_expected_version bigint,p_approve boolean,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_row own_business.marketing_campaigns%rowtype; v_reason text:=btrim(coalesce(p_reason,''));
  v_status text;
begin
  if not private.can_manage_orders() then raise exception 'Marketing approval permission required' using errcode='42501'; end if;
  if p_campaign_id is null or p_expected_version is null or length(v_reason) not between 4 and 1000 then
    raise exception 'Campaign review reason is required' using errcode='22023';
  end if;
  select * into v_row from own_business.marketing_campaigns where id=p_campaign_id for update;
  if not found or v_row.status<>'submitted' then raise exception 'Only submitted campaigns can be reviewed' using errcode='55000'; end if;
  if v_row.version<>p_expected_version then raise exception 'Campaign changed; reload before review' using errcode='40001'; end if;
  if v_row.submitted_by=auth.uid() then raise exception 'Campaign requester cannot review their own submission' using errcode='42501'; end if;
  v_status:=case when p_approve then 'approved' else 'rejected' end;
  update own_business.marketing_campaigns set status=v_status,reviewed_by=auth.uid(),
    reviewed_at=now(),review_reason=v_reason,updated_by=auth.uid(),updated_at=now(),
    version=version+1 where id=p_campaign_id;
  insert into own_business.marketing_campaign_events(campaign_id,event_type,from_status,to_status,reason,actor_id,payload)
  values(p_campaign_id,case when p_approve then 'approved' else 'rejected' end,
    'submitted',v_status,v_reason,auth.uid(),jsonb_build_object('previous_version',v_row.version));
  return private.admin_get_own_marketing_campaign(p_campaign_id);
end $$;

create or replace function private.admin_transition_own_marketing_campaign(
  p_campaign_id uuid,p_expected_version bigint,p_action text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_row own_business.marketing_campaigns%rowtype; v_status text; v_event text;
  v_reason text:=btrim(coalesce(p_reason,''));
begin
  if not private.can_manage_orders() then raise exception 'Marketing management permission required' using errcode='42501'; end if;
  if p_campaign_id is null or p_expected_version is null or length(v_reason) not between 4 and 1000 then
    raise exception 'Campaign lifecycle reason is required' using errcode='22023';
  end if;
  select * into v_row from own_business.marketing_campaigns where id=p_campaign_id for update;
  if not found or v_row.version<>p_expected_version then
    raise exception 'Campaign not found or changed; reload before transition' using errcode='40001';
  end if;
  case p_action
    when 'activate' then
      if v_row.status not in ('approved','paused') then raise exception 'Only approved or paused campaigns can be activated' using errcode='55000'; end if;
      v_status:='active';v_event:='activated';
    when 'pause' then
      if v_row.status<>'active' then raise exception 'Only active campaigns can be paused' using errcode='55000'; end if;
      v_status:='paused';v_event:='paused';
    when 'complete' then
      if v_row.status not in ('active','paused') then raise exception 'Only active or paused campaigns can be completed' using errcode='55000'; end if;
      v_status:='completed';v_event:='completed';
    when 'archive' then
      if v_row.status not in ('approved','completed') then raise exception 'Only approved or completed campaigns can be archived' using errcode='55000'; end if;
      v_status:='archived';v_event:='archived';
    else raise exception 'Unsupported campaign lifecycle action' using errcode='22023';
  end case;
  update own_business.marketing_campaigns set status=v_status,updated_by=auth.uid(),
    updated_at=now(),version=version+1 where id=p_campaign_id;
  insert into own_business.marketing_campaign_events(campaign_id,event_type,from_status,to_status,reason,actor_id,payload)
  values(p_campaign_id,v_event,v_row.status,v_status,v_reason,auth.uid(),
    jsonb_build_object('previous_version',v_row.version));
  return private.admin_get_own_marketing_campaign(p_campaign_id);
end $$;

revoke all on function private.admin_search_own_marketing_campaigns(text,text,timestamptz,timestamptz,integer,integer),
  private.admin_get_own_marketing_campaign(uuid),
  private.admin_save_own_marketing_campaign(uuid,uuid,bigint,text,text,text,text[],uuid,timestamptz,timestamptz,bigint,text,text,text),
  private.admin_submit_own_marketing_campaign(uuid,bigint,text),
  private.admin_review_own_marketing_campaign(uuid,bigint,boolean,text),
  private.admin_transition_own_marketing_campaign(uuid,bigint,text,text)
from public,anon,authenticated;
grant execute on function private.admin_search_own_marketing_campaigns(text,text,timestamptz,timestamptz,integer,integer),
  private.admin_get_own_marketing_campaign(uuid),
  private.admin_save_own_marketing_campaign(uuid,uuid,bigint,text,text,text,text[],uuid,timestamptz,timestamptz,bigint,text,text,text),
  private.admin_submit_own_marketing_campaign(uuid,bigint,text),
  private.admin_review_own_marketing_campaign(uuid,bigint,boolean,text),
  private.admin_transition_own_marketing_campaign(uuid,bigint,text,text)
to authenticated;

create or replace function public.admin_search_own_marketing_campaigns(
 p_query text default '',p_status text default 'all',p_from timestamptz default null,p_to timestamptz default null,
 p_offset integer default 0,p_limit integer default 50
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_search_own_marketing_campaigns($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_get_own_marketing_campaign(p_campaign_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_marketing_campaign($1) $$;
create or replace function public.admin_save_own_marketing_campaign(
 p_request_id uuid,p_campaign_id uuid,p_expected_version bigint,
 p_campaign_code text,p_name text,p_objective text,p_channels text[],p_owner_id uuid,
 p_starts_at timestamptz,p_ends_at timestamptz,p_planned_budget_minor bigint,
 p_budget_currency text,p_landing_page_url text,p_notes text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_save_own_marketing_campaign($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14) $$;
create or replace function public.admin_submit_own_marketing_campaign(p_campaign_id uuid,p_expected_version bigint,p_reason text)
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_submit_own_marketing_campaign($1,$2,$3) $$;
create or replace function public.admin_review_own_marketing_campaign(p_campaign_id uuid,p_expected_version bigint,p_approve boolean,p_reason text)
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_review_own_marketing_campaign($1,$2,$3,$4) $$;
create or replace function public.admin_transition_own_marketing_campaign(p_campaign_id uuid,p_expected_version bigint,p_action text,p_reason text)
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_transition_own_marketing_campaign($1,$2,$3,$4) $$;

revoke all on function public.admin_search_own_marketing_campaigns(text,text,timestamptz,timestamptz,integer,integer),
  public.admin_get_own_marketing_campaign(uuid),
  public.admin_save_own_marketing_campaign(uuid,uuid,bigint,text,text,text,text[],uuid,timestamptz,timestamptz,bigint,text,text,text),
  public.admin_submit_own_marketing_campaign(uuid,bigint,text),
  public.admin_review_own_marketing_campaign(uuid,bigint,boolean,text),
  public.admin_transition_own_marketing_campaign(uuid,bigint,text,text)
from public,anon;
grant execute on function public.admin_search_own_marketing_campaigns(text,text,timestamptz,timestamptz,integer,integer),
  public.admin_get_own_marketing_campaign(uuid),
  public.admin_save_own_marketing_campaign(uuid,uuid,bigint,text,text,text,text[],uuid,timestamptz,timestamptz,bigint,text,text,text),
  public.admin_submit_own_marketing_campaign(uuid,bigint,text),
  public.admin_review_own_marketing_campaign(uuid,bigint,boolean,text),
  public.admin_transition_own_marketing_campaign(uuid,bigint,text,text)
to authenticated;

comment on table own_business.marketing_campaigns is
'Own Business campaign planning calendar. Planned budget is a non-binding proposal; no spend, discount, coupon or ROI is recorded by this feature.';
comment on table own_business.marketing_campaign_events is
'Append-only audit history for Own Business marketing campaign planning, submission, independent approval and lifecycle transitions.';
