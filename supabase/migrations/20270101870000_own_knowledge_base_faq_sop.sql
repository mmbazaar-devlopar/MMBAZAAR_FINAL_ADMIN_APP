-- Own Business knowledge base: versioned FAQ/SOP content with review and internal search.
create table if not exists own_business.knowledge_articles (
 id uuid primary key default gen_random_uuid(),
 article_type text not null check(article_type in ('faq','sop')),
 audience text not null default 'internal' check(audience in ('internal','customer_faq')),
 locale text not null check(locale in ('bn','en')),
 category text not null check(length(btrim(category)) between 2 and 80),
 title text not null check(length(btrim(title)) between 4 and 160),
 summary text not null default '' check(length(summary)<=500),
 body_markdown text not null check(length(btrim(body_markdown)) between 20 and 20000),
 tags text[] not null default '{}',
 status text not null default 'draft' check(status in ('draft','in_review','rejected','published','archived')),
 version bigint not null default 1 check(version>0),
 content_version bigint not null default 1 check(content_version>0),
 published_version bigint,
 created_by uuid not null references auth.users(id) on delete restrict,
 updated_by uuid not null references auth.users(id) on delete restrict,
 published_by uuid references auth.users(id) on delete restrict,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 published_at timestamptz,
 archived_at timestamptz,
 check(published_version is null or published_version<=content_version)
);
create index if not exists own_knowledge_article_search_idx
 on own_business.knowledge_articles(article_type,audience,locale,status,updated_at desc,id);
create index if not exists own_knowledge_article_tags_idx
 on own_business.knowledge_articles using gin(tags);
alter table own_business.knowledge_articles enable row level security;
revoke all on own_business.knowledge_articles from public,anon,authenticated;

create table if not exists own_business.knowledge_article_versions (
 id uuid primary key default gen_random_uuid(),
 article_id uuid not null references own_business.knowledge_articles(id) on delete restrict,
 version_no bigint not null,
 article_type text not null,
 audience text not null,
 locale text not null,
 category text not null,
 title text not null,
 summary text not null,
 body_markdown text not null,
 tags text[] not null default '{}',
 created_by uuid not null references auth.users(id) on delete restrict,
 change_reason text not null,
 created_at timestamptz not null default now(),
 unique(article_id,version_no)
);
alter table own_business.knowledge_article_versions enable row level security;
revoke all on own_business.knowledge_article_versions from public,anon,authenticated;
drop trigger if exists own_knowledge_versions_immutable on own_business.knowledge_article_versions;
create trigger own_knowledge_versions_immutable before update or delete
 on own_business.knowledge_article_versions for each row
 execute function private.prevent_own_customer_event_mutation();

create table if not exists own_business.knowledge_article_events (
 id uuid primary key default gen_random_uuid(),
 article_id uuid not null references own_business.knowledge_articles(id) on delete restrict,
 event_type text not null check(event_type in ('created','updated','submitted','published','rejected','archived','restored')),
 actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
 from_status text,
 to_status text not null,
 version_no bigint not null,
 reason text not null,
 payload jsonb not null default '{}'::jsonb check(jsonb_typeof(payload)='object'),
 created_at timestamptz not null default now()
);
alter table own_business.knowledge_article_events enable row level security;
revoke all on own_business.knowledge_article_events from public,anon,authenticated;
drop trigger if exists own_knowledge_events_immutable on own_business.knowledge_article_events;
create trigger own_knowledge_events_immutable before update or delete
 on own_business.knowledge_article_events for each row
 execute function private.prevent_own_customer_event_mutation();

create table if not exists own_business.knowledge_article_requests (
 request_id uuid primary key,
 request_fingerprint text not null check(length(request_fingerprint)=32),
 article_id uuid not null references own_business.knowledge_articles(id) on delete restrict,
 created_at timestamptz not null default now()
);
alter table own_business.knowledge_article_requests enable row level security;
revoke all on own_business.knowledge_article_requests from public,anon,authenticated;
drop trigger if exists own_knowledge_requests_immutable on own_business.knowledge_article_requests;
create trigger own_knowledge_requests_immutable before update or delete
 on own_business.knowledge_article_requests for each row
 execute function private.prevent_own_customer_event_mutation();

