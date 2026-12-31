-- Own Business customer CRM and support records; identity is derived from Own-only order history.
create or replace function private.own_customer_identity_key(
  p_user_id text,p_phone text,p_order_id text
) returns text language sql immutable
set search_path=pg_catalog,pg_temp
as $$
  select case
    when nullif(btrim(coalesce(p_user_id,'')),'') is not null then 'user:'||btrim(p_user_id)
    when nullif(regexp_replace(coalesce(p_phone,''),'[^0-9]','','g'),'') is not null
      then 'phone:'||regexp_replace(p_phone,'[^0-9]','','g')
    else 'order:'||p_order_id
  end
$$;
revoke all on function private.own_customer_identity_key(text,text,text) from public,anon,authenticated;

create or replace function private.own_customer_key_exists(p_customer_key text)
returns boolean language sql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
  select exists(
    select 1 from public.orders o
    where private.own_customer_identity_key(o.user_id::text,o.phone::text,o.id::text)=p_customer_key
      and jsonb_typeof(o.items)='array'
      and jsonb_array_length(o.items)>0
      and not exists(
        select 1 from jsonb_array_elements(o.items) item
        where jsonb_typeof(item)<>'object'
          or nullif(btrim(item->>'id'),'') is null
          or not exists(select 1 from public.products p where p.id=item->>'id' and p.supplier_id='own')
      )
  )
$$;
revoke all on function private.own_customer_key_exists(text) from public,anon,authenticated;

