-- Own Business campaign planning and UTM metadata. This is a planning workflow only;
-- it does not publish campaigns, post spend, issue coupons or mutate pricing.
create table if not exists own_business.marketing_campaigns (
 id uuid primary key default gen_random_uuid(),
 name text not null check(length(btrim(name)) between 3 and 120),
 objective text not null check(length(btrim(objective)) between 4 and 500),
 description text not null default '' check(length(description)<=4000),
 channels text[] not null check(cardinality(channels) between 1 and 5
   and channels <@ array['website','app','social','messaging','offline']::text[]),
 audience text not null check(length(btrim(audience)) between 2 and 300),
 budget_amount numeric check(budget_amount is null or budget_amount>=0),
 budget_currency text check(budget_currency is null or budget_currency ~ '^[A-Z]{3}$'),
 start_date date not null,
 end_date date not null,
 landing_page_url text not null default '' check(length(landing_page_url)<=2048
   and (landing_page_url='' or landing_page_url ~* '^https?://')),
 utm_source text not null default '' check(length(utm_source)<=100),
 utm_medium text not null default '' check(length(utm_medium)<=100),
 utm_campaign text not null default '' check(length(utm_campaign)<=100),
 utm_term text not null default '' check(length(utm_term)<=100),
 utm_content text not null default '' check(length(utm_content)<=100),
 status text not null default 'draft'
   check(status in ('draft','in_review','rejected','approved','scheduled','completed','cancelled')),
 version bigint not null default 1 check(version>0),
 owner_id uuid not null references auth.users(id) on delete restrict,
 created_by uuid not null references auth.users(id) on delete restrict,
 updated_by uuid not null references auth.users(id) on delete restrict,
 approved_by uuid references auth.users(id) on delete restrict,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 approved_at timestamptz,
 submitted_by uuid references auth.users(id) on delete restrict,
 submitted_at timestamptz,
 check(end_date>=start_date),
 check((budget_amount is null and budget_currency is null)
   or (budget_amount is not null and budget_currency is not null))
);
create index if not exists own_marketing_campaign_calendar_idx
 on own_business.marketing_campaigns(start_date,end_date,status,id);
create index if not exists own_marketing_campaign_search_idx
 on own_business.marketing_campaigns(status,updated_at desc,id);
alter table own_business.marketing_campaigns enable row level security;
revoke all on own_business.marketing_campaigns from public,anon,authenticated;

create table if not exists own_business.marketing_campaign_events (
 id uuid primary key default gen_random_uuid(),
 campaign_id uuid not null references own_business.marketing_campaigns(id) on delete restrict,
 event_type text not null check(event_type in ('created','updated','submitted','approved','rejected','scheduled','completed','cancelled')),
 actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
 from_status text,
 to_status text not null,
 version bigint not null,
 reason text not null,
 before_state jsonb not null default '{}'::jsonb check(jsonb_typeof(before_state)='object'),
 after_state jsonb not null default '{}'::jsonb check(jsonb_typeof(after_state)='object'),
 payload jsonb not null default '{}'::jsonb check(jsonb_typeof(payload)='object'),
 created_at timestamptz not null default now()
);
alter table own_business.marketing_campaign_events enable row level security;
revoke all on own_business.marketing_campaign_events from public,anon,authenticated;
drop trigger if exists own_marketing_campaign_events_immutable on own_business.marketing_campaign_events;
create trigger own_marketing_campaign_events_immutable before update or delete
 on own_business.marketing_campaign_events for each row
 execute function private.prevent_own_customer_event_mutation();

create table if not exists own_business.marketing_campaign_requests (
 request_id uuid primary key,
 request_fingerprint text not null check(length(request_fingerprint)=32),
 campaign_id uuid not null references own_business.marketing_campaigns(id) on delete restrict,
 created_at timestamptz not null default now()
);
alter table own_business.marketing_campaign_requests enable row level security;
revoke all on own_business.marketing_campaign_requests from public,anon,authenticated;
drop trigger if exists own_marketing_campaign_requests_immutable on own_business.marketing_campaign_requests;
create trigger own_marketing_campaign_requests_immutable before update or delete
 on own_business.marketing_campaign_requests for each row
 execute function private.prevent_own_customer_event_mutation();

