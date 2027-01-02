-- Immutable, Finance-only Own collection statement export history and private download authorization.
create table if not exists private.own_statement_export_events (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  request_fingerprint text not null check (request_fingerprint ~ '^[0-9a-f]{32}$'),
  import_id uuid not null references own_business.collection_statement_imports(id) on delete restrict,
  scope_snapshot jsonb not null check (jsonb_typeof(scope_snapshot)='object'),
  reason text not null check (length(btrim(reason)) between 3 and 500),
  file_name text not null check (length(btrim(file_name)) between 1 and 240),
  content_sha256 text not null check (content_sha256 ~ '^[0-9a-f]{64}$'),
  byte_size bigint not null check (byte_size between 1 and 20971520),
  csv_row_count integer not null check (csv_row_count between 1 and 5000),
  storage_object_path text not null unique,
  actor_id uuid not null references auth.users(id) on delete restrict,
  created_at timestamptz not null default now(),
  check (storage_object_path = 'own-statement-exports/' || actor_id::text || '/' || request_id::text || '.csv'),
  check (scope_snapshot->>'import_id' = import_id::text)
);
create index if not exists own_statement_export_events_created_idx
  on private.own_statement_export_events(created_at desc,id desc);
create index if not exists own_statement_export_events_import_idx
  on private.own_statement_export_events(import_id,created_at desc,id desc);
alter table private.own_statement_export_events enable row level security;
revoke all on private.own_statement_export_events from public,anon,authenticated;

create or replace function private.prevent_own_statement_export_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,pg_temp
as $$ begin raise exception 'Own statement export events are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_statement_export_mutation() from public,anon,authenticated;
drop trigger if exists own_statement_export_events_immutable on private.own_statement_export_events;
create trigger own_statement_export_events_immutable before update or delete
on private.own_statement_export_events for each row
execute function private.prevent_own_statement_export_mutation();

insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values ('own-collection-statement-exports','own-collection-statement-exports',false,20971520,array['text/csv','application/csv'])
on conflict(id) do update set public=false,file_size_limit=20971520,allowed_mime_types=array['text/csv','application/csv'];

drop policy if exists own_statement_exports_finance_insert on storage.objects;
create policy own_statement_exports_finance_insert on storage.objects
for insert to authenticated
with check (
  bucket_id='own-collection-statement-exports'
  and private.can_manage_finance()
  and (storage.foldername(name))[1]='own-statement-exports'
  and (storage.foldername(name))[2]=auth.uid()::text
);
drop policy if exists own_statement_exports_finance_select on storage.objects;
create policy own_statement_exports_finance_select on storage.objects
for select to authenticated
using (
  bucket_id='own-collection-statement-exports'
  and private.can_manage_finance()
  and exists (
    select 1 from private.own_statement_export_events e
    where e.storage_object_path=name
      and e.actor_id=auth.uid()
  )
);

