-- Enrich Own bin movement history with source and destination location context.
create or replace function private.admin_get_own_bin_stock_history(p_bin_id uuid,p_limit integer default 50)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_events jsonb; v_limit integer;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;
  if not exists (
    select 1 from own_business.warehouse_locations
    where id=p_bin_id and location_type='bin'
  ) then
    raise exception 'Own bin not found' using errcode='P0002';
  end if;

  v_limit:=least(greatest(coalesce(p_limit,50),1),100);
  select coalesce(jsonb_agg(jsonb_build_object(
    'event_id',e.id,
    'event_type',e.event_type,
    'product_id',e.product_id,
    'product_title',p.title,
    'from_bin_id',e.from_bin_id,
    'to_bin_id',e.to_bin_id,
    'from_bin_label',case when fb.id is null then null
      else concat_ws(' / ',fw.name,fb.location_code,fb.name) end,
    'to_bin_label',case when tb.id is null then null
      else concat_ws(' / ',tw.name,tb.location_code,tb.name) end,
    'quantity',e.quantity,
    'aggregate_stock_snapshot',e.aggregate_stock_snapshot,
    'allocated_total_before',e.allocated_total_before,
    'allocated_total_after',e.allocated_total_after,
    'from_bin_balance_before',e.from_bin_balance_before,
    'from_bin_balance_after',e.from_bin_balance_after,
    'to_bin_balance_before',e.to_bin_balance_before,
    'to_bin_balance_after',e.to_bin_balance_after,
    'reason',e.reason,
    'actor_id',e.actor_id,
    'created_at',e.created_at
  ) order by e.created_at desc,e.id desc),'[]'::jsonb)
  into v_events
  from (
    select *
    from private.own_warehouse_bin_stock_events
    where from_bin_id=p_bin_id or to_bin_id=p_bin_id
    order by created_at desc,id desc
    limit v_limit
  ) e
  join own_business.products p on p.id=e.product_id
  left join own_business.warehouse_locations fb on fb.id=e.from_bin_id
  left join own_business.warehouses fw on fw.id=fb.warehouse_id
  left join own_business.warehouse_locations tb on tb.id=e.to_bin_id
  left join own_business.warehouses tw on tw.id=tb.warehouse_id;

  return jsonb_build_object('bin_id',p_bin_id,'events',v_events,'limit',v_limit);
end;
$$;

revoke all on function private.admin_get_own_bin_stock_history(uuid,integer)
from public,anon,authenticated;
grant execute on function private.admin_get_own_bin_stock_history(uuid,integer)
to authenticated;

comment on function private.admin_get_own_bin_stock_history(uuid,integer) is
'Read-only append-only Own bin stock history enriched with source and destination warehouse/bin labels; retains the selected-bin scope and existing permission boundary.';
