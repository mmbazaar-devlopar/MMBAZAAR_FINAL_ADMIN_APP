-- Finance-only read model for Own courier claim approvals versus actual recoveries.
create or replace function private.admin_get_own_courier_claim_reconciliation()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  select jsonb_build_object(
    'as_of',statement_timestamp(),
    'total_claim_count',(select count(*) from own_business.courier_claims),
    'items_truncated',(select count(*) from own_business.courier_claims)>200,
    'totals_by_currency',coalesce((
      select jsonb_agg(to_jsonb(t) order by t.currency_code) from (
        select c.currency_code,count(*)::integer claim_count,
          count(*) filter(where c.status='submitted')::integer submitted_count,
          count(*) filter(where c.status='under_review')::integer under_review_count,
          count(*) filter(where c.status='approved')::integer approved_count,
          count(*) filter(where c.status='rejected')::integer rejected_count,
          count(*) filter(where c.status='partially_recovered')::integer partially_recovered_count,
          count(*) filter(where c.status='recovered')::integer recovered_count,
          coalesce(sum(c.requested_amount),0) requested_amount,
          coalesce(sum(coalesce(c.approved_amount,0)),0) approved_amount,
          coalesce(sum(c.recovered_amount),0) recovered_amount,
          coalesce(sum(greatest(0,coalesce(c.approved_amount,0)-c.recovered_amount)),0) outstanding_approved_amount
        from own_business.courier_claims c group by c.currency_code
      ) t
    ),'[]'::jsonb),
    'claims',coalesce((
      select jsonb_agg(jsonb_build_object(
        'claim_id',x.id,'claim_code',x.claim_code,'order_id',x.order_id,
        'courier_name',coalesce(cr.name,''),'claim_type',x.claim_type,'status',x.status,
        'requested_amount',x.requested_amount,'approved_amount',coalesce(x.approved_amount,0),
        'recovered_amount',x.recovered_amount,
        'outstanding_approved_amount',greatest(0,coalesce(x.approved_amount,0)-x.recovered_amount),
        'currency_code',x.currency_code,'submitted_at',x.submitted_at,'updated_at',x.updated_at
      ) order by x.updated_at desc,x.id desc)
      from (select c.* from own_business.courier_claims c order by c.updated_at desc,c.id desc limit 200) x
      left join own_business.couriers cr on cr.id=x.courier_id
    ),'[]'::jsonb)
  ) into v_result;
  return v_result;
end;
$$;
revoke all on function private.admin_get_own_courier_claim_reconciliation() from public,anon,authenticated;
grant execute on function private.admin_get_own_courier_claim_reconciliation() to authenticated;
create or replace function public.admin_get_own_courier_claim_reconciliation()
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_courier_claim_reconciliation() $$;
revoke all on function public.admin_get_own_courier_claim_reconciliation() from public,anon;
grant execute on function public.admin_get_own_courier_claim_reconciliation() to authenticated;
comment on function private.admin_get_own_courier_claim_reconciliation() is
'Finance-authorized read-only Own courier claim reconciliation. Currency totals aggregate all claims; row detail is capped at the latest 200. Approved amounts, confirmed recoveries and outstanding approved balances are reported separately.';
