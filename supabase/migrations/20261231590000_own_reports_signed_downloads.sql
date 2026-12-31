-- Admin/exporter-scoped retrieval and short-lived signed download delivery for Own Reports.
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values('own-report-exports','own-report-exports',false,1048576,array['text/csv'])
on conflict(id) do update set public=false,file_size_limit=1048576,allowed_mime_types=array['text/csv'];

create table if not exists private.own_reports_export_deliveries (
  id uuid primary key default gen_random_uuid(),
  export_id uuid not null references private.own_reports_export_events(id) on delete restrict,
  request_id uuid not null unique,
  object_path text not null,
  content_sha256 text not null check(content_sha256 ~ '^[0-9a-f]{64}$'),
  actor_id uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now(),
  expires_at timestamptz not null,
  check(expires_at>created_at)
);
create index if not exists own_reports_export_deliveries_export_idx
  on private.own_reports_export_deliveries(export_id,created_at desc);
alter table private.own_reports_export_deliveries enable row level security;
revoke all on private.own_reports_export_deliveries from public,anon,authenticated;

create or replace function private.prevent_own_reports_export_delivery_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,pg_temp
as $$ begin raise exception 'Own Reports export delivery events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_reports_export_delivery_mutation() from public,anon,authenticated;
drop trigger if exists own_reports_export_deliveries_immutable on private.own_reports_export_deliveries;
create trigger own_reports_export_deliveries_immutable before update or delete
on private.own_reports_export_deliveries for each row
execute function private.prevent_own_reports_export_delivery_mutation();

create or replace function private.can_access_own_reports_export(p_export_id text)
returns boolean language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_export_id uuid;
begin
  begin v_export_id:=p_export_id::uuid;
  exception when others then return false;
  end;
  return private.can_manage_orders() and private.can_manage_products() and private.can_manage_finance()
    and exists(
      select 1 from private.own_reports_export_events e
      where e.id=v_export_id and (e.actor_id=auth.uid() or private.can_manage_staff())
    );
end $$;
revoke all on function private.can_access_own_reports_export(text) from public,anon,authenticated;
grant execute on function private.can_access_own_reports_export(text) to authenticated;

drop policy if exists own_reports_export_objects_insert on storage.objects;
create policy own_reports_export_objects_insert on storage.objects
for insert to authenticated
with check (
  bucket_id='own-report-exports'
  and private.can_access_own_reports_export((storage.foldername(name))[1])
  and name ~ '^[0-9a-fA-F-]{36}/report\.csv$'
);

drop policy if exists own_reports_export_objects_select on storage.objects;
create policy own_reports_export_objects_select on storage.objects
for select to authenticated
using (
  bucket_id='own-report-exports'
  and private.can_access_own_reports_export((storage.foldername(name))[1])
);

create or replace function private.admin_get_own_reports_export_payload(p_export_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,extensions,pg_temp
as $$
declare v private.own_reports_export_events%rowtype;
begin
  select * into v from private.own_reports_export_events where id=p_export_id;
  if not found or not private.can_access_own_reports_export(p_export_id::text) then
    raise exception 'Own Reports export not found or access denied' using errcode='42501';
  end if;
  if v.csv_content is null or encode(digest(convert_to(v.csv_content,'UTF8'),'sha256'),'hex')<>v.content_sha256 then
    raise exception 'Own Reports export payload hash mismatch' using errcode='55000';
  end if;
  return jsonb_build_object(
    'export_id',v.id,'content_sha256',v.content_sha256,
    'csv_row_count',v.csv_row_count,'csv_content',v.csv_content,
    'report_type',v.report_type,'from_date',v.from_date,'to_date',v.to_date,
    'created_at',v.created_at
  );
end $$;

create or replace function private.admin_record_own_reports_export_delivery(
  p_export_id uuid,p_request_id uuid,p_object_path text,p_content_sha256 text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v private.own_reports_export_events%rowtype;
        d private.own_reports_export_deliveries%rowtype;
        v_id uuid;
begin
  select * into v from private.own_reports_export_events where id=p_export_id;
  if not found or not private.can_access_own_reports_export(p_export_id::text) then
    raise exception 'Own Reports export delivery access denied' using errcode='42501';
  end if;
  if p_request_id is null or p_object_path<>p_export_id::text||'/report.csv' or
     p_content_sha256 is distinct from v.content_sha256 then
    raise exception 'Own Reports export delivery metadata mismatch' using errcode='22023';
  end if;
  if not exists(
    select 1 from storage.objects o
    where o.bucket_id='own-report-exports' and o.name=p_object_path
  ) then
    raise exception 'Own Reports export object is not uploaded' using errcode='22023';
  end if;
  select * into d from private.own_reports_export_deliveries where request_id=p_request_id;
  if found then
    if d.export_id<>p_export_id or d.object_path<>p_object_path or d.content_sha256<>p_content_sha256 then
      raise exception 'Own Reports delivery request ID reused' using errcode='23505';
    end if;
    return jsonb_build_object('delivery_id',d.id,'expires_at',d.expires_at,'idempotent_replay',true);
  end if;
  insert into private.own_reports_export_deliveries(
    export_id,request_id,object_path,content_sha256,actor_id,expires_at
  ) values(
    p_export_id,p_request_id,p_object_path,p_content_sha256,auth.uid(),now()+interval '5 minutes'
  ) returning id into v_id;
  return jsonb_build_object('delivery_id',v_id,'expires_at',now()+interval '5 minutes','idempotent_replay',false);
end $$;

revoke all on function private.admin_get_own_reports_export_payload(uuid),
 private.admin_record_own_reports_export_delivery(uuid,uuid,text,text)
from public,anon,authenticated;
grant execute on function private.admin_get_own_reports_export_payload(uuid),
 private.admin_record_own_reports_export_delivery(uuid,uuid,text,text)
to authenticated;

create or replace function public.admin_get_own_reports_export_payload(p_export_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_reports_export_payload($1) $$;

create or replace function public.admin_record_own_reports_export_delivery(
  p_export_id uuid,p_request_id uuid,p_object_path text,p_content_sha256 text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_record_own_reports_export_delivery($1,$2,$3,$4) $$;

revoke all on function public.admin_get_own_reports_export_payload(uuid),
 public.admin_record_own_reports_export_delivery(uuid,uuid,text,text)
from public,anon;
grant execute on function public.admin_get_own_reports_export_payload(uuid),
 public.admin_record_own_reports_export_delivery(uuid,uuid,text,text)
to authenticated;

comment on table private.own_reports_export_deliveries is
'Immutable delivery audit for verified Own Reports CSV payloads uploaded to private storage and shared through short-lived signed URLs.';
