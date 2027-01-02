-- Reason-bearing cancellation for unfinished Own stocktake sessions.
alter table private.own_stocktake_sessions drop constraint if exists own_stocktake_sessions_status_check;
alter table private.own_stocktake_sessions add constraint own_stocktake_sessions_status_check
 check(status in('counting','review','approved','applied','cancelled'));

create or replace function private.admin_cancel_own_stocktake_session(p_session_id uuid,p_reason text)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare s private.own_stocktake_sessions%rowtype; v_applied integer;
begin
 if not private.can_manage_products() then raise exception 'Inventory permission required' using errcode='42501'; end if;
 if p_session_id is null or length(btrim(coalesce(p_reason,''))) not between 10 and 1000 then
  raise exception 'Cancellation reason must be 10 to 1000 characters' using errcode='22023';
 end if;
 select * into s from private.own_stocktake_sessions where id=p_session_id for update;
 if not found then raise exception 'Stocktake session not found' using errcode='P0002'; end if;
 if s.status in('applied','cancelled') then raise exception 'Applied or cancelled session cannot be cancelled' using errcode='55000'; end if;
 select count(*)::integer into v_applied from private.own_stocktake_lines where session_id=p_session_id and status='applied';
 if v_applied>0 then raise exception 'Session with applied stocktake lines cannot be cancelled' using errcode='55000'; end if;
 update private.own_stocktake_sessions set status='cancelled' where id=p_session_id;
 insert into private.own_stocktake_events(session_id,event_type,actor_id,reason,details)
 values(p_session_id,'session_cancelled',auth.uid(),btrim(p_reason),jsonb_build_object('previous_status',s.status));
 return jsonb_build_object('session_id',p_session_id,'status','cancelled');
end $$;
revoke all on function private.admin_cancel_own_stocktake_session(uuid,text) from public,anon,authenticated;
grant execute on function private.admin_cancel_own_stocktake_session(uuid,text) to authenticated;
create or replace function public.admin_cancel_own_stocktake_session(p_session_id uuid,p_reason text)
returns jsonb language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_cancel_own_stocktake_session($1,$2) $$;
revoke all on function public.admin_cancel_own_stocktake_session(uuid,text) from public,anon;
grant execute on function public.admin_cancel_own_stocktake_session(uuid,text) to authenticated;
