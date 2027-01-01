-- Own Business campaign planning, UTM attribution metadata and independent approval.
-- Planned budget is a non-binding proposal. This workflow never records spend or publishes campaigns.

create table if not exists own_business.marketing_campaigns (
  id uuid primary key default gen_random_uuid(),
  name text not null,
  objective text not null,
  description text not null default '',
  channels text[] not null default '{}',
  audience text not null default '',
  budget_amount numeric,
  budget_currency text,
  start_date date not null,
  end_date date not null,
  landing_page_url text not null default '',
  utm_source text not null default '',
  utm_medium text not null default '',
  utm_campaign text not null default '',
  utm_term text not null default '',
  utm_content text not null default '',
  status text not null default 'draft'
    check(status in ('draft','in_review','rejected','approved','scheduled','completed','cancelled')),
  version bigint not null default 1 check(version > 0),
  owner_id uuid not null references auth.users(id) on delete restrict,
  created_by uuid not null references auth.users(id) on delete restrict,
  updated_by uuid not null references auth.users(id) on delete restrict,
  approved_by uuid references auth.users(id) on delete restrict,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  approved_at timestamptz,
  submitted_by uuid references auth.users(id) on delete restrict,
  submitted_at timestamptz,
  constraint own_marketing_campaign_dates check(start_date <= end_date),
  constraint own_marketing_campaign_name check(length(btrim(name)) between 3 and 160),
  constraint own_marketing_campaign_objective check(length(btrim(objective)) between 5 and 2000),
  constraint own_marketing_campaign_description check(length(description) <= 5000),
  constraint own_marketing_campaign_audience check(length(audience) <= 1000),
  constraint own_marketing_campaign_channels check(
    cardinality(channels) between 1 and 5 and
    channels <@ array['website','app','social','messaging','offline']::text[]
  ),
  constraint own_marketing_campaign_budget check(
    (budget_amount is null and budget_currency is null) or
    (budget_amount >= 0 and budget_currency ~ '^[A-Z]{3}$')
  ),
  constraint own_marketing_campaign_landing_url check(
    landing_page_url = '' or
    (length(landing_page_url) <= 1000 and landing_page_url ~* '^https://[^[:space:]]+$')
  ),
  constraint own_marketing_campaign_utm_length check(
    length(utm_source)<=120 and length(utm_medium)<=120 and length(utm_campaign)<=160
    and length(utm_term)<=160 and length(utm_content)<=160
  )
);
create index if not exists own_marketing_campaign_calendar_idx
  on own_business.marketing_campaigns(start_date,end_date,status,id);
create index if not exists own_marketing_campaign_search_idx
  on own_business.marketing_campaigns(status,updated_at desc,id desc);

create table if not exists own_business.marketing_campaign_events (
  id uuid primary key default gen_random_uuid(),
  campaign_id uuid not null references own_business.marketing_campaigns(id) on delete restrict,
  event_type text not null check(event_type in ('created','updated','submitted','approved','rejected','scheduled','completed','cancelled')),
  from_status text not null default '',
  to_status text not null default '',
  version bigint not null,
  reason text not null,
  actor_id uuid references auth.users(id) on delete restrict,
  payload jsonb not null default '{}'::jsonb check(jsonb_typeof(payload)='object'),
  created_at timestamptz not null default now()
);
create index if not exists own_marketing_campaign_events_idx
  on own_business.marketing_campaign_events(campaign_id,created_at desc,id desc);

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
revoke all on own_business.marketing_campaigns,own_business.marketing_campaign_events,
  own_business.marketing_campaign_requests from public,anon,authenticated;

create or replace function private.prevent_own_marketing_campaign_append_only()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  raise exception 'Marketing campaign audit and request records are immutable' using errcode='55000';
end $$;
drop trigger if exists own_marketing_campaign_events_immutable on own_business.marketing_campaign_events;
create trigger own_marketing_campaign_events_immutable before update or delete
  on own_business.marketing_campaign_events for each row
  execute function private.prevent_own_marketing_campaign_append_only();
drop trigger if exists own_marketing_campaign_requests_immutable on own_business.marketing_campaign_requests;
create trigger own_marketing_campaign_requests_immutable before update or delete
  on own_business.marketing_campaign_requests for each row
  execute function private.prevent_own_marketing_campaign_append_only();