create table if not exists own_business.customer_profiles (
  customer_key text primary key,
  display_name text not null default '',
  email text not null default '',
  preferred_language text not null default 'bn' check (preferred_language in ('bn','en')),
  notes text not null default '',
  phone_verification_status text not null default 'unverified' check (phone_verification_status in ('unverified','pending','verified')),
  email_verification_status text not null default 'unverified' check (email_verification_status in ('unverified','pending','verified')),
  created_by uuid not null references auth.users(id),
  updated_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists own_business.customer_addresses (
  id uuid primary key default gen_random_uuid(),
  customer_key text not null references own_business.customer_profiles(customer_key) on delete restrict,
  label text not null default '',
  recipient_name text not null,
  phone text not null default '',
  address_line text not null,
  area text not null default '',
  city text not null default '',
  postal_code text not null default '',
  delivery_instruction text not null default '',
  is_default boolean not null default false,
  status text not null default 'active' check (status in ('active','archived')),
  created_by uuid not null references auth.users(id),
  updated_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create unique index if not exists own_customer_single_default_address_uidx
  on own_business.customer_addresses(customer_key) where is_default and status='active';
create index if not exists own_customer_addresses_key_idx
  on own_business.customer_addresses(customer_key,status,created_at desc);

create table if not exists own_business.customer_consent_events (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  customer_key text not null references own_business.customer_profiles(customer_key) on delete restrict,
  channel text not null check (channel in ('email','sms','whatsapp','push','phone')),
  granted boolean not null,
  consent_source text not null,
  evidence_reference text not null default '',
  actor_id uuid references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists own_customer_consent_latest_idx
  on own_business.customer_consent_events(customer_key,channel,created_at desc);

create table if not exists own_business.support_tickets (
  id uuid primary key default gen_random_uuid(),
  ticket_no text not null unique,
  customer_key text not null references own_business.customer_profiles(customer_key) on delete restrict,
  order_id text not null default '',
  category text not null,
  priority text not null default 'normal' check (priority in ('low','normal','high','urgent')),
  subject text not null,
  description text not null,
  status text not null default 'open'
    check (status in ('open','in_progress','waiting_customer','resolved','closed','rejected')),
  assigned_to uuid references auth.users(id),
  sla_target_at timestamptz,
  resolved_at timestamptz,
  created_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists own_support_tickets_customer_idx
  on own_business.support_tickets(customer_key,created_at desc);
create index if not exists own_support_tickets_queue_idx
  on own_business.support_tickets(status,priority,created_at desc);
create index if not exists own_support_tickets_sla_idx
  on own_business.support_tickets(sla_target_at,status);

create table if not exists own_business.support_ticket_events (
  id uuid primary key default gen_random_uuid(),
  ticket_id uuid not null references own_business.support_tickets(id) on delete restrict,
  event_type text not null check (event_type in ('created','status_changed','assigned','sla_changed','note_added','escalated')),
  previous_status text not null default '',
  new_status text not null default '',
  assigned_to uuid references auth.users(id),
  reason text not null default '',
  actor_id uuid references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists own_support_ticket_events_idx
  on own_business.support_ticket_events(ticket_id,created_at desc);

create table if not exists own_business.customer_crm_audit (
  id bigint generated always as identity primary key,
  customer_key text not null,
  entity_type text not null,
  entity_id text not null,
  action text not null,
  actor_id uuid references auth.users(id),
  details jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);
create index if not exists own_customer_crm_audit_key_idx
  on own_business.customer_crm_audit(customer_key,created_at desc);

alter table own_business.customer_profiles enable row level security;
alter table own_business.customer_addresses enable row level security;
alter table own_business.customer_consent_events enable row level security;
alter table own_business.support_tickets enable row level security;
alter table own_business.support_ticket_events enable row level security;
alter table own_business.customer_crm_audit enable row level security;
revoke all on own_business.customer_profiles,own_business.customer_addresses,
  own_business.customer_consent_events,own_business.support_tickets,
  own_business.support_ticket_events,own_business.customer_crm_audit
from public,anon,authenticated;

create or replace function private.prevent_own_customer_event_mutation()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin raise exception 'Customer consent and support events are append-only' using errcode='55000'; end;
$$;
revoke all on function private.prevent_own_customer_event_mutation() from public,anon,authenticated;
drop trigger if exists own_customer_consent_events_immutable on own_business.customer_consent_events;
create trigger own_customer_consent_events_immutable before update or delete
on own_business.customer_consent_events for each row execute function private.prevent_own_customer_event_mutation();
drop trigger if exists own_support_ticket_events_immutable on own_business.support_ticket_events;
create trigger own_support_ticket_events_immutable before update or delete
on own_business.support_ticket_events for each row execute function private.prevent_own_customer_event_mutation();

create or replace function private.admin_save_own_customer_profile(
  p_customer_key text,p_display_name text default '',p_email text default '',
  p_preferred_language text default 'bn',p_notes text default ''
) returns void
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if not private.own_customer_key_exists(p_customer_key) then raise exception 'Own customer identity not found' using errcode='P0002'; end if;
  if p_preferred_language not in ('bn','en') or length(p_display_name)>200 or length(p_email)>254 or length(p_notes)>4000 then
    raise exception 'Invalid customer profile values' using errcode='22023';
  end if;
  insert into own_business.customer_profiles(customer_key,display_name,email,preferred_language,notes,created_by,updated_by)
  values(p_customer_key,left(btrim(coalesce(p_display_name,'')),200),left(btrim(coalesce(p_email,'')),254),
    p_preferred_language,left(coalesce(p_notes,''),4000),auth.uid(),auth.uid())
  on conflict(customer_key) do update set display_name=excluded.display_name,email=excluded.email,
    preferred_language=excluded.preferred_language,notes=excluded.notes,updated_by=auth.uid(),updated_at=now();
  insert into own_business.customer_crm_audit(customer_key,entity_type,entity_id,action,actor_id)
  values(p_customer_key,'profile',p_customer_key,'saved',auth.uid());
end;
$$;

create or replace function private.admin_save_own_customer_address(
  p_address_id uuid,p_customer_key text,p_label text,p_recipient_name text,p_phone text,
  p_address_line text,p_area text default '',p_city text default '',p_postal_code text default '',
  p_delivery_instruction text default '',p_is_default boolean default false
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=coalesce(p_address_id,gen_random_uuid());
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if not private.own_customer_key_exists(p_customer_key) then raise exception 'Own customer identity not found' using errcode='P0002'; end if;
  if nullif(btrim(p_recipient_name),'') is null or nullif(btrim(p_address_line),'') is null
    or length(p_phone)>40 or length(p_address_line)>1000 or length(p_delivery_instruction)>1000 then
    raise exception 'Recipient and address are required' using errcode='22023';
  end if;
  insert into own_business.customer_profiles(customer_key,created_by,updated_by)
  values(p_customer_key,auth.uid(),auth.uid()) on conflict(customer_key) do nothing;
  if coalesce(p_is_default,false) then
    update own_business.customer_addresses set is_default=false,updated_by=auth.uid(),updated_at=now()
      where customer_key=p_customer_key and is_default and id<>v_id;
  end if;
  if p_address_id is null then
    insert into own_business.customer_addresses(id,customer_key,label,recipient_name,phone,address_line,area,city,postal_code,delivery_instruction,is_default,created_by,updated_by)
    values(v_id,p_customer_key,left(coalesce(p_label,''),80),left(btrim(p_recipient_name),200),left(coalesce(p_phone,''),40),
      btrim(p_address_line),left(coalesce(p_area,''),120),left(coalesce(p_city,''),120),left(coalesce(p_postal_code,''),20),
      left(coalesce(p_delivery_instruction,''),1000),coalesce(p_is_default,false),auth.uid(),auth.uid());
  else
    update own_business.customer_addresses set label=left(coalesce(p_label,''),80),
      recipient_name=left(btrim(p_recipient_name),200),phone=left(coalesce(p_phone,''),40),
      address_line=btrim(p_address_line),area=left(coalesce(p_area,''),120),city=left(coalesce(p_city,''),120),
      postal_code=left(coalesce(p_postal_code,''),20),delivery_instruction=left(coalesce(p_delivery_instruction,''),1000),
      is_default=coalesce(p_is_default,false),updated_by=auth.uid(),updated_at=now()
    where id=p_address_id and customer_key=p_customer_key and status='active';
    if not found then raise exception 'Customer address not found' using errcode='P0002'; end if;
  end if;
  insert into own_business.customer_crm_audit(customer_key,entity_type,entity_id,action,actor_id)
  values(p_customer_key,'address',v_id::text,case when p_address_id is null then 'created' else 'updated' end,auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_archive_own_customer_address(p_address_id uuid,p_reason text)
returns void language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_key text;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if length(btrim(coalesce(p_reason,'')))<4 then raise exception 'Archive reason is required' using errcode='22023'; end if;
  update own_business.customer_addresses set status='archived',is_default=false,updated_by=auth.uid(),updated_at=now()
  where id=p_address_id and status='active' returning customer_key into v_key;
  if not found then raise exception 'Active customer address not found' using errcode='P0002'; end if;
  insert into own_business.customer_crm_audit(customer_key,entity_type,entity_id,action,actor_id,details)
  values(v_key,'address',p_address_id::text,'archived',auth.uid(),jsonb_build_object('reason',left(p_reason,1000)));
end;
$$;

create or replace function private.admin_record_own_customer_consent(
  p_request_id uuid,p_customer_key text,p_channel text,p_granted boolean,
  p_source text,p_evidence_reference text default ''
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=gen_random_uuid(); v_existing own_business.customer_consent_events%rowtype;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if not private.own_customer_key_exists(p_customer_key) then raise exception 'Own customer identity not found' using errcode='P0002'; end if;
  if p_channel not in ('email','sms','whatsapp','push','phone') or nullif(btrim(p_source),'') is null
    or length(p_source)>120 or length(p_evidence_reference)>300 then raise exception 'Invalid consent record' using errcode='22023'; end if;
  insert into own_business.customer_profiles(customer_key,created_by,updated_by)
  values(p_customer_key,auth.uid(),auth.uid()) on conflict(customer_key) do nothing;
  insert into own_business.customer_consent_events(id,request_id,customer_key,channel,granted,consent_source,evidence_reference,actor_id)
  values(v_id,p_request_id,p_customer_key,p_channel,p_granted,left(btrim(p_source),120),left(coalesce(p_evidence_reference,''),300),auth.uid())
  on conflict(request_id) do nothing returning id into v_id;
  if v_id is null then
    select * into v_existing from own_business.customer_consent_events where request_id=p_request_id;
    if not found or v_existing.customer_key<>p_customer_key or v_existing.channel<>p_channel or v_existing.granted<>p_granted
      or v_existing.consent_source<>left(btrim(p_source),120) then raise exception 'Consent request ID reused with different data' using errcode='23505'; end if;
    return v_existing.id;
  end if;
  insert into own_business.customer_crm_audit(customer_key,entity_type,entity_id,action,actor_id,details)
  values(p_customer_key,'consent',v_id::text,case when p_granted then 'granted' else 'revoked' end,auth.uid(),
    jsonb_build_object('channel',p_channel,'source',p_source,'evidence_reference',p_evidence_reference));
  return v_id;
end;
$$;

create or replace function private.admin_create_own_support_ticket(
  p_customer_key text,p_category text,p_priority text,p_subject text,p_description text,
  p_order_id text default '',p_sla_target_at timestamptz default null
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=gen_random_uuid(); v_no text:='OWN-TKT-'||to_char(clock_timestamp() at time zone 'UTC','YYYYMMDD')||'-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,8));
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if not private.own_customer_key_exists(p_customer_key) then raise exception 'Own customer identity not found' using errcode='P0002'; end if;
  if p_priority not in ('low','normal','high','urgent') or nullif(btrim(p_category),'') is null
    or nullif(btrim(p_subject),'') is null or nullif(btrim(p_description),'') is null
    or length(p_subject)>200 or length(p_description)>4000 then raise exception 'Invalid support ticket values' using errcode='22023'; end if;
  if nullif(btrim(coalesce(p_order_id,'')),'') is not null and not exists(
    select 1 from public.orders o
    where o.id::text=p_order_id
      and private.own_customer_identity_key(o.user_id::text,o.phone::text,o.id::text)=p_customer_key
      and jsonb_typeof(o.items)='array' and jsonb_array_length(o.items)>0
      and not exists(select 1 from jsonb_array_elements(o.items) item
        where jsonb_typeof(item)<>'object' or nullif(btrim(item->>'id'),'') is null
        or not exists(select 1 from public.products p where p.id=item->>'id' and p.supplier_id='own'))
  ) then raise exception 'Linked order is not owned by this Own customer' using errcode='42501'; end if;
  insert into own_business.customer_profiles(customer_key,created_by,updated_by)
  values(p_customer_key,auth.uid(),auth.uid()) on conflict(customer_key) do nothing;
  insert into own_business.support_tickets(id,ticket_no,customer_key,order_id,category,priority,subject,description,sla_target_at,created_by)
  values(v_id,v_no,p_customer_key,left(coalesce(p_order_id,''),200),left(btrim(p_category),100),p_priority,
    btrim(p_subject),btrim(p_description),p_sla_target_at,auth.uid());
  insert into own_business.support_ticket_events(ticket_id,event_type,new_status,reason,actor_id)
  values(v_id,'created','open',btrim(p_subject),auth.uid());
  insert into own_business.customer_crm_audit(customer_key,entity_type,entity_id,action,actor_id)
  values(p_customer_key,'support_ticket',v_id::text,'created',auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_update_own_support_ticket(
  p_ticket_id uuid,p_new_status text,p_assigned_to uuid,p_sla_target_at timestamptz,p_reason text
) returns void
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_ticket own_business.support_tickets%rowtype; v_event text;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if p_new_status not in ('open','in_progress','waiting_customer','resolved','closed','rejected')
    or length(btrim(coalesce(p_reason,'')))<4 then raise exception 'Invalid ticket update' using errcode='22023'; end if;
  select * into v_ticket from own_business.support_tickets where id=p_ticket_id for update;
  if not found then raise exception 'Support ticket not found' using errcode='P0002'; end if;
  if v_ticket.status in ('closed','rejected') and p_new_status='open' then
    raise exception 'Closed ticket cannot be reopened through status update' using errcode='55000';
  end if;
  v_event:=case when v_ticket.status<>p_new_status then 'status_changed'
    when v_ticket.assigned_to is distinct from p_assigned_to then 'assigned'
    else 'sla_changed' end;
  update own_business.support_tickets set status=p_new_status,assigned_to=p_assigned_to,
    sla_target_at=p_sla_target_at,resolved_at=case when p_new_status='resolved' then now() else resolved_at end,
    updated_at=now() where id=p_ticket_id;
  insert into own_business.support_ticket_events(ticket_id,event_type,previous_status,new_status,assigned_to,reason,actor_id)
  values(p_ticket_id,v_event,v_ticket.status,p_new_status,p_assigned_to,left(p_reason,2000),auth.uid());
  insert into own_business.customer_crm_audit(customer_key,entity_type,entity_id,action,actor_id,details)
  values(v_ticket.customer_key,'support_ticket',p_ticket_id::text,v_event,auth.uid(),
    jsonb_build_object('previous_status',v_ticket.status,'new_status',p_new_status,'reason',left(p_reason,2000)));
end;
$$;

create or replace function private.admin_get_own_customer_profile(p_customer_key text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_profile jsonb;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if not private.own_customer_key_exists(p_customer_key) then raise exception 'Own customer identity not found' using errcode='P0002'; end if;
  select coalesce(to_jsonb(cp),jsonb_build_object('customer_key',p_customer_key,'display_name','','email','','preferred_language','bn','notes',''))
    into v_profile from (select 1) x left join own_business.customer_profiles cp on cp.customer_key=p_customer_key;
  return v_profile||jsonb_build_object(
    'addresses',coalesce((select jsonb_agg(to_jsonb(a) order by a.is_default desc,a.created_at desc)
      from own_business.customer_addresses a where a.customer_key=p_customer_key and a.status='active'),'[]'::jsonb),
    'consents',coalesce((select jsonb_agg(to_jsonb(x) order by x.channel) from (
      select distinct on(channel) channel,granted,consent_source,evidence_reference,created_at
      from own_business.customer_consent_events where customer_key=p_customer_key order by channel,created_at desc
    ) x),'[]'::jsonb),
    'tickets',coalesce((select jsonb_agg(jsonb_build_object('id',t.id,'ticket_no',t.ticket_no,'subject',t.subject,
      'category',t.category,'priority',t.priority,'status',t.status,'sla_target_at',t.sla_target_at,'created_at',t.created_at)
      order by t.created_at desc) from own_business.support_tickets t where t.customer_key=p_customer_key),'[]'::jsonb),
    'orders',coalesce((select jsonb_agg(jsonb_build_object('order_id',o.id,'status',to_jsonb(o)->>'status',
      'created_at',o.created_at,'phone',o.phone,'address',o.address) order by o.created_at desc)
      from public.orders o where private.own_customer_identity_key(o.user_id::text,o.phone::text,o.id::text)=p_customer_key
        and jsonb_typeof(o.items)='array' and jsonb_array_length(o.items)>0
        and not exists(select 1 from jsonb_array_elements(o.items) item
          where jsonb_typeof(item)<>'object' or nullif(btrim(item->>'id'),'') is null
          or not exists(select 1 from public.products p where p.id=item->>'id' and p.supplier_id='own'))
      ),'[]'::jsonb)
  );
end;
$$;

create or replace function private.admin_get_own_support_tickets(
  p_status text default 'all',p_query text default '',p_offset integer default 0,p_limit integer default 50
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if p_status not in ('all','open','in_progress','waiting_customer','resolved','closed','rejected')
    or p_offset<0 or p_limit not between 1 and 100 or length(p_query)>100 then
    raise exception 'Invalid support ticket query' using errcode='22023';
  end if;
  return jsonb_build_object(
    'items',coalesce((select jsonb_agg(to_jsonb(t) order by
      case t.priority when 'urgent' then 1 when 'high' then 2 when 'normal' then 3 else 4 end,t.created_at desc)
      from (select * from own_business.support_tickets x
        where (p_status='all' or x.status=p_status)
          and (p_query='' or x.ticket_no ilike '%'||p_query||'%' or x.subject ilike '%'||p_query||'%'
            or x.customer_key ilike '%'||p_query||'%')
        order by x.created_at desc offset p_offset limit p_limit) t),'[]'::jsonb),
    'total_count',(select count(*) from own_business.support_tickets x
      where (p_status='all' or x.status=p_status)
        and (p_query='' or x.ticket_no ilike '%'||p_query||'%' or x.subject ilike '%'||p_query||'%'
          or x.customer_key ilike '%'||p_query||'%'))
  );
end;
$$;

create or replace function private.admin_get_own_support_ticket_detail(p_ticket_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  select to_jsonb(t)||jsonb_build_object('events',coalesce((select jsonb_agg(to_jsonb(e) order by e.created_at desc)
    from own_business.support_ticket_events e where e.ticket_id=t.id),'[]'::jsonb))
    into v_result from own_business.support_tickets t where t.id=p_ticket_id;
  if v_result is null then raise exception 'Support ticket not found' using errcode='P0002'; end if;
  return v_result;
end;
$$;

revoke all on function private.admin_save_own_customer_profile(text,text,text,text,text),
  private.admin_save_own_customer_address(uuid,text,text,text,text,text,text,text,text,text,boolean),
  private.admin_archive_own_customer_address(uuid,text),
  private.admin_record_own_customer_consent(uuid,text,text,boolean,text,text),
  private.admin_create_own_support_ticket(text,text,text,text,text,text,timestamptz),
  private.admin_update_own_support_ticket(uuid,text,uuid,timestamptz,text),
  private.admin_get_own_customer_profile(text),
  private.admin_get_own_support_tickets(text,text,integer,integer),
  private.admin_get_own_support_ticket_detail(uuid)
from public,anon,authenticated;
grant execute on function private.admin_save_own_customer_profile(text,text,text,text,text),
  private.admin_save_own_customer_address(uuid,text,text,text,text,text,text,text,text,text,boolean),
  private.admin_archive_own_customer_address(uuid,text),
  private.admin_record_own_customer_consent(uuid,text,text,boolean,text,text),
  private.admin_create_own_support_ticket(text,text,text,text,text,text,timestamptz),
  private.admin_update_own_support_ticket(uuid,text,uuid,timestamptz,text),
  private.admin_get_own_customer_profile(text),
  private.admin_get_own_support_tickets(text,text,integer,integer),
  private.admin_get_own_support_ticket_detail(uuid)
to authenticated;

create or replace function public.admin_save_own_customer_profile(p_customer_key text,p_display_name text default '',p_email text default '',p_preferred_language text default 'bn',p_notes text default '')
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_save_own_customer_profile($1,$2,$3,$4,$5) $$;
create or replace function public.admin_save_own_customer_address(
 p_address_id uuid,p_customer_key text,p_label text,p_recipient_name text,p_phone text,p_address_line text,
 p_area text default '',p_city text default '',p_postal_code text default '',p_delivery_instruction text default '',p_is_default boolean default false
) returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_save_own_customer_address($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11) $$;
create or replace function public.admin_archive_own_customer_address(p_address_id uuid,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_archive_own_customer_address($1,$2) $$;
create or replace function public.admin_record_own_customer_consent(p_request_id uuid,p_customer_key text,p_channel text,p_granted boolean,p_source text,p_evidence_reference text default '')
returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_record_own_customer_consent($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_create_own_support_ticket(p_customer_key text,p_category text,p_priority text,p_subject text,p_description text,p_order_id text default '',p_sla_target_at timestamptz default null)
returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_own_support_ticket($1,$2,$3,$4,$5,$6,$7) $$;
create or replace function public.admin_update_own_support_ticket(p_ticket_id uuid,p_new_status text,p_assigned_to uuid,p_sla_target_at timestamptz,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_update_own_support_ticket($1,$2,$3,$4,$5) $$;
create or replace function public.admin_get_own_customer_profile(p_customer_key text)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_customer_profile($1) $$;
create or replace function public.admin_get_own_support_tickets(p_status text default 'all',p_query text default '',p_offset integer default 0,p_limit integer default 50)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_support_tickets($1,$2,$3,$4) $$;
create or replace function public.admin_get_own_support_ticket_detail(p_ticket_id uuid)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_support_ticket_detail($1) $$;

revoke all on function public.admin_save_own_customer_profile(text,text,text,text,text),
  public.admin_save_own_customer_address(uuid,text,text,text,text,text,text,text,text,text,boolean),
  public.admin_archive_own_customer_address(uuid,text),
  public.admin_record_own_customer_consent(uuid,text,text,boolean,text,text),
  public.admin_create_own_support_ticket(text,text,text,text,text,text,timestamptz),
  public.admin_update_own_support_ticket(uuid,text,uuid,timestamptz,text),
  public.admin_get_own_customer_profile(text),
  public.admin_get_own_support_tickets(text,text,integer,integer),
  public.admin_get_own_support_ticket_detail(uuid)
from public,anon;
grant execute on function public.admin_save_own_customer_profile(text,text,text,text,text),
  public.admin_save_own_customer_address(uuid,text,text,text,text,text,text,text,text,text,boolean),
  public.admin_archive_own_customer_address(uuid,text),
  public.admin_record_own_customer_consent(uuid,text,text,boolean,text,text),
  public.admin_create_own_support_ticket(text,text,text,text,text,text,timestamptz),
  public.admin_update_own_support_ticket(uuid,text,uuid,timestamptz,text),
  public.admin_get_own_customer_profile(text),
  public.admin_get_own_support_tickets(text,text,integer,integer),
  public.admin_get_own_support_ticket_detail(uuid)
to authenticated;

comment on table own_business.customer_profiles is 'Own-only CRM profile extension; base identity remains derived from fully Own-owned order history.';
comment on table own_business.customer_consent_events is 'Append-only explicit communication consent and revocation events; no implied consent.';
comment on table own_business.support_tickets is 'Own Business customer support queue; SLA targets are explicit, never inferred from an undocumented policy.';
