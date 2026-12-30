-- Own statement dispute and chargeback case ledger. Case events never mutate collections or settlements.
create table if not exists own_business.collection_statement_disputes (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check (request_fingerprint ~ '^[0-9a-f]{32}$'),
  import_id uuid not null references own_business.collection_statement_imports(id) on delete restrict,
  statement_row_id uuid not null references own_business.collection_statement_rows(id) on delete restrict,
  collection_id uuid references own_business.customer_collections(id) on delete restrict,
  dispute_type text not null check (dispute_type in (
    'duplicate_reference','amount_mismatch','missing_collection',
    'unrecognized_transaction','fee_variance','chargeback','other'
  )),
  subject text not null check (length(btrim(subject)) between 4 and 160),
  description text not null check (length(btrim(description)) between 10 and 4000),
  opened_by uuid references auth.users(id) on delete set null,
  opened_at timestamptz not null default now()
);

create index if not exists own_statement_disputes_import_idx
  on own_business.collection_statement_disputes(import_id,opened_at desc);
create index if not exists own_statement_disputes_row_idx
  on own_business.collection_statement_disputes(statement_row_id,opened_at desc);

create table if not exists own_business.collection_statement_dispute_events (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check (request_fingerprint ~ '^[0-9a-f]{32}$'),
  dispute_id uuid not null references own_business.collection_statement_disputes(id) on delete restrict,
  event_type text not null check (event_type in ('opened','under_review','resolved','rejected')),
  previous_status text check (previous_status is null or previous_status in ('open','under_review','resolved','rejected')),
  new_status text not null check (new_status in ('open','under_review','resolved','rejected')),
  note text not null check (length(btrim(note)) between 1 and 4000),
  actor_id uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now()
);

create table if not exists own_business.collection_statement_dispute_evidence (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check (request_fingerprint ~ '^[0-9a-f]{32}$'),
  dispute_id uuid not null references own_business.collection_statement_disputes(id) on delete restrict,
  evidence_id uuid not null references own_business.collection_statement_evidence(id) on delete restrict,
  note text not null default '' check (length(note) <= 1000),
  actor_id uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now(),
  unique(dispute_id,evidence_id)
);

create index if not exists own_statement_dispute_events_idx
  on own_business.collection_statement_dispute_events(dispute_id,created_at,id);
create index if not exists own_statement_dispute_evidence_idx
  on own_business.collection_statement_dispute_evidence(dispute_id,created_at desc);

alter table own_business.collection_statement_disputes enable row level security;
alter table own_business.collection_statement_dispute_events enable row level security;
alter table own_business.collection_statement_dispute_evidence enable row level security;
revoke all on own_business.collection_statement_disputes,
  own_business.collection_statement_dispute_events,
  own_business.collection_statement_dispute_evidence
from public,anon,authenticated;

create or replace function private.prevent_own_statement_dispute_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Statement dispute records are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_statement_dispute_mutation() from public,anon,authenticated;

drop trigger if exists own_statement_disputes_immutable on own_business.collection_statement_disputes;
create trigger own_statement_disputes_immutable before update or delete
on own_business.collection_statement_disputes for each row
execute function private.prevent_own_statement_dispute_mutation();
drop trigger if exists own_statement_dispute_events_immutable on own_business.collection_statement_dispute_events;
create trigger own_statement_dispute_events_immutable before update or delete
on own_business.collection_statement_dispute_events for each row
execute function private.prevent_own_statement_dispute_mutation();
drop trigger if exists own_statement_dispute_evidence_immutable on own_business.collection_statement_dispute_evidence;
create trigger own_statement_dispute_evidence_immutable before update or delete
on own_business.collection_statement_dispute_evidence for each row
execute function private.prevent_own_statement_dispute_mutation();