create or replace function private.admin_save_own_knowledge_article(
 p_request_id uuid,p_article_id uuid,p_expected_version bigint,p_article_type text,
 p_audience text,p_locale text,p_category text,p_title text,p_summary text,
 p_body_markdown text,p_tags text[],p_change_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_row own_business.knowledge_articles%rowtype;
 v_id uuid:=coalesce(p_article_id,gen_random_uuid());
 v_version bigint;
 v_status text;
 v_fingerprint text;
 v_existing own_business.knowledge_article_requests%rowtype;
 v_tags text[];
 v_previous_status text;
begin
 if not private.can_manage_orders() then raise exception 'Own knowledge base permission required' using errcode='42501'; end if;
 v_tags:=coalesce(p_tags,'{}'::text[]);
 if p_request_id is null or (p_article_id is not null and p_expected_version is null)
   or p_article_type not in ('faq','sop')
   or p_audience not in ('internal','customer_faq') or p_locale not in ('bn','en')
   or length(btrim(coalesce(p_category,''))) not between 2 and 80
   or length(btrim(coalesce(p_title,''))) not between 4 and 160
   or length(coalesce(p_summary,''))>500
   or length(btrim(coalesce(p_body_markdown,''))) not between 20 and 20000
   or length(btrim(coalesce(p_change_reason,''))) not between 4 and 500
   or cardinality(v_tags)>20
   or exists(select 1 from unnest(v_tags) as tag(value) where length(btrim(tag.value)) not between 1 and 40) then
   raise exception 'Knowledge article fields are invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(jsonb_build_object('article_id',p_article_id,'expected_version',p_expected_version,
   'article_type',p_article_type,'audience',p_audience,'locale',p_locale,'category',btrim(p_category),
   'title',btrim(p_title),'summary',btrim(coalesce(p_summary,'')),'body',btrim(p_body_markdown),
   'tags',v_tags,'reason',btrim(p_change_reason),'actor',auth.uid())::text);
 perform pg_advisory_xact_lock(hashtextextended('own:knowledge-save:'||p_request_id::text,0));
 select * into v_existing from own_business.knowledge_article_requests where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Knowledge save request ID reused with different content' using errcode='23505';
   end if;
   select * into v_row from own_business.knowledge_articles where id=v_existing.article_id;
   return jsonb_build_object('id',v_row.id,'version',v_row.version,'status',v_row.status);
 end if;
 if p_article_id is null then
   if p_expected_version is not null then raise exception 'New article cannot have an expected version' using errcode='22023'; end if;
   insert into own_business.knowledge_articles(
     id,article_type,audience,locale,category,title,summary,body_markdown,tags,
     status,version,content_version,created_by,updated_by
   ) values(v_id,p_article_type,p_audience,p_locale,btrim(p_category),btrim(p_title),
     btrim(coalesce(p_summary,'')),btrim(p_body_markdown),v_tags,'draft',1,1,auth.uid(),auth.uid());
   v_version:=1; v_status:='draft';
 else
   select * into v_row from own_business.knowledge_articles where id=p_article_id for update;
   if not found or v_row.version<>p_expected_version or v_row.status in ('in_review','archived') then
     raise exception 'Knowledge article is stale or locked for review' using errcode='40001';
   end if;
   v_previous_status:=v_row.status;
   v_version:=v_row.content_version+1;
   v_status:='draft';
   update own_business.knowledge_articles set
     article_type=p_article_type,audience=p_audience,locale=p_locale,category=btrim(p_category),
     title=btrim(p_title),summary=btrim(coalesce(p_summary,'')),body_markdown=btrim(p_body_markdown),
     tags=v_tags,status='draft',version=version+1,content_version=v_version,updated_by=auth.uid(),updated_at=now(),
     archived_at=null
   where id=p_article_id;
 end if;
 insert into own_business.knowledge_article_versions(
   article_id,version_no,article_type,audience,locale,category,title,summary,body_markdown,tags,created_by,change_reason
 ) values(v_id,v_version,p_article_type,p_audience,p_locale,btrim(p_category),btrim(p_title),
   btrim(coalesce(p_summary,'')),btrim(p_body_markdown),v_tags,auth.uid(),btrim(p_change_reason));
 insert into own_business.knowledge_article_events(
   article_id,event_type,actor_id,from_status,to_status,version_no,reason,payload
 ) values(v_id,case when p_article_id is null then 'created' else 'updated' end,auth.uid(),
   v_previous_status,'draft',v_version,btrim(p_change_reason),
   jsonb_build_object('article_type',p_article_type,'audience',p_audience,'locale',p_locale));
 insert into own_business.knowledge_article_requests(request_id,request_fingerprint,article_id)
 values(p_request_id,v_fingerprint,v_id);
 return jsonb_build_object('id',v_id,'version',v_version,'status',v_status);