create or replace function private.admin_create_own_statement_export_event(
  p_request_id uuid,p_import_id uuid,p_scope_snapshot jsonb,p_reason text,
  p_file_name text,p_content_sha256 text,p_byte_size bigint,p_csv_row_count integer,
  p_storage_object_path text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_existing private.own_statement_export_events%rowtype; v_fingerprint text; v_id uuid; v_actor uuid:=auth.uid();
begin
  if not private.can_manage_finance() then raise exception 'Own Finance permission required' using errcode='42501'; end if;
  if v_actor is null or p_request_id is null or p_import_id is null or
     not exists(select 1 from own_business.collection_statement_imports i where i.id=p_import_id) or
     p_scope_snapshot is null or jsonb_typeof(p_scope_snapshot)<>'object' or
     p_scope_snapshot->>'import_id'<>p_import_id::text or
     length(btrim(coalesce(p_reason,''))) not between 3 and 500 or
     length(btrim(coalesce(p_file_name,''))) not between 1 and 240 or
     coalesce(p_content_sha256,'') !~ '^[0-9a-f]{64}$' or
     p_byte_size is null or p_byte_size not between 1 and 20971520 or
     p_csv_row_count is null or p_csv_row_count not between 1 and 5000 or
     p_storage_object_path is distinct from ('own-statement-exports/'||v_actor::text||'/'||p_request_id::text||'.csv') then
    raise exception 'Own statement export metadata is invalid' using errcode='22023';
  end if;
  v_fingerprint:=md5(concat_ws('|',p_import_id::text,p_scope_snapshot::text,btrim(p_reason),
    btrim(p_file_name),p_content_sha256,p_byte_size::text,p_csv_row_count::text,v_actor::text));
  perform pg_advisory_xact_lock(hashtextextended(p_request_id::text,0));
  select * into v_existing from private.own_statement_export_events where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then raise exception 'Statement export request ID reused' using errcode='23505'; end if;
    return jsonb_build_object('export_id',v_existing.id,'created_at',v_existing.created_at,'idempotent_replay',true);
  end if;
  if not exists(select 1 from storage.objects o where o.bucket_id='own-collection-statement-exports' and o.name=p_storage_object_path) then
    raise exception 'Private statement export file is missing' using errcode='P0002';
  end if;
  insert into private.own_statement_export_events(
    request_id,request_fingerprint,import_id,scope_snapshot,reason,file_name,
    content_sha256,byte_size,csv_row_count,storage_object_path,actor_id
  ) values(
    p_request_id,v_fingerprint,p_import_id,p_scope_snapshot,btrim(p_reason),btrim(p_file_name),
    p_content_sha256,p_byte_size,p_csv_row_count,p_storage_object_path,v_actor
  ) returning id into v_id;
  return jsonb_build_object('export_id',v_id,'created_at',now(),'idempotent_replay',false);
end $$;
revoke all on function private.admin_create_own_statement_export_event(uuid,uuid,jsonb,text,text,text,bigint,integer,text)
from public,anon,authenticated;
grant execute on function private.admin_create_own_statement_export_event(uuid,uuid,jsonb,text,text,text,bigint,integer,text)
to authenticated;
create or replace function public.admin_create_own_statement_export_event(
  p_request_id uuid,p_import_id uuid,p_scope_snapshot jsonb,p_reason text,
  p_file_name text,p_content_sha256 text,p_byte_size bigint,p_csv_row_count integer,p_storage_object_path text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_own_statement_export_event($1,$2,$3,$4,$5,$6,$7,$8,$9) $$;
revoke all on function public.admin_create_own_statement_export_event(uuid,uuid,jsonb,text,text,text,bigint,integer,text)
from public,anon;
grant execute on function public.admin_create_own_statement_export_event(uuid,uuid,jsonb,text,text,text,bigint,integer,text)
to authenticated;

create or replace function private.admin_list_own_statement_export_events(p_import_id uuid default null,p_limit integer default 50,p_offset integer default 0)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_events jsonb; v_total integer;
begin
  if not private.can_manage_finance() then raise exception 'Own Finance permission required' using errcode='42501'; end if;
  if p_limit is null or p_limit not between 1 and 100 or p_offset is null or p_offset not between 0 and 100000 then
    raise exception 'Statement export history page is invalid' using errcode='22023';
  end if;
  select count(*) into v_total from private.own_statement_export_events e where p_import_id is null or e.import_id=p_import_id;
  select coalesce(jsonb_agg(jsonb_build_object(
    'export_id',e.id,'import_id',e.import_id,'scope_snapshot',e.scope_snapshot,
    'reason',e.reason,'file_name',e.file_name,'content_sha256',e.content_sha256,
    'byte_size',e.byte_size,'csv_row_count',e.csv_row_count,'actor_id',e.actor_id,'created_at',e.created_at
  ) order by e.created_at desc,e.id desc),'[]'::jsonb) into v_events
  from (select * from private.own_statement_export_events where p_import_id is null or import_id=p_import_id
        order by created_at desc,id desc limit p_limit offset p_offset) e;
  return jsonb_build_object('scope','own_finance','total_count',v_total,'offset',p_offset,'limit',p_limit,'exports',v_events);
end $$;
revoke all on function private.admin_list_own_statement_export_events(uuid,integer,integer) from public,anon,authenticated;
grant execute on function private.admin_list_own_statement_export_events(uuid,integer,integer) to authenticated;
create or replace function public.admin_list_own_statement_export_events(p_import_id uuid default null,p_limit integer default 50,p_offset integer default 0)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_list_own_statement_export_events($1,$2,$3) $$;
revoke all on function public.admin_list_own_statement_export_events(uuid,integer,integer) from public,anon;
grant execute on function public.admin_list_own_statement_export_events(uuid,integer,integer) to authenticated;

create or replace function private.admin_get_own_statement_export_download(p_export_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_event private.own_statement_export_events%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'Own Finance permission required' using errcode='42501'; end if;
  select * into v_event from private.own_statement_export_events where id=p_export_id;
  if not found then raise exception 'Statement export not found' using errcode='P0002'; end if;
  return jsonb_build_object('export_id',v_event.id,'file_name',v_event.file_name,
    'storage_object_path',v_event.storage_object_path,'content_sha256',v_event.content_sha256,
    'byte_size',v_event.byte_size,'created_at',v_event.created_at);
end $$;
revoke all on function private.admin_get_own_statement_export_download(uuid) from public,anon,authenticated;
grant execute on function private.admin_get_own_statement_export_download(uuid) to authenticated;
create or replace function public.admin_get_own_statement_export_download(p_export_id uuid)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_statement_export_download($1) $$;
revoke all on function public.admin_get_own_statement_export_download(uuid) from public,anon;
grant execute on function public.admin_get_own_statement_export_download(uuid) to authenticated;

comment on table private.own_statement_export_events is
'Immutable Own Finance-only statement CSV export history. Scope snapshot, actor, reason, content hash and private object path are retained; downloads require a fresh Finance-authorized RPC and private storage access.';
