-- Privacy-safe Own physical return/QC/refund/restock report aggregate.
-- Refund amount is sourced only from actual refund ledger rows linked to recorded customer collections.
create or replace function private.admin_get_own_reports_return_refund_summary(
  p_from_date date,p_to_date date
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_start timestamptz;
  v_end timestamptz;
  v_return_count integer:=0;
  v_return_item_count integer:=0;
  v_returned_units bigint:=0;
  v_pending_qc_units bigint:=0;
  v_qc_item_count integer:=0;
  v_accepted_units bigint:=0;
  v_rejected_units bigint:=0;
  v_refund_count integer:=0;
  v_refund_amount numeric(14,2):=0;
  v_restock_receipt_count integer:=0;
  v_restocked_units bigint:=0;
begin
  if not private.can_manage_orders() or not private.can_manage_finance() then
    raise exception 'Own return and refund reporting permission required' using errcode='42501';
  end if;
  if p_from_date is null or p_to_date is null or p_from_date>p_to_date or
     p_to_date-p_from_date>366 then
    raise exception 'Own Reports period must be between 1 and 367 days' using errcode='22023';
  end if;
  v_start:=p_from_date::timestamp at time zone 'Asia/Dhaka';
  v_end:=(p_to_date+1)::timestamp at time zone 'Asia/Dhaka';

  select count(distinct r.id)::integer,
    count(ri.id)::integer,
    coalesce(sum(ri.returned_quantity),0)::bigint
  into v_return_count,v_return_item_count,v_returned_units
  from own_business.customer_returns r
  left join own_business.customer_return_items ri on ri.return_id=r.id
  where r.created_at>=v_start and r.created_at<v_end;

  select coalesce(sum(greatest(
    ri.returned_quantity-coalesce(qc.accepted_quantity,0)-coalesce(qc.rejected_quantity,0),0
  )),0)::bigint
  into v_pending_qc_units
  from own_business.customer_returns r
  join own_business.customer_return_items ri on ri.return_id=r.id
  left join own_business.customer_return_qc qc on qc.return_item_id=ri.id
  where r.created_at>=v_start and r.created_at<v_end;

  select count(*)::integer,
    coalesce(sum(qc.accepted_quantity),0)::bigint,
    coalesce(sum(qc.rejected_quantity),0)::bigint
  into v_qc_item_count,v_accepted_units,v_rejected_units
  from own_business.customer_return_qc qc
  join own_business.customer_return_items ri on ri.id=qc.return_item_id
  join own_business.customer_returns r on r.id=ri.return_id
  where qc.qc_at>=v_start and qc.qc_at<v_end;

  select count(*)::integer,coalesce(sum(amount),0)::numeric(14,2)
  into v_refund_count,v_refund_amount
  from own_business.customer_refunds
  where processed_at>=v_start and processed_at<v_end;

  select count(distinct receipt.id)::integer,
    coalesce(sum(item.accepted_quantity),0)::bigint
  into v_restock_receipt_count,v_restocked_units
  from own_business.order_stock_recovery_receipts receipt
  join own_business.order_stock_recovery_items item on item.receipt_id=receipt.id
  where receipt.source='customer_return'
    and receipt.created_at>=v_start and receipt.created_at<v_end;

  return jsonb_build_object(
    'return_count',v_return_count,
    'return_item_count',v_return_item_count,
    'returned_units',v_returned_units,
    'pending_qc_units_for_period_returns',v_pending_qc_units,
    'qc_item_count',v_qc_item_count,
    'accepted_qc_units',v_accepted_units,
    'rejected_qc_units',v_rejected_units,
    'refund_count',v_refund_count,
    'actual_refund_amount',v_refund_amount,
    'customer_return_restock_receipt_count',v_restock_receipt_count,
    'customer_return_restocked_units',v_restocked_units,
    'period_start',p_from_date,
    'period_end',p_to_date,
    'privacy_mode','aggregate_only'
  );
end $$;

revoke all on function private.admin_get_own_reports_return_refund_summary(date,date)
from public,anon,authenticated;
grant execute on function private.admin_get_own_reports_return_refund_summary(date,date)
to authenticated;

create or replace function public.admin_get_own_reports_return_refund_summary(
  p_from_date date,p_to_date date
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_reports_return_refund_summary($1,$2) $$;

revoke all on function public.admin_get_own_reports_return_refund_summary(date,date)
from public,anon;
grant execute on function public.admin_get_own_reports_return_refund_summary(date,date)
to authenticated;

comment on function public.admin_get_own_reports_return_refund_summary(date,date) is
'Own-only aggregate of return intake, return QC, actual refunds and accepted return stock recovery; no customer PII or free text is returned.';
