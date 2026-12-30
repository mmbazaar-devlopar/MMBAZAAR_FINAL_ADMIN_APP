-- Payout evidence register and read-only reseller settlement statements.
-- Evidence registration/review never creates, confirms, or changes a payout.
create table if not exists public.reseller_payout_evidence (
  id uuid primary key default gen_random_uuid(),
  payout_id uuid not null references public.reseller_payouts(id) on delete restrict,
  reseller_id uuid not null references public.reseller_profiles(user_id) on delete restrict,
  evidence_type text not null check (evidence_type in ('bank_transfer','mobile_financial_service','cash_receipt','gateway_reference','other')),
  reference_value text not null check (length(btrim(reference_value)) between 3 and 240),
  description text not null default '' check (length(description) <= 2000),
  storage_object_path text not null default '',
  status text not null default 'submitted' check (status in ('submitted','accepted','rejected')),
  submitted_by uuid not null references auth.users(id),
  reviewed_by uuid references auth.users(id),
  reviewed_at timestamptz,
  review_note text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint reseller_payout_evidence_review_state check (
    (status='submitted' and reviewed_by is null and reviewed_at is null)
    or (status in ('accepted','rejected') and reviewed_by is not null and reviewed_at is not null and length(btrim(review_note))>=4)
  ),
  constraint reseller_payout_evidence_private_path check (
    storage_object_path='' or (
      storage_object_path not like 'http://%' and storage_object_path not like 'https://%'
      and storage_object_path not like '/%' and position('..' in storage_object_path)=0
      and storage_object_path like ('reseller-payouts/' || payout_id::text || '/%')
    )
  )
);
create index if not exists reseller_payout_evidence_payout_created_idx
  on public.reseller_payout_evidence(payout_id,created_at desc);
create index if not exists reseller_payout_evidence_status_created_idx
  on public.reseller_payout_evidence(status,created_at desc);

