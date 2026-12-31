-- Private Own OMS evidence storage, immutable metadata and authenticated download logging.
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values(
 'own-order-evidence','own-order-evidence',false,10485760,
 array['image/jpeg','image/png','application/pdf','text/plain']::text[]
)
on conflict(id) do update set public=false,file_size_limit=10485760,
 allowed_mime_types=excluded.allowed_mime_types;

create table if not exists own_business.order_attachments (
  id uuid primary key,
  order_id text not null references own_business.orders(id) on delete restrict,
  object_path text not null unique,
  file_name text not null check(length(file_name) between 1 and 180),
  mime_type text not null check(mime_type in ('image/jpeg','image/png','application/pdf','text/plain')),
  byte_size bigint not null check(byte_size between 1 and 10485760),
  sha256 text not null check(sha256 ~ '^[0-9a-f]{64}$'),
  status text not null default 'pending' check(status in ('pending','available','failed')),
  uploaded_by uuid not null default auth.uid() references auth.users(id) on delete restrict,
  uploaded_at timestamptz not null default now(),
  available_at timestamptz
);
create table if not exists own_business.order_attachment_events (
  id uuid primary key default gen_random_uuid(),
  attachment_id uuid not null references own_business.order_attachments(id) on delete restrict,
  order_id text not null references own_business.orders(id) on delete restrict,
  event_type text not null check(event_type in ('prepared','uploaded','downloaded','upload_failed')),
  actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
  details jsonb not null default '{}'::jsonb check(jsonb_typeof(details)='object'),
  occurred_at timestamptz not null default now()
);
create index if not exists own_order_attachments_order_idx
  on own_business.order_attachments(order_id,status,uploaded_at desc);
create index if not exists own_order_attachment_events_idx
  on own_business.order_attachment_events(attachment_id,occurred_at desc);

alter table own_business.order_attachments enable row level security;
alter table own_business.order_attachment_events enable row level security;
revoke all on own_business.order_attachments,own_business.order_attachment_events from public,anon,authenticated;
drop policy if exists own_order_attachments_read on own_business.order_attachments;
create policy own_order_attachments_read on own_business.order_attachments
for select to authenticated using(private.can_manage_orders());
drop policy if exists own_order_attachment_events_read on own_business.order_attachment_events;
create policy own_order_attachment_events_read on own_business.order_attachment_events
for select to authenticated using(private.can_manage_orders());

drop policy if exists own_order_evidence_upload on storage.objects;
create policy own_order_evidence_upload on storage.objects
for insert to authenticated
with check(
 bucket_id='own-order-evidence' and private.can_manage_orders()
 and exists(select 1 from own_business.order_attachments a
   where a.object_path=name and a.status='pending' and a.uploaded_by=auth.uid())
);
drop policy if exists own_order_evidence_read on storage.objects;
create policy own_order_evidence_read on storage.objects
for select to authenticated
using(
 bucket_id='own-order-evidence' and private.can_manage_orders()
 and exists(select 1 from own_business.order_attachments a
   where a.object_path=name and a.status='available')
);

create or replace function private.reject_own_order_attachment_history_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Own order attachment history is immutable' using errcode='55000'; end $$;
drop trigger if exists own_order_attachments_immutable on own_business.order_attachments;
drop trigger if exists own_order_attachment_events_immutable on own_business.order_attachment_events;
create trigger own_order_attachment_events_immutable before update or delete on own_business.order_attachment_events
for each row execute function private.reject_own_order_attachment_history_mutation();