create or replace function private.guard_own_marketing_campaign_update()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if new.id is distinct from old.id or new.owner_id is distinct from old.owner_id
    or new.created_by is distinct from old.created_by or new.created_at is distinct from old.created_at then
    raise exception 'Campaign identity and ownership are immutable' using errcode='55000';
  end if;
  if new.version<>old.version+1 then
    raise exception 'Campaign version must increment exactly once' using errcode='55000';
  end if;
  if new.status is distinct from old.status and not (
    (old.status in ('draft','rejected') and new.status in ('draft','in_review','cancelled'))
    or (old.status='in_review' and new.status in ('approved','rejected','cancelled'))
    or (old.status='approved' and new.status in ('scheduled','cancelled'))
    or (old.status='scheduled' and new.status in ('completed','cancelled'))
  ) then
    raise exception 'Invalid marketing campaign state transition' using errcode='55000';
  end if;
  if new.approved_by is distinct from old.approved_by and
    not (old.status='in_review' and new.status='approved' and new.approved_by=auth.uid()) then
    raise exception 'Only the independent approval transition may set approver identity' using errcode='55000';
  end if;
  return new;
end $$;
drop trigger if exists own_marketing_campaign_guard on own_business.marketing_campaigns;
create trigger own_marketing_campaign_guard before update on own_business.marketing_campaigns
  for each row execute function private.guard_own_marketing_campaign_update();

