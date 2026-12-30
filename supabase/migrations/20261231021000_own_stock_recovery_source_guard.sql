-- Recovery receipt source must match the order/shipment lifecycle.
create or replace function private.guard_own_order_stock_recovery_source()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_status text;
begin
  select l.current_status into v_status
  from own_business.order_lifecycle l
  where l.order_id = new.order_id;

  if new.source = 'pre_dispatch_recovery' then
    if v_status not in ('pending', 'confirmed', 'processing', 'packed')
       or exists (
         select 1 from own_business.order_shipments s
         where s.order_id = new.order_id
           and s.status in ('dispatched', 'delivered', 'returned_to_origin')
       ) then
      raise exception 'Pre-dispatch stock recovery is not allowed for this order state'
        using errcode = '23514';
    end if;
  elsif new.source = 'return_to_origin' then
    if v_status <> 'dispatched' or not exists (
      select 1 from own_business.order_shipments s
      where s.order_id = new.order_id and s.status = 'returned_to_origin'
    ) then
      raise exception 'Return-to-origin stock recovery requires a returned dispatched shipment'
        using errcode = '23514';
    end if;
  end if;
  return new;
end;
$$;

revoke all on function private.guard_own_order_stock_recovery_source()
from public, anon, authenticated;
drop trigger if exists own_order_stock_recovery_source_guard
  on own_business.order_stock_recovery_receipts;
create trigger own_order_stock_recovery_source_guard
before insert on own_business.order_stock_recovery_receipts
for each row execute function private.guard_own_order_stock_recovery_source();