create or replace function private.admin_create_own_statement_dispute(
  p_request_id uuid,p_import_id uuid,p_statement_row_id uuid,p_collection_id uuid,
  p_dispute_type text,p_subject text,p_description text
)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_subject text:=btrim(coalesce(p_subject,''));
  v_description text:=btrim(coalesce(p_description,''));
  v_fingerprint text;
  v_existing own_business.collection_statement_disputes%rowtype;
  v_dispute_id uuid;
  v_event_request uuid;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_request_id is null or p_import_id is null or p_statement_row_id is null
     or p_dispute_type not in ('duplicate_reference','amount_mismatch','missing_collection','unrecognized_transaction','fee_variance','chargeback','other')
     or length(v_subject) not between 4 and 160 or length(v_description) not between 10 and 4000 then
    raise exception 'Statement dispute details are invalid' using errcode='22023';
  end if;
  if not exists(select 1 from own_business.collection_statement_rows r where r.id=p_statement_row_id and r.import_id=p_import_id) then
    raise exception 'Statement row does not belong to the selected import' using errcode='22023';
  end if;
  if p_collection_id is not null and not exists(
    select 1 from own_business.collection_statement_rows r
    where r.id=p_statement_row_id and r.candidate_collection_id=p_collection_id
  ) then
    raise exception 'Linked collection is not the statement row candidate' using errcode='22023';
  end if;
  v_fingerprint:=md5(concat_ws('|',p_import_id::text,p_statement_row_id::text,
    coalesce(p_collection_id::text,''),p_dispute_type,v_subject,v_description));
  select * into v_existing from own_business.collection_statement_disputes where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Dispute request ID reused with different details' using errcode='23505';
    end if;
    return private.admin_get_own_statement_disputes(p_import_id);
  end if;

  insert into own_business.collection_statement_disputes(
    request_id,request_fingerprint,import_id,statement_row_id,collection_id,
    dispute_type,subject,description,opened_by
  ) values (
    p_request_id,v_fingerprint,p_import_id,p_statement_row_id,p_collection_id,
    p_dispute_type,v_subject,v_description,auth.uid()
  ) returning id into v_dispute_id;

  v_event_request:=gen_random_uuid();
  insert into own_business.collection_statement_dispute_events(
    request_id,request_fingerprint,dispute_id,event_type,previous_status,new_status,note,actor_id
  ) values (
    v_event_request,md5(v_dispute_id::text||'|opened'),v_dispute_id,
    'opened',null,'open',v_description,auth.uid()
  );
  return private.admin_get_own_statement_disputes(p_import_id);
end;
$$;

create or replace function private.admin_update_own_statement_dispute(
  p_request_id uuid,p_dispute_id uuid,p_expected_status text,p_new_status text,p_reason text
)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_reason text:=btrim(coalesce(p_reason,''));
  v_import_id uuid;
  v_current text;
  v_fingerprint text;
  v_existing own_business.collection_statement_dispute_events%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_request_id is null or p_dispute_id is null
     or p_expected_status not in ('open','under_review','resolved','rejected')
     or p_new_status not in ('under_review','resolved','rejected')
     or length(v_reason) not between 4 and 4000 then
    raise exception 'Dispute status update details are invalid' using errcode='22023';
  end if;
  v_fingerprint:=md5(concat_ws('|',p_dispute_id::text,p_expected_status,p_new_status,v_reason));
  select * into v_existing from own_business.collection_statement_dispute_events where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Dispute event request ID reused with different details' using errcode='23505';
    end if;
    select import_id into v_import_id from own_business.collection_statement_disputes where id=p_dispute_id;
    return private.admin_get_own_statement_disputes(v_import_id);
  end if;

  select d.import_id into v_import_id
  from own_business.collection_statement_disputes d
  where d.id=p_dispute_id for update;
  if v_import_id is null then raise exception 'Statement dispute not found' using errcode='P0002'; end if;
  select e.new_status into v_current
  from own_business.collection_statement_dispute_events e
  where e.dispute_id=p_dispute_id order by e.created_at desc,e.id desc limit 1;
  if v_current is distinct from p_expected_status then
    raise exception 'Dispute status changed; refresh before retry' using errcode='40001';
  end if;
  if not (
    (v_current='open' and p_new_status in ('under_review','resolved','rejected')) or
    (v_current='under_review' and p_new_status in ('resolved','rejected'))
  ) then
    raise exception 'Unsupported dispute status transition' using errcode='22023';
  end if;
  insert into own_business.collection_statement_dispute_events(
    request_id,request_fingerprint,dispute_id,event_type,previous_status,new_status,note,actor_id
  ) values (
    p_request_id,v_fingerprint,p_dispute_id,p_new_status,v_current,p_new_status,v_reason,auth.uid()
  );
  return private.admin_get_own_statement_disputes(v_import_id);
end;
$$;

create or replace function private.admin_attach_own_statement_dispute_evidence(
  p_request_id uuid,p_dispute_id uuid,p_evidence_id uuid,p_note text
)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_import_id uuid;
  v_note text:=btrim(coalesce(p_note,''));
  v_fingerprint text;
  v_existing own_business.collection_statement_dispute_evidence%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_request_id is null or p_dispute_id is null or p_evidence_id is null or length(v_note)>1000 then
    raise exception 'Dispute evidence link details are invalid' using errcode='22023';
  end if;
  select d.import_id into v_import_id from own_business.collection_statement_disputes d where d.id=p_dispute_id;
  if v_import_id is null then raise exception 'Statement dispute not found' using errcode='P0002'; end if;
  if not exists(
    select 1 from own_business.collection_statement_evidence e
    where e.id=p_evidence_id and e.import_id=v_import_id
      and coalesce((select ev.new_status from own_business.collection_statement_evidence_events ev
        where ev.evidence_id=e.id order by ev.created_at desc,ev.id desc limit 1),'submitted')<>'archived'
  ) then
    raise exception 'Evidence must belong to this import and must not be archived' using errcode='22023';
  end if;
  v_fingerprint:=md5(concat_ws('|',p_dispute_id::text,p_evidence_id::text,v_note));
  select * into v_existing from own_business.collection_statement_dispute_evidence where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Dispute evidence request ID reused with different details' using errcode='23505';
    end if;
    return private.admin_get_own_statement_disputes(v_import_id);
  end if;
  insert into own_business.collection_statement_dispute_evidence(
    request_id,request_fingerprint,dispute_id,evidence_id,note,actor_id
  ) values(p_request_id,v_fingerprint,p_dispute_id,p_evidence_id,v_note,auth.uid());
  return private.admin_get_own_statement_disputes(v_import_id);