create or replace function private.admin_list_own_marketing_campaigns(
  p_query text default '',p_status text default 'all',p_offset integer default 0,p_limit integer default 50
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_items jsonb;v_total integer;v_query text:=btrim(coalesce(p_query,''));
begin
  if not private.can_manage_orders() then raise exception 'Marketing management permission required' using errcode='42501'; end if;
  if length(v_query)>120 or p_status not in ('all','draft','in_review','rejected','approved','scheduled','completed','cancelled')
    or p_offset<0 or p_limit not between 1 and 100 then
    raise exception 'Invalid marketing campaign filter' using errcode='22023';
  end if;
  select count(*)::integer into v_total from own_business.marketing_campaigns c
  where (p_status='all' or c.status=p_status)
    and (v_query='' or c.name ilike '%'||v_query||'%' or c.objective ilike '%'||v_query||'%'
      or c.audience ilike '%'||v_query||'%' or c.utm_source ilike '%'||v_query||'%'
      or c.utm_medium ilike '%'||v_query||'%' or c.utm_campaign ilike '%'||v_query||'%');
  select coalesce(jsonb_agg(to_jsonb(q) order by q.start_date desc,q.id desc),'[]'::jsonb) into v_items
  from (
    select c.id,c.name,c.objective,c.description,c.channels,c.audience,c.budget_amount,c.budget_currency,
      c.start_date,c.end_date,c.landing_page_url,c.utm_source,c.utm_medium,c.utm_campaign,c.utm_term,
      c.utm_content,c.status,c.version,c.owner_id,c.created_by,c.updated_by,c.approved_by,
      c.created_at,c.updated_at,c.approved_at
    from own_business.marketing_campaigns c
    where (p_status='all' or c.status=p_status)
      and (v_query='' or c.name ilike '%'||v_query||'%' or c.objective ilike '%'||v_query||'%'
        or c.audience ilike '%'||v_query||'%' or c.utm_source ilike '%'||v_query||'%'
        or c.utm_medium ilike '%'||v_query||'%' or c.utm_campaign ilike '%'||v_query||'%')
    order by c.start_date desc,c.id desc offset p_offset limit p_limit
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
  select to_jsonb(c)||jsonb_build_object(
    'events',coalesce((select jsonb_agg(to_jsonb(e) order by e.created_at desc,e.id desc)
      from (select * from own_business.marketing_campaign_events x where x.campaign_id=c.id
        order by x.created_at desc,x.id desc limit 50) e),'[]'::jsonb),
    'event_total_count',(select count(*)::integer from own_business.marketing_campaign_events e where e.campaign_id=c.id),
    'event_history_truncated',(select count(*)>50 from own_business.marketing_campaign_events e where e.campaign_id=c.id)
  ) into v_result from own_business.marketing_campaigns c where c.id=p_campaign_id;
  if v_result is null then raise exception 'Marketing campaign not found' using errcode='P0002'; end if;
  return v_result;
end $$;

create or replace function private.admin_save_own_marketing_campaign(
  p_request_id uuid,p_campaign_id uuid,p_expected_version bigint,
  p_name text,p_objective text,p_description text,p_channels text[],p_audience text,
  p_budget_amount numeric,p_budget_currency text,p_start_date date,p_end_date date,
  p_landing_page_url text,p_utm_source text,p_utm_medium text,p_utm_campaign text,
  p_utm_term text,p_utm_content text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_id uuid:=coalesce(p_campaign_id,gen_random_uuid());
  v_row own_business.marketing_campaigns%rowtype;
  v_request own_business.marketing_campaign_requests%rowtype;
  v_name text:=btrim(coalesce(p_name,''));
  v_objective text:=btrim(coalesce(p_objective,''));
  v_description text:=btrim(coalesce(p_description,''));
  v_channels text[]:=coalesce(p_channels,'{}'::text[]);
  v_audience text:=btrim(coalesce(p_audience,''));
  v_currency text:=upper(btrim(coalesce(p_budget_currency,'')));
  v_url text:=btrim(coalesce(p_landing_page_url,''));
  v_reason text:=btrim(coalesce(p_reason,''));
  v_source text:=btrim(coalesce(p_utm_source,''));
  v_medium text:=btrim(coalesce(p_utm_medium,''));
  v_campaign text:=btrim(coalesce(p_utm_campaign,''));
  v_term text:=btrim(coalesce(p_utm_term,''));
  v_content text:=btrim(coalesce(p_utm_content,''));
  v_fingerprint text;
begin
  if not private.can_manage_orders() then raise exception 'Marketing management permission required' using errcode='42501'; end if;
  if p_request_id is null or p_start_date is null or p_end_date is null or p_start_date>p_end_date
    or length(v_name) not between 3 and 160 or length(v_objective) not between 5 and 2000
    or length(v_description)>5000 or length(v_audience)>1000
    or cardinality(v_channels) not between 1 and 5
    or exists(select 1 from unnest(v_channels) ch where ch not in ('website','app','social','messaging','offline'))
    or (p_budget_amount is null and v_currency<>'')
    or (p_budget_amount is not null and (p_budget_amount<0 or v_currency !~ '^[A-Z]{3}$'))
    or length(v_url)>1000 or (v_url<>'' and v_url !~* '^https://[^[:space:]]+$')
    or length(v_source)>120 or length(v_medium)>120 or length(v_campaign)>160
    or length(v_term)>160 or length(v_content)>160
    or length(v_reason) not between 4 and 2000 then
    raise exception 'Campaign draft or change reason is invalid' using errcode='22023';
  end if;
  v_fingerprint:=md5(jsonb_build_object(
    'campaign_id',p_campaign_id,'expected_version',p_expected_version,'name',v_name,
    'objective',v_objective,'description',v_description,'channels',to_jsonb(v_channels),
    'audience',v_audience,'budget_amount',p_budget_amount,'budget_currency',nullif(v_currency,''),
    'start_date',p_start_date,'end_date',p_end_date,'landing_page_url',v_url,
    'utm_source',v_source,'utm_medium',v_medium,'utm_campaign',v_campaign,
    'utm_term',v_term,'utm_content',v_content,'reason',v_reason,'actor_id',auth.uid()
  )::text);
  perform pg_advisory_xact_lock(hashtextextended('own:marketing-campaign-request:'||p_request_id::text,0));
  select * into v_request from own_business.marketing_campaign_requests where request_id=p_request_id;
  if found then
    if v_request.request_fingerprint<>v_fingerprint then
      raise exception 'Campaign request ID reused with different content' using errcode='23505';
    end if;
    return private.admin_get_own_marketing_campaign(v_request.campaign_id);
  end if;
  if p_campaign_id is null then
    insert into own_business.marketing_campaigns(
      id,name,objective,description,channels,audience,budget_amount,budget_currency,start_date,end_date,
      landing_page_url,utm_source,utm_medium,utm_campaign,utm_term,utm_content,owner_id,created_by,updated_by
    ) values (
      v_id,v_name,v_objective,v_description,v_channels,v_audience,p_budget_amount,nullif(v_currency,''),
      p_start_date,p_end_date,v_url,v_source,v_medium,v_campaign,v_term,v_content,auth.uid(),auth.uid(),auth.uid()
    );
    insert into own_business.marketing_campaign_events(campaign_id,event_type,from_status,to_status,version,reason,actor_id,payload)
    values(v_id,'created','','draft',1,v_reason,auth.uid(),
      jsonb_build_object('channels',to_jsonb(v_channels),'budget_is_proposal_only',true));
  else
    select * into v_row from own_business.marketing_campaigns where id=p_campaign_id for update;
    if not found or v_row.status not in ('draft','rejected') then
      raise exception 'Only draft or rejected campaigns can be edited' using errcode='55000';
    end if;
    if p_expected_version is null or p_expected_version<>v_row.version then
      raise exception 'Campaign changed; reload before saving' using errcode='40001';
    end if;
    update own_business.marketing_campaigns set
      name=v_name,objective=v_objective,description=v_description,channels=v_channels,audience=v_audience,
      budget_amount=p_budget_amount,budget_currency=nullif(v_currency,''),start_date=p_start_date,end_date=p_end_date,
      landing_page_url=v_url,utm_source=v_source,utm_medium=v_medium,utm_campaign=v_campaign,
      utm_term=v_term,utm_content=v_content,status='draft',submitted_by=null,submitted_at=null,updated_by=auth.uid(),updated_at=now(),
      version=version+1
    where id=p_campaign_id;
    insert into own_business.marketing_campaign_events(campaign_id,event_type,from_status,to_status,version,reason,actor_id,payload)
    values(p_campaign_id,'updated',v_row.status,'draft',v_row.version+1,v_reason,auth.uid(),
      jsonb_build_object('previous_version',v_row.version));
  end if;
  insert into own_business.marketing_campaign_requests(request_id,request_fingerprint,campaign_id,created_by)
  values(p_request_id,v_fingerprint,v_id,auth.uid());
  return private.admin_get_own_marketing_campaign(v_id);
end $$;

create or replace function private.admin_transition_own_marketing_campaign(
  p_campaign_id uuid,p_expected_version bigint,p_action text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_row own_business.marketing_campaigns%rowtype;
  v_status text;
  v_reason text:=btrim(coalesce(p_reason,''));
  v_event text;
begin
  if not private.can_manage_orders() then raise exception 'Marketing management permission required' using errcode='42501'; end if;
  if p_campaign_id is null or p_expected_version is null or length(v_reason) not between 4 and 2000 then
    raise exception 'Campaign workflow reason is required' using errcode='22023';
  end if;
  select * into v_row from own_business.marketing_campaigns where id=p_campaign_id for update;
  if not found or v_row.version<>p_expected_version then
    raise exception 'Campaign not found or changed; reload before transition' using errcode='40001';
  end if;
  case p_action
    when 'submit' then
      if v_row.status not in ('draft','rejected') then raise exception 'Only draft or rejected campaigns can be submitted' using errcode='55000'; end if;
      v_status:='in_review';v_event:='submitted';
    when 'approve' then
      if not private.can_manage_finance() then raise exception 'Campaign approval permission required' using errcode='42501'; end if;
      if v_row.status<>'in_review' or v_row.created_by=auth.uid() or v_row.submitted_by=auth.uid() then
        raise exception 'Only an independent finance-authorized reviewer can approve a submitted campaign' using errcode='42501';
      end if;
      v_status:='approved';v_event:='approved';
    when 'reject' then
      if not private.can_manage_finance() then raise exception 'Campaign review permission required' using errcode='42501'; end if;
      if v_row.status<>'in_review' or v_row.created_by=auth.uid() or v_row.submitted_by=auth.uid() then
        raise exception 'Only an independent finance-authorized reviewer can reject a submitted campaign' using errcode='42501';
      end if;
      v_status:='rejected';v_event:='rejected';
    when 'schedule' then
      if v_row.status<>'approved' then raise exception 'Only approved campaigns can be scheduled' using errcode='55000'; end if;
      v_status:='scheduled';v_event:='scheduled';
    when 'complete' then
      if v_row.status<>'scheduled' then raise exception 'Only scheduled campaigns can be completed' using errcode='55000'; end if;
      v_status:='completed';v_event:='completed';
    when 'cancel' then
      if v_row.status in ('completed','cancelled') then raise exception 'Completed or cancelled campaigns are terminal' using errcode='55000'; end if;
      v_status:='cancelled';v_event:='cancelled';
    else raise exception 'Unsupported campaign workflow action' using errcode='22023';
  end case;
  update own_business.marketing_campaigns set
    status=v_status,
    submitted_by=case when p_action='submit' then auth.uid() else submitted_by end,
    submitted_at=case when p_action='submit' then now() else submitted_at end,
    approved_by=case when p_action='approve' then auth.uid() else approved_by end,
    approved_at=case when p_action='approve' then now() else approved_at end,
    updated_by=auth.uid(),updated_at=now(),version=version+1
  where id=p_campaign_id;
  insert into own_business.marketing_campaign_events(campaign_id,event_type,from_status,to_status,version,reason,actor_id,payload)
  values(p_campaign_id,v_event,v_row.status,v_status,v_row.version+1,v_reason,auth.uid(),
    jsonb_build_object('previous_version',v_row.version,'budget_is_proposal_only',true));
  return private.admin_get_own_marketing_campaign(p_campaign_id);
end $$;

revoke all on function private.admin_list_own_marketing_campaigns(text,text,integer,integer),
  private.admin_get_own_marketing_campaign(uuid),
  private.admin_save_own_marketing_campaign(uuid,uuid,bigint,text,text,text,text[],text,numeric,text,date,date,text,text,text,text,text,text,text),
  private.admin_transition_own_marketing_campaign(uuid,bigint,text,text)
from public,anon,authenticated;
grant execute on function private.admin_list_own_marketing_campaigns(text,text,integer,integer),
  private.admin_get_own_marketing_campaign(uuid),
  private.admin_save_own_marketing_campaign(uuid,uuid,bigint,text,text,text,text[],text,numeric,text,date,date,text,text,text,text,text,text,text),
  private.admin_transition_own_marketing_campaign(uuid,bigint,text,text)
to authenticated;

create or replace function public.admin_list_own_marketing_campaigns(
 p_query text default '',p_status text default 'all',p_offset integer default 0,p_limit integer default 50
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_marketing_campaigns($1,$2,$3,$4) $$;
create or replace function public.admin_get_own_marketing_campaign(p_campaign_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_marketing_campaign($1) $$;
create or replace function public.admin_save_own_marketing_campaign(
 p_request_id uuid,p_campaign_id uuid,p_expected_version bigint,
 p_name text,p_objective text,p_description text,p_channels text[],p_audience text,
 p_budget_amount numeric,p_budget_currency text,p_start_date date,p_end_date date,
 p_landing_page_url text,p_utm_source text,p_utm_medium text,p_utm_campaign text,
 p_utm_term text,p_utm_content text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_save_own_marketing_campaign($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14,$15,$16,$17,$18,$19) $$;
create or replace function public.admin_transition_own_marketing_campaign(
 p_campaign_id uuid,p_expected_version bigint,p_action text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_transition_own_marketing_campaign($1,$2,$3,$4) $$;

revoke all on function public.admin_list_own_marketing_campaigns(text,text,integer,integer),
  public.admin_get_own_marketing_campaign(uuid),
  public.admin_save_own_marketing_campaign(uuid,uuid,bigint,text,text,text,text[],text,numeric,text,date,date,text,text,text,text,text,text,text),
  public.admin_transition_own_marketing_campaign(uuid,bigint,text,text)
from public,anon;
grant execute on function public.admin_list_own_marketing_campaigns(text,text,integer,integer),
  public.admin_get_own_marketing_campaign(uuid),
  public.admin_save_own_marketing_campaign(uuid,uuid,bigint,text,text,text,text[],text,numeric,text,date,date,text,text,text,text,text,text,text),
  public.admin_transition_own_marketing_campaign(uuid,bigint,text,text)
to authenticated;

comment on table own_business.marketing_campaigns is
'Own Business campaign calendar, UTM planning and independent approval. Budget is proposed metadata only; no spend, coupon, discount or external publication is authorized.';
comment on table own_business.marketing_campaign_events is
'Append-only campaign planning, maker-checker review, scheduling and completion history.';
