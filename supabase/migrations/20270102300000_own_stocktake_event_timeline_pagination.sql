-- Add deterministic offset pagination to the immutable stocktake event timeline.
drop function if exists public.admin_get_own_stocktake_events(uuid,integer);
drop function if exists private.admin_get_own_stocktake_events(uuid,integer);
create or replace function private.admin_get_own_stocktake_events(
 p_session_id uuid,p_limit integer default 100,p_offset integer default 0
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_events jsonb; v_total integer;
begin
 if not private.can_manage_products() then raise exception 'Inventory permission required' using errcode='42501'; end if;
 if p_session_id is null or p_limit is null or p_limit not between 1 and 200 or p_offset is null or p_offset<0 then
  raise exception 'Invalid stocktake event page' using errcode='22023';
 end if;
 if not exists(select 1 from private.own_stocktake_sessions where id=p_session_id) then
  raise exception 'Stocktake session not found' using errcode='P0002';
 end if;
 select count(*)::integer into v_total from private.own_stocktake_events where session_id=p_session_id;
 select coalesce(jsonb_agg(to_jsonb(q) order by q.created_at,q.id),'[]'::jsonb) into v_events
 from (
  select e.id,e.line_id,e.event_type,e.actor_id,e.quantity,e.reason,e.details,e.created_at
  from private.own_stocktake_events e where e.session_id=p_session_id
  order by e.created_at,e.id limit p_limit offset p_offset
 ) q;
 return jsonb_build_object('events',v_events,'total_count',v_total,'limit',p_limit,'offset',p_offset,
  'has_more',p_offset+p_limit<v_total);
end $$;
revoke all on function private.admin_get_own_stocktake_events(uuid,integer,integer) from public,anon,authenticated;
grant execute on function private.admin_get_own_stocktake_events(uuid,integer,integer) to authenticated;
create or replace function public.admin_get_own_stocktake_events(
 p_session_id uuid,p_limit integer default 100,p_offset integer default 0
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_stocktake_events($1,$2,$3) $$;
revoke all on function public.admin_get_own_stocktake_events(uuid,integer,integer) from public,anon;
grant execute on function public.admin_get_own_stocktake_events(uuid,integer,integer) to authenticated;
