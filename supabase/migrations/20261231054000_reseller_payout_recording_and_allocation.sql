-- Reseller payout recording and allocation: actual operator-entered records only.
-- This migration never confirms payables and never creates automatic payout allocations.
alter table public.reseller_payouts add column if not exists request_id uuid;
alter table public.reseller_payouts add column if not exists request_fingerprint text;
update public.reseller_payouts
set request_id=coalesce(request_id,gen_random_uuid()),
    request_fingerprint=coalesce(nullif(request_fingerprint,''),md5('legacy|'||id::text))
where request_id is null or request_fingerprint is null or request_fingerprint='';
alter table public.reseller_payouts
  alter column request_id set default gen_random_uuid(),
  alter column request_id set not null,
  alter column request_fingerprint set not null;
create unique index if not exists reseller_payouts_request_id_unique
  on public.reseller_payouts(request_id);

alter table public.reseller_payout_allocations add column if not exists request_id uuid;
alter table public.reseller_payout_allocations add column if not exists request_fingerprint text;
update public.reseller_payout_allocations
set request_id=coalesce(request_id,gen_random_uuid()),
    request_fingerprint=coalesce(nullif(request_fingerprint,''),md5('legacy|'||id::text))
where request_id is null or request_fingerprint is null or request_fingerprint='';
alter table public.reseller_payout_allocations
  alter column request_id set default gen_random_uuid(),
  alter column request_id set not null,
  alter column request_fingerprint set not null;
create unique index if not exists reseller_payout_allocations_request_id_unique
  on public.reseller_payout_allocations(request_id);

-- Multiple partial allocation events for one payout/payable pair are valid; request_id provides idempotency.
alter table public.reseller_payout_allocations
  drop constraint if exists reseller_payout_allocations_payout_id_payable_id_key;

create or replace function private.prevent_reseller_payout_event_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,pg_temp
as $$ begin
  raise exception 'Reseller payout and allocation records are immutable; use an approved adjustment workflow' using errcode='55000';
end $$;
revoke all on function private.prevent_reseller_payout_event_mutation() from public,anon,authenticated;

drop trigger if exists reseller_payouts_immutable on public.reseller_payouts;
create trigger reseller_payouts_immutable before update or delete
on public.reseller_payouts for each row
execute function private.prevent_reseller_payout_event_mutation();
drop trigger if exists reseller_payout_allocations_immutable on public.reseller_payout_allocations;
create trigger reseller_payout_allocations_immutable before update or delete
on public.reseller_payout_allocations for each row
execute function private.prevent_reseller_payout_event_mutation();

create or replace function private.admin_record_reseller_payout_v2(
  p_request_id uuid,p_reseller_id uuid,p_amount numeric,p_method text,
  p_transaction_ref text default '',p_note text default ''
)
returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_method text:=btrim(coalesce(p_method,''));
  v_reference text:=btrim(coalesce(p_transaction_ref,''));
  v_note text:=btrim(coalesce(p_note,''));
  v_fingerprint text;
  v_existing public.reseller_payouts%rowtype;
  v_id uuid;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_request_id is null or p_reseller_id is null
     or p_amount is null or p_amount<=0 or p_amount::text !~ '^[0-9]+(\\.[0-9]{1,2})?$'
     or length(v_method) not between 1 and 80
     or length(v_reference)>200 or length(v_note)>2000 then
    raise exception 'Reseller payout details are invalid' using errcode='22023';
  end if;
  if not exists(select 1 from public.reseller_profiles where user_id=p_reseller_id) then
    raise exception 'Reseller profile not found' using errcode='P0002';
  end if;
  v_fingerprint:=md5(concat_ws('|',p_reseller_id::text,p_amount::numeric(14,2)::text,v_method,v_reference,v_note));
  select * into v_existing from public.reseller_payouts where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Reseller payout request ID reused with different payload' using errcode='23505';
    end if;
    return v_existing.id;
  end if;
  insert into public.reseller_payouts(
    request_id,request_fingerprint,reseller_id,amount,method,transaction_ref,paid_at,note,recorded_by
  ) values(
    p_request_id,v_fingerprint,p_reseller_id,p_amount,v_method,v_reference,now(),v_note,auth.uid()
  ) on conflict(request_id) do nothing returning id into v_id;
  if v_id is null then
    select * into v_existing from public.reseller_payouts where request_id=p_request_id for update;
    if not found or v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Reseller payout request conflict' using errcode='23505';
    end if;
    return v_existing.id;
  end if;
  return v_id;
end;
$$;

