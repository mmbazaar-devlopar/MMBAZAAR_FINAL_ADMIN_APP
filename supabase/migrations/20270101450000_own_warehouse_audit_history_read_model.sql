-- Bounded, permission-checked Own warehouse audit history read contract.
create or replace function private.admin_get_own_warehouse_history(
  p_warehouse_id uuid,
  p_limit integer default 50
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_events jsonb; v_limit integer;
begin
  if not private.can_manage_products() then
    raise exception 'Own warehouse management permission required' using errcode='42501';
  end if;
  if p_warehouse_id is null then
    raise exception 'Warehouse ID is required' using errcode='22023';
  end if;
  if not exists(select 1 from own_business.warehouses where id=p_warehouse_id) then
    raise exception 'Own warehouse not found' using errcode='P0002';
  end if;
  v_limit:=least(greatest(coalesce(p_limit,50),1),100);
  select coalesce(jsonb_agg(jsonb_build_object(
    'event_id',e.id,'event_type',e.event_type,
    'previous_snapshot',e.previous_snapshot,'next_snapshot',e.next_snapshot,
    'reason',e.reason,'actor_id',e.actor_id,'created_at',e.created_at
  ) order by e.created_at desc,e.id desc),'[]'::jsonb)
  into v_events
  from (
    select id,event_type,previous_snapshot,next_snapshot,reason,actor_id,created_at
    from private.own_warehouse_events
    where warehouse_id=p_warehouse_id
    order by created_at desc,id desc
    limit v_limit
  ) e;
  return jsonb_build_object('warehouse_id',p_warehouse_id,'events',v_events,'limit',v_limit);
end $$;
revoke all on function private.admin_get_own_warehouse_history(uuid,integer) from public,anon,authenticated;
grant execute on function private.admin_get_own_warehouse_history(uuid,integer) to authenticated;

create or replace function public.admin_get_own_warehouse_history(
  p_warehouse_id uuid,p_limit integer default 50
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_warehouse_history($1,$2) $$;
revoke all on function public.admin_get_own_warehouse_history(uuid,integer) from public,anon;
grant execute on function public.admin_get_own_warehouse_history(uuid,integer) to authenticated;
