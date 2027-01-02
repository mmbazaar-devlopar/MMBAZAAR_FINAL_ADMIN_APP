-- Minimal actor-name projection for authorized Own stocktake audit readers.
-- Never exposes auth email, phone, app metadata or credential fields.
create or replace function private.admin_get_own_stocktake_actor_labels(p_actor_ids uuid[])
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_actors jsonb;
begin
 if not private.can_manage_products() then raise exception 'Inventory permission required' using errcode='42501'; end if;
 if p_actor_ids is null or cardinality(p_actor_ids)>200 then
  raise exception 'Invalid stocktake actor lookup' using errcode='22023';
 end if;
 select coalesce(jsonb_agg(jsonb_build_object('actor_id',s.uid::text,'display_name',coalesce(nullif(btrim(s.name),''),'Staff member'))
  order by s.uid),'[]'::jsonb)
 into v_actors
 from public.staff s
 where s.uid::text in (select distinct x::text from unnest(p_actor_ids) as x);
 return jsonb_build_object('actors',v_actors);
end $$;
revoke all on function private.admin_get_own_stocktake_actor_labels(uuid[]) from public,anon,authenticated;
grant execute on function private.admin_get_own_stocktake_actor_labels(uuid[]) to authenticated;
create or replace function public.admin_get_own_stocktake_actor_labels(p_actor_ids uuid[])
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_stocktake_actor_labels($1) $$;
revoke all on function public.admin_get_own_stocktake_actor_labels(uuid[]) from public,anon;
grant execute on function public.admin_get_own_stocktake_actor_labels(uuid[]) to authenticated;
