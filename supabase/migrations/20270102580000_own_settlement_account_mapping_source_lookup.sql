-- Source-keyed, Finance-authorized lookup avoids relying on the bounded mapping list.
create or replace function private.admin_get_own_settlement_account_mapping_for_source(
  p_source_type text,p_source_id uuid
) returns jsonb
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_source_type text:=lower(btrim(coalesce(p_source_type,'')));
  v_settlement_type text;
  v_provider text;
  v_source_date date;
  v_mapping jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  if p_source_id is null or v_source_type not in (
    'own_collection_settlement','own_collection_settlement_reversal'
  ) then
    raise exception 'A supported settlement source type and source ID are required'
      using errcode='22023';
  end if;

  if v_source_type='own_collection_settlement' then
    select s.settlement_type,s.provider,(s.created_at at time zone 'Asia/Dhaka')::date
    into v_settlement_type,v_provider,v_source_date
    from own_business.customer_collection_settlements s
    where s.id=p_source_id;
  else
    select s.settlement_type,s.provider,(r.created_at at time zone 'Asia/Dhaka')::date
    into v_settlement_type,v_provider,v_source_date
    from own_business.customer_collection_settlement_reversals r
    join own_business.customer_collection_settlements s on s.id=r.settlement_id
    where r.id=p_source_id;
  end if;

  if not found then
    return jsonb_build_object(
      'resolution','source_not_found','source_type',v_source_type,'source_id',p_source_id
    );
  end if;
  if v_settlement_type not in ('cod_courier','bank','mobile_wallet')
     or nullif(btrim(v_provider),'') is null or v_source_date is null then
    return jsonb_build_object(
      'resolution','source_metadata_missing','source_type',v_source_type,'source_id',p_source_id,
      'settlement_type',v_settlement_type,'provider',v_provider,'source_date',v_source_date
    );
  end if;

  select jsonb_build_object(
    'id',m.id,'settlement_type',m.settlement_type,'provider',m.provider,'version',m.version,
    'settlement_asset_account_id',m.settlement_asset_account_id,
    'settlement_asset_account_code',sa.account_code,'settlement_asset_account_name',sa.account_name,
    'collection_clearing_account_id',m.collection_clearing_account_id,
    'collection_clearing_account_code',cc.account_code,'collection_clearing_account_name',cc.account_name,
    'provider_fee_expense_account_id',m.provider_fee_expense_account_id,
    'provider_fee_expense_account_code',fe.account_code,'provider_fee_expense_account_name',fe.account_name,
    'variance_gain_account_id',m.variance_gain_account_id,
    'variance_gain_account_code',vg.account_code,'variance_gain_account_name',vg.account_name,
    'variance_loss_account_id',m.variance_loss_account_id,
    'variance_loss_account_code',vl.account_code,'variance_loss_account_name',vl.account_name,
    'effective_from',m.effective_from,'effective_to',m.effective_to,'status',m.status,
    'reason',m.reason,'approved_by',m.approved_by,'approved_at',m.approved_at,
    'approval_reason',m.approval_reason
  ) into v_mapping
  from own_business.settlement_account_mappings m
  join own_business.chart_of_accounts sa on sa.id=m.settlement_asset_account_id
  join own_business.chart_of_accounts cc on cc.id=m.collection_clearing_account_id
  join own_business.chart_of_accounts fe on fe.id=m.provider_fee_expense_account_id
  join own_business.chart_of_accounts vg on vg.id=m.variance_gain_account_id
  join own_business.chart_of_accounts vl on vl.id=m.variance_loss_account_id
  where m.status='approved' and m.settlement_type=v_settlement_type
    and lower(m.provider)=lower(v_provider)
    and v_source_date>=m.effective_from
    and (m.effective_to is null or v_source_date<=m.effective_to)
  order by m.version desc limit 1;

  return jsonb_build_object(
    'resolution',case when v_mapping is null then 'missing' else 'matched' end,
    'source_type',v_source_type,'source_id',p_source_id,
    'settlement_type',v_settlement_type,'provider',v_provider,'source_date',v_source_date,
    'mapping',v_mapping
  );
end;
$$;

revoke all on function private.admin_get_own_settlement_account_mapping_for_source(text,uuid)
from public,anon,authenticated;
grant execute on function private.admin_get_own_settlement_account_mapping_for_source(text,uuid)
to authenticated;

create or replace function public.admin_get_own_settlement_account_mapping_for_source(
  p_source_type text,p_source_id uuid
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_settlement_account_mapping_for_source($1,$2) $$;
revoke all on function public.admin_get_own_settlement_account_mapping_for_source(text,uuid)
from public,anon;
grant execute on function public.admin_get_own_settlement_account_mapping_for_source(text,uuid)
to authenticated;

comment on function public.admin_get_own_settlement_account_mapping_for_source(text,uuid) is
'Finance-authorized source-keyed resolution of an approved settlement account mapping by exact settlement type, provider and source date; read-only and never creates or posts a journal.';
