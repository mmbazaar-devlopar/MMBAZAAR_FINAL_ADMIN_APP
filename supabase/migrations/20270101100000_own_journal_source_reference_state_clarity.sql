-- Distinguish absent source metadata from a dangling known source reference.
-- Read-only Own journal source and reversal lineage disclosure.
-- This replaces only the detail projection; journal lifecycle and ledger writes are unchanged.

create or replace function private.admin_get_own_journal_detail(p_journal_entry_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_result jsonb;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;

  select to_jsonb(j) || jsonb_build_object(
    'lines', coalesce((
      select jsonb_agg(jsonb_build_object(
        'id',l.id,'line_number',l.line_number,
        'account_id',l.account_id,'account_code',a.account_code,'account_name',a.account_name,
        'description',l.description,'debit',l.debit,'credit',l.credit,'cost_center',l.cost_center
      ) order by l.line_number)
      from own_business.journal_lines l
      join own_business.chart_of_accounts a on a.id=l.account_id
      where l.journal_entry_id=j.id
    ),'[]'::jsonb),
    'events', coalesce((
      select jsonb_agg(
        to_jsonb(e) || jsonb_build_object(
          'related_journal_id', case
            when e.event_type='reversed' then (
              select r.id from own_business.journal_entries r
              where r.reversal_of=j.id
              order by r.created_at desc,r.id desc limit 1
            )
            when j.reversal_of is not null and e.event_type='created' then j.reversal_of
            else null
          end,
          'related_journal_no', case
            when e.event_type='reversed' then (
              select r.journal_no from own_business.journal_entries r
              where r.reversal_of=j.id
              order by r.created_at desc,r.id desc limit 1
            )
            when j.reversal_of is not null and e.event_type='created' then (
              select o.journal_no from own_business.journal_entries o where o.id=j.reversal_of
            )
            else null
          end
        ) order by e.created_at desc,e.id desc
      )
      from own_business.journal_events e
      where e.journal_entry_id=j.id
    ),'[]'::jsonb),
    'source_reference', case
      when j.source_type='own_expense' then coalesce((
        select jsonb_build_object(
          'status','linked','source_type',j.source_type,'source_id',j.source_id,
          'record_id',e.id,'label',e.title,'record_status',e.status,
          'amount',e.amount,'source_date',e.expense_date,'linked_journal_id',e.journal_entry_id
        )
        from own_business.expenses e
        where e.id = case
          when j.source_id ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
            then j.source_id::uuid
          else null
        end
      ), jsonb_build_object(
        'status','missing_record','source_type',j.source_type,'source_id',j.source_id
      ))
      when j.source_type='journal_reversal' then coalesce((
        select jsonb_build_object(
          'status','linked','source_type',j.source_type,'source_id',j.source_id,
          'record_id',o.id,'label',o.journal_no,'record_status',o.status,
          'source_date',o.journal_date,'linked_journal_id',o.id
        )
        from own_business.journal_entries o
        where o.id = coalesce(j.reversal_of, case
          when j.source_id ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
            then j.source_id::uuid
          else null
        end)
      ), jsonb_build_object(
        'status','missing_record','source_type',j.source_type,'source_id',j.source_id
      ))
      when nullif(btrim(j.source_type),'') is null and nullif(btrim(j.source_id),'') is null
        then jsonb_build_object('status','not_provided','source_type','','source_id','')
      else jsonb_build_object(
        'status','unresolved','source_type',j.source_type,'source_id',j.source_id
      )
    end,
    'related_journals', coalesce((
      select jsonb_agg(to_jsonb(x) order by x.relationship)
      from (
        select 'original'::text as relationship,o.id,o.journal_no,o.journal_date,o.status
        from own_business.journal_entries o
        where j.reversal_of=o.id
        union all
        select 'reversal'::text as relationship,r.id,r.journal_no,r.journal_date,r.status
        from own_business.journal_entries r
        where r.reversal_of=j.id
      ) x
    ),'[]'::jsonb)
  )
  into v_result
  from own_business.journal_entries j
  where j.id=p_journal_entry_id;

  if v_result is null then
    raise exception 'Journal entry not found' using errcode='P0002';
  end if;
  return v_result;
end;
$$;

revoke all on function private.admin_get_own_journal_detail(uuid)
  from public,anon,authenticated;
grant execute on function private.admin_get_own_journal_detail(uuid)
  to authenticated;

comment on function private.admin_get_own_journal_detail(uuid) is
'Finance-authorized read-only Own journal detail with source-reference and original/reversal lineage disclosure. No lifecycle or ledger mutation.';
