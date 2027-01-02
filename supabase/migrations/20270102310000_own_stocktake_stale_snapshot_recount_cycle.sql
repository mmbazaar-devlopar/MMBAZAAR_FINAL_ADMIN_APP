-- Preserve stale count evidence and open a fresh snapshot revision for recount.
alter table private.own_stocktake_lines add column if not exists revision integer not null default 1;
alter table private.own_stocktake_lines add column if not exists superseded_by uuid references private.own_stocktake_lines(id) on delete restrict;
alter table private.own_stocktake_lines drop constraint if exists own_stocktake_lines_session_id_product_id_key;
alter table private.own_stocktake_lines drop constraint if exists own_stocktake_lines_status_check;
alter table private.own_stocktake_lines add constraint own_stocktake_lines_status_check
 check(status in('pending','recount','investigation','approval','approved','applied','stale'));
alter table private.own_stocktake_lines add constraint own_stocktake_lines_revision_unique
 unique(session_id,product_id,revision);

create or replace function private.admin_apply_own_stocktake_line(p_line_id uuid)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare l private.own_stocktake_lines%rowtype; s private.own_stocktake_sessions%rowtype;
 v_stock integer; v_bin integer; v_delta integer; v_adjustment uuid;
begin
 if not private.can_manage_products() then raise exception 'Inventory permission required' using errcode='42501'; end if;
 select * into l from private.own_stocktake_lines where id=p_line_id for update;
 if not found or l.status not in('approved','applied','stale') then raise exception 'Approved line required' using errcode='55000'; end if;
 if l.status='applied' then return jsonb_build_object('status','applied','adjustment_id',l.adjustment_id,'replay',true); end if;
 if l.status='stale' then return jsonb_build_object('status','stale','recount_required',true); end if;
 select * into s from private.own_stocktake_sessions where id=l.session_id for update;
 if s.status='cancelled' then raise exception 'Cancelled session cannot apply stock' using errcode='55000'; end if;
 select coalesce(stock,0) into v_stock from own_business.products where id=l.product_id and supplier_id='own' for update;
 if not found then raise exception 'Own product no longer exists' using errcode='P0002'; end if;
 v_bin:=private.own_bin_stock_balance(s.bin_id,l.product_id);
 if v_stock<>l.aggregate_snapshot or v_bin<>l.bin_snapshot then
  update private.own_stocktake_lines set status='stale' where id=p_line_id;
  insert into private.own_stocktake_events(session_id,line_id,event_type,actor_id,details)
  values(l.session_id,p_line_id,'snapshot_stale',auth.uid(),
   jsonb_build_object('aggregate_snapshot',l.aggregate_snapshot,'aggregate_current',v_stock,
    'bin_snapshot',l.bin_snapshot,'bin_current',v_bin));
  return jsonb_build_object('status','stale','recount_required',true);
 end if;
 v_delta:=l.approved_count-l.bin_snapshot;
 if v_delta<>0 then
  v_adjustment:=private.admin_adjust_own_product_stock_with_bin(gen_random_uuid(),l.product_id,s.bin_id,v_delta,
   'Approved physical stocktake '||s.id::text||': '||coalesce(l.investigation_reason,'independent count approval'));
 end if;
 update private.own_stocktake_lines set status='applied',adjustment_id=v_adjustment,applied_at=now() where id=p_line_id;
 insert into private.own_stocktake_events(session_id,line_id,event_type,actor_id,quantity,details)
 values(l.session_id,p_line_id,case when v_delta=0 then 'count_confirmed_no_change' else 'adjustment_applied' end,
 auth.uid(),l.approved_count,jsonb_build_object('delta',v_delta,'adjustment_id',v_adjustment));
 return jsonb_build_object('status','applied','adjustment_id',v_adjustment,'delta',v_delta,'replay',false);
end $$;

create or replace function private.admin_refresh_stale_own_stocktake_line(p_line_id uuid)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare l private.own_stocktake_lines%rowtype; s private.own_stocktake_sessions%rowtype;
 v_new_line uuid; v_revision integer; v_stock integer; v_title text; v_bin integer;
begin
 if not private.can_manage_products() then raise exception 'Inventory permission required' using errcode='42501'; end if;
 select * into l from private.own_stocktake_lines where id=p_line_id for update;
 if not found or l.status<>'stale' or l.superseded_by is not null then
  raise exception 'A stale, unsuperseded count line is required' using errcode='55000';
 end if;
 select * into s from private.own_stocktake_sessions where id=l.session_id for update;
 if s.status in('cancelled','applied') then raise exception 'Session is closed' using errcode='55000'; end if;
 select coalesce(stock,0),title into v_stock,v_title from own_business.products
 where id=l.product_id and supplier_id='own' for update;
 if not found then raise exception 'Own product no longer exists' using errcode='P0002'; end if;
 v_bin:=private.own_bin_stock_balance(s.bin_id,l.product_id);
 select coalesce(max(revision),0)+1 into v_revision from private.own_stocktake_lines
 where session_id=l.session_id and product_id=l.product_id;
 insert into private.own_stocktake_lines(session_id,product_id,product_title,aggregate_snapshot,bin_snapshot,revision)
 values(l.session_id,l.product_id,v_title,v_stock,v_bin,v_revision) returning id into v_new_line;
 update private.own_stocktake_lines set superseded_by=v_new_line where id=p_line_id;
 insert into private.own_stocktake_events(session_id,line_id,event_type,actor_id,details)
 values(l.session_id,v_new_line,'stale_line_reopened',auth.uid(),
  jsonb_build_object('supersedes_line_id',p_line_id,'revision',v_revision,'prior_count_line_id',p_line_id));
 return jsonb_build_object('new_line_id',v_new_line,'revision',v_revision,'status','pending');
end $$;
revoke all on function private.admin_apply_own_stocktake_line(uuid),private.admin_refresh_stale_own_stocktake_line(uuid)
 from public,anon,authenticated;
grant execute on function private.admin_apply_own_stocktake_line(uuid),private.admin_refresh_stale_own_stocktake_line(uuid)
 to authenticated;
create or replace function public.admin_refresh_stale_own_stocktake_line(p_line_id uuid)
returns jsonb language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_refresh_stale_own_stocktake_line($1) $$;
revoke all on function public.admin_refresh_stale_own_stocktake_line(uuid) from public,anon;
grant execute on function public.admin_refresh_stale_own_stocktake_line(uuid) to authenticated;
