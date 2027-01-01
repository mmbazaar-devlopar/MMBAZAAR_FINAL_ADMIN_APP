-- Own Business product launch readiness, campaign/product association and landing-page evidence.
-- This records readiness only. It never publishes, activates or spends against a campaign.

create table if not exists own_business.marketing_campaign_launch_products (
  id uuid primary key default gen_random_uuid(),
  campaign_id uuid not null references own_business.marketing_campaigns(id) on delete restrict,
  product_id text not null references public.products(id) on delete restrict,
  status text not null default 'blocked' check(status in ('blocked','ready')),
  checklist_snapshot jsonb not null default '{"checks":[]}'::jsonb
    check(jsonb_typeof(checklist_snapshot)='object'),
  version bigint not null default 1 check(version>0),
  checked_by uuid references auth.users(id) on delete restrict,
  checked_at timestamptz,
  created_by uuid not null references auth.users(id) on delete restrict,
  updated_by uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(campaign_id,product_id)
);
create index if not exists own_marketing_launch_products_campaign_idx
  on own_business.marketing_campaign_launch_products(campaign_id,created_at,id);
create index if not exists own_marketing_launch_products_product_idx
  on own_business.marketing_campaign_launch_products(product_id,status,updated_at desc);

create table if not exists own_business.marketing_campaign_launch_events (
  id uuid primary key default gen_random_uuid(),
  launch_product_id uuid not null references own_business.marketing_campaign_launch_products(id) on delete restrict,
  campaign_id uuid not null references own_business.marketing_campaigns(id) on delete restrict,
  product_id text not null references public.products(id) on delete restrict,
  event_type text not null check(event_type in ('linked','refreshed')),
  version bigint not null,
  reason text not null,
  actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
  before_state jsonb,
  after_state jsonb not null check(jsonb_typeof(after_state)='object'),
  created_at timestamptz not null default now()
);
create index if not exists own_marketing_launch_events_idx
  on own_business.marketing_campaign_launch_events(launch_product_id,created_at desc,id desc);

alter table own_business.marketing_campaign_launch_products enable row level security;
alter table own_business.marketing_campaign_launch_events enable row level security;
revoke all on own_business.marketing_campaign_launch_products,
  own_business.marketing_campaign_launch_events from public,anon,authenticated;

create or replace function private.prevent_own_marketing_launch_event_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  raise exception 'Product launch checklist events are append-only' using errcode='55000';
end $$;
drop trigger if exists own_marketing_launch_events_immutable on own_business.marketing_campaign_launch_events;
create trigger own_marketing_launch_events_immutable
  before update or delete on own_business.marketing_campaign_launch_events
  for each row execute function private.prevent_own_marketing_launch_event_mutation();