create table if not exists public.reseller_payout_evidence_events (
  id uuid primary key default gen_random_uuid(),
  evidence_id uuid not null references public.reseller_payout_evidence(id) on delete restrict,
  event_type text not null check (event_type in ('submitted','accepted','rejected')),
  previous_status text not null default '',
  new_status text not null,
  note text not null default '',
  actor_id uuid not null references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists reseller_payout_evidence_events_evidence_idx
  on public.reseller_payout_evidence_events(evidence_id,created_at,id);

alter table public.reseller_payout_evidence enable row level security;
alter table public.reseller_payout_evidence_events enable row level security;
create policy reseller_payout_evidence_finance_read on public.reseller_payout_evidence
  for select to authenticated using (private.can_manage_finance());
create policy reseller_payout_evidence_events_finance_read on public.reseller_payout_evidence_events
  for select to authenticated using (private.can_manage_finance());
revoke all on public.reseller_payout_evidence,public.reseller_payout_evidence_events from public,anon,authenticated;
grant select on public.reseller_payout_evidence,public.reseller_payout_evidence_events to authenticated;

create or replace function public.admin_register_reseller_payout_evidence(
  p_payout_id uuid,p_evidence_type text,p_reference_value text,
  p_description text default '',p_storage_object_path text default ''
) returns uuid
language plpgsql security definer
set search_path='pg_catalog','public','private','pg_temp'
as $$
declare v_payout public.reseller_payouts%rowtype; v_id uuid; v_path text;
begin
  if not private.can_manage_finance() then raise exception 'finance access required' using errcode='42501'; end if;
  select * into v_payout from public.reseller_payouts where id=p_payout_id for share;
  if not found then raise exception 'payout not found' using errcode='P0002'; end if;
  if p_evidence_type not in ('bank_transfer','mobile_financial_service','cash_receipt','gateway_reference','other')
     or length(btrim(coalesce(p_reference_value,''))) not between 3 and 240
     or length(coalesce(p_description,''))>2000 then
    raise exception 'evidence details are invalid' using errcode='22023';
  end if;
  v_path:=btrim(coalesce(p_storage_object_path,''));
  if v_path<>'' and (
    v_path not like ('reseller-payouts/'||p_payout_id::text||'/%')
    or v_path like 'http://%' or v_path like 'https://%' or v_path like '/%'
    or position('..' in v_path)>0
  ) then raise exception 'private evidence object path is invalid' using errcode='22023'; end if;
  insert into public.reseller_payout_evidence(
    payout_id,reseller_id,evidence_type,reference_value,description,storage_object_path,submitted_by
  ) values (
    p_payout_id,v_payout.reseller_id,p_evidence_type,btrim(p_reference_value),
    btrim(coalesce(p_description,'')),v_path,(select auth.uid())
  ) returning id into v_id;
  insert into public.reseller_payout_evidence_events(evidence_id,event_type,new_status,note,actor_id)
  values(v_id,'submitted','submitted',btrim(coalesce(p_description,'')),(select auth.uid()));
  return v_id;
end $$;

create or replace function public.admin_review_reseller_payout_evidence(
  p_evidence_id uuid,p_expected_status text,p_decision text,p_review_note text
) returns uuid
language plpgsql security definer
set search_path='pg_catalog','public','private','pg_temp'
as $$
declare v_row public.reseller_payout_evidence%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'finance access required' using errcode='42501'; end if;
  select * into v_row from public.reseller_payout_evidence where id=p_evidence_id for update;
  if not found then raise exception 'evidence not found' using errcode='P0002'; end if;
  if v_row.status<>p_expected_status or v_row.status<>'submitted' then
    raise exception 'evidence status changed; refresh before review' using errcode='40001';
  end if;
  if p_decision not in ('accepted','rejected') or length(btrim(coalesce(p_review_note,'')))<4 then
    raise exception 'decision and review reason are required' using errcode='22023';
  end if;
  update public.reseller_payout_evidence
  set status=p_decision,reviewed_by=(select auth.uid()),reviewed_at=now(),
      review_note=btrim(p_review_note),updated_at=now()
  where id=p_evidence_id;
  insert into public.reseller_payout_evidence_events(
    evidence_id,event_type,previous_status,new_status,note,actor_id
  ) values(p_evidence_id,p_decision,v_row.status,p_decision,btrim(p_review_note),(select auth.uid()));
  return p_evidence_id;
end $$;

create or replace function public.admin_get_reseller_payout_evidence()
returns jsonb language plpgsql stable security definer
set search_path=''
as $$
declare v_rows jsonb; v_count bigint;
begin
  if not private.can_manage_finance() then raise exception 'finance access required' using errcode='42501'; end if;
  select count(*) into v_count from public.reseller_payout_evidence;
  select coalesce(jsonb_agg(to_jsonb(q) order by q.created_at desc,q.id desc),'[]'::jsonb)
  into v_rows from (
    select e.id,e.payout_id,e.reseller_id,e.evidence_type,e.reference_value,e.description,
      e.storage_object_path,e.status,e.submitted_by,e.reviewed_by,e.reviewed_at,
      e.review_note,e.created_at,
      coalesce(nullif(r.business_name,''),r.contact_phone,'রিসেলার') reseller_name,
      coalesce((select jsonb_agg(to_jsonb(ev) order by ev.created_at,ev.id)
        from public.reseller_payout_evidence_events ev where ev.evidence_id=e.id),'[]'::jsonb) events
    from public.reseller_payout_evidence e
    join public.reseller_profiles r on r.user_id=e.reseller_id
    order by e.created_at desc,e.id desc limit 500
  ) q;
  return jsonb_build_object('evidence',v_rows,'record_count',v_count,'truncated',v_count>500,'generated_at',now());
end $$;

create or replace function public.admin_get_reseller_settlement_statement(
  p_reseller_id uuid,p_from timestamptz default null,p_to timestamptz default null
) returns jsonb language plpgsql stable security definer
set search_path=''
as $$
declare v_name text; v_rows jsonb; v_payable numeric; v_payout numeric; v_count bigint;
begin
  if not private.can_manage_finance() then raise exception 'finance access required' using errcode='42501'; end if;
  if p_from is not null and p_to is not null and p_from>p_to then
    raise exception 'invalid statement period' using errcode='22023';
  end if;
  select coalesce(nullif(r.business_name,''),r.contact_phone,'রিসেলার') into v_name
  from public.reseller_profiles r where r.user_id=p_reseller_id;
  if not found then raise exception 'reseller not found' using errcode='P0002'; end if;

  with entries as (
    select p.created_at entry_at,'payable' entry_type,p.id record_id,p.order_id::text reference,
      p.margin_snapshot_amount amount,p.payable_confirmed confirmed,
      coalesce((select sum(a.amount) from public.reseller_payout_allocations a where a.payable_id=p.id),0) allocated,
      p.note description
    from public.reseller_margin_payables p
    where p.reseller_id=p_reseller_id and (p_from is null or p.created_at>=p_from)
      and (p_to is null or p.created_at<=p_to)
    union all
    select x.paid_at,'payout',x.id,x.transaction_ref,x.amount,true,
      coalesce((select sum(a.amount) from public.reseller_payout_allocations a where a.payout_id=x.id),0),
      concat_ws(' · ',x.method,x.note)
    from public.reseller_payouts x
    where x.reseller_id=p_reseller_id and (p_from is null or x.paid_at>=p_from)
      and (p_to is null or x.paid_at<=p_to)
  )
  select coalesce(jsonb_agg(jsonb_build_object(
    'entry_at',e.entry_at,'entry_type',e.entry_type,'record_id',e.record_id,
    'reference',e.reference,'amount',e.amount,'confirmed',e.confirmed,
    'allocated_amount',e.allocated,'description',e.description
  ) order by e.entry_at,e.record_id),'[]'::jsonb),
  coalesce(sum(case when e.entry_type='payable' and e.confirmed then e.amount else 0 end),0),
  coalesce(sum(case when e.entry_type='payout' then e.amount else 0 end),0),count(*)
  into v_rows,v_payable,v_payout,v_count from entries e;

  return jsonb_build_object('reseller_id',p_reseller_id,'reseller_name',v_name,
    'entries',v_rows,'confirmed_payable_total',v_payable,'recorded_payout_total',v_payout,
    'record_count',v_count,'generated_at',now(),
    'disclaimer','Statement is a read-only view of recorded payable and payout rows; payout records are not proof of cash receipt.');
end $$;

revoke all on function public.admin_register_reseller_payout_evidence(uuid,text,text,text,text) from public,anon;
revoke all on function public.admin_review_reseller_payout_evidence(uuid,text,text,text) from public,anon;
revoke all on function public.admin_get_reseller_payout_evidence() from public,anon;
revoke all on function public.admin_get_reseller_settlement_statement(uuid,timestamptz,timestamptz) from public,anon;
grant execute on function public.admin_register_reseller_payout_evidence(uuid,text,text,text,text) to authenticated;
grant execute on function public.admin_review_reseller_payout_evidence(uuid,text,text,text) to authenticated;
grant execute on function public.admin_get_reseller_payout_evidence() to authenticated;
grant execute on function public.admin_get_reseller_settlement_statement(uuid,timestamptz,timestamptz) to authenticated;
comment on table public.reseller_payout_evidence is
'Finance-controlled evidence metadata for existing payout records. Optional object paths refer only to private storage; no public URL is stored.';
comment on function public.admin_get_reseller_settlement_statement(uuid,timestamptz,timestamptz) is
'Read-only statement of source payable and payout records; it does not certify cash movement.';
