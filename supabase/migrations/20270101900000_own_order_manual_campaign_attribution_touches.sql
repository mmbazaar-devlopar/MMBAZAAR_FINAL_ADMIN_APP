-- Manual, evidence-backed attribution touches for canonical Own-only orders.
-- No first/last-touch winner or ROI calculation is inferred.
create table if not exists own_business.order_attribution_touches (
 id uuid primary key default gen_random_uuid(),
 order_id text not null references own_business.orders(id) on delete restrict,
 campaign_id uuid references own_business.marketing_campaigns(id) on delete restrict,
 channel text not null check(channel in ('website','app','social','messaging','offline')),
 source text not null check(length(btrim(source)) between 1 and 100),
 medium text not null check(length(btrim(medium)) between 1 and 100),
 utm_source text not null default '' check(length(utm_source)<=100),
 utm_medium text not null default '' check(length(utm_medium)<=100),
 utm_campaign text not null default '' check(length(utm_campaign)<=100),
 utm_term text not null default '' check(length(utm_term)<=100),
 utm_content text not null default '' check(length(utm_content)<=100),
 landing_page_url text not null default '' check(length(landing_page_url)<=2048
   and (landing_page_url='' or landing_page_url ~* '^https?://')),
 evidence_reference text not null default '' check(length(evidence_reference)<=500),
 attribution_method text not null default 'manual' check(attribution_method='manual'),
 reason text not null check(length(btrim(reason)) between 4 and 500),
 captured_by uuid not null default auth.uid() references auth.users(id) on delete restrict,
 captured_at timestamptz not null default now()
);
create index if not exists own_order_attribution_touches_order_idx
 on own_business.order_attribution_touches(order_id,captured_at desc,id desc);
create index if not exists own_order_attribution_touches_campaign_idx
 on own_business.order_attribution_touches(campaign_id,captured_at desc,id desc)
 where campaign_id is not null;
alter table own_business.order_attribution_touches enable row level security;
revoke all on own_business.order_attribution_touches from public,anon,authenticated;
drop trigger if exists own_order_attribution_touches_immutable on own_business.order_attribution_touches;
create trigger own_order_attribution_touches_immutable before update or delete
 on own_business.order_attribution_touches for each row
 execute function private.prevent_own_customer_event_mutation();

create table if not exists own_business.order_attribution_requests (
 request_id uuid primary key,
 request_fingerprint text not null check(length(request_fingerprint)=32),
 touch_id uuid not null references own_business.order_attribution_touches(id) on delete restrict,
 created_at timestamptz not null default now()
);
alter table own_business.order_attribution_requests enable row level security;
revoke all on own_business.order_attribution_requests from public,anon,authenticated;
drop trigger if exists own_order_attribution_requests_immutable on own_business.order_attribution_requests;
create trigger own_order_attribution_requests_immutable before update or delete
 on own_business.order_attribution_requests for each row
 execute function private.prevent_own_customer_event_mutation();

