-- Audited Own customer identity merge with explicit conflict checks and alias-aware projections.
alter table own_business.customer_profiles
  add column if not exists merged_into text references own_business.customer_profiles(customer_key) on delete restrict;

create table if not exists own_business.customer_identity_aliases (
  source_customer_key text primary key references own_business.customer_profiles(customer_key) on delete restrict,
  canonical_customer_key text not null references own_business.customer_profiles(customer_key) on delete restrict,
  merged_by uuid not null references auth.users(id),
  merge_reason text not null,
  created_at timestamptz not null default now(),
  check (source_customer_key<>canonical_customer_key)
);
create index if not exists own_customer_alias_canonical_idx
  on own_business.customer_identity_aliases(canonical_customer_key);

create table if not exists own_business.customer_identity_merge_requests (
  id uuid primary key default gen_random_uuid(),
  source_customer_key text not null,
  target_customer_key text not null,
  status text not null default 'submitted' check (status in ('submitted','approved','rejected')),
  conflict_snapshot jsonb not null default '[]'::jsonb,
  reason text not null,
  requested_by uuid not null references auth.users(id),
  reviewed_by uuid references auth.users(id),
  reviewed_at timestamptz,
  review_reason text not null default '',
  created_at timestamptz not null default now(),
  check (source_customer_key<>target_customer_key)
);
create unique index if not exists own_customer_merge_open_pair_uidx
  on own_business.customer_identity_merge_requests(source_customer_key,target_customer_key)
  where status='submitted';
alter table own_business.customer_identity_aliases enable row level security;
alter table own_business.customer_identity_merge_requests enable row level security;
revoke all on own_business.customer_identity_aliases,own_business.customer_identity_merge_requests
from public,anon,authenticated;

create or replace function private.resolve_own_customer_key(p_customer_key text)
returns text language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_key text:=p_customer_key; v_next text; v_steps integer:=0;
begin
  loop
    select canonical_customer_key into v_next
    from own_business.customer_identity_aliases where source_customer_key=v_key;
    exit when v_next is null;
    v_key:=v_next;
    v_steps:=v_steps+1;
    if v_steps>20 then raise exception 'Customer alias cycle detected' using errcode='23514'; end if;
  end loop;
  return v_key;
end;
$$;
revoke all on function private.resolve_own_customer_key(text) from public,anon,authenticated;

create or replace function private.own_customer_merge_conflicts(p_source_key text,p_target_key text)
returns jsonb language sql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
  select jsonb_strip_nulls(jsonb_build_object(
    'email_conflict',case when nullif(btrim(s.email),'') is not null and nullif(btrim(t.email),'') is not null and lower(s.email)<>lower(t.email)
      then jsonb_build_object('source',s.email,'target',t.email) end,
    'display_name_conflict',case when nullif(btrim(s.display_name),'') is not null and nullif(btrim(t.display_name),'') is not null and lower(s.display_name)<>lower(t.display_name)
      then jsonb_build_object('source',s.display_name,'target',t.display_name) end,
    'default_address_conflict',case when exists(select 1 from own_business.customer_addresses a where a.customer_key=p_source_key and a.status='active' and a.is_default)
      and exists(select 1 from own_business.customer_addresses a where a.customer_key=p_target_key and a.status='active' and a.is_default)
      then jsonb_build_object('source_has_default',true,'target_has_default',true) end
  ))
  from own_business.customer_profiles s,own_business.customer_profiles t
  where s.customer_key=p_source_key and t.customer_key=p_target_key
$$;
revoke all on function private.own_customer_merge_conflicts(text,text) from public,anon,authenticated;

