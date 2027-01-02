-- Own Business refund source lineage for Finance journal drafts.
-- The refund is an immutable actual refund record; this migration only links it to a draft.

create or replace function private.admin_create_own_source_journal_entry(
  p_period_id uuid,p_journal_date date,p_description text,p_lines jsonb,p_source_type text,p_source_id text
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_existing own_business.journal_entries%rowtype;
  v_lines jsonb;
  v_fingerprint text;
  v_id uuid;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_source_type not in ('own_collection_settlement','own_collection_settlement_reversal','own_customer_collection','own_customer_refund')
     or nullif(btrim(p_source_id),'') is null or length(p_source_id)>200 then
    raise exception 'Unsupported or incomplete Own Finance journal source' using errcode='22023';
  end if;
  if jsonb_typeof(p_lines)<>'array' or jsonb_array_length(p_lines) not between 2 and 100 then
    raise exception 'Journal must contain between 2 and 100 lines' using errcode='22023';
  end if;
  perform pg_advisory_xact_lock(hashtextextended('own-journal-source:'||p_source_type||':'||btrim(p_source_id),0));
  select coalesce(jsonb_agg(jsonb_build_object(
    'account_id',(x.value->>'account_id')::uuid,
    'debit',round(coalesce((x.value->>'debit')::numeric,0),2),
    'credit',round(coalesce((x.value->>'credit')::numeric,0),2),
    'description',left(coalesce(x.value->>'description',''),500),
    'cost_center',left(coalesce(x.value->>'cost_center',''),80)
  ) order by x.ordinality),'[]'::jsonb)
  into v_lines from jsonb_array_elements(p_lines) with ordinality as x(value,ordinality);
  v_fingerprint:=md5(jsonb_build_object(
    'period_id',p_period_id,'journal_date',p_journal_date,
    'description',btrim(coalesce(p_description,'')),'lines',v_lines
  )::text);
  select * into v_existing from own_business.journal_entries
  where source_type=p_source_type and source_id=btrim(p_source_id) for update;
  if found then
    if v_existing.source_payload_fingerprint is not null and v_existing.source_payload_fingerprint=v_fingerprint then
      return v_existing.id;
    end if;
    raise exception 'This source is already linked to a journal with a different or legacy payload; open the existing journal before making changes'
      using errcode='23505';
  end if;
  v_id:=private.admin_create_own_journal_entry(p_period_id,p_journal_date,p_description,v_lines,p_source_type,btrim(p_source_id));
  update own_business.journal_entries set source_payload_fingerprint=v_fingerprint where id=v_id;
  insert into own_business.journal_events(journal_entry_id,event_type,actor_id,reason)
  values(v_id,'source_linked',auth.uid(),left('source_type='||p_source_type||'; source_id='||btrim(p_source_id),2000));
  return v_id;
end;
$$;

comment on function private.admin_create_own_source_journal_entry(uuid,date,text,jsonb,text,text) is
'Finance-authorized idempotent source-linked Own settlement, settlement-reversal, customer-receipt and customer-refund journal draft creation. Same source and same payload returns the existing draft; changed payload is rejected. Uses the established open-period and balanced journal checks and never posts.';

create or replace function private.admin_get_own_journal_detail(p_journal_entry_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  select to_jsonb(j) || jsonb_build_object(
    'lines',coalesce((
      select jsonb_agg(jsonb_build_object(
        'id',l.id,'line_number',l.line_number,'account_id',l.account_id,
        'account_code',a.account_code,'account_name',a.account_name,
        'description',l.description,'debit',l.debit,'credit',l.credit,'cost_center',l.cost_center
      ) order by l.line_number)
      from own_business.journal_lines l join own_business.chart_of_accounts a on a.id=l.account_id
      where l.journal_entry_id=j.id
    ),'[]'::jsonb),
    'events',coalesce((
      select jsonb_agg(to_jsonb(e) || jsonb_build_object(
        'related_journal_id',case
          when e.event_type='reversed' then (
            select r.id from own_business.journal_entries r where r.reversal_of=j.id
            order by r.created_at desc,r.id desc limit 1)
          when j.reversal_of is not null and e.event_type='created' then j.reversal_of else null end,
        'related_journal_no',case
          when e.event_type='reversed' then (
            select r.journal_no from own_business.journal_entries r where r.reversal_of=j.id
            order by r.created_at desc,r.id desc limit 1)
          when j.reversal_of is not null and e.event_type='created' then (
            select o.journal_no from own_business.journal_entries o where o.id=j.reversal_of)
          else null end
      ) order by e.created_at desc,e.id desc)
      from own_business.journal_events e where e.journal_entry_id=j.id
    ),'[]'::jsonb),
    'source_reference',case
      when j.source_type='own_expense' then coalesce((
        select jsonb_build_object('status','linked','source_type',j.source_type,'source_id',j.source_id,
          'record_id',e.id,'label',e.title,'record_status',e.status,'amount',e.amount,
          'source_date',e.expense_date,'linked_journal_id',e.journal_entry_id)
        from own_business.expenses e
        where e.id=case when j.source_id ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
          then j.source_id::uuid else null end
      ),jsonb_build_object('status','missing','source_type',j.source_type,'source_id',j.source_id))
      when j.source_type='own_customer_collection' then coalesce((
        select jsonb_build_object('status','linked','source_type',j.source_type,'source_id',j.source_id,
          'record_id',c.id,'label','Order '||c.order_id,'record_status','recorded','amount',c.amount,
          'refunded_amount',coalesce((select sum(rf.amount) from own_business.customer_refunds rf where rf.collection_id=c.id),0),
          'effective_amount',c.amount-coalesce((select sum(rf.amount) from own_business.customer_refunds rf where rf.collection_id=c.id),0),
          'source_date',c.received_at)
        from own_business.customer_collections c
        where c.id=case when j.source_id ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
          then j.source_id::uuid else null end
      ),jsonb_build_object('status','missing','source_type',j.source_type,'source_id',j.source_id))
      when j.source_type='own_customer_refund' then coalesce((
        select jsonb_build_object('status','linked','source_type',j.source_type,'source_id',j.source_id,
          'record_id',rf.id,'label','Refund for order '||rf.order_id,'record_status','recorded',
          'amount',rf.amount,'source_date',rf.processed_at,'reason',rf.reason,
          'return_id',rf.return_id,'collection_id',rf.collection_id)
        from own_business.customer_refunds rf
        where rf.id=case when j.source_id ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
          then j.source_id::uuid else null end
      ),jsonb_build_object('status','missing','source_type',j.source_type,'source_id',j.source_id))
      when j.source_type='journal_reversal' then coalesce((
        select jsonb_build_object('status','linked','source_type',j.source_type,'source_id',j.source_id,
          'record_id',o.id,'label',o.journal_no,'record_status',o.status,'source_date',o.journal_date,'linked_journal_id',o.id)
        from own_business.journal_entries o
        where o.id=coalesce(j.reversal_of,case
          when j.source_id ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
            then j.source_id::uuid else null end)
      ),jsonb_build_object('status','missing','source_type',j.source_type,'source_id',j.source_id))
      when nullif(btrim(j.source_type),'') is null and nullif(btrim(j.source_id),'') is null
        then jsonb_build_object('status','missing','source_type','','source_id','')
      else jsonb_build_object('status','unresolved','source_type',j.source_type,'source_id',j.source_id)
    end,
    'related_journals',coalesce((
      select jsonb_agg(to_jsonb(x) order by x.relationship)
      from (
        select 'original'::text as relationship,o.id,o.journal_no,o.journal_date,o.status
        from own_business.journal_entries o where j.reversal_of=o.id
        union all
        select 'reversal'::text as relationship,r.id,r.journal_no,r.journal_date,r.status
        from own_business.journal_entries r where r.reversal_of=j.id
      ) x
    ),'[]'::jsonb)
  ) into v_result from own_business.journal_entries j where j.id=p_journal_entry_id;
  if v_result is null then raise exception 'Journal entry not found' using errcode='P0002'; end if;
  return v_result;
end;
$$;

revoke all on function private.admin_get_own_journal_detail(uuid) from public,anon,authenticated;
grant execute on function private.admin_get_own_journal_detail(uuid) to authenticated;
comment on function private.admin_get_own_journal_detail(uuid) is
'Finance-authorized read-only Own journal detail with customer receipt/refund and source/reversal lineage. No ledger mutation.';