create or replace function private.admin_save_own_marketing_campaign(
 p_request_id uuid,p_campaign_id uuid,p_expected_version bigint,p_name text,p_objective text,
 p_description text,p_channels text[],p_audience text,p_budget_amount numeric,p_budget_currency text,
 p_start_date date,p_end_date date,p_landing_page_url text,p_utm_source text,p_utm_medium text,
 p_utm_campaign text,p_utm_term text,p_utm_content text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_row own_business.marketing_campaigns%rowtype;
 v_id uuid:=coalesce(p_campaign_id,gen_random_uuid());
 v_channels text[]:=coalesce(p_channels,'{}'::text[]);
 v_fingerprint text;
 v_existing own_business.marketing_campaign_requests%rowtype;
 v_previous_status text;
 v_version bigint;
 v_before jsonb:='{}'::jsonb;
 v_after jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Own marketing campaign permission required' using errcode='42501'; end if;
 if p_request_id is null or (p_campaign_id is not null and p_expected_version is null)
   or length(btrim(coalesce(p_name,''))) not between 3 and 120
   or length(btrim(coalesce(p_objective,''))) not between 4 and 500
   or length(coalesce(p_description,''))>4000
   or cardinality(v_channels) not between 1 and 5
   or cardinality(v_channels)<>(select count(distinct channel.value) from unnest(v_channels) as channel(value))
   or not (v_channels <@ array['website','app','social','messaging','offline']::text[])
   or length(btrim(coalesce(p_audience,''))) not between 2 and 300
   or (p_budget_amount is not null and p_budget_amount<0)
   or (p_budget_amount is null and p_budget_currency is not null)
   or (p_budget_amount is not null and p_budget_currency is null)
   or (p_budget_currency is not null and p_budget_currency !~ '^[A-Z]{3}$')
   or p_start_date is null or p_end_date is null or p_end_date<p_start_date
   or length(coalesce(p_landing_page_url,''))>2048
   or (coalesce(p_landing_page_url,'')<>'' and p_landing_page_url !~* '^https?://')
   or length(coalesce(p_utm_source,''))>100 or length(coalesce(p_utm_medium,''))>100
   or length(coalesce(p_utm_campaign,''))>100 or length(coalesce(p_utm_term,''))>100
   or length(coalesce(p_utm_content,''))>100
   or length(btrim(coalesce(p_reason,''))) not between 4 and 500 then
   raise exception 'Campaign planning fields are invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(jsonb_build_object(
   'campaign_id',p_campaign_id,'expected_version',p_expected_version,'name',btrim(p_name),
   'objective',btrim(p_objective),'description',coalesce(p_description,''),'channels',v_channels,
   'audience',btrim(p_audience),'budget_amount',p_budget_amount,'budget_currency',p_budget_currency,
   'start_date',p_start_date,'end_date',p_end_date,'landing_page_url',coalesce(p_landing_page_url,''),
   'utm_source',coalesce(p_utm_source,''),'utm_medium',coalesce(p_utm_medium,''),
   'utm_campaign',coalesce(p_utm_campaign,''),'utm_term',coalesce(p_utm_term,''),
   'utm_content',coalesce(p_utm_content,''),'reason',btrim(p_reason),'actor',auth.uid())::text);
 perform pg_advisory_xact_lock(hashtextextended('own:marketing-save:'||p_request_id::text,0));
 select * into v_existing from own_business.marketing_campaign_requests where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Campaign request ID reused with different content' using errcode='23505';
   end if;
   select * into v_row from own_business.marketing_campaigns where id=v_existing.campaign_id;
   return jsonb_build_object('id',v_row.id,'version',v_row.version,'status',v_row.status);
 end if;
 if p_campaign_id is null then
   if p_expected_version is not null then raise exception 'New campaign cannot have an expected version' using errcode='22023'; end if;
   insert into own_business.marketing_campaigns(
     id,name,objective,description,channels,audience,budget_amount,budget_currency,
     start_date,end_date,landing_page_url,utm_source,utm_medium,utm_campaign,utm_term,utm_content,
     status,version,owner_id,created_by,updated_by
   ) values(
     v_id,btrim(p_name),btrim(p_objective),coalesce(p_description,''),v_channels,btrim(p_audience),
     p_budget_amount,p_budget_currency,p_start_date,p_end_date,coalesce(p_landing_page_url,''),
     coalesce(p_utm_source,''),coalesce(p_utm_medium,''),coalesce(p_utm_campaign,''),
     coalesce(p_utm_term,''),coalesce(p_utm_content,''),'draft',1,auth.uid(),auth.uid(),auth.uid()
   );
   v_version:=1;
 else
   select * into v_row from own_business.marketing_campaigns where id=p_campaign_id for update;
   if not found or v_row.version<>p_expected_version or v_row.status not in ('draft','rejected') then
     raise exception 'Campaign is stale or locked after submission' using errcode='40001';
   end if;
   v_previous_status:=v_row.status;
   v_before:=to_jsonb(v_row);
   v_version:=v_row.version+1;
   update own_business.marketing_campaigns set
     name=btrim(p_name),objective=btrim(p_objective),description=coalesce(p_description,''),
     channels=v_channels,audience=btrim(p_audience),budget_amount=p_budget_amount,budget_currency=p_budget_currency,
     start_date=p_start_date,end_date=p_end_date,landing_page_url=coalesce(p_landing_page_url,''),
     utm_source=coalesce(p_utm_source,''),utm_medium=coalesce(p_utm_medium,''),
     utm_campaign=coalesce(p_utm_campaign,''),utm_term=coalesce(p_utm_term,''),
     utm_content=coalesce(p_utm_content,''),status='draft',version=v_version,
     submitted_by=null,submitted_at=null,updated_by=auth.uid(),updated_at=now()
   where id=p_campaign_id;
 end if;
 select * into v_row from own_business.marketing_campaigns where id=v_id;
 v_after:=to_jsonb(v_row);
 insert into own_business.marketing_campaign_events(
   campaign_id,event_type,actor_id,from_status,to_status,version,reason,before_state,after_state,payload
 ) values(v_id,case when p_campaign_id is null then 'created' else 'updated' end,auth.uid(),
   v_previous_status,'draft',v_version,btrim(p_reason),v_before,v_after,
   jsonb_build_object('channels',v_channels,'budget_amount',p_budget_amount,'budget_currency',p_budget_currency));
 insert into own_business.marketing_campaign_requests(request_id,request_fingerprint,campaign_id)
 values(p_request_id,v_fingerprint,v_id);
 return jsonb_build_object('id',v_id,'version',v_version,'status','draft');