create or replace function private.admin_request_own_customer_merge(
  p_source_customer_key text,p_target_customer_key text,p_reason text
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_source text; v_target text; v_id uuid:=gen_random_uuid(); v_conflicts jsonb;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if length(btrim(coalesce(p_reason,'')))<10 then raise exception 'Customer merge reason must contain at least 10 characters' using errcode='22023'; end if;
  if not private.own_customer_key_exists(p_source_customer_key) or not private.own_customer_key_exists(p_target_customer_key) then
    raise exception 'Both customer identities must exist in Own order history' using errcode='P0002';
  end if;
  v_source:=private.resolve_own_customer_key(p_source_customer_key);
  v_target:=private.resolve_own_customer_key(p_target_customer_key);
  if v_source=v_target then raise exception 'Customer identities already resolve to the same canonical customer' using errcode='22023'; end if;
  insert into own_business.customer_profiles(customer_key,created_by,updated_by)
  values(v_source,auth.uid(),auth.uid()) on conflict(customer_key) do nothing;
  insert into own_business.customer_profiles(customer_key,created_by,updated_by)
  values(v_target,auth.uid(),auth.uid()) on conflict(customer_key) do nothing;
  v_conflicts:=private.own_customer_merge_conflicts(v_source,v_target);
  if v_conflicts<>'{}'::jsonb then
    raise exception 'Resolve profile and default-address conflicts before requesting merge: %',v_conflicts using errcode='22023';
  end if;
  insert into own_business.customer_identity_merge_requests(
    id,source_customer_key,target_customer_key,conflict_snapshot,reason,requested_by
  ) values(v_id,v_source,v_target,'[]'::jsonb,left(p_reason,2000),auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_review_own_customer_merge(
  p_request_id uuid,p_approve boolean,p_reason text
) returns void language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_request own_business.customer_identity_merge_requests%rowtype; v_conflicts jsonb; v_target_has_default boolean;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if length(btrim(coalesce(p_reason,'')))<4 then raise exception 'Merge review reason is required' using errcode='22023'; end if;
  select * into v_request from own_business.customer_identity_merge_requests
    where id=p_request_id and status='submitted' for update;
  if not found then raise exception 'Customer merge request is not pending' using errcode='55000'; end if;
  if v_request.requested_by=auth.uid() then raise exception 'Requester cannot approve their own customer merge' using errcode='42501'; end if;
  if p_approve then
    v_conflicts:=private.own_customer_merge_conflicts(v_request.source_customer_key,v_request.target_customer_key);
    if v_conflicts<>'{}'::jsonb then
      raise exception 'Customer merge conflicts must be resolved before approval: %',v_conflicts using errcode='22023';
    end if;
    if private.resolve_own_customer_key(v_request.source_customer_key)<>v_request.source_customer_key
      or private.resolve_own_customer_key(v_request.target_customer_key)<>v_request.target_customer_key then
      raise exception 'Customer identity changed while merge request was pending' using errcode='40001';
    end if;
    select exists(select 1 from own_business.customer_addresses where customer_key=v_request.target_customer_key and status='active' and is_default)
      into v_target_has_default;
    if v_target_has_default then
      update own_business.customer_addresses set is_default=false,updated_by=auth.uid(),updated_at=now()
        where customer_key=v_request.source_customer_key and status='active' and is_default;
    end if;
    update own_business.customer_profiles t set
      display_name=coalesce(nullif(t.display_name,''),s.display_name),
      email=coalesce(nullif(t.email,''),s.email),
      notes=case when nullif(t.notes,'') is null then s.notes
        when nullif(s.notes,'') is null then t.notes else left(t.notes||E'\n[Merged profile notes]\n'||s.notes,4000) end,
      updated_by=auth.uid(),updated_at=now()
    from own_business.customer_profiles s
    where t.customer_key=v_request.target_customer_key and s.customer_key=v_request.source_customer_key;
    update own_business.customer_addresses set customer_key=v_request.target_customer_key,updated_by=auth.uid(),updated_at=now()
      where customer_key=v_request.source_customer_key;
    update own_business.support_tickets set customer_key=v_request.target_customer_key,updated_at=now()
      where customer_key=v_request.source_customer_key;
    update own_business.customer_feedback set customer_key=v_request.target_customer_key
      where customer_key=v_request.source_customer_key;
    update own_business.customer_privacy_requests set customer_key=v_request.target_customer_key
      where customer_key=v_request.source_customer_key;
    insert into own_business.customer_identity_aliases(source_customer_key,canonical_customer_key,merged_by,merge_reason)
    values(v_request.source_customer_key,v_request.target_customer_key,auth.uid(),left(p_reason,2000));
    update own_business.customer_profiles set merged_into=v_request.target_customer_key,updated_by=auth.uid(),updated_at=now()
      where customer_key=v_request.source_customer_key;
    insert into own_business.customer_crm_audit(customer_key,entity_type,entity_id,action,actor_id,details)
    values(v_request.source_customer_key,'customer_merge',p_request_id::text,'merged_into',auth.uid(),
      jsonb_build_object('canonical_customer_key',v_request.target_customer_key,'reason',p_reason));
    insert into own_business.customer_crm_audit(customer_key,entity_type,entity_id,action,actor_id,details)
    values(v_request.target_customer_key,'customer_merge',p_request_id::text,'merged_from',auth.uid(),
      jsonb_build_object('source_customer_key',v_request.source_customer_key,'reason',p_reason));
  end if;
  update own_business.customer_identity_merge_requests set status=case when p_approve then 'approved' else 'rejected' end,
    reviewed_by=auth.uid(),reviewed_at=now(),review_reason=left(p_reason,2000) where id=p_request_id;
end;
$$;

create or replace function private.own_order_matches_customer(p_order_id text,p_customer_key text)
returns boolean language sql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
  select exists(
    select 1 from public.orders o
    where o.id::text=p_order_id
      and private.resolve_own_customer_key(private.own_customer_identity_key(o.user_id::text,o.phone::text,o.id::text))
        =private.resolve_own_customer_key(p_customer_key)
      and jsonb_array_length(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end)>0
      and not exists(select 1 from jsonb_array_elements(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end) item
        where jsonb_typeof(item)<>'object' or nullif(btrim(item->>'id'),'') is null
          or not exists(select 1 from public.products p where p.id=item->>'id' and p.supplier_id='own'))
  )
$$;

create or replace function private.admin_save_own_customer_profile(
  p_customer_key text,p_display_name text default '',p_email text default '',
  p_preferred_language text default 'bn',p_notes text default ''
) returns void language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_key text;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if not private.own_customer_key_exists(p_customer_key) then raise exception 'Own customer identity not found' using errcode='P0002'; end if;
  v_key:=private.resolve_own_customer_key(p_customer_key);
  if p_preferred_language not in ('bn','en') or length(p_display_name)>200 or length(p_email)>254 or length(p_notes)>4000 then
    raise exception 'Invalid customer profile values' using errcode='22023';
  end if;
  insert into own_business.customer_profiles(customer_key,display_name,email,preferred_language,notes,created_by,updated_by)
  values(v_key,left(btrim(coalesce(p_display_name,'')),200),left(btrim(coalesce(p_email,'')),254),
    p_preferred_language,left(coalesce(p_notes,''),4000),auth.uid(),auth.uid())
  on conflict(customer_key) do update set display_name=excluded.display_name,email=excluded.email,
    preferred_language=excluded.preferred_language,notes=excluded.notes,updated_by=auth.uid(),updated_at=now();
end;
$$;

create or replace function private.admin_save_own_customer_address(
  p_address_id uuid,p_customer_key text,p_label text,p_recipient_name text,p_phone text,
  p_address_line text,p_area text default '',p_city text default '',p_postal_code text default '',
  p_delivery_instruction text default '',p_is_default boolean default false
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=coalesce(p_address_id,gen_random_uuid()); v_key text;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if not private.own_customer_key_exists(p_customer_key) then raise exception 'Own customer identity not found' using errcode='P0002'; end if;
  v_key:=private.resolve_own_customer_key(p_customer_key);
  if nullif(btrim(p_recipient_name),'') is null or nullif(btrim(p_address_line),'') is null
    or length(p_phone)>40 or length(p_address_line)>1000 or length(p_delivery_instruction)>1000 then
    raise exception 'Recipient and address are required' using errcode='22023';
  end if;
  insert into own_business.customer_profiles(customer_key,created_by,updated_by)
  values(v_key,auth.uid(),auth.uid()) on conflict(customer_key) do nothing;
  if coalesce(p_is_default,false) then
    update own_business.customer_addresses set is_default=false,updated_by=auth.uid(),updated_at=now()
      where customer_key=v_key and is_default and id<>v_id;
  end if;
  if p_address_id is null then
    insert into own_business.customer_addresses(id,customer_key,label,recipient_name,phone,address_line,area,city,postal_code,delivery_instruction,is_default,created_by,updated_by)
    values(v_id,v_key,left(coalesce(p_label,''),80),left(btrim(p_recipient_name),200),left(coalesce(p_phone,''),40),
      btrim(p_address_line),left(coalesce(p_area,''),120),left(coalesce(p_city,''),120),left(coalesce(p_postal_code,''),20),
      left(coalesce(p_delivery_instruction,''),1000),coalesce(p_is_default,false),auth.uid(),auth.uid());
  else
    update own_business.customer_addresses set label=left(coalesce(p_label,''),80),
      recipient_name=left(btrim(p_recipient_name),200),phone=left(coalesce(p_phone,''),40),
      address_line=btrim(p_address_line),area=left(coalesce(p_area,''),120),city=left(coalesce(p_city,''),120),
      postal_code=left(coalesce(p_postal_code,''),20),delivery_instruction=left(coalesce(p_delivery_instruction,''),1000),
      is_default=coalesce(p_is_default,false),updated_by=auth.uid(),updated_at=now()
    where id=p_address_id and customer_key=v_key and status='active';
    if not found then raise exception 'Customer address not found' using errcode='P0002'; end if;
  end if;
  return v_id;
end;
$$;

create or replace function private.admin_record_own_customer_consent(
  p_request_id uuid,p_customer_key text,p_channel text,p_granted boolean,
  p_source text,p_evidence_reference text default ''
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=gen_random_uuid(); v_key text; v_existing own_business.customer_consent_events%rowtype;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if not private.own_customer_key_exists(p_customer_key) then raise exception 'Own customer identity not found' using errcode='P0002'; end if;
  v_key:=private.resolve_own_customer_key(p_customer_key);
  if p_channel not in ('email','sms','whatsapp','push','phone') or nullif(btrim(p_source),'') is null
    or length(p_source)>120 or length(p_evidence_reference)>300 then raise exception 'Invalid consent record' using errcode='22023'; end if;
  insert into own_business.customer_consent_events(id,request_id,customer_key,channel,granted,consent_source,evidence_reference,actor_id)
  values(v_id,p_request_id,v_key,p_channel,p_granted,left(btrim(p_source),120),left(coalesce(p_evidence_reference,''),300),auth.uid())
  on conflict(request_id) do nothing returning id into v_id;
  if v_id is null then
    select * into v_existing from own_business.customer_consent_events where request_id=p_request_id;
    if not found or private.resolve_own_customer_key(v_existing.customer_key)<>v_key
      or v_existing.channel<>p_channel or v_existing.granted<>p_granted then
      raise exception 'Consent request ID reused with different data' using errcode='23505';
    end if;
    return v_existing.id;
  end if;
  return v_id;
end;
$$;

create or replace function private.admin_create_own_support_ticket(
  p_customer_key text,p_category text,p_priority text,p_subject text,p_description text,
  p_order_id text default '',p_sla_target_at timestamptz default null
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=gen_random_uuid(); v_key text; v_no text:='OWN-TKT-'||to_char(clock_timestamp() at time zone 'UTC','YYYYMMDD')||'-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,8));
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if not private.own_customer_key_exists(p_customer_key) then raise exception 'Own customer identity not found' using errcode='P0002'; end if;
  v_key:=private.resolve_own_customer_key(p_customer_key);
  if p_priority not in ('low','normal','high','urgent') or nullif(btrim(p_category),'') is null
    or nullif(btrim(p_subject),'') is null or nullif(btrim(p_description),'') is null
    or length(p_subject)>200 or length(p_description)>4000 then raise exception 'Invalid support ticket values' using errcode='22023'; end if;
  if nullif(btrim(coalesce(p_order_id,'')),'')<>'' and not private.own_order_matches_customer(p_order_id,v_key) then
    raise exception 'Linked order is not owned by this Own customer' using errcode='42501';
  end if;
  insert into own_business.support_tickets(id,ticket_no,customer_key,order_id,category,priority,subject,description,sla_target_at,created_by)
  values(v_id,v_no,v_key,left(coalesce(p_order_id,''),200),left(btrim(p_category),100),p_priority,
    btrim(p_subject),btrim(p_description),p_sla_target_at,auth.uid());
  insert into own_business.support_ticket_events(ticket_id,event_type,new_status,reason,actor_id)
  values(v_id,'created','open',btrim(p_subject),auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_create_own_customer_privacy_request(
  p_customer_key text,p_request_type text,p_reason text
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=gen_random_uuid(); v_key text; v_no text:='PRIV-'||to_char(clock_timestamp() at time zone 'UTC','YYYYMMDD')||'-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,8));
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if not private.own_customer_key_exists(p_customer_key) then raise exception 'Own customer identity not found' using errcode='P0002'; end if;
  v_key:=private.resolve_own_customer_key(p_customer_key);
  if p_request_type not in ('access_export','deletion') or length(btrim(coalesce(p_reason,'')))<4 then
    raise exception 'Privacy request type and reason are required' using errcode='22023';
  end if;
  insert into own_business.customer_privacy_requests(id,request_no,customer_key,request_type,reason,requested_by)
  values(v_id,v_no,v_key,p_request_type,left(p_reason,2000),auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_record_own_customer_feedback(
  p_customer_key text,p_rating integer,p_comment text,p_source text,
  p_order_id text default '',p_product_id text default ''
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=gen_random_uuid(); v_key text;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if not private.own_customer_key_exists(p_customer_key) then raise exception 'Own customer identity not found' using errcode='P0002'; end if;
  v_key:=private.resolve_own_customer_key(p_customer_key);
  if p_rating not between 1 and 5 or p_source not in ('website','android_app','phone','social','imported','other')
    or length(coalesce(p_comment,''))>4000 then raise exception 'Invalid customer feedback' using errcode='22023'; end if;
  if nullif(btrim(coalesce(p_order_id,'')),'')<>'' then
    if not private.own_order_matches_customer(p_order_id,v_key) then
      raise exception 'Feedback order does not belong to this Own customer' using errcode='42501';
    end if;
    if nullif(btrim(coalesce(p_product_id,'')),'')<>'' and not exists(
      select 1 from public.orders o,
        jsonb_array_elements(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end) item
      where o.id::text=p_order_id and item->>'id'=p_product_id
        and exists(select 1 from public.products p where p.id=p_product_id and p.supplier_id='own')
    ) then raise exception 'Reviewed product is not part of the Own order' using errcode='22023'; end if;
  elsif nullif(btrim(coalesce(p_product_id,'')),'')<>'' then
    raise exception 'Product review must reference an Own order' using errcode='22023';
  end if;
  insert into own_business.customer_feedback(id,customer_key,order_id,product_id,rating,comment,source,created_by)
  values(v_id,v_key,left(coalesce(p_order_id,''),200),left(coalesce(p_product_id,''),120),
    p_rating,left(coalesce(p_comment,''),4000),p_source,auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_get_own_customer_profile(p_customer_key text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_profile jsonb; v_key text;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if not private.own_customer_key_exists(p_customer_key) then raise exception 'Own customer identity not found' using errcode='P0002'; end if;
  v_key:=private.resolve_own_customer_key(p_customer_key);
  select coalesce(to_jsonb(cp),jsonb_build_object('customer_key',v_key,'display_name','','email','','preferred_language','bn','notes',''))
    into v_profile from (select 1) x left join own_business.customer_profiles cp on cp.customer_key=v_key;
  return v_profile||jsonb_build_object(
    'addresses',coalesce((select jsonb_agg(to_jsonb(a) order by a.is_default desc,a.created_at desc)
      from own_business.customer_addresses a where a.customer_key=v_key and a.status='active'),'[]'::jsonb),
    'consents',coalesce((select jsonb_agg(to_jsonb(x) order by x.channel) from (
      select distinct on(channel) channel,granted,consent_source,evidence_reference,created_at
      from own_business.customer_consent_events
      where customer_key=v_key or customer_key in (
        select source_customer_key from own_business.customer_identity_aliases where canonical_customer_key=v_key
      ) order by channel,created_at desc
    ) x),'[]'::jsonb),
    'tickets',coalesce((select jsonb_agg(jsonb_build_object('id',t.id,'ticket_no',t.ticket_no,'subject',t.subject,
      'category',t.category,'priority',t.priority,'status',t.status,'sla_target_at',t.sla_target_at,'created_at',t.created_at)
      order by t.created_at desc) from own_business.support_tickets t where t.customer_key=v_key),'[]'::jsonb),
    'orders',coalesce((select jsonb_agg(jsonb_build_object('order_id',o.id,'status',to_jsonb(o)->>'status',
      'created_at',o.created_at,'phone',o.phone,'address',o.address) order by o.created_at desc)
      from public.orders o
      where private.resolve_own_customer_key(private.own_customer_identity_key(o.user_id::text,o.phone::text,o.id::text))=v_key
        and jsonb_array_length(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end)>0
        and not exists(select 1 from jsonb_array_elements(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end) item
          where jsonb_typeof(item)<>'object' or nullif(btrim(item->>'id'),'') is null
            or not exists(select 1 from public.products p where p.id=item->>'id' and p.supplier_id='own'))
      ),'[]'::jsonb)
  );
end;
$$;

create or replace function private.admin_get_own_customer_contacts(
  p_offset integer default 0,p_limit integer default 50,p_query text default ''
) returns table(customer_key text,customer_name text,phone text,address text,order_count bigint,last_order_at timestamptz)
language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if p_offset<0 or p_limit not between 1 and 100 or length(coalesce(p_query,''))>100 then
    raise exception 'Invalid customer page request' using errcode='22023';
  end if;
  return query
  with own_orders as (
    select o.id,o.user_id,o.customer_name,o.phone,o.address,o.created_at,
      private.resolve_own_customer_key(private.own_customer_identity_key(o.user_id::text,o.phone::text,o.id::text)) identity_key
    from public.orders o
    where jsonb_array_length(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end)>0
      and not exists(select 1 from jsonb_array_elements(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end) item
        where jsonb_typeof(item)<>'object' or nullif(btrim(item->>'id'),'') is null
          or not exists(select 1 from public.products p where p.id=item->>'id' and p.supplier_id='own'))
  ), grouped as (
    select identity_key,max(coalesce(customer_name,'')) customer_name,max(coalesce(phone,'')) phone,
      max(coalesce(address,'')) address,count(*)::bigint order_count,max(created_at) last_order_at
    from own_orders
    where coalesce(p_query,'')='' or coalesce(customer_name,'') ilike '%'||p_query||'%'
      or coalesce(phone,'') ilike '%'||p_query||'%' or coalesce(address,'') ilike '%'||p_query||'%'
    group by identity_key
  )
  select g.identity_key,g.customer_name,g.phone,g.address,g.order_count,g.last_order_at
  from grouped g order by g.last_order_at desc,g.identity_key offset p_offset limit p_limit;
end;
$$;

revoke all on function private.admin_request_own_customer_merge(text,text,text),
  private.admin_review_own_customer_merge(uuid,boolean,text)
from public,anon,authenticated;
grant execute on function private.admin_request_own_customer_merge(text,text,text),
  private.admin_review_own_customer_merge(uuid,boolean,text)
to authenticated;
create or replace function public.admin_request_own_customer_merge(p_source_customer_key text,p_target_customer_key text,p_reason text)
returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_request_own_customer_merge($1,$2,$3) $$;
create or replace function public.admin_review_own_customer_merge(p_request_id uuid,p_approve boolean,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_review_own_customer_merge($1,$2,$3) $$;
revoke all on function public.admin_request_own_customer_merge(text,text,text),
  public.admin_review_own_customer_merge(uuid,boolean,text) from public,anon;
grant execute on function public.admin_request_own_customer_merge(text,text,text),
  public.admin_review_own_customer_merge(uuid,boolean,text) to authenticated;
