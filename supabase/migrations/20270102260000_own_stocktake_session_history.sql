-- Read-only, Own-scoped stocktake session history for authorized inventory operators.
create or replace function private.admin_list_own_stocktake_sessions(p_limit integer default 30,p_offset integer default 0)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb; v_total integer;
begin
 if not private.can_manage_products() then raise exception 'Inventory permission required' using errcode='42501'; end if;
 if p_limit is null or p_limit not between 1 and 100 or p_offset is null or p_offset<0 then
  raise exception 'Invalid stocktake history page' using errcode='22023';
 end if;
 select count(*)::integer into v_total from private.own_stocktake_sessions;
 select coalesce(jsonb_agg(to_jsonb(q) order by q.started_at desc,q.id desc),'[]'::jsonb)
 into v_rows
 from (
  select s.id,s.bin_id,l.name as bin_name,w.name as warehouse_name,s.purpose,s.status,s.started_at,
   count(x.id)::integer as line_count,
   count(x.id) filter(where x.status='pending')::integer as pending_count,
   count(x.id) filter(where x.status='recount')::integer as recount_count,
   count(x.id) filter(where x.status='investigation')::integer as investigation_count,
   count(x.id) filter(where x.status='approval')::integer as approval_count,
   count(x.id) filter(where x.status='approved')::integer as approved_count,
   count(x.id) filter(where x.status='applied')::integer as applied_count
  from private.own_stocktake_sessions s
  join own_business.warehouse_locations l on l.id=s.bin_id
  join own_business.warehouses w on w.id=l.warehouse_id
  left join private.own_stocktake_lines x on x.session_id=s.id
  group by s.id,l.name,w.name
  order by s.started_at desc,s.id desc
  limit p_limit offset p_offset
 ) q;
 return jsonb_build_object('sessions',v_rows,'total_count',v_total,'limit',p_limit,'offset',p_offset);
end $$;
revoke all on function private.admin_list_own_stocktake_sessions(integer,integer) from public,anon,authenticated;
grant execute on function private.admin_list_own_stocktake_sessions(integer,integer) to authenticated;
create or replace function public.admin_list_own_stocktake_sessions(p_limit integer default 30,p_offset integer default 0)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_list_own_stocktake_sessions($1,$2) $$;
revoke all on function public.admin_list_own_stocktake_sessions(integer,integer) from public,anon;
grant execute on function public.admin_list_own_stocktake_sessions(integer,integer) to authenticated;
