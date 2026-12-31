-- Supplier-only support cases, private internal notes, timeline and attachments.
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values('supplier-support-private','supplier-support-private',false,10485760,
  array['application/pdf','image/jpeg','image/png','image/webp','text/plain'])
on conflict(id) do update set public=false,file_size_limit=excluded.file_size_limit,
  allowed_mime_types=excluded.allowed_mime_types;

create table if not exists public.supplier_support_tickets (
  id uuid primary key default gen_random_uuid(),
  ticket_number text not null unique,
  supplier_id text not null references public.suppliers(id) on delete restrict,
  order_id text not null default '',
  category text not null,
  priority text not null default 'normal' check(priority in ('low','normal','high','urgent')),
  subject text not null,
  description text not null,
  status text not null default 'open'
    check(status in ('open','in_progress','waiting_supplier','waiting_internal','resolved','closed','rejected')),
  assigned_to uuid references auth.users(id),
  sla_target_at timestamptz,
  resolved_at timestamptz,
  created_by uuid not null references auth.users(id),
  updated_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists supplier_support_tickets_supplier_queue_idx
  on public.supplier_support_tickets(supplier_id,status,priority,created_at desc);
create index if not exists supplier_support_tickets_sla_idx
  on public.supplier_support_tickets(sla_target_at,status);

create table if not exists public.supplier_support_ticket_events (
  id uuid primary key default gen_random_uuid(),
  ticket_id uuid not null references public.supplier_support_tickets(id) on delete restrict,
  event_type text not null check(event_type in ('created','status_changed','assigned','sla_changed','note_added','escalated')),
  previous_status text not null default '',
  new_status text not null default '',
  assigned_to uuid references auth.users(id),
  reason text not null default '',
  actor_id uuid references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists supplier_support_ticket_events_idx
  on public.supplier_support_ticket_events(ticket_id,created_at desc);

create table if not exists public.supplier_support_ticket_messages (
  id uuid primary key default gen_random_uuid(),
  ticket_id uuid not null references public.supplier_support_tickets(id) on delete restrict,
  visibility text not null default 'internal' check(visibility='internal'),
  body text not null check(length(btrim(body)) between 1 and 5000),
  created_by uuid not null references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists supplier_support_ticket_messages_idx
  on public.supplier_support_ticket_messages(ticket_id,created_at desc);

create table if not exists public.supplier_support_attachments (
  id uuid primary key default gen_random_uuid(),
  ticket_id uuid not null references public.supplier_support_tickets(id) on delete restrict,
  supplier_id text not null references public.suppliers(id) on delete restrict,
  file_name text not null check(length(btrim(file_name)) between 1 and 240),
  mime_type text not null check(mime_type in ('application/pdf','image/jpeg','image/png','image/webp','text/plain')),
  byte_size bigint not null check(byte_size between 1 and 10485760),
  storage_object_path text not null unique,
  note text not null default '' check(length(note)<=1000),
  uploaded_by uuid not null references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists supplier_support_attachments_ticket_idx
  on public.supplier_support_attachments(ticket_id,created_at desc);

alter table public.supplier_support_tickets enable row level security;
alter table public.supplier_support_ticket_events enable row level security;
alter table public.supplier_support_ticket_messages enable row level security;
alter table public.supplier_support_attachments enable row level security;
revoke all on public.supplier_support_tickets,public.supplier_support_ticket_events,
  public.supplier_support_ticket_messages,public.supplier_support_attachments
from public,anon,authenticated;

create or replace function private.can_access_supplier_support_ticket(p_ticket_id uuid,p_supplier_id text)
returns boolean language sql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
  select private.can_manage_orders() and exists(
    select 1 from public.supplier_support_tickets t
    where t.id=p_ticket_id and t.supplier_id=p_supplier_id
  )
$$;
revoke all on function private.can_access_supplier_support_ticket(uuid,text) from public,anon,authenticated;
grant execute on function private.can_access_supplier_support_ticket(uuid,text) to authenticated;

create or replace function private.can_upload_supplier_support_ticket(p_ticket_id uuid,p_supplier_id text)
returns boolean language sql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $
  select private.can_manage_orders() and exists(
    select 1 from public.supplier_support_tickets t
    where t.id=p_ticket_id and t.supplier_id=p_supplier_id
      and t.status not in ('closed','rejected')
  )
$;
revoke all on function private.can_upload_supplier_support_ticket(uuid,text) from public,anon,authenticated;
grant execute on function private.can_upload_supplier_support_ticket(uuid,text) to authenticated;

create or replace function private.prevent_supplier_support_event_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,pg_temp
as $$ begin raise exception 'Supplier support events and messages are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_supplier_support_event_mutation() from public,anon,authenticated;
drop trigger if exists supplier_support_ticket_events_immutable on public.supplier_support_ticket_events;
create trigger supplier_support_ticket_events_immutable before update or delete
on public.supplier_support_ticket_events for each row execute function private.prevent_supplier_support_event_mutation();
drop trigger if exists supplier_support_ticket_messages_immutable on public.supplier_support_ticket_messages;
create trigger supplier_support_ticket_messages_immutable before update or delete
on public.supplier_support_ticket_messages for each row execute function private.prevent_supplier_support_event_mutation();
drop trigger if exists supplier_support_attachments_immutable on public.supplier_support_attachments;
create trigger supplier_support_attachments_immutable before update or delete
on public.supplier_support_attachments for each row execute function private.prevent_supplier_support_event_mutation();

drop policy if exists supplier_support_attachment_insert on storage.objects;
create policy supplier_support_attachment_insert on storage.objects
for insert to authenticated with check (
  bucket_id='supplier-support-private'
  and (storage.foldername(name))[1]='supplier-support'
  and private.can_upload_supplier_support_ticket(
    ((storage.foldername(name))[3])::uuid,(storage.foldername(name))[2]
  )
);
drop policy if exists supplier_support_attachment_select on storage.objects;
create policy supplier_support_attachment_select on storage.objects
for select to authenticated using (
  bucket_id='supplier-support-private'
  and (storage.foldername(name))[1]='supplier-support'
  and private.can_access_supplier_support_ticket(
    ((storage.foldername(name))[3])::uuid,(storage.foldername(name))[2]
  )
);

create or replace function private.admin_create_supplier_support_ticket(
  p_supplier_id text,p_category text,p_priority text,p_subject text,
  p_description text,p_order_id text default '',p_sla_target_at timestamptz default null
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare
  v_id uuid:=gen_random_uuid();
  v_ticket_number text:='SUP-'||to_char(clock_timestamp() at time zone 'UTC','YYYYMMDD')||'-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,8));
  v_order_id text:=btrim(coalesce(p_order_id,''));
begin
  if not private.can_manage_orders() then raise exception 'Supplier support permission required' using errcode='42501'; end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id) then raise exception 'Supplier not found' using errcode='P0002'; end if;
  if p_priority not in ('low','normal','high','urgent')
    or nullif(btrim(coalesce(p_category,'')),'') is null
    or nullif(btrim(coalesce(p_subject,'')),'') is null
    or length(p_subject)>200 or length(p_description) not between 10 and 5000 then
    raise exception 'Invalid supplier support ticket values' using errcode='22023';
  end if;
  if v_order_id<>'' and not exists(
    select 1 from public.orders o
    cross join lateral jsonb_array_elements(
      case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end
    ) item
    left join public.products p on p.id=item->>'id'
    where o.id=v_order_id and coalesce(
      nullif(item->>'supplierId',''),nullif(item->>'supplier_id',''),p.supplier_id
    )=p_supplier_id
  ) then raise exception 'Order is not attributed to this Supplier' using errcode='42501'; end if;

  insert into public.supplier_support_tickets(
    id,ticket_number,supplier_id,order_id,category,priority,subject,description,
    sla_target_at,created_by,updated_by
  ) values(
    v_id,v_ticket_number,p_supplier_id,v_order_id,left(btrim(p_category),100),
    p_priority,btrim(p_subject),btrim(p_description),p_sla_target_at,auth.uid(),auth.uid()
  );
  insert into public.supplier_support_ticket_events(
    ticket_id,event_type,new_status,reason,actor_id
  ) values(v_id,'created','open','Supplier support case created',auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_get_supplier_support_tickets(
  p_supplier_id text,p_status text default 'all',p_query text default '',
  p_offset integer default 0,p_limit integer default 50
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_result jsonb; v_query text:=lower(btrim(coalesce(p_query,'')));
begin
  if not private.can_manage_orders() then raise exception 'Supplier support permission required' using errcode='42501'; end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id) then raise exception 'Supplier not found' using errcode='P0002'; end if;
  if p_status not in ('all','open','in_progress','waiting_supplier','waiting_internal','resolved','closed','rejected')
    or p_offset<0 or p_limit not between 1 and 100 or length(v_query)>100 then
    raise exception 'Invalid supplier support query' using errcode='22023';
  end if;
  select jsonb_build_object(
    'items',coalesce(jsonb_agg(to_jsonb(q) order by q.created_at desc),'[]'::jsonb),
    'has_more',count(*)>p_limit
  ) into v_result
  from (
    select t.* from public.supplier_support_tickets t
    where t.supplier_id=p_supplier_id and (p_status='all' or t.status=p_status)
      and (v_query='' or lower(t.ticket_number||' '||t.subject||' '||t.category||' '||t.order_id) like '%'||v_query||'%')
    order by t.created_at desc limit p_limit+1 offset p_offset
  ) q;
  return v_result;
end;
$$;

create or replace function private.admin_update_supplier_support_ticket(
  p_ticket_id uuid,p_new_status text,p_assigned_to uuid,p_sla_target_at timestamptz,p_reason text
) returns void language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_ticket public.supplier_support_tickets%rowtype; v_event text;
begin
  if not private.can_manage_orders() then raise exception 'Supplier support permission required' using errcode='42501'; end if;
  if p_new_status not in ('open','in_progress','waiting_supplier','waiting_internal','resolved','closed','rejected')
    or length(btrim(coalesce(p_reason,'')))<4 then raise exception 'Status and review reason are required' using errcode='22023'; end if;
  select * into v_ticket from public.supplier_support_tickets where id=p_ticket_id for update;
  if not found then raise exception 'Supplier support ticket not found' using errcode='P0002'; end if;
  if not (
    (v_ticket.status='open' and p_new_status in ('in_progress','waiting_supplier','waiting_internal','rejected')) or
    (v_ticket.status='in_progress' and p_new_status in ('waiting_supplier','waiting_internal','resolved','rejected')) or
    (v_ticket.status='waiting_supplier' and p_new_status in ('in_progress','waiting_internal','resolved','rejected')) or
    (v_ticket.status='waiting_internal' and p_new_status in ('in_progress','waiting_supplier','resolved','rejected')) or
    (v_ticket.status='resolved' and p_new_status in ('closed','in_progress')) or
    (v_ticket.status=p_new_status and p_new_status not in ('closed','rejected'))
  ) then
    raise exception 'Supplier support status transition % -> % is not allowed',v_ticket.status,p_new_status using errcode='55000';
  end if;
  v_event:=case
    when v_ticket.status<>p_new_status then 'status_changed'
    when v_ticket.assigned_to is distinct from p_assigned_to then 'assigned'
    else 'sla_changed' end;
  update public.supplier_support_tickets set
    status=p_new_status,assigned_to=p_assigned_to,sla_target_at=p_sla_target_at,
    resolved_at=case when p_new_status='resolved' then coalesce(resolved_at,now())
      when p_new_status='in_progress' and v_ticket.status='resolved' then null else resolved_at end,
    updated_by=auth.uid(),updated_at=now()
  where id=p_ticket_id;
  insert into public.supplier_support_ticket_events(
    ticket_id,event_type,previous_status,new_status,assigned_to,reason,actor_id
  ) values(p_ticket_id,v_event,v_ticket.status,p_new_status,p_assigned_to,left(p_reason,2000),auth.uid());
end;
$$;

create or replace function private.admin_add_supplier_support_note(p_ticket_id uuid,p_body text)
returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_id uuid:=gen_random_uuid();
begin
  if not private.can_manage_orders() then raise exception 'Supplier support permission required' using errcode='42501'; end if;
  if length(btrim(coalesce(p_body,''))) not between 1 and 5000 then raise exception 'Support note is required' using errcode='22023'; end if;
  if not exists(select 1 from public.supplier_support_tickets where id=p_ticket_id and status not in ('closed','rejected') for update) then
    raise exception 'Active supplier support ticket not found' using errcode='P0002';
  end if;
  insert into public.supplier_support_ticket_messages(id,ticket_id,body,created_by)
  values(v_id,p_ticket_id,btrim(p_body),auth.uid());
  insert into public.supplier_support_ticket_events(ticket_id,event_type,reason,actor_id)
  values(p_ticket_id,'note_added',left(p_body,2000),auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_escalate_supplier_support_ticket(p_ticket_id uuid,p_reason text)
returns void language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_ticket public.supplier_support_tickets%rowtype; v_priority text;
begin
  if not private.can_manage_orders() then raise exception 'Supplier support permission required' using errcode='42501'; end if;
  if length(btrim(coalesce(p_reason,'')))<4 then raise exception 'Escalation reason is required' using errcode='22023'; end if;
  select * into v_ticket from public.supplier_support_tickets where id=p_ticket_id and status not in ('closed','rejected') for update;
  if not found then raise exception 'Active supplier support ticket not found' using errcode='P0002'; end if;
  v_priority:=case v_ticket.priority when 'low' then 'normal' when 'normal' then 'high' when 'high' then 'urgent' else 'urgent' end;
  update public.supplier_support_tickets set priority=v_priority,updated_by=auth.uid(),updated_at=now() where id=p_ticket_id;
  insert into public.supplier_support_ticket_events(ticket_id,event_type,previous_status,new_status,reason,actor_id)
  values(p_ticket_id,'escalated',v_ticket.status,v_ticket.status,left(p_reason,2000),auth.uid());
end;
$$;

create or replace function private.admin_register_supplier_support_attachment(
  p_ticket_id uuid,p_supplier_id text,p_file_name text,p_mime_type text,
  p_byte_size bigint,p_storage_object_path text,p_note text
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_id uuid:=gen_random_uuid(); v_path text:=btrim(coalesce(p_storage_object_path,''));
begin
  if not private.can_upload_supplier_support_ticket(p_ticket_id,p_supplier_id) then raise exception 'Supplier support attachment upload is not allowed for this case' using errcode='42501'; end if;
  if length(btrim(coalesce(p_file_name,''))) not between 1 and 240
    or p_mime_type not in ('application/pdf','image/jpeg','image/png','image/webp','text/plain')
    or p_byte_size not between 1 and 10485760
    or length(coalesce(p_note,''))>1000
    or v_path !~ ('^supplier-support/'||p_supplier_id||'/'||p_ticket_id::text||'/[^/]+$') then
    raise exception 'Invalid supplier support attachment metadata' using errcode='22023';
  end if;
  if not exists(
    select 1 from storage.objects o
    where o.bucket_id='supplier-support-private' and o.name=v_path
      and coalesce((o.metadata->>'size')::bigint,p_byte_size)=p_byte_size
      and coalesce(o.metadata->>'mimetype',p_mime_type)=p_mime_type
  ) then raise exception 'Private support attachment object not found or metadata mismatch' using errcode='P0002'; end if;
  insert into public.supplier_support_attachments(
    id,ticket_id,supplier_id,file_name,mime_type,byte_size,storage_object_path,note,uploaded_by
  ) values(v_id,p_ticket_id,p_supplier_id,left(btrim(p_file_name),240),p_mime_type,
    p_byte_size,v_path,left(btrim(coalesce(p_note,'')),1000),auth.uid());
  insert into public.supplier_support_ticket_events(ticket_id,event_type,reason,actor_id)
  values(p_ticket_id,'note_added','Private attachment added: '||left(p_file_name,240),auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_get_supplier_support_ticket_detail(p_ticket_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_orders() then raise exception 'Supplier support permission required' using errcode='42501'; end if;
  select to_jsonb(t)||jsonb_build_object(
    'events',coalesce((select jsonb_agg(to_jsonb(e) order by e.created_at desc)
      from public.supplier_support_ticket_events e where e.ticket_id=t.id),'[]'::jsonb),
    'messages',coalesce((select jsonb_agg(to_jsonb(m) order by m.created_at desc)
      from public.supplier_support_ticket_messages m where m.ticket_id=t.id),'[]'::jsonb),
    'attachments',coalesce((select jsonb_agg(to_jsonb(a) order by a.created_at desc)
      from public.supplier_support_attachments a where a.ticket_id=t.id),'[]'::jsonb),
    'sla_state',case when t.sla_target_at is null then 'not_configured'
      when t.sla_target_at<now() and t.status not in ('resolved','closed','rejected') then 'overdue'
      else 'within_target' end
  ) into v_result from public.supplier_support_tickets t where t.id=p_ticket_id;
  if v_result is null then raise exception 'Supplier support ticket not found' using errcode='P0002'; end if;
  return v_result;
end;
$$;

revoke all on function private.admin_create_supplier_support_ticket(text,text,text,text,text,text,timestamptz),
  private.admin_get_supplier_support_tickets(text,text,text,integer,integer),
  private.admin_update_supplier_support_ticket(uuid,text,uuid,timestamptz,text),
  private.admin_add_supplier_support_note(uuid,text),private.admin_escalate_supplier_support_ticket(uuid,text),
  private.admin_register_supplier_support_attachment(uuid,text,text,text,bigint,text,text),
  private.admin_get_supplier_support_ticket_detail(uuid) from public,anon;
grant execute on function private.admin_create_supplier_support_ticket(text,text,text,text,text,text,timestamptz),
  private.admin_get_supplier_support_tickets(text,text,text,integer,integer),
  private.admin_update_supplier_support_ticket(uuid,text,uuid,timestamptz,text),
  private.admin_add_supplier_support_note(uuid,text),private.admin_escalate_supplier_support_ticket(uuid,text),
  private.admin_register_supplier_support_attachment(uuid,text,text,text,bigint,text,text),
  private.admin_get_supplier_support_ticket_detail(uuid) to authenticated;

create or replace function public.admin_create_supplier_support_ticket(
  p_supplier_id text,p_category text,p_priority text,p_subject text,p_description text,
  p_order_id text default '',p_sla_target_at timestamptz default null
) returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_supplier_support_ticket($1,$2,$3,$4,$5,$6,$7) $$;
create or replace function public.admin_get_supplier_support_tickets(
  p_supplier_id text,p_status text default 'all',p_query text default '',p_offset integer default 0,p_limit integer default 50
) returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_supplier_support_tickets($1,$2,$3,$4,$5) $$;
create or replace function public.admin_update_supplier_support_ticket(
  p_ticket_id uuid,p_new_status text,p_assigned_to uuid,p_sla_target_at timestamptz,p_reason text
) returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_update_supplier_support_ticket($1,$2,$3,$4,$5) $$;
create or replace function public.admin_add_supplier_support_note(p_ticket_id uuid,p_body text)
returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_add_supplier_support_note($1,$2) $$;
create or replace function public.admin_escalate_supplier_support_ticket(p_ticket_id uuid,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_escalate_supplier_support_ticket($1,$2) $$;
create or replace function public.admin_register_supplier_support_attachment(
  p_ticket_id uuid,p_supplier_id text,p_file_name text,p_mime_type text,
  p_byte_size bigint,p_storage_object_path text,p_note text
) returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_register_supplier_support_attachment($1,$2,$3,$4,$5,$6,$7) $$;
create or replace function public.admin_get_supplier_support_ticket_detail(p_ticket_id uuid)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_supplier_support_ticket_detail($1) $$;

revoke all on function public.admin_create_supplier_support_ticket(text,text,text,text,text,text,timestamptz),
  public.admin_get_supplier_support_tickets(text,text,text,integer,integer),
  public.admin_update_supplier_support_ticket(uuid,text,uuid,timestamptz,text),
  public.admin_add_supplier_support_note(uuid,text),public.admin_escalate_supplier_support_ticket(uuid,text),
  public.admin_register_supplier_support_attachment(uuid,text,text,text,bigint,text,text),
  public.admin_get_supplier_support_ticket_detail(uuid) from public,anon;
grant execute on function public.admin_create_supplier_support_ticket(text,text,text,text,text,text,timestamptz),
  public.admin_get_supplier_support_tickets(text,text,text,integer,integer),
  public.admin_update_supplier_support_ticket(uuid,text,uuid,timestamptz,text),
  public.admin_add_supplier_support_note(uuid,text),public.admin_escalate_supplier_support_ticket(uuid,text),
  public.admin_register_supplier_support_attachment(uuid,text,text,text,bigint,text,text),
  public.admin_get_supplier_support_ticket_detail(uuid) to authenticated;
