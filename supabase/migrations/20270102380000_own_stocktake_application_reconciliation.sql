-- Read-only reconciliation of approved Own stocktake count lines to bin adjustment events.
create or replace function private.admin_get_own_stocktake_application_reconciliation(p_limit integer default 200,p_offset integer default 0)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb; v_applied integer; v_pending integer; v_stale integer; v_superseded integer;
 v_missing integer; v_mismatch integer;
begin
 if not private.can_manage_products() then raise exception 'Product management permission required' using errcode='42501'; end if;
 if p_limit is null or p_limit not between 1 and 500 or p_offset is null or p_offset<0 then
  raise exception 'Invalid stocktake application reconciliation page' using errcode='22023';
 end if;
 with evidence as (
  select l.id line_id,l.session_id,s.bin_id,l.product_id,l.product_title,l.revision,l.status,
   l.bin_snapshot,l.aggregate_snapshot,l.approved_count,l.applied_adjustment_id,l.applied_at,l.superseded_by,
   (coalesce(l.approved_count,l.bin_snapshot)-l.bin_snapshot)::integer delta,
   e.id event_id,e.event_type,e.product_id event_product_id,e.from_bin_id,e.to_bin_id,
   e.quantity event_quantity,e.aggregate_stock_snapshot,e.allocated_total_before,e.allocated_total_after
  from private.own_stocktake_lines l
  join private.own_stocktake_sessions s on s.id=l.session_id
  left join private.own_warehouse_bin_stock_events e on e.id=l.applied_adjustment_id
  where s.status<>'cancelled'
 ), classified as (
  select *,
   case
    when status='stale' and superseded_by is null then 'stale_requires_new_revision'
    when status='approved' and superseded_by is null then 'approved_pending_application'
    when status='applied' and delta=0 and applied_adjustment_id is null then 'applied_no_change'
    when status='applied' and (event_id is null or event_product_id<>product_id
      or event_quantity<>abs(delta)
      or (delta>0 and (event_type<>'allocation' or to_bin_id<>bin_id or from_bin_id is not null))
      or (delta<0 and (event_type<>'release' or from_bin_id<>bin_id or to_bin_id is not null))
      or allocated_total_after-allocated_total_before<>delta
      or aggregate_stock_snapshot<>aggregate_snapshot+delta) then 'applied_event_mismatch'
    when status='applied' then 'applied_match'
    else 'not_in_application_scope'
   end issue
  from evidence
 )
 select count(*) filter(where status='applied')::integer,
  count(*) filter(where status='approved' and superseded_by is null)::integer,
  count(*) filter(where status='stale' and superseded_by is null)::integer,
  count(*) filter(where superseded_by is not null)::integer,
  count(*) filter(where status='applied' and delta<>0 and event_id is null)::integer,
  count(*) filter(where issue='applied_event_mismatch')::integer
 into v_applied,v_pending,v_stale,v_superseded,v_missing,v_mismatch
 from classified;
 with evidence as (
  select l.id line_id,l.session_id,s.bin_id,l.product_id,l.product_title,l.revision,l.status,
   l.bin_snapshot,l.aggregate_snapshot,l.approved_count,l.applied_adjustment_id,l.applied_at,l.superseded_by,
   (coalesce(l.approved_count,l.bin_snapshot)-l.bin_snapshot)::integer delta,
   e.id event_id,e.event_type,e.product_id event_product_id,e.from_bin_id,e.to_bin_id,
   e.quantity event_quantity,e.allocated_total_before,e.allocated_total_after
  from private.own_stocktake_lines l
  join private.own_stocktake_sessions s on s.id=l.session_id
  left join private.own_warehouse_bin_stock_events e on e.id=l.applied_adjustment_id
  where s.status<>'cancelled'
 ), classified as (
  select *,
   case
    when status='stale' and superseded_by is null then 'stale_requires_new_revision'
    when status='approved' and superseded_by is null then 'approved_pending_application'
    when status='applied' and delta=0 and applied_adjustment_id is null then 'applied_no_change'
    when status='applied' and (event_id is null or event_product_id<>product_id
      or event_quantity<>abs(delta)
      or (delta>0 and (event_type<>'allocation' or to_bin_id<>bin_id or from_bin_id is not null))
      or (delta<0 and (event_type<>'release' or from_bin_id<>bin_id or to_bin_id is not null))
      or allocated_total_after-allocated_total_before<>delta
      or aggregate_stock_snapshot<>aggregate_snapshot+delta) then 'applied_event_mismatch'
    when status='applied' then 'applied_match'
    else 'not_in_application_scope'
   end issue
  from evidence
 )
 select coalesce(jsonb_agg(jsonb_build_object(
  'line_id',line_id,'session_id',session_id,'product_id',product_id,'product_title',product_title,
  'revision',revision,'status',status,'bin_id',bin_id,'bin_snapshot',bin_snapshot,
  'approved_count',approved_count,'delta',delta,'applied_at',applied_at,
  'applied_event_id',applied_adjustment_id,'issue',issue
 ) order by case issue when 'applied_event_mismatch' then 0 when 'stale_requires_new_revision' then 1
  when 'approved_pending_application' then 2 else 3 end,product_title,session_id,revision),'[]'::jsonb)
 into v_rows from (
  select * from classified where issue in('applied_event_mismatch','stale_requires_new_revision','approved_pending_application')
  order by case issue when 'applied_event_mismatch' then 0 when 'stale_requires_new_revision' then 1 else 2 end,
   product_title,session_id,revision limit p_limit offset p_offset
 ) q;
 return jsonb_build_object('applied_line_count',v_applied,'approved_pending_application_count',v_pending,
  'stale_line_count',v_stale,'superseded_line_count',v_superseded,'missing_bin_event_count',v_missing,
  'mismatched_bin_event_count',v_mismatch,'rows',v_rows,'limit',p_limit,'offset',p_offset);
end $$;
revoke all on function private.admin_get_own_stocktake_application_reconciliation(integer,integer) from public,anon,authenticated;
grant execute on function private.admin_get_own_stocktake_application_reconciliation(integer,integer) to authenticated;
create or replace function public.admin_get_own_stocktake_application_reconciliation(p_limit integer default 200,p_offset integer default 0)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_stocktake_application_reconciliation($1,$2) $$;
revoke all on function public.admin_get_own_stocktake_application_reconciliation(integer,integer) from public,anon;
grant execute on function public.admin_get_own_stocktake_application_reconciliation(integer,integer) to authenticated;
