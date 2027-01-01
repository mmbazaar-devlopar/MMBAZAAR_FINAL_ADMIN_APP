-- Own Business creative assets reuse clean, private PIM media assets.
-- This workflow records campaign usage rights and approval; it does not upload files.
create table if not exists own_business.marketing_creative_assets (
 id uuid primary key default gen_random_uuid(),
 campaign_id uuid not null references own_business.marketing_campaigns(id) on delete restrict,
 asset_type text not null check(asset_type in ('copy','image','video','document')),
 title text not null check(length(btrim(title)) between 3 and 160),
 content_text text not null default '' check(length(content_text)<=8000),
 media_asset_id text references public.own_product_media_assets(id) on delete restrict,
 media_file_name_snapshot text not null default '',
 media_mime_type_snapshot text not null default '',
 media_byte_size_snapshot bigint not null default 0 check(media_byte_size_snapshot>=0),
 media_sha256_snapshot text not null default '',
 source_name text not null check(length(btrim(source_name)) between 1 and 120),
 source_url text not null default '' check(length(source_url)<=2048 and (source_url='' or source_url ~* '^https?://')),
 usage_rights text not null check(usage_rights in ('owned','licensed','permission_granted','public_domain','unknown')),
 rights_reference text,
 rights_expires_at date,
 permitted_channels text[] not null check(cardinality(permitted_channels) between 1 and 5
   and permitted_channels <@ array['website','app','social','messaging','offline']::text[]),
 alt_text text not null default '' check(length(alt_text)<=300),
 status text not null default 'draft' check(status in ('draft','in_review','approved','rejected','archived')),
 version bigint not null default 1 check(version>0),
 created_by uuid not null references auth.users(id) on delete restrict,
 updated_by uuid not null references auth.users(id) on delete restrict,
 approved_by uuid references auth.users(id) on delete restrict,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 approved_at timestamptz,
 submitted_by uuid references auth.users(id) on delete restrict,
 submitted_at timestamptz,
 check((status='in_review' and submitted_by is not null and submitted_at is not null) or status<>'in_review'),
 check((asset_type='copy' and media_asset_id is null and length(btrim(content_text)) between 20 and 8000)
   or (asset_type in ('image','video','document') and media_asset_id is not null and content_text='')),
 check(usage_rights in ('owned','unknown') or nullif(btrim(coalesce(rights_reference,'')),'') is not null)
);
create index if not exists own_marketing_creatives_campaign_idx
 on own_business.marketing_creative_assets(campaign_id,status,created_at desc,id);
create index if not exists own_marketing_creatives_media_idx
 on own_business.marketing_creative_assets(media_asset_id) where media_asset_id is not null;
alter table own_business.marketing_creative_assets enable row level security;
revoke all on own_business.marketing_creative_assets from public,anon,authenticated;

create table if not exists own_business.marketing_creative_events (
 id uuid primary key default gen_random_uuid(),
 creative_id uuid not null references own_business.marketing_creative_assets(id) on delete restrict,
 event_type text not null check(event_type in ('created','updated','submitted','approved','rejected','archived','restored')),
 actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
 from_status text,
 to_status text not null,
 version bigint not null,
 reason text not null,
 before_state jsonb not null default '{}'::jsonb check(jsonb_typeof(before_state)='object'),
 after_state jsonb not null default '{}'::jsonb check(jsonb_typeof(after_state)='object'),
 created_at timestamptz not null default now()
);
alter table own_business.marketing_creative_events enable row level security;
revoke all on own_business.marketing_creative_events from public,anon,authenticated;
drop trigger if exists own_marketing_creative_events_immutable on own_business.marketing_creative_events;
create trigger own_marketing_creative_events_immutable before update or delete
 on own_business.marketing_creative_events for each row
 execute function private.prevent_own_customer_event_mutation();

create table if not exists own_business.marketing_creative_requests (
 request_id uuid primary key,
 request_fingerprint text not null check(length(request_fingerprint)=32),
 creative_id uuid not null references own_business.marketing_creative_assets(id) on delete restrict,
 created_at timestamptz not null default now()
);
alter table own_business.marketing_creative_requests enable row level security;
revoke all on own_business.marketing_creative_requests from public,anon,authenticated;
drop trigger if exists own_marketing_creative_requests_immutable on own_business.marketing_creative_requests;
create trigger own_marketing_creative_requests_immutable before update or delete
 on own_business.marketing_creative_requests for each row
 execute function private.prevent_own_customer_event_mutation();

