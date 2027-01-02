-- Provider-level fee and remittance variance analysis from immutable Own settlement batches.
-- Reversed allocations are reported separately; original fees and receipts are not netted without an approved fee-reversal contract.
create or replace function private.admin_get_own_collection_settlement_fee_analysis()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  select coalesce(jsonb_agg(jsonb_build_object(
    'settlement_type',x.settlement_type,'provider',x.provider,'batch_count',x.batch_count,
    'gross_allocated_amount',x.gross_allocated_amount,'actual_fee_amount',x.actual_fee_amount,
    'expected_fee_amount',x.expected_fee_amount,'fee_variance_amount',x.fee_variance_amount,
    'expected_net_amount',x.expected_net_amount,'actual_received_amount',x.actual_received_amount,
    'remittance_variance_amount',x.remittance_variance_amount,'reversed_allocated_amount',x.reversed_allocated_amount
  ) order by x.settlement_type,x.provider),'[]'::jsonb)
  into v_result
  from (
    select s.settlement_type,s.provider,count(*)::integer batch_count,
      coalesce(sum(s.gross_allocated_amount),0) gross_allocated_amount,
      coalesce(sum(s.fee_amount),0) actual_fee_amount,
      coalesce(sum(s.expected_fee_amount),0) expected_fee_amount,
      coalesce(sum(s.fee_variance),0) fee_variance_amount,
      coalesce(sum(s.expected_net_amount),0) expected_net_amount,
      coalesce(sum(s.actual_received_amount),0) actual_received_amount,
      coalesce(sum(s.variance),0) remittance_variance_amount,
      coalesce(sum(r.reversed_allocated_amount),0) reversed_allocated_amount
    from own_business.customer_collection_settlements s
    left join lateral (
      select sum(rv.total_reversed_amount) reversed_allocated_amount
      from own_business.customer_collection_settlement_reversals rv where rv.settlement_id=s.id
    ) r on true
    group by s.settlement_type,s.provider
  ) x;
  return v_result;
end;
$$;
revoke all on function private.admin_get_own_collection_settlement_fee_analysis() from public,anon,authenticated;
grant execute on function private.admin_get_own_collection_settlement_fee_analysis() to authenticated;
create or replace function public.admin_get_own_collection_settlement_fee_analysis()
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_collection_settlement_fee_analysis() $$;
revoke all on function public.admin_get_own_collection_settlement_fee_analysis() from public,anon;
grant execute on function public.admin_get_own_collection_settlement_fee_analysis() to authenticated;
comment on function private.admin_get_own_collection_settlement_fee_analysis() is
'Finance-authorized read-only provider/settlement-type summary of gross allocations, actual/expected fees, fee variance, expected/actual remittance and separately reported reversed allocations. No reversal netting or settlement mutation.';