end;
$$;

create or replace function private.admin_get_own_statement_disputes(p_import_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_import_id is null then raise exception 'Import ID is required' using errcode='22023'; end if;
  select coalesce(jsonb_agg(jsonb_build_object(
    'dispute_id',d.id,'import_id',d.import_id,'statement_row_id',d.statement_row_id,
    'collection_id',d.collection_id,'dispute_type',d.dispute_type,
    'subject',d.subject,'description',d.description,'opened_by',d.opened_by,
    'opened_at',d.opened_at,
    'status',coalesce((select e.new_status from own_business.collection_statement_dispute_events e
      where e.dispute_id=d.id order by e.created_at desc,e.id desc limit 1),'open'),
    'events',coalesce((select jsonb_agg(jsonb_build_object(
      'event_id',e.id,'event_type',e.event_type,'previous_status',e.previous_status,
      'new_status',e.new_status,'note',e.note,'actor_id',e.actor_id,'created_at',e.created_at
    ) order by e.created_at,e.id) from own_business.collection_statement_dispute_events e where e.dispute_id=d.id),'[]'::jsonb),
    'evidence',coalesce((select jsonb_agg(jsonb_build_object(
      'link_id',de.id,'evidence_id',e.id,'file_name',e.file_name,
      'evidence_type',e.evidence_type,'sha256',e.sha256,
      'note',de.note,'linked_by',de.actor_id,'linked_at',de.created_at
    ) order by de.created_at desc) from own_business.collection_statement_dispute_evidence de
      join own_business.collection_statement_evidence e on e.id=de.evidence_id
      where de.dispute_id=d.id),'[]'::jsonb)
  ) order by d.opened_at desc,d.id desc),'[]'::jsonb)
  into v_rows from own_business.collection_statement_disputes d where d.import_id=p_import_id;
  return jsonb_build_object('import_id',p_import_id,'disputes',v_rows);
end;
$$;

revoke all on function private.admin_create_own_statement_dispute(uuid,uuid,uuid,uuid,text,text,text),
  private.admin_update_own_statement_dispute(uuid,uuid,text,text,text),
  private.admin_attach_own_statement_dispute_evidence(uuid,uuid,uuid,text),
  private.admin_get_own_statement_disputes(uuid) from public,anon,authenticated;
grant execute on function private.admin_create_own_statement_dispute(uuid,uuid,uuid,uuid,text,text,text),
  private.admin_update_own_statement_dispute(uuid,uuid,text,text,text),
  private.admin_attach_own_statement_dispute_evidence(uuid,uuid,uuid,text),
  private.admin_get_own_statement_disputes(uuid) to authenticated;

create or replace function public.admin_create_own_statement_dispute(
  p_request_id uuid,p_import_id uuid,p_statement_row_id uuid,p_collection_id uuid,
  p_dispute_type text,p_subject text,p_description text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_create_own_statement_dispute(
  p_request_id,p_import_id,p_statement_row_id,p_collection_id,p_dispute_type,p_subject,p_description
) $$;

create or replace function public.admin_update_own_statement_dispute(
  p_request_id uuid,p_dispute_id uuid,p_expected_status text,p_new_status text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_update_own_statement_dispute(
  p_request_id,p_dispute_id,p_expected_status,p_new_status,p_reason
) $$;

create or replace function public.admin_attach_own_statement_dispute_evidence(
  p_request_id uuid,p_dispute_id uuid,p_evidence_id uuid,p_note text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_attach_own_statement_dispute_evidence(
  p_request_id,p_dispute_id,p_evidence_id,p_note
) $$;

create or replace function public.admin_get_own_statement_disputes(p_import_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_statement_disputes(p_import_id) $$;

revoke all on function public.admin_create_own_statement_dispute(uuid,uuid,uuid,uuid,text,text,text),
  public.admin_update_own_statement_dispute(uuid,uuid,text,text,text),
  public.admin_attach_own_statement_dispute_evidence(uuid,uuid,uuid,text),
  public.admin_get_own_statement_disputes(uuid) from public,anon;
grant execute on function public.admin_create_own_statement_dispute(uuid,uuid,uuid,uuid,text,text,text),
  public.admin_update_own_statement_dispute(uuid,uuid,text,text,text),
  public.admin_attach_own_statement_dispute_evidence(uuid,uuid,uuid,text),
  public.admin_get_own_statement_disputes(uuid) to authenticated;