create or replace function private.admin_save_own_marketing_creative(
 p_request_id uuid,p_creative_id uuid,p_expected_version bigint,p_campaign_id uuid,
 p_asset_type text,p_title text,p_content_text text,p_media_asset_id text,p_source_name text,
 p_usage_rights text,p_rights_reference text,p_rights_expires_at date,p_permitted_channels text[],
 p_alt_text text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_row own_business.marketing_creative_assets%rowtype;
 v_campaign own_business.marketing_campaigns%rowtype;
 v_media_asset public.own_product_media_assets%rowtype;
 v_media public.own_product_media%rowtype;
 v_id uuid:=coalesce(p_creative_id,gen_random_uuid());
 v_channels text[]:=coalesce(p_permitted_channels,'{}'::text[]);
 v_source_name text;
 v_source_url text:='';
 v_usage_rights text;
 v_rights_reference text;
 v_rights_expires_at date;
 v_alt_text text;
 v_media_file_name text:='';
 v_media_mime_type text:='';
 v_media_byte_size bigint:=0;
 v_media_sha256 text:='';
 v_fingerprint text;
 v_existing own_business.marketing_creative_requests%rowtype;
 v_previous_status text;
 v_version bigint;
 v_before jsonb:='{}'::jsonb;
 v_after jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Own marketing creative permission required' using errcode='42501'; end if;
 if p_request_id is null or (p_creative_id is not null and p_expected_version is null)
   or p_campaign_id is null or p_asset_type not in ('copy','image','video','document')
   or length(btrim(coalesce(p_title,''))) not between 3 and 160
   or length(coalesce(p_content_text,''))>8000
   or cardinality(v_channels) not between 1 and 5
   or cardinality(v_channels)<>(select count(distinct channel.value) from unnest(v_channels) as channel(value))
   or not (v_channels <@ array['website','app','social','messaging','offline']::text[])
   or length(coalesce(p_alt_text,''))>300
   or length(btrim(coalesce(p_reason,''))) not between 4 and 500 then
   raise exception 'Creative asset fields are invalid' using errcode='22023';
 end if;
 select * into v_campaign from own_business.marketing_campaigns where id=p_campaign_id for update;
 if not found or v_campaign.status in ('completed','cancelled') then
   raise exception 'Active campaign required for creative asset' using errcode='23514';
 end if;
 if not (v_channels <@ v_campaign.channels) then
   raise exception 'Creative usage channels exceed campaign channels' using errcode='22023';
 end if;
 if p_asset_type='copy' then
   if p_media_asset_id is not null or length(btrim(coalesce(p_content_text,''))) not between 20 and 8000
     or p_usage_rights not in ('owned','licensed','permission_granted','public_domain','unknown')
     or length(btrim(coalesce(p_source_name,''))) not between 1 and 120
     or (p_usage_rights not in ('owned','unknown') and nullif(btrim(coalesce(p_rights_reference,'')),'') is null) then
     raise exception 'Copy content requires source and rights metadata' using errcode='22023';
   end if;
   v_source_name:=btrim(p_source_name);
   v_usage_rights:=p_usage_rights;
   v_rights_reference:=nullif(btrim(coalesce(p_rights_reference,'')),'');
   v_rights_expires_at:=p_rights_expires_at;
   v_alt_text:=btrim(coalesce(p_alt_text,''));
 else
   if p_media_asset_id is null or btrim(coalesce(p_content_text,''))<>'' then
     raise exception 'Image, video and document assets must reference an existing PIM media asset' using errcode='22023';
   end if;
   if not private.can_manage_products() then
     raise exception 'Product media access permission required' using errcode='42501';
   end if;
   select * into v_media_asset from public.own_product_media_assets a
     where a.id=p_media_asset_id and a.scan_status='clean' and a.archived_at is null for share;
   if not found or not private.own_pim_product_allowed(v_media_asset.product_id) then
     raise exception 'Clean Own PIM media asset not found or access denied' using errcode='42501';
   end if;
   select * into v_media from public.own_product_media m
     where m.id=v_media_asset.media_id and m.product_id=v_media_asset.product_id and m.is_active for share;
   if not found or v_media.media_type<>p_asset_type then
     raise exception 'PIM media type does not match the creative asset type' using errcode='22023';
   end if;
   v_media_file_name:=v_media_asset.file_name;
   v_media_mime_type:=v_media_asset.mime_type;
   v_media_byte_size:=v_media_asset.byte_size;
   v_media_sha256:=v_media_asset.sha256;
   v_source_name:=v_media.source_name;
   v_source_url:=v_media.source_url;
   v_usage_rights:=v_media.usage_rights;
   v_rights_reference:=v_media.rights_reference;
   v_rights_expires_at:=v_media.rights_expires_at;
   v_alt_text:=coalesce(nullif(btrim(p_alt_text),''),v_media.alt_text);
   if p_asset_type='image' and nullif(btrim(v_alt_text),'') is null then
     raise exception 'Image creative requires alternative text' using errcode='22023';
   end if;
 end if;
 v_fingerprint:=md5(jsonb_build_object(
   'creative_id',p_creative_id,'expected_version',p_expected_version,'campaign_id',p_campaign_id,
   'asset_type',p_asset_type,'title',btrim(p_title),'content_text',coalesce(p_content_text,''),
   'media_asset_id',p_media_asset_id,'media_file_name',v_media_file_name,'media_mime_type',v_media_mime_type,
   'media_byte_size',v_media_byte_size,'media_sha256',v_media_sha256,
   'source_name',v_source_name,'usage_rights',v_usage_rights,
   'rights_reference',v_rights_reference,'rights_expires_at',v_rights_expires_at,
   'permitted_channels',v_channels,'alt_text',v_alt_text,'reason',btrim(p_reason),'actor',auth.uid())::text);
 perform pg_advisory_xact_lock(hashtextextended('own:marketing-creative-save:'||p_request_id::text,0));
 select * into v_existing from own_business.marketing_creative_requests where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Creative request ID reused with different content' using errcode='23505';
   end if;
   select * into v_row from own_business.marketing_creative_assets where id=v_existing.creative_id;
   return jsonb_build_object('id',v_row.id,'version',v_row.version,'status',v_row.status);
 end if;
 if p_creative_id is null then
   if p_expected_version is not null then raise exception 'New creative cannot have an expected version' using errcode='22023'; end if;
   insert into own_business.marketing_creative_assets(
     id,campaign_id,asset_type,title,content_text,media_asset_id,media_file_name_snapshot,
     media_mime_type_snapshot,media_byte_size_snapshot,media_sha256_snapshot,source_name,source_url,
     usage_rights,rights_reference,rights_expires_at,permitted_channels,alt_text,
     status,version,created_by,updated_by
   ) values(
     v_id,p_campaign_id,p_asset_type,btrim(p_title),coalesce(p_content_text,''),p_media_asset_id,
     v_media_file_name,v_media_mime_type,v_media_byte_size,v_media_sha256,
     v_source_name,v_source_url,v_usage_rights,v_rights_reference,v_rights_expires_at,v_channels,
     v_alt_text,'draft',1,auth.uid(),auth.uid()
   );
   v_version:=1;
 else
   select * into v_row from own_business.marketing_creative_assets where id=p_creative_id for update;
   if not found or v_row.version<>p_expected_version or v_row.campaign_id<>p_campaign_id
     or v_row.status not in ('draft','rejected') then
     raise exception 'Creative asset is stale, moved or locked after submission' using errcode='40001';
   end if;
   v_previous_status:=v_row.status;
   v_before:=to_jsonb(v_row);
   v_version:=v_row.version+1;
   update own_business.marketing_creative_assets set
     asset_type=p_asset_type,title=btrim(p_title),content_text=coalesce(p_content_text,''),
     media_asset_id=p_media_asset_id,media_file_name_snapshot=v_media_file_name,
     media_mime_type_snapshot=v_media_mime_type,media_byte_size_snapshot=v_media_byte_size,
     media_sha256_snapshot=v_media_sha256,source_name=v_source_name,source_url=v_source_url,
     usage_rights=v_usage_rights,rights_reference=v_rights_reference,
     rights_expires_at=v_rights_expires_at,permitted_channels=v_channels,alt_text=v_alt_text,
     status='draft',version=v_version,submitted_by=null,submitted_at=null,
     updated_by=auth.uid(),updated_at=now()
   where id=p_creative_id;
 end if;
 select * into v_row from own_business.marketing_creative_assets where id=v_id;
 v_after:=to_jsonb(v_row);
 insert into own_business.marketing_creative_events(
   creative_id,event_type,actor_id,from_status,to_status,version,reason,before_state,after_state
 ) values(v_id,case when p_creative_id is null then 'created' else 'updated' end,auth.uid(),
   v_previous_status,'draft',v_version,btrim(p_reason),v_before,v_after);
 insert into own_business.marketing_creative_requests(request_id,request_fingerprint,creative_id)
 values(p_request_id,v_fingerprint,v_id);
 return jsonb_build_object('id',v_id,'version',v_version,'status','draft');
end $$;

create or replace function private.admin_transition_own_marketing_creative(
 p_creative_id uuid,p_expected_version bigint,p_action text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_row own_business.marketing_creative_assets%rowtype;v_action text:=lower(btrim(coalesce(p_action,'')));
 v_next text;v_event text;v_before jsonb;v_after jsonb;
 v_media public.own_product_media_assets%rowtype;v_pim_media public.own_product_media%rowtype;
 v_campaign own_business.marketing_campaigns%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Own marketing creative permission required' using errcode='42501'; end if;
 if p_creative_id is null or p_expected_version is null
   or length(btrim(coalesce(p_reason,''))) not between 4 and 500 then
   raise exception 'Creative transition details are invalid' using errcode='22023';
 end if;
 select * into v_row from own_business.marketing_creative_assets where id=p_creative_id for update;
 if not found or v_row.version<>p_expected_version then raise exception 'Creative asset version is stale' using errcode='40001'; end if;
 v_before:=to_jsonb(v_row);
 select * into v_campaign from own_business.marketing_campaigns where id=v_row.campaign_id for share;
 case v_action
  when 'submit' then
   if v_row.status not in ('draft','rejected') then raise exception 'Only draft or rejected creative can be submitted' using errcode='23514'; end if;
   if v_campaign.status in ('completed','cancelled') then raise exception 'Campaign is no longer active for creative submission' using errcode='23514'; end if;
   v_next:='in_review';v_event:='submitted';
  when 'approve' then
   if v_campaign.status in ('completed','cancelled') then raise exception 'Campaign is no longer active for creative approval' using errcode='23514'; end if;
   if not private.can_manage_products() or v_row.status<>'in_review'
     or v_row.updated_by=auth.uid() or v_row.created_by=auth.uid() or v_row.submitted_by=auth.uid() then
     raise exception 'Independent product/media reviewer is required' using errcode='42501';
   end if;
   if v_row.usage_rights='unknown' or (v_row.rights_expires_at is not null and v_row.rights_expires_at<current_date) then
     raise exception 'Creative usage rights are unknown or expired' using errcode='23514';
   end if;
   if v_row.media_asset_id is not null then
     select * into v_media from public.own_product_media_assets a
       where a.id=v_row.media_asset_id and a.scan_status='clean' and a.archived_at is null for share;
     if not found or not private.own_pim_product_allowed(v_media.product_id) then
       raise exception 'Creative media is no longer clean and accessible' using errcode='42501';
     end if;
     select * into v_pim_media from public.own_product_media m
       where m.id=v_media.media_id and m.product_id=v_media.product_id and m.is_active for share;
     if not found or not private.own_pim_product_allowed(v_media.product_id) then
       raise exception 'PIM media record is no longer active or accessible' using errcode='42501';
     end if;
     if v_media.file_name<>v_row.media_file_name_snapshot
       or v_media.mime_type<>v_row.media_mime_type_snapshot
       or v_media.byte_size<>v_row.media_byte_size_snapshot
       or v_media.sha256<>v_row.media_sha256_snapshot
       or v_pim_media.media_type<>v_row.asset_type
       or v_pim_media.source_name<>v_row.source_name
       or coalesce(v_pim_media.source_url,'')<>coalesce(v_row.source_url,'')
       or v_pim_media.usage_rights<>v_row.usage_rights
       or coalesce(v_pim_media.rights_reference,'')<>coalesce(v_row.rights_reference,'')
       or v_pim_media.rights_expires_at is distinct from v_row.rights_expires_at then
       raise exception 'PIM rights metadata changed; refresh the creative rights snapshot' using errcode='40001';
     end if;
   end if;
   v_next:='approved';v_event:='approved';
  when 'reject' then
   if not private.can_manage_products() or v_row.status<>'in_review'
     or v_row.updated_by=auth.uid() or v_row.created_by=auth.uid() or v_row.submitted_by=auth.uid() then
     raise exception 'Independent product/media reviewer is required' using errcode='42501';
   end if;
   v_next:='rejected';v_event:='rejected';
  when 'archive' then
   if v_row.status not in ('draft','rejected','approved') then raise exception 'Creative cannot be archived in this state' using errcode='23514'; end if;
   v_next:='archived';v_event:='archived';
  when 'restore' then
   if v_row.status<>'archived' then raise exception 'Only archived creative can be restored' using errcode='23514'; end if;
   v_next:='draft';v_event:='restored';
  else raise exception 'Unknown creative action' using errcode='22023';
 end case;
 update own_business.marketing_creative_assets set status=v_next,version=version+1,
   updated_by=auth.uid(),updated_at=now(),
   submitted_by=case when v_action='submit' then auth.uid() when v_action='restore' then null else submitted_by end,
   submitted_at=case when v_action='submit' then now() when v_action='restore' then null else submitted_at end,
   approved_by=case when v_action='approve' then auth.uid() when v_action='restore' then null else approved_by end,
   approved_at=case when v_action='approve' then now() when v_action='restore' then null else approved_at end
 where id=p_creative_id;
 select to_jsonb(a) into v_after from own_business.marketing_creative_assets a where a.id=p_creative_id;
 insert into own_business.marketing_creative_events(
   creative_id,event_type,actor_id,from_status,to_status,version,reason,before_state,after_state
 ) values(p_creative_id,v_event,auth.uid(),v_row.status,v_next,v_row.version+1,btrim(p_reason),v_before,v_after);
 return jsonb_build_object('id',p_creative_id,'status',v_next,'version',v_row.version+1);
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
   'event_history_truncated',(select count(*)>30 from own_business.marketing_campaign_events e where e.campaign_id=c.id),
   'creatives',coalesce((select jsonb_agg(jsonb_build_object(
     'id',a.id,'campaign_id',a.campaign_id,'asset_type',a.asset_type,'title',a.title,
     'content_text',a.content_text,'media_asset_id',a.media_asset_id,'source_name',a.source_name,
     'source_url',a.source_url,'usage_rights',a.usage_rights,'rights_reference',a.rights_reference,
     'rights_expires_at',a.rights_expires_at,'permitted_channels',to_jsonb(a.permitted_channels),
     'alt_text',a.alt_text,'status',a.status,'version',a.version,'created_by',a.created_by,
     'updated_by',a.updated_by,'approved_by',a.approved_by,'submitted_by',a.submitted_by,
     'submitted_at',a.submitted_at,'created_at',a.created_at,
     'updated_at',a.updated_at,'approved_at',a.approved_at,
     'media_file_name',a.media_file_name_snapshot,'media_mime_type',a.media_mime_type_snapshot,
     'media_byte_size',a.media_byte_size_snapshot,'media_sha256',a.media_sha256_snapshot,
     'media_scan_status',ma.scan_status,'media_product_id',ma.product_id,
     'media_active',pm.is_active,
     'media_rights_current',(a.media_asset_id is null or (ma.scan_status='clean' and ma.archived_at is null
       and ma.file_name=a.media_file_name_snapshot and ma.mime_type=a.media_mime_type_snapshot
       and ma.byte_size=a.media_byte_size_snapshot and ma.sha256=a.media_sha256_snapshot
       and pm.is_active and pm.media_type=a.asset_type and pm.source_name=a.source_name
       and coalesce(pm.source_url,'')=coalesce(a.source_url,'') and pm.usage_rights=a.usage_rights
       and coalesce(pm.rights_reference,'')=coalesce(a.rights_reference,'')
       and pm.rights_expires_at is not distinct from a.rights_expires_at)),
     'rights_valid',(a.usage_rights<>'unknown' and (a.rights_expires_at is null or a.rights_expires_at>=current_date)
       and (a.media_asset_id is null or (ma.scan_status='clean' and ma.archived_at is null
         and ma.file_name=a.media_file_name_snapshot and ma.mime_type=a.media_mime_type_snapshot
         and ma.byte_size=a.media_byte_size_snapshot and ma.sha256=a.media_sha256_snapshot
         and pm.is_active and pm.media_type=a.asset_type and pm.source_name=a.source_name
         and coalesce(pm.source_url,'')=coalesce(a.source_url,'') and pm.usage_rights=a.usage_rights
         and coalesce(pm.rights_reference,'')=coalesce(a.rights_reference,'')
         and pm.rights_expires_at is not distinct from a.rights_expires_at))),
     'events',coalesce((select jsonb_agg(jsonb_build_object(
       'event_type',e.event_type,'from_status',e.from_status,'to_status',e.to_status,
       'version',e.version,'reason',e.reason,'actor_id',e.actor_id,'created_at',e.created_at,
       'before_state',e.before_state,'after_state',e.after_state)
       order by e.created_at desc,e.id desc)
       from (select e.* from own_business.marketing_creative_events e where e.creative_id=a.id
         order by e.created_at desc,e.id desc limit 20) e),'[]'::jsonb),
     'event_total_count',(select count(*)::integer from own_business.marketing_creative_events e where e.creative_id=a.id),
     'event_history_truncated',(select count(*)>20 from own_business.marketing_creative_events e where e.creative_id=a.id)
   ) order by a.created_at desc,a.id)
   from own_business.marketing_creative_assets a
   left join public.own_product_media_assets ma on ma.id=a.media_asset_id
   left join public.own_product_media pm on pm.id=ma.media_id and pm.product_id=ma.product_id
   where a.campaign_id=c.id
 ),'[]'::jsonb)
 ) into v_result
 from own_business.marketing_campaigns c
 where c.id=p_campaign_id;
 if v_result is null then raise exception 'Campaign not found' using errcode='P0002'; end if;
 return v_result;
end $$;

revoke all on function private.admin_save_own_marketing_creative(uuid,uuid,bigint,uuid,text,text,text,text,text,text,text,date,text[],text,text),
 private.admin_transition_own_marketing_creative(uuid,bigint,text,text)
 from public,anon,authenticated;
grant execute on function private.admin_save_own_marketing_creative(uuid,uuid,bigint,uuid,text,text,text,text,text,text,text,date,text[],text,text),
 private.admin_transition_own_marketing_creative(uuid,bigint,text,text)
 to authenticated;

create or replace function public.admin_save_own_marketing_creative(
 p_request_id uuid,p_creative_id uuid,p_expected_version bigint,p_campaign_id uuid,
 p_asset_type text,p_title text,p_content_text text,p_media_asset_id text,p_source_name text,
 p_usage_rights text,p_rights_reference text,p_rights_expires_at date,p_permitted_channels text[],
 p_alt_text text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_save_own_marketing_creative($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14,$15) $$;
create or replace function public.admin_transition_own_marketing_creative(
 p_creative_id uuid,p_expected_version bigint,p_action text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_transition_own_marketing_creative($1,$2,$3,$4) $$;

revoke all on function public.admin_save_own_marketing_creative(uuid,uuid,bigint,uuid,text,text,text,text,text,text,text,date,text[],text,text),
 public.admin_transition_own_marketing_creative(uuid,bigint,text,text)
 from public,anon;
grant execute on function public.admin_save_own_marketing_creative(uuid,uuid,bigint,uuid,text,text,text,text,text,text,text,date,text[],text,text),
 public.admin_transition_own_marketing_creative(uuid,bigint,text,text)
 to authenticated;

comment on table own_business.marketing_creative_assets is
'Own campaign creative copy and references to clean private PIM media. Rights are snapshotted and independently reviewed; this table does not upload or expose files.';
