-- Own Business: idempotent source-linked journal draft creation for collection settlements.
-- This does not infer account mappings and never submits, approves, or posts a journal.

alter table own_business.journal_entries
  add column if not exists source_payload_fingerprint text;

alter table own_business.journal_events
  drop constraint if exists journal_events_event_type_check;

alter table own_business.journal_events
  add constraint journal_events_event_type_check
  check (event_type in ('created','source_linked','submitted','approved','rejected','posted','reversed'));

create or replace function private.admin_create_own_source_journal_entry(
  p_period_id uuid,
  p_journal_date date,
  p_description text,
  p_lines jsonb,
  p_source_type text,
  p_source_id text
) returns uuid
language plpgsql
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_existing own_business.journal_entries%rowtype;
  v_lines jsonb;
  v_fingerprint text;
  v_id uuid;
begin
  if not private.can_manage_finance() then
    raise exception 'Finance permission required' using errcode='42501';
  end if;
  if p_source_type not in ('own_collection_settlement','own_collection_settlement_reversal')
     or nullif(btrim(p_source_id),'') is null or length(p_source_id)>200 then
    raise exception 'Unsupported or incomplete Own collection journal source' using errcode='22023';
  end if;
  if jsonb_typeof(p_lines)<>'array' or jsonb_array_length(p_lines) not between 2 and 100 then
    raise exception 'Journal must contain between 2 and 100 lines' using errcode='22023';
  end if;

  perform pg_advisory_xact_lock(hashtextextended(
    'own-journal-source:'||p_source_type||':'||btrim(p_source_id),0
  ));

  select coalesce(jsonb_agg(jsonb_build_object(
    'account_id',(x.value->>'account_id')::uuid,
    'debit',round(coalesce((x.value->>'debit')::numeric,0),2),
    'credit',round(coalesce((x.value->>'credit')::numeric,0),2),
    'description',left(coalesce(x.value->>'description',''),500),
    'cost_center',left(coalesce(x.value->>'cost_center',''),80)
  ) order by x.ordinality),'[]'::jsonb)
  into v_lines
  from jsonb_array_elements(p_lines) with ordinality as x(value,ordinality);

  v_fingerprint:=md5(jsonb_build_object(
    'period_id',p_period_id,
    'journal_date',p_journal_date,
    'description',btrim(coalesce(p_description,'')),
    'lines',v_lines
  )::text);

  select * into v_existing
  from own_business.journal_entries
  where source_type=p_source_type and source_id=btrim(p_source_id)
  for update;

  if found then
    if v_existing.source_payload_fingerprint is not null
       and v_existing.source_payload_fingerprint=v_fingerprint then
      return v_existing.id;
    end if;
    raise exception 'This source is already linked to a journal with a different or legacy payload; open the existing journal before making changes'
      using errcode='23505';
  end if;

  v_id:=private.admin_create_own_journal_entry(
    p_period_id,p_journal_date,p_description,v_lines,p_source_type,btrim(p_source_id)
  );

  update own_business.journal_entries
  set source_payload_fingerprint=v_fingerprint
  where id=v_id;

  insert into own_business.journal_events(journal_entry_id,event_type,actor_id,reason)
  values(v_id,'source_linked',auth.uid(),
    left('source_type='||p_source_type||'; source_id='||btrim(p_source_id),2000));

  return v_id;
end;
$$;

revoke all on function private.admin_create_own_source_journal_entry(uuid,date,text,jsonb,text,text)
  from public,anon,authenticated;
grant execute on function private.admin_create_own_source_journal_entry(uuid,date,text,jsonb,text,text)
  to authenticated;

create or replace function public.admin_create_own_source_journal_entry(
  p_period_id uuid,p_journal_date date,p_description text,p_lines jsonb,
  p_source_type text,p_source_id text
) returns uuid
language sql
security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$
  select private.admin_create_own_source_journal_entry($1,$2,$3,$4,$5,$6)
$$;

revoke all on function public.admin_create_own_source_journal_entry(uuid,date,text,jsonb,text,text)
  from public,anon;
grant execute on function public.admin_create_own_source_journal_entry(uuid,date,text,jsonb,text,text)
  to authenticated;

comment on column own_business.journal_entries.source_payload_fingerprint is
'Canonical normalized source-journal draft payload fingerprint used to make settlement and reversal draft retries idempotent; it is not an account-mapping or posting authorization.';
comment on function private.admin_create_own_source_journal_entry(uuid,date,text,jsonb,text,text) is
'Finance-authorized idempotent Own collection settlement/reversal journal draft creation. Same source and same payload returns the existing draft; changed payload is rejected. Uses existing open-period and balanced journal checks and never posts.';
