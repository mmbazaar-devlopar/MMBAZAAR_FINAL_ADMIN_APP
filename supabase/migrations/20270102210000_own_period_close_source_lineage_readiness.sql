-- Read-only period-close source-lineage visibility.
-- Source lineage is disclosed for Finance review; existing lock blocker policy is unchanged.
create or replace function private.admin_get_own_accounting_period_close_readiness()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  return coalesce((
    select jsonb_agg(jsonb_build_object(
      'period_id',p.id,'period_code',p.period_code,'period_name',p.period_name,
      'starts_on',p.starts_on,'ends_on',p.ends_on,'period_status',p.status,
      'draft_journal_count',coalesce(j.draft_count,0),'submitted_journal_count',coalesce(j.submitted_count,0),
      'approved_journal_count',coalesce(j.approved_count,0),'rejected_journal_count',coalesce(j.rejected_count,0),
      'posted_journal_count',coalesce(j.posted_count,0),'reversed_journal_count',coalesce(j.reversed_count,0),
      'linked_source_journal_count',coalesce(j.linked_source_count,0),
      'missing_source_journal_count',coalesce(j.missing_source_count,0),
      'unresolved_source_journal_count',coalesce(j.unresolved_source_count,0),
      'close_blocker_count',coalesce(j.submitted_count,0)+coalesce(j.approved_count,0),
      'can_lock',coalesce(j.submitted_count,0)+coalesce(j.approved_count,0)=0,
      'checked_at',statement_timestamp()
    ) order by p.starts_on desc,p.period_code)
    from own_business.accounting_periods p
    left join lateral (
      select
        count(*) filter(where e.status='draft')::integer as draft_count,
        count(*) filter(where e.status='submitted')::integer as submitted_count,
        count(*) filter(where e.status='approved')::integer as approved_count,
        count(*) filter(where e.status='rejected')::integer as rejected_count,
        count(*) filter(where e.status='posted')::integer as posted_count,
        count(*) filter(where e.status='reversed')::integer as reversed_count,
        count(*) filter(where nullif(btrim(e.source_type),'') is not null and case e.source_type
          when 'own_expense' then exists(select 1 from own_business.expenses x where x.id::text=e.source_id)
          when 'own_customer_collection' then exists(select 1 from own_business.customer_collections x where x.id::text=e.source_id)
          when 'own_customer_refund' then exists(select 1 from own_business.customer_refunds x where x.id::text=e.source_id)
          when 'own_supplier_payable_payment' then exists(select 1 from own_business.supplier_payable_events x where x.id::text=e.source_id and x.event_type='payment_recorded')
          when 'own_delivery_expense' then exists(select 1 from own_business.delivery_expenses x where x.id::text=e.source_id)
          when 'own_collection_settlement' then exists(select 1 from own_business.customer_collection_settlements x where x.id::text=e.source_id)
          when 'own_collection_settlement_reversal' then exists(select 1 from own_business.customer_collection_settlement_reversals x where x.id::text=e.source_id)
          when 'journal_reversal' then exists(select 1 from own_business.journal_entries x where x.id::text=coalesce(e.reversal_of::text,e.source_id))
          else false end
        )::integer as linked_source_count,
        count(*) filter(where nullif(btrim(e.source_type),'') is not null and e.source_type in (
          'own_expense','own_customer_collection','own_customer_refund','own_supplier_payable_payment',
          'own_delivery_expense','own_collection_settlement','own_collection_settlement_reversal','journal_reversal'
        ) and not case e.source_type
          when 'own_expense' then exists(select 1 from own_business.expenses x where x.id::text=e.source_id)
          when 'own_customer_collection' then exists(select 1 from own_business.customer_collections x where x.id::text=e.source_id)
          when 'own_customer_refund' then exists(select 1 from own_business.customer_refunds x where x.id::text=e.source_id)
          when 'own_supplier_payable_payment' then exists(select 1 from own_business.supplier_payable_events x where x.id::text=e.source_id and x.event_type='payment_recorded')
          when 'own_delivery_expense' then exists(select 1 from own_business.delivery_expenses x where x.id::text=e.source_id)
          when 'own_collection_settlement' then exists(select 1 from own_business.customer_collection_settlements x where x.id::text=e.source_id)
          when 'own_collection_settlement_reversal' then exists(select 1 from own_business.customer_collection_settlement_reversals x where x.id::text=e.source_id)
          when 'journal_reversal' then exists(select 1 from own_business.journal_entries x where x.id::text=coalesce(e.reversal_of::text,e.source_id))
          else false end
        )::integer as missing_source_count,
        count(*) filter(where nullif(btrim(e.source_type),'') is not null and e.source_type not in (
          'own_expense','own_customer_collection','own_customer_refund','own_supplier_payable_payment',
          'own_delivery_expense','own_collection_settlement','own_collection_settlement_reversal','journal_reversal'
        ))::integer as unresolved_source_count
      from own_business.journal_entries e where e.period_id=p.id
    ) j on true
  ),'[]'::jsonb);
end;
$$;
revoke all on function private.admin_get_own_accounting_period_close_readiness() from public,anon,authenticated;
grant execute on function private.admin_get_own_accounting_period_close_readiness() to authenticated;
create or replace function public.admin_get_own_accounting_period_close_readiness()
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_accounting_period_close_readiness() $$;
revoke all on function public.admin_get_own_accounting_period_close_readiness() from public,anon;
grant execute on function public.admin_get_own_accounting_period_close_readiness() to authenticated;
comment on function private.admin_get_own_accounting_period_close_readiness() is
'Finance-authorized read-only Own period readiness including journal status blockers and supported source lineage. Missing/unsupported source references are disclosed but do not alter the existing lock blocker policy.';
