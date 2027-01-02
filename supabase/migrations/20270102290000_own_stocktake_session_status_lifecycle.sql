-- Derive session lifecycle from line evidence; never auto-apply stock.
create or replace function private.refresh_own_stocktake_session_status(p_session_id uuid)
returns void language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_total integer; v_review integer; v_approved integer; v_applied integer; v_next text; v_old text;
begin
 select status into v_old from private.own_stocktake_sessions where id=p_session_id for update;
 if not found or v_old='cancelled' then return; end if;
 select count(*)::integer,
  count(*) filter(where status in('approval','approved','applied'))::integer,
  count(*) filter(where status in('approved','applied'))::integer,
  count(*) filter(where status='applied')::integer
 into v_total,v_review,v_approved,v_applied
 from private.own_stocktake_lines where session_id=p_session_id;
 v_next:=case
  when v_total=0 then 'review'
  when v_applied=v_total then 'applied'
  when v_approved=v_total then 'approved'
  when v_review=v_total then 'review'
  else 'counting'
 end;
 if v_next<>v_old then
  update private.own_stocktake_sessions set
   status=v_next,
   approved_by=case when v_next='approved' then auth.uid() else approved_by end,
   approved_at=case when v_next='approved' then coalesce(approved_at,now()) else approved_at end,
   applied_at=case when v_next='applied' then coalesce(applied_at,now()) else applied_at end
  where id=p_session_id;
  insert into private.own_stocktake_events(session_id,event_type,actor_id,details)
  values(p_session_id,'session_status_changed',auth.uid(),
   jsonb_build_object('previous_status',v_old,'new_status',v_next));
 end if;
end $$;
revoke all on function private.refresh_own_stocktake_session_status(uuid) from public,anon,authenticated;

create or replace function private.refresh_own_stocktake_session_status_trigger()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
 if new.status is distinct from old.status then
  perform private.refresh_own_stocktake_session_status(new.session_id);
 end if;
 return new;
end $$;
revoke all on function private.refresh_own_stocktake_session_status_trigger() from public,anon,authenticated;
drop trigger if exists own_stocktake_line_session_status_refresh on private.own_stocktake_lines;
create trigger own_stocktake_line_session_status_refresh
after update of status on private.own_stocktake_lines
for each row execute function private.refresh_own_stocktake_session_status_trigger();

-- Re-run the derived transition after each count workflow mutation; application remains explicit.
