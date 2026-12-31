-- Posted Own journals are corrected only through a linked reversing journal.
create unique index if not exists own_journal_single_reversal_uidx
  on own_business.journal_entries(reversal_of) where reversal_of is not null;

create or replace function private.admin_create_own_journal_reversal(
  p_journal_entry_id uuid,p_reversal_date date,p_reason text
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_source own_business.journal_entries%rowtype;
  v_period own_business.accounting_periods%rowtype;
  v_id uuid:=gen_random_uuid();
  v_no text:='JRN-REV-'||to_char(clock_timestamp() at time zone 'UTC','YYYYMMDD')||'-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,8));
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if length(btrim(coalesce(p_reason,'')))<10 then raise exception 'Reversal reason must contain at least 10 characters' using errcode='22023'; end if;
  select * into v_source from own_business.journal_entries where id=p_journal_entry_id and status='posted' for update;
  if not found then raise exception 'Only a posted journal can be reversed' using errcode='55000'; end if;
  if exists(select 1 from own_business.journal_entries where reversal_of=p_journal_entry_id) then
    raise exception 'A reversal journal already exists for this entry' using errcode='23505';
  end if;
  select * into v_period from own_business.accounting_periods
    where status='open' and p_reversal_date between starts_on and ends_on for update;
  if not found then raise exception 'An open accounting period containing the reversal date is required' using errcode='55000'; end if;
  insert into own_business.journal_entries(
    id,journal_no,period_id,journal_date,description,source_type,source_id,status,
    total_debit,total_credit,created_by,reversal_of
  ) values(
    v_id,v_no,v_period.id,p_reversal_date,
    'Reversal of '||v_source.journal_no||': '||left(p_reason,1500),
    'journal_reversal',v_source.id::text,'draft',
    v_source.total_debit,v_source.total_credit,auth.uid(),v_source.id
  );
  insert into own_business.journal_lines(
    journal_entry_id,line_number,account_id,description,debit,credit,cost_center
  )
  select v_id,line_number,account_id,'Reversal: '||description,credit,debit,cost_center
  from own_business.journal_lines where journal_entry_id=v_source.id
  order by line_number;
  insert into own_business.journal_events(journal_entry_id,event_type,actor_id,reason)
  values(v_id,'created',auth.uid(),'Reversal of '||v_source.journal_no||': '||left(p_reason,1500));
  return v_id;
end;
$$;

create or replace function private.admin_post_own_journal_entry(p_journal_entry_id uuid)
returns void language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_entry own_business.journal_entries%rowtype;
  v_period own_business.accounting_periods%rowtype;
  v_debit numeric(18,2); v_credit numeric(18,2);
  v_source own_business.journal_entries%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  select * into v_entry from own_business.journal_entries where id=p_journal_entry_id for update;
  if not found or v_entry.status<>'approved' then raise exception 'Only an approved journal can be posted' using errcode='55000'; end if;
  select * into v_period from own_business.accounting_periods where id=v_entry.period_id and status='open' for update;
  if not found or v_entry.journal_date not between v_period.starts_on and v_period.ends_on then
    raise exception 'Journal accounting period is locked or invalid' using errcode='55000';
  end if;
  select coalesce(sum(debit),0),coalesce(sum(credit),0) into v_debit,v_credit
    from own_business.journal_lines where journal_entry_id=p_journal_entry_id;
  if v_debit<=0 or v_debit<>v_credit or v_debit<>v_entry.total_debit then
    raise exception 'Journal lines no longer balance to the approved totals' using errcode='23514';
  end if;
  if v_entry.reversal_of is not null then
    select * into v_source from own_business.journal_entries
      where id=v_entry.reversal_of and status='posted' for update;
    if not found then raise exception 'Original posted journal is unavailable for reversal' using errcode='55000'; end if;
    if exists(select 1 from own_business.journal_entries where reversal_of=v_source.id and status='posted') then
      raise exception 'Original journal already has a posted reversal' using errcode='23505';
    end if;
  end if;
  update own_business.journal_entries set status='posted',posted_by=auth.uid(),posted_at=now(),updated_at=now()
    where id=p_journal_entry_id;
  if v_entry.reversal_of is not null then
    update own_business.journal_entries set status='reversed',updated_at=now()
      where id=v_entry.reversal_of and status='posted';
  end if;
  insert into own_business.journal_events(journal_entry_id,event_type,actor_id)
  values(p_journal_entry_id,'posted',auth.uid());
  if v_entry.reversal_of is not null then
    insert into own_business.journal_events(journal_entry_id,event_type,actor_id,reason)
    values(v_entry.reversal_of,'reversed',auth.uid(),'Reversed by '||v_entry.journal_no);
  end if;
end;
$$;

revoke all on function private.admin_create_own_journal_reversal(uuid,date,text)
from public,anon,authenticated;
grant execute on function private.admin_create_own_journal_reversal(uuid,date,text)
to authenticated;
create or replace function public.admin_create_own_journal_reversal(
  p_journal_entry_id uuid,p_reversal_date date,p_reason text
) returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_own_journal_reversal($1,$2,$3) $$;
revoke all on function public.admin_create_own_journal_reversal(uuid,date,text) from public,anon;
grant execute on function public.admin_create_own_journal_reversal(uuid,date,text) to authenticated;
