-- Bounded, deterministic keyset pagination for immutable Own supplier payable events.
create or replace function private.admin_get_own_supplier_payable_event_page(
  p_payable_id uuid,
  p_before_created_at timestamptz default null,
  p_before_id uuid default null,
  p_limit integer default 30
) returns jsonb
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_items jsonb;
  v_has_more boolean;
  v_next_created_at timestamptz;
  v_next_id uuid;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance access required' using errcode='42501';
  end if;
  if p_payable_id is null or p_limit not between 1 and 100
     or ((p_before_created_at is null) <> (p_before_id is null)) then
    raise exception 'Invalid supplier payable event page request' using errcode='22023';
  end if;
  if not exists(select 1 from own_business.supplier_payables p where p.id=p_payable_id) then
    raise exception 'Supplier payable not found' using errcode='P0002';
  end if;

  with page_rows as (
    select e.id,e.event_type,e.amount,e.reference,e.reason,e.actor_id,e.created_at,
      e.request_id,e.payment_channel,e.external_reference
    from own_business.supplier_payable_events e
    where e.payable_id=p_payable_id
      and (p_before_created_at is null or (e.created_at,e.id)<(p_before_created_at,p_before_id))
    order by e.created_at desc,e.id desc
    limit p_limit+1
  ), numbered as (
    select page_rows.*,row_number() over(order by created_at desc,id desc) as rn
    from page_rows
  )
  select coalesce(jsonb_agg(to_jsonb(n) - 'rn' order by n.created_at desc,n.id desc)
      filter(where n.rn<=p_limit),'[]'::jsonb),
    coalesce(bool_or(n.rn>p_limit),false)
  into v_items,v_has_more
  from numbered n;

  if jsonb_array_length(v_items)>0 then
    select (item->>'created_at')::timestamptz,(item->>'id')::uuid
      into v_next_created_at,v_next_id
    from jsonb_array_elements(v_items) with ordinality as x(item,ord)
    order by ord desc limit 1;
  end if;
  return jsonb_build_object(
    'items',v_items,'has_more',v_has_more,
    'next_created_at',case when v_has_more then v_next_created_at end,
    'next_id',case when v_has_more then v_next_id end
  );
end;
$$;

revoke all on function private.admin_get_own_supplier_payable_event_page(uuid,timestamptz,uuid,integer)
from public,anon,authenticated;
grant execute on function private.admin_get_own_supplier_payable_event_page(uuid,timestamptz,uuid,integer)
to authenticated;

create or replace function public.admin_get_own_supplier_payable_event_page(
  p_payable_id uuid,
  p_before_created_at timestamptz default null,
  p_before_id uuid default null,
  p_limit integer default 30
) returns jsonb
language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_supplier_payable_event_page($1,$2,$3,$4) $$;

revoke all on function public.admin_get_own_supplier_payable_event_page(uuid,timestamptz,uuid,integer)
from public,anon;
grant execute on function public.admin_get_own_supplier_payable_event_page(uuid,timestamptz,uuid,integer)
to authenticated;

comment on function public.admin_get_own_supplier_payable_event_page(uuid,timestamptz,uuid,integer) is
'Finance-authorized keyset-paginated read of immutable Own supplier payable events, ordered by created_at/id descending. Does not mutate payable or event facts.';