create or replace function private.admin_record_own_order_attribution_touch(
 p_request_id uuid,p_order_id text,p_campaign_id uuid,p_channel text,p_source text,p_medium text,
 p_utm_source text,p_utm_medium text,p_utm_campaign text,p_utm_term text,p_utm_content text,
 p_landing_page_url text,p_evidence_reference text,p_reason text
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_order own_business.orders%rowtype;
 v_campaign own_business.marketing_campaigns%rowtype;
 v_item_count integer;
 v_id uuid:=gen_random_uuid();
 v_fingerprint text;
 v_existing own_business.order_attribution_requests%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Own order attribution permission required' using errcode='42501'; end if;
 if p_request_id is null or nullif(btrim(coalesce(p_order_id,'')),'') is null
   or p_channel is null or p_channel not in ('website','app','social','messaging','offline')
   or length(btrim(coalesce(p_source,''))) not between 1 and 100
   or length(btrim(coalesce(p_medium,''))) not between 1 and 100
   or length(btrim(coalesce(p_utm_source,'')))>100 or length(btrim(coalesce(p_utm_medium,'')))>100
   or length(btrim(coalesce(p_utm_campaign,'')))>100 or length(btrim(coalesce(p_utm_term,'')))>100
   or length(btrim(coalesce(p_utm_content,'')))>100
   or length(btrim(coalesce(p_landing_page_url,'')))>2048
   or (btrim(coalesce(p_landing_page_url,''))<>'' and btrim(p_landing_page_url) !~* '^https?://')
   or length(btrim(coalesce(p_evidence_reference,'')))>500
   or length(btrim(coalesce(p_reason,''))) not between 4 and 500 then
   raise exception 'Order attribution touch fields are invalid' using errcode='22023';
 end if;
 select * into v_order from own_business.orders o where o.id=p_order_id for update;
 if not found or jsonb_typeof(v_order.items)<>'array' or jsonb_array_length(v_order.items)=0 then
   raise exception 'A complete canonical Own order is required' using errcode='P0002';
 end if;
 select count(*)::integer into v_item_count from own_business.order_items oi where oi.order_id=v_order.id;
 if v_item_count<>jsonb_array_length(v_order.items)
   or exists(select 1 from own_business.order_items oi where oi.order_id=v_order.id and oi.source_owner<>'own') then
   raise exception 'Mixed, incomplete or unclassified orders cannot receive Own attribution' using errcode='23514';
 end if;
 if p_campaign_id is not null then
   select * into v_campaign from own_business.marketing_campaigns c where c.id=p_campaign_id for share;
   if not found or v_campaign.status not in ('scheduled','completed')
     or not (p_channel=any(v_campaign.channels))
     or (nullif(v_campaign.utm_source,'') is not null and btrim(coalesce(p_utm_source,''))<>v_campaign.utm_source)
     or (nullif(v_campaign.utm_medium,'') is not null and btrim(coalesce(p_utm_medium,''))<>v_campaign.utm_medium)
     or (nullif(v_campaign.utm_campaign,'') is not null and btrim(coalesce(p_utm_campaign,''))<>v_campaign.utm_campaign)
     or (nullif(v_campaign.utm_term,'') is not null and btrim(coalesce(p_utm_term,''))<>v_campaign.utm_term)
     or (nullif(v_campaign.utm_content,'') is not null and btrim(coalesce(p_utm_content,''))<>v_campaign.utm_content) then
     raise exception 'Campaign is not eligible for this order date, channel or UTM campaign' using errcode='23514';
   end if;
 end if;
 v_fingerprint:=md5(jsonb_build_object(
   'order_id',p_order_id,'campaign_id',p_campaign_id,'channel',p_channel,
   'source',btrim(p_source),'medium',btrim(p_medium),'utm_source',btrim(coalesce(p_utm_source,'')),
   'utm_medium',btrim(coalesce(p_utm_medium,'')),'utm_campaign',btrim(coalesce(p_utm_campaign,'')),
   'utm_term',btrim(coalesce(p_utm_term,'')),'utm_content',btrim(coalesce(p_utm_content,'')),
   'landing_page_url',btrim(coalesce(p_landing_page_url,'')),'evidence_reference',btrim(coalesce(p_evidence_reference,'')),
   'reason',btrim(p_reason),'actor',auth.uid())::text);
 perform pg_advisory_xact_lock(hashtextextended('own:order-attribution:'||p_request_id::text,0));
 select * into v_existing from own_business.order_attribution_requests where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Attribution request ID reused with different content' using errcode='23505';
   end if;
   return v_existing.touch_id;
 end if;
 insert into own_business.order_attribution_touches(
   order_id,campaign_id,channel,source,medium,utm_source,utm_medium,utm_campaign,utm_term,utm_content,
   landing_page_url,evidence_reference,attribution_method,reason,captured_by
 ) values(
   p_order_id,p_campaign_id,p_channel,btrim(p_source),btrim(p_medium),btrim(coalesce(p_utm_source,'')),
   btrim(coalesce(p_utm_medium,'')),btrim(coalesce(p_utm_campaign,'')),btrim(coalesce(p_utm_term,'')),
   btrim(coalesce(p_utm_content,'')),btrim(coalesce(p_landing_page_url,'')),btrim(coalesce(p_evidence_reference,'')),
   'manual',btrim(p_reason),auth.uid()
 ) returning id into v_id;
 insert into own_business.order_attribution_requests(request_id,request_fingerprint,touch_id)
 values(p_request_id,v_fingerprint,v_id);
 return v_id;
end $$;

create or replace function private.admin_get_own_order_attribution_touches(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_order own_business.orders%rowtype;v_result jsonb;v_item_count integer;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if nullif(btrim(coalesce(p_order_id,'')),'') is null then raise exception 'Order ID is required' using errcode='22023'; end if;
 select o.* into v_order from own_business.orders o where o.id=p_order_id;
 if not found then raise exception 'Own order not found' using errcode='P0002'; end if;
 if jsonb_typeof(v_order.items)<>'array' or jsonb_array_length(v_order.items)=0 then
   return jsonb_build_object('items','[]'::jsonb,'total_count',0,'history_truncated',false,'eligible',false);
 end if;
 select count(*)::integer into v_item_count from own_business.order_items oi where oi.order_id=v_order.id;
 if v_item_count<>jsonb_array_length(v_order.items)
   or exists(select 1 from own_business.order_items oi where oi.order_id=v_order.id and oi.source_owner<>'own') then
   return jsonb_build_object('items','[]'::jsonb,'total_count',0,'history_truncated',false,'eligible',false);
 end if;
 select jsonb_build_object(
   'items',coalesce((select jsonb_agg(jsonb_build_object(
     'id',a.id,'campaign_id',a.campaign_id,'channel',a.channel,'source',a.source,'medium',a.medium,
     'utm_source',a.utm_source,'utm_medium',a.utm_medium,'utm_campaign',a.utm_campaign,
     'utm_term',a.utm_term,'utm_content',a.utm_content,'landing_page_url',a.landing_page_url,
     'evidence_reference',a.evidence_reference,'attribution_method',a.attribution_method,
     'reason',a.reason,'captured_by',a.captured_by,'captured_at',a.captured_at)
     order by a.captured_at desc,a.id desc)
     from (select a.* from own_business.order_attribution_touches a
       where a.order_id=v_order.id order by a.captured_at desc,a.id desc limit 50) a),'[]'::jsonb),
   'total_count',(select count(*)::integer from own_business.order_attribution_touches a where a.order_id=v_order.id),
   'history_truncated',(select count(*)>50 from own_business.order_attribution_touches a where a.order_id=v_order.id),
   'eligible',true
 ) into v_result;
 return v_result;
end $$;

create or replace function public.admin_get_own_order_attribution_touches(p_order_id text)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_order_attribution_touches($1) $$;

revoke all on function private.admin_get_own_order_attribution_touches(text) from public,anon,authenticated;
grant execute on function private.admin_get_own_order_attribution_touches(text) to authenticated;
revoke all on function public.admin_get_own_order_attribution_touches(text) from public,anon;
grant execute on function public.admin_get_own_order_attribution_touches(text) to authenticated;

revoke all on function private.admin_record_own_order_attribution_touch(uuid,text,uuid,text,text,text,text,text,text,text,text,text,text,text),
 from public,anon,authenticated;
grant execute on function private.admin_record_own_order_attribution_touch(uuid,text,uuid,text,text,text,text,text,text,text,text,text,text,text),
 to authenticated;

create or replace function public.admin_record_own_order_attribution_touch(
 p_request_id uuid,p_order_id text,p_campaign_id uuid,p_channel text,p_source text,p_medium text,
 p_utm_source text,p_utm_medium text,p_utm_campaign text,p_utm_term text,p_utm_content text,
 p_landing_page_url text,p_evidence_reference text,p_reason text
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_record_own_order_attribution_touch($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14) $$;

revoke all on function public.admin_record_own_order_attribution_touch(uuid,text,uuid,text,text,text,text,text,text,text,text,text,text,text)
 from public,anon;
grant execute on function public.admin_record_own_order_attribution_touch(uuid,text,uuid,text,text,text,text,text,text,text,text,text,text,text)
 to authenticated;

comment on table own_business.order_attribution_touches is
'Append-only manual attribution observations for complete Own-only orders. No automatic checkout capture or first/last-touch model is implied.';