end $$;

create or replace function private.admin_transition_own_marketing_campaign(
 p_campaign_id uuid,p_expected_version bigint,p_action text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_row own_business.marketing_campaigns%rowtype;v_action text:=lower(btrim(coalesce(p_action,'')));
 v_next text;v_event text;v_before jsonb;v_after jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Own marketing campaign permission required' using errcode='42501'; end if;
 if p_campaign_id is null or p_expected_version is null
   or length(btrim(coalesce(p_reason,''))) not between 4 and 500 then
   raise exception 'Campaign transition details are invalid' using errcode='22023';
 end if;
 select * into v_row from own_business.marketing_campaigns where id=p_campaign_id for update;
 if not found or v_row.version<>p_expected_version then raise exception 'Campaign version is stale' using errcode='40001'; end if;
 v_before:=to_jsonb(v_row);
 case v_action
  when 'submit' then
   if v_row.status not in ('draft','rejected') then raise exception 'Only draft or rejected campaigns can be submitted' using errcode='23514'; end if;
   v_next:='in_review';v_event:='submitted';
  when 'approve' then
   if not private.can_manage_finance() or v_row.status<>'in_review'
     or v_row.updated_by=auth.uid() or v_row.created_by=auth.uid() or v_row.submitted_by=auth.uid() then
     raise exception 'An independent finance-authorized reviewer is required' using errcode='42501';
   end if;
   v_next:='approved';v_event:='approved';
  when 'reject' then
   if not private.can_manage_finance() or v_row.status<>'in_review'
     or v_row.updated_by=auth.uid() or v_row.created_by=auth.uid() or v_row.submitted_by=auth.uid() then
     raise exception 'An independent finance-authorized reviewer is required' using errcode='42501';
   end if;
   v_next:='rejected';v_event:='rejected';
  when 'schedule' then
   if v_row.status<>'approved' then raise exception 'Only approved campaigns can be scheduled' using errcode='23514'; end if;
   v_next:='scheduled';v_event:='scheduled';
  when 'complete' then
   if v_row.status<>'scheduled' then raise exception 'Only scheduled campaigns can be completed' using errcode='23514'; end if;
   v_next:='completed';v_event:='completed';
  when 'cancel' then
   if v_row.status not in ('draft','in_review','rejected','approved','scheduled') then
     raise exception 'Campaign cannot be cancelled in this state' using errcode='23514';
   end if;
   v_next:='cancelled';v_event:='cancelled';
  else raise exception 'Unknown campaign action' using errcode='22023';
 end case;
 update own_business.marketing_campaigns set status=v_next,version=version+1,updated_by=auth.uid(),
   updated_at=now(),submitted_by=case when v_action='submit' then auth.uid() else submitted_by end,
   submitted_at=case when v_action='submit' then now() else submitted_at end,
   approved_by=case when v_action='approve' then auth.uid() else approved_by end,
   approved_at=case when v_action='approve' then now() else approved_at end
 where id=p_campaign_id;
 select to_jsonb(c) into v_after from own_business.marketing_campaigns c where c.id=p_campaign_id;
 insert into own_business.marketing_campaign_events(
   campaign_id,event_type,actor_id,from_status,to_status,version,reason,before_state,after_state
 ) values(p_campaign_id,v_event,auth.uid(),v_row.status,v_next,v_row.version+1,btrim(p_reason),v_before,v_after);
 return jsonb_build_object('id',p_campaign_id,'status',v_next,'version',v_row.version+1);
end $$;

create or replace function private.admin_list_own_marketing_campaigns(
 p_query text default '',p_status text default 'all',p_offset integer default 0,p_limit integer default 40
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_items jsonb;v_total integer;v_query text:=btrim(coalesce(p_query,''));
begin
 if not private.can_manage_orders() then raise exception 'Own marketing campaign permission required' using errcode='42501'; end if;
 if length(v_query)>120 or p_offset<0 or p_offset>10000 or p_limit not between 1 and 100
   or p_status not in ('all','draft','in_review','rejected','approved','scheduled','completed','cancelled') then
   raise exception 'Campaign list filters are invalid' using errcode='22023';
 end if;
 select count(*)::integer into v_total from own_business.marketing_campaigns c
 where (p_status='all' or c.status=p_status)
   and (v_query='' or concat_ws(' ',c.name,c.objective,c.description,c.audience,c.utm_source,c.utm_medium,c.utm_campaign)
     ilike '%'||v_query||'%');
 select coalesce(jsonb_agg(jsonb_build_object(
   'id',q.id,'name',q.name,'objective',q.objective,'description',q.description,
   'channels',to_jsonb(q.channels),'audience',q.audience,'budget_amount',q.budget_amount,
   'budget_currency',q.budget_currency,'start_date',q.start_date,'end_date',q.end_date,
   'landing_page_url',q.landing_page_url,'utm_source',q.utm_source,'utm_medium',q.utm_medium,
   'utm_campaign',q.utm_campaign,'utm_term',q.utm_term,'utm_content',q.utm_content,
   'status',q.status,'version',q.version,'owner_id',q.owner_id,'created_by',q.created_by,
   'updated_by',q.updated_by,'approved_by',q.approved_by,'created_at',q.created_at,
   'updated_at',q.updated_at,'approved_at',q.approved_at
 ) order by q.start_date,q.created_at desc,q.id),'[]'::jsonb)
 into v_items
 from (
   select c.* from own_business.marketing_campaigns c
   where (p_status='all' or c.status=p_status)
     and (v_query='' or concat_ws(' ',c.name,c.objective,c.description,c.audience,c.utm_source,c.utm_medium,c.utm_campaign)
       ilike '%'||v_query||'%')
   order by c.start_date,c.created_at desc,c.id offset p_offset limit p_limit
 ) q;
 return jsonb_build_object('items',v_items,'total_count',v_total,
   'has_more',v_total>p_offset+p_limit,'offset',p_offset,'limit',p_limit);
end $$;

create or replace function private.admin_get_own_marketing_campaign(p_campaign_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Own marketing campaign permission required' using errcode='42501'; end if;
 select to_jsonb(c)||jsonb_build_object(
   'events',coalesce((select jsonb_agg(jsonb_build_object(
     'event_type',e.event_type,'from_status',e.from_status,'to_status',e.to_status,
     'version',e.version,'reason',e.reason,'actor_id',e.actor_id,'created_at',e.created_at,
     'before_state',e.before_state,'after_state',e.after_state)
     order by e.created_at desc,e.id desc)
     from (select e.* from own_business.marketing_campaign_events e where e.campaign_id=c.id
       order by e.created_at desc,e.id desc limit 30) e),'[]'::jsonb),
   'event_total_count',(select count(*)::integer from own_business.marketing_campaign_events e where e.campaign_id=c.id),
   'event_history_truncated',(select count(*)>30 from own_business.marketing_campaign_events e where e.campaign_id=c.id)
 ) into v_result from own_business.marketing_campaigns c where c.id=p_campaign_id;
 if v_result is null then raise exception 'Campaign not found' using errcode='P0002'; end if;
 return v_result;
end $$;

revoke all on function private.admin_save_own_marketing_campaign(uuid,uuid,bigint,text,text,text,text[],text,numeric,text,date,date,text,text,text,text,text,text,text),
 private.admin_transition_own_marketing_campaign(uuid,bigint,text,text),
 private.admin_list_own_marketing_campaigns(text,text,integer,integer),
 private.admin_get_own_marketing_campaign(uuid)
 from public,anon,authenticated;
grant execute on function private.admin_save_own_marketing_campaign(uuid,uuid,bigint,text,text,text,text[],text,numeric,text,date,date,text,text,text,text,text,text,text),
 private.admin_transition_own_marketing_campaign(uuid,bigint,text,text),
 private.admin_list_own_marketing_campaigns(text,text,integer,integer),
 private.admin_get_own_marketing_campaign(uuid)
 to authenticated;

create or replace function public.admin_save_own_marketing_campaign(
 p_request_id uuid,p_campaign_id uuid,p_expected_version bigint,p_name text,p_objective text,
 p_description text,p_channels text[],p_audience text,p_budget_amount numeric,p_budget_currency text,
 p_start_date date,p_end_date date,p_landing_page_url text,p_utm_source text,p_utm_medium text,
 p_utm_campaign text,p_utm_term text,p_utm_content text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_save_own_marketing_campaign($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14,$15,$16,$17,$18,$19) $$;
create or replace function public.admin_transition_own_marketing_campaign(
 p_campaign_id uuid,p_expected_version bigint,p_action text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_transition_own_marketing_campaign($1,$2,$3,$4) $$;
create or replace function public.admin_list_own_marketing_campaigns(
 p_query text default '',p_status text default 'all',p_offset integer default 0,p_limit integer default 40
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_marketing_campaigns($1,$2,$3,$4) $$;
create or replace function public.admin_get_own_marketing_campaign(p_campaign_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_marketing_campaign($1) $$;

revoke all on function public.admin_save_own_marketing_campaign(uuid,uuid,bigint,text,text,text,text[],text,numeric,text,date,date,text,text,text,text,text,text,text),
 public.admin_transition_own_marketing_campaign(uuid,bigint,text,text),
 public.admin_list_own_marketing_campaigns(text,text,integer,integer),
 public.admin_get_own_marketing_campaign(uuid)
 from public,anon;
grant execute on function public.admin_save_own_marketing_campaign(uuid,uuid,bigint,text,text,text,text[],text,numeric,text,date,date,text,text,text,text,text,text,text),
 public.admin_transition_own_marketing_campaign(uuid,bigint,text,text),
 public.admin_list_own_marketing_campaigns(text,text,integer,integer),
 public.admin_get_own_marketing_campaign(uuid)
 to authenticated;

comment on table own_business.marketing_campaigns is
'Own Business internal campaign calendar and UTM plan. Budget is planned metadata only; no campaign publication, spend posting, coupon issuance or pricing mutation is performed.';
