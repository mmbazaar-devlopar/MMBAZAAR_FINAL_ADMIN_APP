-- Read-only Own Finance projection of source-linked settlement journal lifecycle.
-- The Own settlement and journal ledgers remain separately owned and immutable;
-- this function only joins by the explicit source_type/source_id contract.

create or replace function private.admin_get_own_settlement_journal_links()
returns jsonb
language plpgsql
stable
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;

  return coalesce((
    select jsonb_agg(to_jsonb(x) order by x.source_type,x.source_id)
    from (
      select
        'own_collection_settlement'::text as source_type,
        s.id::text as source_id,
        j.id::text as journal_entry_id,
        j.journal_no,
        j.status as journal_status
      from own_business.customer_collection_settlements s
      join own_business.journal_entries j
        on j.source_type='own_collection_settlement' and j.source_id=s.id::text

      union all

      select
        'own_collection_settlement_reversal'::text as source_type,
        r.id::text as source_id,
        j.id::text as journal_entry_id,
        j.journal_no,
        j.status as journal_status
      from own_business.customer_collection_settlement_reversals r
      join own_business.journal_entries j
        on j.source_type='own_collection_settlement_reversal' and j.source_id=r.id::text
    ) x
  ),'[]'::jsonb);
end;
$$;

revoke all on function private.admin_get_own_settlement_journal_links()
  from public,anon,authenticated;
grant execute on function private.admin_get_own_settlement_journal_links()
  to authenticated;

create or replace function public.admin_get_own_settlement_journal_links()
returns jsonb
language sql
stable
security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_settlement_journal_links() $$;

revoke all on function public.admin_get_own_settlement_journal_links()
  from public,anon;
grant execute on function public.admin_get_own_settlement_journal_links()
  to authenticated;

comment on function private.admin_get_own_settlement_journal_links() is
'Finance-authorized read-only source-to-journal lifecycle projection for Own collection settlements and reversals. No settlement, journal or ledger mutation.';
