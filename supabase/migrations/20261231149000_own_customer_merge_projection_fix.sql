-- Include consent history across multi-step alias chains and qualify customer projection fields.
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
      where private.resolve_own_customer_key(customer_key)=v_key order by channel,created_at desc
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
      private.resolve_own_customer_key(private.own_customer_identity_key(o.user_id::text,o.phone::text,o.id::text)) as identity_key
    from public.orders o
    where jsonb_array_length(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end)>0
      and not exists(select 1 from jsonb_array_elements(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end) item
        where jsonb_typeof(item)<>'object' or nullif(btrim(item->>'id'),'') is null
          or not exists(select 1 from public.products p where p.id=item->>'id' and p.supplier_id='own'))
  ), grouped as (
    select oo.identity_key,max(coalesce(oo.customer_name,'')) as customer_name,
      max(coalesce(oo.phone,'')) as phone,max(coalesce(oo.address,'')) as address,
      count(*)::bigint as order_count,max(oo.created_at) as last_order_at
    from own_orders oo
    where coalesce(p_query,'')='' or coalesce(oo.customer_name,'') ilike '%'||p_query||'%'
      or coalesce(oo.phone,'') ilike '%'||p_query||'%' or coalesce(oo.address,'') ilike '%'||p_query||'%'
    group by oo.identity_key
  )
  select g.identity_key,g.customer_name,g.phone,g.address,g.order_count,g.last_order_at
  from grouped g order by g.last_order_at desc,g.identity_key offset p_offset limit p_limit;
end;
$$;
