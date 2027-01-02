-- Own Business settlement accounting source contract.
-- Settlement/reversal events remain immutable operational records. Journal lines are
-- manually mapped to Finance-owned accounts and continue through the governed
-- draft -> submit -> review -> post lifecycle; this migration does not auto-post.

alter table own_business.journal_entries
  add column if not exists source_request_fingerprint text;

alter table own_business.journal_events
  drop constraint if exists journal_events_event_type_check;
alter table own_business.journal_events
  add constraint journal_events_event_type_check
  check (event_type in ('created','submitted','approved','rejected','posted','reversed','source_linked'));

alter table own_business.journal_entries
  drop constraint if exists own_journal_source_request_fingerprint_check;
alter table own_business.journal_entries
  add constraint own_journal_source_request_fingerprint_check
  check (source_request_fingerprint is null or source_request_fingerprint ~ '^[0-9a-f]{32}$');

create or replace function private.admin_create_own_journal_entry(
  p_period_id uuid,p_journal_date date,p_description text,p_lines jsonb,
  p_source_type text default '',p_source_id text default ''
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_id uuid:=gen_random_uuid();
  v_no text:='JRN-'||to_char(clock_timestamp() at time zone 'UTC','YYYYMMDD')||'-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,8));
  v_period own_business.accounting_periods%rowtype;
  v_item jsonb; v_account own_business.chart_of_accounts%rowtype;
  v_debit numeric(18,2):=0; v_credit numeric(18,2):=0;
  v_line integer:=0; v_d numeric(18,2); v_c numeric(18,2);
  v_source_type text:=btrim(coalesce(p_source_type,''));
  v_source_id text:=btrim(coalesce(p_source_id,''));
  v_fingerprint text;
  v_existing own_business.journal_entries%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if nullif(btrim(p_description),'') is null or length(p_description)>2000 then raise exception 'Journal description is required' using errcode='22023'; end if;
  if jsonb_typeof(p_lines)<>'array' or jsonb_array_length(p_lines)<2 or jsonb_array_length(p_lines)>100 then
    raise exception 'Journal must contain between 2 and 100 lines' using errcode='22023';
  end if;
  if length(v_source_type)>80 or length(v_source_id)>200 or ((v_source_type='')<>(v_source_id='')) then
    raise exception 'Journal source type and source ID must be supplied together within their limits' using errcode='22023';
  end if;

  if v_source_type='own_collection_settlement' then
    if v_source_id !~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
       or not exists(select 1 from own_business.customer_collection_settlements s where s.id=v_source_id::uuid) then
      raise exception 'Own collection settlement source was not found' using errcode='P0002';
    end if;
  elsif v_source_type='own_collection_settlement_reversal' then
    if v_source_id !~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
       or not exists(select 1 from own_business.customer_collection_settlement_reversals r where r.id=v_source_id::uuid) then
      raise exception 'Own collection settlement reversal source was not found' using errcode='P0002';
    end if;
  end if;

  if v_source_type in ('own_collection_settlement','own_collection_settlement_reversal') then
    v_fingerprint:=md5(jsonb_build_object(
      'period_id',p_period_id,'journal_date',p_journal_date,
      'description',btrim(p_description),'lines',p_lines
    )::text);
    perform pg_advisory_xact_lock(hashtextextended(
      'own:journal_source:'||v_source_type||':'||v_source_id,0
    ));
    select * into v_existing from own_business.journal_entries
    where source_type=v_source_type and source_id=v_source_id
    for update;
    if found then
      if v_existing.source_request_fingerprint=v_fingerprint then
        return v_existing.id;
      end if;
      raise exception 'This settlement source already has a different journal draft; open the existing journal instead of creating a duplicate' using errcode='23505';
    end if;
  end if;

  select * into v_period from own_business.accounting_periods where id=p_period_id and status='open'
    and p_journal_date between starts_on and ends_on for update;
  if not found then raise exception 'An open accounting period containing the journal date is required' using errcode='55000'; end if;

  insert into own_business.journal_entries(
    id,journal_no,period_id,journal_date,description,source_type,source_id,
    source_request_fingerprint,created_by
  )
  values(
    v_id,v_no,p_period_id,p_journal_date,btrim(p_description),left(v_source_type,80),
    left(v_source_id,200),v_fingerprint,auth.uid()
  );

  for v_item in select value from jsonb_array_elements(p_lines) loop
    v_line:=v_line+1;
    select * into v_account from own_business.chart_of_accounts
      where id=(v_item->>'account_id')::uuid and status='active';
    if not found then raise exception 'Journal account is not active' using errcode='P0002'; end if;
    v_d:=round(coalesce((v_item->>'debit')::numeric,0),2);
    v_c:=round(coalesce((v_item->>'credit')::numeric,0),2);
    if v_d<0 or v_c<0 or (v_d>0 and v_c>0) or (v_d=0 and v_c=0) then
      raise exception 'Each journal line must contain either a positive debit or positive credit' using errcode='22023';
    end if;
    insert into own_business.journal_lines(journal_entry_id,line_number,account_id,description,debit,credit,cost_center)
    values(v_id,v_line,v_account.id,left(coalesce(v_item->>'description',''),500),v_d,v_c,left(coalesce(v_item->>'cost_center',''),80));
    v_debit:=v_debit+v_d; v_credit:=v_credit+v_c;
  end loop;
  if v_debit<=0 or v_debit<>v_credit then raise exception 'Journal debit and credit totals must balance exactly' using errcode='22023'; end if;
  update own_business.journal_entries set total_debit=v_debit,total_credit=v_credit where id=v_id;
  insert into own_business.journal_events(journal_entry_id,event_type,actor_id)
  values(v_id,'created',auth.uid());
  if v_source_type in ('own_collection_settlement','own_collection_settlement_reversal') then
    insert into own_business.journal_events(journal_entry_id,event_type,actor_id,reason)
    values(v_id,'source_linked',auth.uid(),'Source: '||v_source_type||' / '||v_source_id);
  end if;
  return v_id;
end;
$$;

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
      when j.source_type='own_collection_settlement' then coalesce((
        select jsonb_build_object(
          'status','linked','source_type',j.source_type,'source_id',j.source_id,
          'record_id',s.id,'label',s.provider||' • '||s.batch_reference,
          'record_status','recorded','amount',s.gross_allocated_amount,
          'source_date',s.created_at,'linked_journal_id',j.id
        )
        from own_business.customer_collection_settlements s
        where s.id = case
          when j.source_id ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
            then j.source_id::uuid
          else null
        end
      ), jsonb_build_object(
        'status','missing_record','source_type',j.source_type,'source_id',j.source_id
      ))
      when j.source_type='own_collection_settlement_reversal' then coalesce((
        select jsonb_build_object(
          'status','linked','source_type',j.source_type,'source_id',j.source_id,
          'record_id',r.id,'label',r.reversal_reference,'record_status','recorded',
          'amount',r.total_reversed_amount,'source_date',r.created_at,'linked_journal_id',j.id
        )
        from own_business.customer_collection_settlement_reversals r
        where r.id = case
          when j.source_id ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
            then j.source_id::uuid
          else null
        end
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

revoke all on function private.admin_get_own_journal_detail(uuid) from public,anon,authenticated;
grant execute on function private.admin_get_own_journal_detail(uuid) to authenticated;


create or replace function public.admin_create_own_source_journal_entry(
  p_period_id uuid,p_journal_date date,p_description text,p_lines jsonb,
  p_source_type text,p_source_id text
) returns uuid
language sql
security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
  select private.admin_create_own_journal_entry(
    p_period_id,p_journal_date,p_description,p_lines,p_source_type,p_source_id
  )
$$;

revoke all on function public.admin_create_own_source_journal_entry(uuid,date,text,jsonb,text,text)
  from public,anon;
grant execute on function public.admin_create_own_source_journal_entry(uuid,date,text,jsonb,text,text)
  to authenticated;

comment on function private.admin_create_own_journal_entry(uuid,date,text,jsonb,text,text) is
'Creates a balanced Own Business journal draft. Settlement and settlement-reversal source links are Finance-authorized, source-validated and idempotent by exact draft fingerprint; account mapping and posting remain under the existing manual journal approval lifecycle.';
comment on function private.admin_get_own_journal_detail(uuid) is
'Finance-authorized Own journal detail with expense, journal-reversal, collection-settlement and settlement-reversal source lineage.';