end $$;

create or replace function private.admin_transition_own_knowledge_article(
 p_article_id uuid,p_expected_version bigint,p_action text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_row own_business.knowledge_articles%rowtype;v_action text:=lower(btrim(coalesce(p_action,'')));
 v_next text;v_event text;
begin
 if not private.can_manage_orders() then raise exception 'Own knowledge base permission required' using errcode='42501'; end if;
 if p_article_id is null or p_expected_version is null or length(btrim(coalesce(p_reason,''))) not between 4 and 500 then
   raise exception 'Knowledge transition details are invalid' using errcode='22023';
 end if;
 select * into v_row from own_business.knowledge_articles where id=p_article_id for update;
 if not found or v_row.version<>p_expected_version then raise exception 'Knowledge article version is stale' using errcode='40001'; end if;
 case v_action
  when 'submit' then
   if v_row.status not in ('draft','rejected') then raise exception 'Only draft or rejected articles can be submitted' using errcode='23514'; end if;
   v_next:='in_review';v_event:='submitted';
  when 'publish' then
   if v_row.status<>'in_review' or v_row.updated_by=auth.uid() then
     raise exception 'An independent reviewer must publish the submitted article' using errcode='42501';
   end if;
   v_next:='published';v_event:='published';
  when 'reject' then
   if v_row.status<>'in_review' or v_row.updated_by=auth.uid() then
     raise exception 'An independent reviewer must reject the submitted article' using errcode='42501';
   end if;
   v_next:='rejected';v_event:='rejected';
  when 'archive' then
   if v_row.status not in ('draft','rejected','published') then raise exception 'Article cannot be archived in this state' using errcode='23514'; end if;
   v_next:='archived';v_event:='archived';
  when 'restore' then
   if v_row.status<>'archived' then raise exception 'Only archived articles can be restored' using errcode='23514'; end if;
   v_next:='draft';v_event:='restored';
  else raise exception 'Unknown knowledge article action' using errcode='22023';
 end case;
 update own_business.knowledge_articles set status=v_next,version=version+1,updated_by=auth.uid(),updated_at=now(),
   published_version=case when v_action='publish' then content_version when v_action='restore' then null else published_version end,
   published_by=case when v_action='publish' then auth.uid() else published_by end,
   published_at=case when v_action='publish' then now() else published_at end,
   archived_at=case when v_action='archive' then now() when v_action='restore' then null else archived_at end
 where id=p_article_id;
 insert into own_business.knowledge_article_events(
   article_id,event_type,actor_id,from_status,to_status,version_no,reason,payload
 ) values(p_article_id,v_event,auth.uid(),v_row.status,v_next,v_row.version+1,btrim(p_reason),
   jsonb_build_object('previous_published_version',v_row.published_version));
 return jsonb_build_object('id',p_article_id,'status',v_next,'version',v_row.version+1);
end $$;

create or replace function private.admin_search_own_knowledge_articles(
 p_query text default '',p_article_type text default 'all',p_audience text default 'all',
 p_locale text default 'all',p_status text default 'published',p_offset integer default 0,p_limit integer default 50
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_items jsonb;v_total integer;v_query text:=btrim(coalesce(p_query,''));
begin
 if not private.can_manage_orders() then raise exception 'Own knowledge base permission required' using errcode='42501'; end if;
 if length(v_query)>120 or p_offset<0 or p_offset>10000 or p_limit not between 1 and 100
   or p_article_type not in ('all','faq','sop') or p_audience not in ('all','internal','customer_faq')
   or p_locale not in ('all','bn','en')
   or p_status not in ('all','draft','in_review','rejected','published','archived') then
   raise exception 'Knowledge search filters are invalid' using errcode='22023';
 end if;
 select count(*)::integer into v_total
 from own_business.knowledge_articles a
 left join own_business.knowledge_article_versions pv on pv.article_id=a.id and pv.version_no=a.published_version
 where (p_article_type='all' or (case when p_status='published' and pv.id is not null then pv.article_type else a.article_type end)=p_article_type)
   and (p_audience='all' or (case when p_status='published' and pv.id is not null then pv.audience else a.audience end)=p_audience)
   and (p_locale='all' or (case when p_status='published' and pv.id is not null then pv.locale else a.locale end)=p_locale)
   and (
     (p_status='published' and a.published_version is not null and a.status<>'archived')
     or (p_status='all')
     or (p_status not in ('all','published') and a.status=p_status)
   )
   and (v_query='' or (p_status='published' and pv.id is not null and
       concat_ws(' ',pv.title,pv.summary,pv.category,pv.body_markdown,array_to_string(pv.tags,' ')) ilike '%'||v_query||'%')
     or (p_status<>'published' and (concat_ws(' ',a.title,a.summary,a.category,a.body_markdown,array_to_string(a.tags,' ')) ilike '%'||v_query||'%'
       or (pv.id is not null and concat_ws(' ',pv.title,pv.summary,pv.category,pv.body_markdown,array_to_string(pv.tags,' ')) ilike '%'||v_query||'%'))));
 select coalesce(jsonb_agg(jsonb_build_object(
   'id',q.id,'article_type',q.display_article_type,'audience',q.display_audience,'locale',q.display_locale,
   'category',q.display_category,'title',q.display_title,'summary',q.display_summary,'body_excerpt',left(q.display_body_markdown,360),
   'tags',to_jsonb(q.display_tags),'status',q.display_status,'version',q.display_version,'record_version',q.version,'content_version',q.content_version,'published_version',q.published_version,
   'created_by',q.created_by,'updated_by',q.updated_by,'published_by',q.published_by,
   'created_at',q.created_at,'updated_at',q.updated_at,'published_at',q.published_at,
   'revision_count',(select count(*)::integer from own_business.knowledge_article_versions v where v.article_id=q.id)
 ) order by q.updated_at desc,q.id desc),'[]'::jsonb)
 into v_items
 from (
   select a.*,
     case when p_status='published' and pv.id is not null then pv.article_type else a.article_type end as display_article_type,
     case when p_status='published' and pv.id is not null then pv.audience else a.audience end as display_audience,
     case when p_status='published' and pv.id is not null then pv.locale else a.locale end as display_locale,
     case when p_status='published' and pv.id is not null then pv.title else a.title end as display_title,
     case when p_status='published' and pv.id is not null then pv.summary else a.summary end as display_summary,
     case when p_status='published' and pv.id is not null then pv.body_markdown else a.body_markdown end as display_body_markdown,
     case when p_status='published' and pv.id is not null then pv.category else a.category end as display_category,
     case when p_status='published' and pv.id is not null then pv.tags else a.tags end as display_tags,
     case when p_status='published' then 'published' else a.status end as display_status,
     case when p_status='published' and pv.id is not null then pv.version_no else a.content_version end as display_version
   from own_business.knowledge_articles a
   left join own_business.knowledge_article_versions pv on pv.article_id=a.id and pv.version_no=a.published_version
   where (p_article_type='all' or (case when p_status='published' and pv.id is not null then pv.article_type else a.article_type end)=p_article_type)
     and (p_audience='all' or (case when p_status='published' and pv.id is not null then pv.audience else a.audience end)=p_audience)
     and (p_locale='all' or (case when p_status='published' and pv.id is not null then pv.locale else a.locale end)=p_locale)
     and ((p_status='published' and a.published_version is not null and a.status<>'archived')
       or p_status='all' or (p_status not in ('all','published') and a.status=p_status))
     and (v_query='' or concat_ws(' ',a.title,a.summary,a.category,a.body_markdown,array_to_string(a.tags,' ')) ilike '%'||v_query||'%'
       or (pv.id is not null and concat_ws(' ',pv.title,pv.summary,pv.category,pv.body_markdown,array_to_string(pv.tags,' ')) ilike '%'||v_query||'%'))
   order by a.updated_at desc,a.id desc offset p_offset limit p_limit
 ) q;
 return jsonb_build_object('items',v_items,'total_count',v_total,'has_more',v_total>p_offset+p_limit,'offset',p_offset,'limit',p_limit);
end $$;

create or replace function private.admin_get_own_knowledge_article(p_article_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Own knowledge base permission required' using errcode='42501'; end if;
 select to_jsonb(a)||jsonb_build_object(
   'published_snapshot',(select jsonb_build_object(
     'version_no',v.version_no,'title',v.title,'summary',v.summary,'category',v.category,
     'body_markdown',v.body_markdown,'tags',to_jsonb(v.tags))
     from own_business.knowledge_article_versions v
     where v.article_id=a.id and v.version_no=a.published_version),
   'events',coalesce((select jsonb_agg(jsonb_build_object(
     'event_type',e.event_type,'from_status',e.from_status,'to_status',e.to_status,
     'version_no',e.version_no,'reason',e.reason,'actor_id',e.actor_id,'created_at',e.created_at)
     order by e.created_at desc,e.id desc)
     from (select e.* from own_business.knowledge_article_events e where e.article_id=a.id
       order by e.created_at desc,e.id desc limit 30) e),'[]'::jsonb),
   'event_total_count',(select count(*)::integer from own_business.knowledge_article_events e where e.article_id=a.id),
   'event_history_truncated',(select count(*)>30 from own_business.knowledge_article_events e where e.article_id=a.id),
   'revisions',coalesce((select jsonb_agg(jsonb_build_object(
     'version_no',v.version_no,'title',v.title,'summary',v.summary,'category',v.category,
     'locale',v.locale,'article_type',v.article_type,'audience',v.audience,'change_reason',v.change_reason,
     'created_by',v.created_by,'created_at',v.created_at)
     order by v.version_no desc)
     from (select v.* from own_business.knowledge_article_versions v where v.article_id=a.id
       order by v.version_no desc limit 20) v),'[]'::jsonb),
   'revision_total_count',(select count(*)::integer from own_business.knowledge_article_versions v where v.article_id=a.id),
   'revision_history_truncated',(select count(*)>20 from own_business.knowledge_article_versions v where v.article_id=a.id)
 ) into v_result from own_business.knowledge_articles a where a.id=p_article_id;
 if v_result is null then raise exception 'Knowledge article not found' using errcode='P0002'; end if;
 return v_result;
end $$;

revoke all on function private.admin_save_own_knowledge_article(uuid,uuid,bigint,text,text,text,text,text,text,text,text[],text),
 private.admin_transition_own_knowledge_article(uuid,bigint,text,text),
 private.admin_search_own_knowledge_articles(text,text,text,text,text,integer,integer),
 private.admin_get_own_knowledge_article(uuid)
 from public,anon,authenticated;
grant execute on function private.admin_save_own_knowledge_article(uuid,uuid,bigint,text,text,text,text,text,text,text[],text),
 private.admin_transition_own_knowledge_article(uuid,bigint,text,text),
 private.admin_search_own_knowledge_articles(text,text,text,text,text,integer,integer),
 private.admin_get_own_knowledge_article(uuid)
 to authenticated;

create or replace function public.admin_save_own_knowledge_article(
 p_request_id uuid,p_article_id uuid,p_expected_version bigint,p_article_type text,
 p_audience text,p_locale text,p_category text,p_title text,p_summary text,
 p_body_markdown text,p_tags text[],p_change_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_save_own_knowledge_article($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12) $$;
create or replace function public.admin_transition_own_knowledge_article(
 p_article_id uuid,p_expected_version bigint,p_action text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_transition_own_knowledge_article($1,$2,$3,$4) $$;
create or replace function public.admin_search_own_knowledge_articles(
 p_query text default '',p_article_type text default 'all',p_audience text default 'all',
 p_locale text default 'all',p_status text default 'published',p_offset integer default 0,p_limit integer default 50
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_search_own_knowledge_articles($1,$2,$3,$4,$5,$6,$7) $$;
create or replace function public.admin_get_own_knowledge_article(p_article_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_knowledge_article($1) $$;

revoke all on function public.admin_save_own_knowledge_article(uuid,uuid,bigint,text,text,text,text,text,text,text[],text),
 public.admin_transition_own_knowledge_article(uuid,bigint,text,text),
 public.admin_search_own_knowledge_articles(text,text,text,text,text,integer,integer),
 public.admin_get_own_knowledge_article(uuid)
 from public,anon;
grant execute on function public.admin_save_own_knowledge_article(uuid,uuid,bigint,text,text,text,text,text,text,text[],text),
 public.admin_transition_own_knowledge_article(uuid,bigint,text,text),
 public.admin_search_own_knowledge_articles(text,text,text,text,text,integer,integer),
 public.admin_get_own_knowledge_article(uuid)
 to authenticated;

comment on table own_business.knowledge_articles is
'Own Business internal knowledge base for FAQs and SOPs; customer FAQ audience is metadata only and is not a public delivery channel.';