create or replace function private.admin_list_own_marketing_campaign_launch_products(p_campaign_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_items jsonb;
begin
  if not private.can_manage_orders() then raise exception 'Marketing management permission required' using errcode='42501'; end if;
  if not exists(select 1 from own_business.marketing_campaigns where id=p_campaign_id) then
    raise exception 'Marketing campaign not found' using errcode='P0002';
  end if;
  select coalesce(jsonb_agg(to_jsonb(q) order by q.product_title,q.product_id),'[]'::jsonb) into v_items
  from (
    select l.id,l.campaign_id,l.product_id,p.title as product_title,p.is_active as product_active,
      l.status,l.checklist_snapshot,l.version,l.checked_by,l.checked_at,l.created_by,l.updated_by,
      l.created_at,l.updated_at
    from own_business.marketing_campaign_launch_products l
    join public.products p on p.id=l.product_id
    where l.campaign_id=p_campaign_id and private.own_pim_product_allowed(l.product_id)
  ) q;
  return v_items;
end $$;

create or replace function private.admin_refresh_own_marketing_campaign_launch_checklist(
  p_launch_product_id uuid,p_expected_version bigint,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_link own_business.marketing_campaign_launch_products%rowtype;
  v_campaign own_business.marketing_campaigns%rowtype;
  v_product public.products%rowtype;
  v_template_id text;
  v_template_version integer;
  v_pim_percent numeric;
  v_product_active boolean;
  v_pim_complete boolean;
  v_media_ready boolean;
  v_creative_ready boolean;
  v_campaign_approved boolean;
  v_landing_ready boolean;
  v_checks jsonb;
  v_ready boolean;
  v_before jsonb;
  v_reason text:=btrim(coalesce(p_reason,''));
begin
  if not private.can_manage_orders() or not private.can_manage_products() then
    raise exception 'Marketing and product management permission required' using errcode='42501';
  end if;
  if p_launch_product_id is null or p_expected_version is null or length(v_reason) not between 4 and 500 then
    raise exception 'Checklist refresh requires a version and reason' using errcode='22023';
  end if;
  select * into v_link from own_business.marketing_campaign_launch_products
    where id=p_launch_product_id for update;
  if not found or not private.own_pim_product_allowed(v_link.product_id) then
    raise exception 'Own product launch record not found or permission denied' using errcode='42501';
  end if;
  if v_link.version<>p_expected_version then
    raise exception 'Launch checklist changed; reload before refreshing' using errcode='40001';
  end if;
  select * into v_campaign from own_business.marketing_campaigns where id=v_link.campaign_id for share;
  select * into v_product from public.products where id=v_link.product_id for share;
  if v_campaign.id is null or v_product.id is null then
    raise exception 'Campaign or Own product is unavailable' using errcode='P0002';
  end if;

  select t.id,t.version into v_template_id,v_template_version
  from public.own_product_attribute_templates t
  where t.category_id=v_product.category_id and t.is_active
  order by t.updated_at desc,t.id limit 1;
  if v_template_id is not null then
    select s.completeness_percent into v_pim_percent
    from public.own_product_pim_completeness_snapshots s
    where s.product_id=v_product.id and s.template_id=v_template_id
      and s.template_version=v_template_version
    order by s.evaluated_at desc,s.id desc limit 1;
  end if;

  v_product_active:=coalesce(v_product.is_active,false);
  v_pim_complete:=v_template_id is not null and v_pim_percent is not null and v_pim_percent>=100;

  select exists(
    select 1 from public.own_product_media m
    join public.own_product_media_assets a on a.media_id=m.id
    where m.product_id=v_product.id and m.is_active and a.archived_at is null
      and a.scan_status='clean' and m.usage_rights<>'unknown'
      and (m.rights_expires_at is null or m.rights_expires_at>=current_date)
      and (m.usage_rights='owned' or nullif(btrim(coalesce(m.rights_reference,'')),'') is not null)
  ) into v_media_ready;

  select exists(
    select 1
    from own_business.marketing_creative_assets ca
    join public.own_product_media_assets a on a.id::text=ca.media_asset_id
    join public.own_product_media m on m.id=a.media_id
    where ca.campaign_id=v_campaign.id and ca.status='approved'
      and a.product_id=v_product.id and a.archived_at is null and a.scan_status='clean'
      and m.is_active and m.media_type=ca.asset_type and m.source_name=ca.source_name
      and coalesce(m.source_url,'')=coalesce(ca.source_url,'')
      and m.usage_rights=ca.usage_rights
      and coalesce(m.rights_reference,'')=coalesce(ca.rights_reference,'')
      and m.rights_expires_at is not distinct from ca.rights_expires_at
      and a.file_name=ca.media_file_name_snapshot and a.mime_type=ca.media_mime_type_snapshot
      and a.byte_size=ca.media_byte_size_snapshot and a.sha256=ca.media_sha256_snapshot
      and m.usage_rights<>'unknown'
      and (m.rights_expires_at is null or m.rights_expires_at>=current_date)
      and (m.usage_rights='owned' or nullif(btrim(coalesce(m.rights_reference,'')),'') is not null)
      and ca.usage_rights<>'unknown'
      and (ca.rights_expires_at is null or ca.rights_expires_at>=current_date)
      and ca.permitted_channels <@ v_campaign.channels
  ) into v_creative_ready;

  v_campaign_approved:=v_campaign.status in ('approved','scheduled','completed');
  v_landing_ready:=v_campaign.landing_page_url ~* '^https://[^[:space:]]+$'
    and nullif(btrim(v_campaign.utm_source),'') is not null
    and nullif(btrim(v_campaign.utm_medium),'') is not null
    and nullif(btrim(v_campaign.utm_campaign),'') is not null;

  v_checks:=jsonb_build_array(
    jsonb_build_object('key','product_active','label','Own product is active','passed',v_product_active,
      'evidence',case when v_product_active then 'Product catalogue status is active.' else 'Activate the Own product before launch.' end),
    jsonb_build_object('key','pim_complete','label','PIM required attributes are complete','passed',v_pim_complete,
      'evidence',case when v_pim_complete then 'Active template v'||v_template_version||'; completeness '||v_pim_percent||'%.'
        else 'An active category template and a current 100% completeness snapshot are required.' end),
    jsonb_build_object('key','media_rights','label','Product media rights and private scan are ready','passed',v_media_ready,
      'evidence',case when v_media_ready then 'At least one active product media item has current rights and a clean private asset.'
        else 'Add active product media with declared, current rights and a clean private binary asset.' end),
    jsonb_build_object('key','creative_approved','label','Campaign creative is approved for this product','passed',v_creative_ready,
      'evidence',case when v_creative_ready then 'An approved, channel-compatible creative references a clean asset for this product.'
        else 'Attach and independently approve a channel-compatible creative that references this product media.' end),
    jsonb_build_object('key','campaign_approved','label','Campaign approval is complete','passed',v_campaign_approved,
      'evidence',case when v_campaign_approved then 'Campaign status is '||v_campaign.status||'.'
        else 'Campaign must be approved or scheduled before product launch readiness can pass.' end),
    jsonb_build_object('key','landing_page','label','Secure landing page and UTM reference are present','passed',v_landing_ready,
      'evidence',case when v_landing_ready then 'HTTPS landing page and UTM source, medium and campaign are recorded.'
        else 'Add an HTTPS landing page and UTM source, medium and campaign values.' end)
  );
  select not exists(
    select 1 from jsonb_array_elements(v_checks) item where coalesce((item->>'passed')::boolean,false)=false
  ) into v_ready;

  v_before:=to_jsonb(v_link);
  update own_business.marketing_campaign_launch_products set
    status=case when v_ready then 'ready' else 'blocked' end,
    checklist_snapshot=jsonb_build_object(
      'checks',v_checks,'evaluated_at',now(),'campaign_version',v_campaign.version,
      'product_id',v_product.id,'pim_template_id',v_template_id,
      'pim_template_version',v_template_version,'pim_completeness_percent',v_pim_percent,
      'landing_page_url',v_campaign.landing_page_url,
      'utm_source',v_campaign.utm_source,'utm_medium',v_campaign.utm_medium,'utm_campaign',v_campaign.utm_campaign
    ),
    checked_by=auth.uid(),checked_at=now(),updated_by=auth.uid(),updated_at=now(),version=version+1
  where id=v_link.id returning * into v_link;

  insert into own_business.marketing_campaign_launch_events(
    launch_product_id,campaign_id,product_id,event_type,version,reason,actor_id,before_state,after_state
  ) values(v_link.id,v_link.campaign_id,v_link.product_id,'refreshed',v_link.version,v_reason,
    auth.uid(),v_before,to_jsonb(v_link));
  return to_jsonb(v_link)||jsonb_build_object('product_title',v_product.title,'product_active',v_product.is_active);
end $$;

create or replace function private.admin_link_own_marketing_campaign_product(
  p_campaign_id uuid,p_product_id text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_campaign own_business.marketing_campaigns%rowtype;
  v_link own_business.marketing_campaign_launch_products%rowtype;
  v_reason text:=btrim(coalesce(p_reason,''));
begin
  if not private.can_manage_orders() or not private.can_manage_products() then
    raise exception 'Marketing and product management permission required' using errcode='42501';
  end if;
  if p_campaign_id is null or nullif(btrim(coalesce(p_product_id,'')),'') is null
    or length(v_reason) not between 4 and 500 then
    raise exception 'Campaign, product and link reason are required' using errcode='22023';
  end if;
  select * into v_campaign from own_business.marketing_campaigns where id=p_campaign_id for update;
  if not found or v_campaign.status in ('completed','cancelled') then
    raise exception 'Campaign is unavailable for product linking' using errcode='55000';
  end if;
  if not private.own_pim_product_allowed(p_product_id) then
    raise exception 'Only an Own Business product can be linked' using errcode='42501';
  end if;
  select * into v_link from own_business.marketing_campaign_launch_products
    where campaign_id=p_campaign_id and product_id=p_product_id for update;
  if found then
    return to_jsonb(v_link)||jsonb_build_object(
      'product_title',(select title from public.products where id=p_product_id),
      'product_active',(select is_active from public.products where id=p_product_id)
    );
  end if;
  insert into own_business.marketing_campaign_launch_products(
    campaign_id,product_id,created_by,updated_by
  ) values(p_campaign_id,p_product_id,auth.uid(),auth.uid())
  returning * into v_link;
  insert into own_business.marketing_campaign_launch_events(
    launch_product_id,campaign_id,product_id,event_type,version,reason,actor_id,before_state,after_state
  ) values(v_link.id,p_campaign_id,p_product_id,'linked',v_link.version,v_reason,auth.uid(),null,to_jsonb(v_link));
  return private.admin_refresh_own_marketing_campaign_launch_checklist(
    v_link.id,v_link.version,'Initial checklist evaluation: '||left(v_reason,450)
  );
end $$;

revoke all on function private.prevent_own_marketing_launch_event_mutation(),
  private.admin_list_own_marketing_campaign_launch_products(uuid),
  private.admin_refresh_own_marketing_campaign_launch_checklist(uuid,bigint,text),
  private.admin_link_own_marketing_campaign_product(uuid,text,text)
from public,anon,authenticated;
grant execute on function private.admin_list_own_marketing_campaign_launch_products(uuid),
  private.admin_refresh_own_marketing_campaign_launch_checklist(uuid,bigint,text),
  private.admin_link_own_marketing_campaign_product(uuid,text,text)
to authenticated;

create or replace function public.admin_list_own_marketing_campaign_launch_products(p_campaign_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_marketing_campaign_launch_products($1) $$;
create or replace function public.admin_refresh_own_marketing_campaign_launch_checklist(
 p_launch_product_id uuid,p_expected_version bigint,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_refresh_own_marketing_campaign_launch_checklist($1,$2,$3) $$;
create or replace function public.admin_link_own_marketing_campaign_product(
 p_campaign_id uuid,p_product_id text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_link_own_marketing_campaign_product($1,$2,$3) $$;

revoke all on function public.admin_list_own_marketing_campaign_launch_products(uuid),
  public.admin_refresh_own_marketing_campaign_launch_checklist(uuid,bigint,text),
  public.admin_link_own_marketing_campaign_product(uuid,text,text)
from public,anon;
grant execute on function public.admin_list_own_marketing_campaign_launch_products(uuid),
  public.admin_refresh_own_marketing_campaign_launch_checklist(uuid,bigint,text),
  public.admin_link_own_marketing_campaign_product(uuid,text,text)
to authenticated;

comment on table own_business.marketing_campaign_launch_products is
'Computed product launch readiness for a campaign. Ready is a checklist result only; it does not publish or activate the campaign.';
comment on table own_business.marketing_campaign_launch_events is
'Append-only evidence for campaign/product association and versioned launch-readiness snapshots.';
