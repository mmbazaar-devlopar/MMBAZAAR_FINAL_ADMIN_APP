-- Guard Own customer/order identity checks against malformed or non-array legacy basket payloads.
create or replace function private.own_order_matches_customer(p_order_id text,p_customer_key text)
returns boolean language sql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
  select exists(
    select 1 from public.orders o
    where o.id::text=p_order_id
      and private.own_customer_identity_key(o.user_id::text,o.phone::text,o.id::text)=p_customer_key
      and jsonb_array_length(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end)>0
      and not exists(
        select 1 from jsonb_array_elements(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end) item
        where jsonb_typeof(item)<>'object' or nullif(btrim(item->>'id'),'') is null
          or not exists(select 1 from public.products p where p.id=item->>'id' and p.supplier_id='own')
      )
  )
$$;
revoke all on function private.own_order_matches_customer(text,text) from public,anon,authenticated;

create or replace function private.own_customer_key_exists(p_customer_key text)
returns boolean language sql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
  select exists(
    select 1 from public.orders o
    where private.own_customer_identity_key(o.user_id::text,o.phone::text,o.id::text)=p_customer_key
      and jsonb_array_length(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end)>0
      and not exists(
        select 1 from jsonb_array_elements(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end) item
        where jsonb_typeof(item)<>'object' or nullif(btrim(item->>'id'),'') is null
          or not exists(select 1 from public.products p where p.id=item->>'id' and p.supplier_id='own')
      )
  )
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
  if nullif(btrim(coalesce(p_order_id,'')),'') is not null
    and not private.own_order_matches_customer(p_order_id,p_customer_key) then
    raise exception 'Linked order is not owned by this Own customer' using errcode='42501';
  end if;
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
        and jsonb_array_length(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end)>0
        and not exists(select 1 from jsonb_array_elements(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end) item
          where jsonb_typeof(item)<>'object' or nullif(btrim(item->>'id'),'') is null
            or not exists(select 1 from public.products p where p.id=item->>'id' and p.supplier_id='own'))
      ),'[]'::jsonb)
  );
end;
$$;