create or replace function private.admin_prepare_own_order_attachment(
 p_attachment_id uuid,p_order_id text,p_file_name text,p_mime_type text,p_byte_size bigint,p_sha256 text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_path text;
begin
 if not private.can_manage_orders() then raise exception 'Order evidence upload permission denied' using errcode='42501'; end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then raise exception 'Own order not found' using errcode='P0002'; end if;
 if p_attachment_id is null or length(btrim(coalesce(p_file_name,''))) not between 1 and 180
   or p_file_name like '%/%' or p_file_name like '%\%' or p_file_name like '%..%'
   or p_mime_type not in ('image/jpeg','image/png','application/pdf','text/plain')
   or p_byte_size<1 or p_byte_size>10485760
   or p_sha256 !~ '^[0-9a-f]{64}$' then
   raise exception 'Attachment filename, MIME, size or SHA-256 is invalid' using errcode='22023';
 end if;
 v_path:=p_order_id||'/'||p_attachment_id::text;
 insert into own_business.order_attachments(
   id,order_id,object_path,file_name,mime_type,byte_size,sha256,status,uploaded_by
 ) values(p_attachment_id,p_order_id,v_path,btrim(p_file_name),p_mime_type,p_byte_size,p_sha256,'pending',auth.uid());
 insert into own_business.order_attachment_events(attachment_id,order_id,event_type,details)
 values(p_attachment_id,p_order_id,'prepared',jsonb_build_object('file_name',p_file_name,'mime_type',p_mime_type,'byte_size',p_byte_size));
 return jsonb_build_object('attachment_id',p_attachment_id,'object_path',v_path,'status','pending');
end $$;

create or replace function private.admin_complete_own_order_attachment(p_attachment_id uuid)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_attachment own_business.order_attachments%rowtype;v_storage storage.objects%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Order evidence upload permission denied' using errcode='42501'; end if;
 select * into v_attachment from own_business.order_attachments where id=p_attachment_id for update;
 if not found or v_attachment.uploaded_by<>auth.uid() then raise exception 'Attachment upload session not found' using errcode='42501'; end if;
 if v_attachment.status='available' then return jsonb_build_object('attachment_id',p_attachment_id,'status','available'); end if;
 select * into v_storage from storage.objects
 where bucket_id='own-order-evidence' and name=v_attachment.object_path;
 if not found then raise exception 'Uploaded evidence object is missing' using errcode='P0002'; end if;
 if coalesce(v_storage.metadata->>'size','')<>'' and (v_storage.metadata->>'size')::bigint<>v_attachment.byte_size then
   raise exception 'Uploaded evidence size does not match prepared metadata' using errcode='22023';
 end if;
 if coalesce(v_storage.metadata->>'mimetype','')<>'' and v_storage.metadata->>'mimetype'<>v_attachment.mime_type then
   raise exception 'Uploaded evidence MIME does not match prepared metadata' using errcode='22023';
 end if;
 update own_business.order_attachments set status='available',available_at=now()
 where id=p_attachment_id;
 insert into own_business.order_attachment_events(attachment_id,order_id,event_type,details)
 values(p_attachment_id,v_attachment.order_id,'uploaded',jsonb_build_object(
   'file_name',v_attachment.file_name,'mime_type',v_attachment.mime_type,
   'byte_size',v_attachment.byte_size,'sha256',v_attachment.sha256
 ));
 insert into own_business.order_operation_events(order_id,event_type,reason,before_state,after_state)
 values(v_attachment.order_id,'internal_note_added','Order evidence attached',
   '{}'::jsonb,jsonb_build_object('attachment_id',p_attachment_id,'file_name',v_attachment.file_name));
 return jsonb_build_object('attachment_id',p_attachment_id,'status','available');
end $$;

create or replace function private.admin_list_own_order_attachments(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order evidence read permission denied' using errcode='42501'; end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then raise exception 'Own order not found' using errcode='P0002'; end if;
 select coalesce(jsonb_agg(jsonb_build_object(
   'id',a.id,'order_id',a.order_id,'file_name',a.file_name,'mime_type',a.mime_type,
   'byte_size',a.byte_size,'sha256',a.sha256,'uploaded_by',a.uploaded_by,'uploaded_at',a.uploaded_at
 ) order by a.uploaded_at desc),'[]'::jsonb) into v_rows
 from own_business.order_attachments a where a.order_id=p_order_id and a.status='available';
 return v_rows;
end $$;

create or replace function private.admin_get_own_order_attachment_download(p_attachment_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v own_business.order_attachments%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Order evidence download permission denied' using errcode='42501'; end if;
 select * into v from own_business.order_attachments where id=p_attachment_id and status='available';
 if not found then raise exception 'Order attachment not found' using errcode='P0002'; end if;
 return jsonb_build_object('id',v.id,'order_id',v.order_id,'object_path',v.object_path,
   'file_name',v.file_name,'mime_type',v.mime_type,'byte_size',v.byte_size,'sha256',v.sha256);
end $$;

create or replace function private.admin_record_own_order_attachment_download(p_attachment_id uuid)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v own_business.order_attachments%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Order evidence download permission denied' using errcode='42501'; end if;
 select * into v from own_business.order_attachments where id=p_attachment_id and status='available';
 if not found then raise exception 'Order attachment not found' using errcode='P0002'; end if;
 insert into own_business.order_attachment_events(attachment_id,order_id,event_type,details)
 values(v.id,v.order_id,'downloaded',jsonb_build_object('file_name',v.file_name,'byte_size',v.byte_size));
 return jsonb_build_object('attachment_id',v.id,'recorded',true);
end $$;

create or replace function public.admin_prepare_own_order_attachment(
 p_attachment_id uuid,p_order_id text,p_file_name text,p_mime_type text,p_byte_size bigint,p_sha256 text
) returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_prepare_own_order_attachment($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_complete_own_order_attachment(p_attachment_id uuid)
returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_complete_own_order_attachment($1) $$;
create or replace function public.admin_list_own_order_attachments(p_order_id text)
returns jsonb language sql stable security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_list_own_order_attachments($1) $$;
create or replace function public.admin_get_own_order_attachment_download(p_attachment_id uuid)
returns jsonb language sql stable security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_get_own_order_attachment_download($1) $$;
create or replace function public.admin_record_own_order_attachment_download(p_attachment_id uuid)
returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_record_own_order_attachment_download($1) $$;

revoke all on function private.admin_prepare_own_order_attachment(uuid,text,text,text,bigint,text),
 private.admin_complete_own_order_attachment(uuid),private.admin_list_own_order_attachments(text),
 private.admin_get_own_order_attachment_download(uuid),private.admin_record_own_order_attachment_download(uuid),
 public.admin_prepare_own_order_attachment(uuid,text,text,text,bigint,text),
 public.admin_complete_own_order_attachment(uuid),public.admin_list_own_order_attachments(text),
 public.admin_get_own_order_attachment_download(uuid),public.admin_record_own_order_attachment_download(uuid)
 from public,anon;
grant execute on function private.admin_prepare_own_order_attachment(uuid,text,text,text,bigint,text),
 private.admin_complete_own_order_attachment(uuid),private.admin_list_own_order_attachments(text),
 private.admin_get_own_order_attachment_download(uuid),private.admin_record_own_order_attachment_download(uuid),
 public.admin_prepare_own_order_attachment(uuid,text,text,text,bigint,text),
 public.admin_complete_own_order_attachment(uuid),public.admin_list_own_order_attachments(text),
 public.admin_get_own_order_attachment_download(uuid),public.admin_record_own_order_attachment_download(uuid)
 to authenticated;

comment on table own_business.order_attachments is
'Private Own OMS evidence metadata. Object access requires an authenticated order manager and available metadata state.';