create or replace function private.admin_allocate_reseller_payout_v2(
  p_request_id uuid,p_payout_id uuid,p_payable_id uuid,p_amount numeric
)
returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_payout public.reseller_payouts%rowtype;
  v_payable public.reseller_margin_payables%rowtype;
  v_existing public.reseller_payout_allocations%rowtype;
  v_payout_allocated numeric(14,2);
  v_payable_allocated numeric(14,2);
  v_payout_remaining numeric(14,2);
  v_payable_remaining numeric(14,2);
  v_fingerprint text;
  v_id uuid;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_request_id is null or p_payout_id is null or p_payable_id is null
     or p_amount is null or p_amount<=0 or p_amount::text !~ '^[0-9]+(\\.[0-9]{1,2})?$' then
    raise exception 'Reseller payout allocation details are invalid' using errcode='22023';
  end if;
  v_fingerprint:=md5(concat_ws('|',p_payout_id::text,p_payable_id::text,p_amount::numeric(14,2)::text));
  select * into v_existing from public.reseller_payout_allocations where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Allocation request ID reused with different payload' using errcode='23505';
    end if;
    return v_existing.id;
  end if;

  select * into v_payout from public.reseller_payouts where id=p_payout_id for update;
  if not found then raise exception 'Payout record not found' using errcode='P0002'; end if;
  select * into v_payable from public.reseller_margin_payables where id=p_payable_id for update;
  if not found then raise exception 'Payable record not found' using errcode='P0002'; end if;
  if v_payout.reseller_id<>v_payable.reseller_id then
    raise exception 'Payout and payable must belong to the same Reseller' using errcode='22023';
  end if;
  if not v_payable.payable_confirmed then
    raise exception 'Only explicitly confirmed payable records can receive payout allocation' using errcode='22023';
  end if;

  select coalesce(sum(a.amount),0) into v_payout_allocated
  from public.reseller_payout_allocations a where a.payout_id=p_payout_id;
  select coalesce(sum(a.amount),0) into v_payable_allocated
  from public.reseller_payout_allocations a where a.payable_id=p_payable_id;
  v_payout_remaining:=greatest(v_payout.amount-v_payout_allocated,0);
  v_payable_remaining:=greatest(v_payable.margin_snapshot_amount-v_payable_allocated,0);
  if p_amount>v_payout_remaining or p_amount>v_payable_remaining then
    raise exception 'Allocation exceeds the remaining payout or confirmed payable amount' using errcode='22023';
  end if;

  insert into public.reseller_payout_allocations(
    request_id,request_fingerprint,payout_id,payable_id,amount,allocated_by,allocated_at
  ) values(
    p_request_id,v_fingerprint,p_payout_id,p_payable_id,p_amount,auth.uid(),now()
  ) on conflict(request_id) do nothing returning id into v_id;
  if v_id is null then
    select * into v_existing from public.reseller_payout_allocations where request_id=p_request_id for update;
    if not found or v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Allocation request conflict' using errcode='23505';
    end if;
    return v_existing.id;
  end if;
  return v_id;
end;
$$;

revoke all on function private.admin_record_reseller_payout_v2(uuid,uuid,numeric,text,text,text),
  private.admin_allocate_reseller_payout_v2(uuid,uuid,uuid,numeric)
  from public,anon,authenticated;
grant execute on function private.admin_record_reseller_payout_v2(uuid,uuid,numeric,text,text,text),
  private.admin_allocate_reseller_payout_v2(uuid,uuid,uuid,numeric)
  to authenticated;

create or replace function public.admin_record_reseller_payout_v2(
  p_request_id uuid,p_reseller_id uuid,p_amount numeric,p_method text,
  p_transaction_ref text default '',p_note text default ''
)
returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_record_reseller_payout_v2($1,$2,$3,$4,$5,$6) $$;

create or replace function public.admin_allocate_reseller_payout_v2(
  p_request_id uuid,p_payout_id uuid,p_payable_id uuid,p_amount numeric
)
returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_allocate_reseller_payout_v2($1,$2,$3,$4) $$;

revoke all on function public.admin_record_reseller_payout_v2(uuid,uuid,numeric,text,text,text),
  public.admin_allocate_reseller_payout_v2(uuid,uuid,uuid,numeric)
  from public,anon;
grant execute on function public.admin_record_reseller_payout_v2(uuid,uuid,numeric,text,text,text),
  public.admin_allocate_reseller_payout_v2(uuid,uuid,uuid,numeric)
  to authenticated;

comment on table public.reseller_payouts is
'Operator-recorded actual Reseller payout. Recording does not auto-allocate to payable or confirm margin.';
comment on table public.reseller_payout_allocations is
'Append-only manual allocation of actual payout to explicitly confirmed payable records.';
