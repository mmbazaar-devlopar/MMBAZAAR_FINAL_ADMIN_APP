-- Include explicit payment channel in finance-only per-order collection/refund projection.
create or replace function private.admin_get_own_order_refund_eligibility(p_order_id text)
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode = '42501';
  end if;
  select jsonb_build_object(
    'order_id', p_order_id,
    'collections', coalesce((
      select jsonb_agg(jsonb_build_object(
        'collection_id', c.id,
        'amount_collected', c.amount,
        'method', c.method,
        'payment_channel', c.payment_channel,
        'transaction_ref', c.transaction_ref,
        'received_at', c.received_at,
        'refunded_amount', coalesce((
          select sum(rf.amount) from own_business.customer_refunds rf
          where rf.collection_id = c.id
        ), 0),
        'refundable_balance', c.amount - coalesce((
          select sum(rf.amount) from own_business.customer_refunds rf
          where rf.collection_id = c.id
        ), 0)
      ) order by c.received_at desc, c.id)
      from own_business.customer_collections c
      where c.order_id = p_order_id
    ), '[]'::jsonb),
    'refunds', coalesce((
      select jsonb_agg(jsonb_build_object(
        'refund_id', rf.id, 'return_id', rf.return_id,
        'collection_id', rf.collection_id, 'amount', rf.amount,
        'method', rf.method, 'payment_channel', rf.payment_channel,
        'transaction_ref', rf.transaction_ref,
        'reason', rf.reason, 'recorded_by', rf.recorded_by,
        'processed_at', rf.processed_at
      ) order by rf.processed_at desc, rf.id)
      from own_business.customer_refunds rf where rf.order_id = p_order_id
    ), '[]'::jsonb)
  ) into v_result;
  if not exists (select 1 from own_business.orders where id = p_order_id) then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;
  return v_result;
end;
$$;

revoke all on function private.admin_get_own_order_refund_eligibility(text)
from public, anon, authenticated;
grant execute on function private.admin_get_own_order_refund_eligibility(text)
to authenticated;
