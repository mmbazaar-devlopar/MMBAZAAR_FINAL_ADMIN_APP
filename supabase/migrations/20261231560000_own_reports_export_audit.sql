-- Immutable Own Reports CSV export audit. Export contents are aggregate-only and PII-free.
create table if not exists private.own_reports_export_events (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
  report_type text not null check(report_type in ('own_operational_summary')),
  from_date date not null,
  to_date date not null,
  reason text not null check(length(btrim(reason)) between 3 and 500),
  content_sha256 text not null check(content_sha256 ~ '^[0-9a-f]{64}$'),
  csv_row_count integer not null check(csv_row_count between 2 and 100),
  actor_id uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now(),
  check(from_date<=to_date and to_date-from_date<=366)
);
create index if not exists own_reports_export_events_created_idx
  on private.own_reports_export_events(created_at desc,id desc);
alter table private.own_reports_export_events enable row level security;
revoke all on private.own_reports_export_events from public,anon,authenticated;

create or replace function private.prevent_own_reports_export_event_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,pg_temp
as $$ begin raise exception 'Own Reports export audit events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_reports_export_event_mutation() from public,anon,authenticated;
drop trigger if exists own_reports_export_events_immutable on private.own_reports_export_events;
create trigger own_reports_export_events_immutable before update or delete
on private.own_reports_export_events for each row
execute function private.prevent_own_reports_export_event_mutation();

create or replace function private.admin_create_own_reports_export_audit(
  p_request_id uuid,
  p_report_type text,
  p_from_date date,
  p_to_date date,
  p_reason text,
  p_content_sha256 text,
  p_csv_row_count integer
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_existing private.own_reports_export_events%rowtype;
  v_fingerprint text;
  v_event_id uuid;
begin
  if not private.can_manage_orders() or not private.can_manage_products() or not private.can_manage_finance() then
    raise exception 'Own Reports export permission required' using errcode='42501';
  end if;
  if p_request_id is null or p_report_type is distinct from 'own_operational_summary' or
     p_from_date is null or p_to_date is null or p_from_date>p_to_date or p_to_date-p_from_date>366 or
     length(btrim(coalesce(p_reason,''))) not between 3 and 500 or
     coalesce(p_content_sha256,'') !~ '^[0-9a-f]{64}
    raise exception 'Own Reports export request is invalid' using errcode='22023';
  end if;
  v_fingerprint:=md5(concat_ws('|',p_report_type,p_from_date::text,p_to_date::text,
    btrim(p_reason),p_content_sha256,p_csv_row_count::text,auth.uid()::text));
  perform pg_advisory_xact_lock(hashtextextended(p_request_id::text,0));
  select * into v_existing from private.own_reports_export_events where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Own Reports export request ID reused' using errcode='23505';
    end if;
    return jsonb_build_object('export_id',v_existing.id,'created_at',v_existing.created_at,'idempotent_replay',true);
  end if;
  insert into private.own_reports_export_events(
    request_id,request_fingerprint,report_type,from_date,to_date,reason,
    content_sha256,csv_row_count,actor_id
  ) values(
    p_request_id,v_fingerprint,p_report_type,p_from_date,p_to_date,btrim(p_reason),
    p_content_sha256,p_csv_row_count,auth.uid()
  ) returning id into v_event_id;
  return jsonb_build_object('export_id',v_event_id,'created_at',now(),'idempotent_replay',false);
end $$;

revoke all on function private.admin_create_own_reports_export_audit(uuid,text,date,date,text,text,integer)
from public,anon,authenticated;
grant execute on function private.admin_create_own_reports_export_audit(uuid,text,date,date,text,text,integer)
to authenticated;

create or replace function public.admin_create_own_reports_export_audit(
  p_request_id uuid,p_report_type text,p_from_date date,p_to_date date,
  p_reason text,p_content_sha256 text,p_csv_row_count integer
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_own_reports_export_audit($1,$2,$3,$4,$5,$6,$7) $$;

revoke all on function public.admin_create_own_reports_export_audit(uuid,text,date,date,text,text,integer)
from public,anon;
grant execute on function public.admin_create_own_reports_export_audit(uuid,text,date,date,text,text,integer)
to authenticated;

comment on table private.own_reports_export_events is
'Immutable audit of Own Business aggregate CSV exports, including reason, period, content hash, row count and actor.';
 or
     p_csv_row_count is null or p_csv_row_count not between 2 and 100 then
    raise exception 'Own Reports export request is invalid' using errcode='22023';
  end if;
  v_fingerprint:=md5(concat_ws('|',p_report_type,p_from_date::text,p_to_date::text,
    btrim(p_reason),p_content_sha256,p_csv_row_count::text,auth.uid()::text));
  perform pg_advisory_xact_lock(hashtextextended(p_request_id::text,0));
  select * into v_existing from private.own_reports_export_events where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Own Reports export request ID reused' using errcode='23505';
    end if;
    return jsonb_build_object('export_id',v_existing.id,'created_at',v_existing.created_at,'idempotent_replay',true);
  end if;
  insert into private.own_reports_export_events(
    request_id,request_fingerprint,report_type,from_date,to_date,reason,
    content_sha256,csv_row_count,actor_id
  ) values(
    p_request_id,v_fingerprint,p_report_type,p_from_date,p_to_date,btrim(p_reason),
    p_content_sha256,p_csv_row_count,auth.uid()
  ) returning id into v_event_id;
  return jsonb_build_object('export_id',v_event_id,'created_at',now(),'idempotent_replay',false);
end $$;

revoke all on function private.admin_create_own_reports_export_audit(uuid,text,date,date,text,text,integer)
from public,anon,authenticated;
grant execute on function private.admin_create_own_reports_export_audit(uuid,text,date,date,text,text,integer)
to authenticated;

create or replace function public.admin_create_own_reports_export_audit(
  p_request_id uuid,p_report_type text,p_from_date date,p_to_date date,
  p_reason text,p_content_sha256 text,p_csv_row_count integer
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_own_reports_export_audit($1,$2,$3,$4,$5,$6,$7) $$;

revoke all on function public.admin_create_own_reports_export_audit(uuid,text,date,date,text,text,integer)
from public,anon;
grant execute on function public.admin_create_own_reports_export_audit(uuid,text,date,date,text,text,integer)
to authenticated;

comment on table private.own_reports_export_events is
'Immutable audit of Own Business aggregate CSV exports, including reason, period, content hash, row count and actor.';
