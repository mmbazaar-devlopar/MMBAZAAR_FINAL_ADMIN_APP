-- Own CRM privacy requests, ticket escalation/messages and verified response templates.
create table if not exists own_business.customer_privacy_requests (
  id uuid primary key default gen_random_uuid(),
  request_no text not null unique,
  customer_key text not null references own_business.customer_profiles(customer_key) on delete restrict,
  request_type text not null check (request_type in ('access_export','deletion')),
  status text not null default 'submitted'
    check (status in ('submitted','in_review','approved','approved_pending_policy','rejected','completed')),
  reason text not null,
  requested_by uuid not null references auth.users(id),
  reviewed_by uuid references auth.users(id),
  reviewed_at timestamptz,
  review_reason text not null default '',
  completed_at timestamptz,
  created_at timestamptz not null default now()
);
create index if not exists own_customer_privacy_queue_idx
  on own_business.customer_privacy_requests(status,created_at desc);

create table if not exists own_business.support_response_templates (
  id uuid primary key default gen_random_uuid(),
  template_code text not null unique,
  title text not null,
  category text not null,
  locale text not null check (locale in ('bn','en')),
  body text not null,
  status text not null default 'draft' check (status in ('draft','approved','archived')),
  created_by uuid not null references auth.users(id),
  approved_by uuid references auth.users(id),
  approved_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create table if not exists own_business.support_ticket_messages (
  id uuid primary key default gen_random_uuid(),
  ticket_id uuid not null references own_business.support_tickets(id) on delete restrict,
  visibility text not null check (visibility in ('internal','customer')),
  template_id uuid references own_business.support_response_templates(id) on delete restrict,
  body text not null,
  delivery_status text not null default 'not_sent' check (delivery_status in ('not_sent','queued','sent','failed')),
  created_by uuid not null references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists own_support_ticket_messages_idx
  on own_business.support_ticket_messages(ticket_id,created_at desc);

alter table own_business.customer_privacy_requests enable row level security;
alter table own_business.support_response_templates enable row level security;
alter table own_business.support_ticket_messages enable row level security;
revoke all on own_business.customer_privacy_requests,own_business.support_response_templates,
  own_business.support_ticket_messages from public,anon,authenticated;

drop trigger if exists own_support_ticket_messages_immutable on own_business.support_ticket_messages;
create trigger own_support_ticket_messages_immutable before update or delete
on own_business.support_ticket_messages for each row execute function private.prevent_own_customer_event_mutation();

create or replace function private.admin_create_own_customer_privacy_request(
  p_customer_key text,p_request_type text,p_reason text
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=gen_random_uuid(); v_no text:='PRIV-'||to_char(clock_timestamp() at time zone 'UTC','YYYYMMDD')||'-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,8));
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if not private.own_customer_key_exists(p_customer_key) then raise exception 'Own customer identity not found' using errcode='P0002'; end if;
  if p_request_type not in ('access_export','deletion') or length(btrim(coalesce(p_reason,'')))<4 then
    raise exception 'Privacy request type and reason are required' using errcode='22023';
  end if;
  insert into own_business.customer_profiles(customer_key,created_by,updated_by)
  values(p_customer_key,auth.uid(),auth.uid()) on conflict(customer_key) do nothing;
  insert into own_business.customer_privacy_requests(id,request_no,customer_key,request_type,reason,requested_by)
  values(v_id,v_no,p_customer_key,p_request_type,left(p_reason,2000),auth.uid());
  insert into own_business.customer_crm_audit(customer_key,entity_type,entity_id,action,actor_id)
  values(p_customer_key,'privacy_request',v_id::text,'submitted',auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_review_own_customer_privacy_request(
  p_request_id uuid,p_decision text,p_reason text
) returns void language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_request own_business.customer_privacy_requests%rowtype; v_status text;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if p_decision not in ('approve','reject','in_review') or length(btrim(coalesce(p_reason,'')))<4 then
    raise exception 'Privacy decision and reason are required' using errcode='22023';
  end if;
  select * into v_request from own_business.customer_privacy_requests where id=p_request_id and status in ('submitted','in_review') for update;
  if not found then raise exception 'Privacy request is not reviewable' using errcode='55000'; end if;
  if v_request.requested_by=auth.uid() and p_decision<>'in_review' then
    raise exception 'Requester cannot approve or reject their own privacy request' using errcode='42501';
  end if;
  v_status:=case when p_decision='approve' and v_request.request_type='deletion' then 'approved_pending_policy'
    when p_decision='approve' then 'approved' when p_decision='reject' then 'rejected' else 'in_review' end;
  update own_business.customer_privacy_requests set status=v_status,reviewed_by=auth.uid(),
    reviewed_at=now(),review_reason=left(p_reason,2000) where id=p_request_id;
  insert into own_business.customer_crm_audit(customer_key,entity_type,entity_id,action,actor_id,details)
  values(v_request.customer_key,'privacy_request',p_request_id::text,v_status,auth.uid(),jsonb_build_object('reason',p_reason));
end;
$$;

create or replace function private.admin_get_own_customer_privacy_requests(p_status text default 'all')
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if p_status not in ('all','submitted','in_review','approved','approved_pending_policy','rejected','completed') then
    raise exception 'Invalid privacy request filter' using errcode='22023';
  end if;
  return coalesce((select jsonb_agg(to_jsonb(r) order by r.created_at desc)
    from own_business.customer_privacy_requests r where p_status='all' or r.status=p_status),'[]'::jsonb);
end;
$$;

create or replace function private.admin_export_own_customer_data(p_request_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_request own_business.customer_privacy_requests%rowtype; v_result jsonb;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  select * into v_request from own_business.customer_privacy_requests
    where id=p_request_id and request_type='access_export' and status='approved';
  if not found then raise exception 'Approved customer access/export request required' using errcode='42501'; end if;
  select private.admin_get_own_customer_profile(v_request.customer_key) into v_result;
  update own_business.customer_privacy_requests set status='completed',completed_at=now() where id=p_request_id;
  return v_result;
end;
$$;

create or replace function private.admin_create_own_support_response_template(
  p_template_code text,p_title text,p_category text,p_locale text,p_body text
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=gen_random_uuid();
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if nullif(btrim(p_template_code),'') is null or nullif(btrim(p_title),'') is null
    or nullif(btrim(p_category),'') is null or p_locale not in ('bn','en')
    or length(btrim(coalesce(p_body,'')))<10 or length(p_body)>5000 then
    raise exception 'Invalid response template' using errcode='22023';
  end if;
  insert into own_business.support_response_templates(id,template_code,title,category,locale,body,created_by)
  values(v_id,upper(btrim(p_template_code)),btrim(p_title),left(btrim(p_category),100),p_locale,btrim(p_body),auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_review_own_support_response_template(
  p_template_id uuid,p_approve boolean,p_reason text
) returns void language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_template own_business.support_response_templates%rowtype;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if length(btrim(coalesce(p_reason,'')))<4 then raise exception 'Template review reason is required' using errcode='22023'; end if;
  select * into v_template from own_business.support_response_templates where id=p_template_id and status='draft' for update;
  if not found then raise exception 'Draft response template not found' using errcode='P0002'; end if;
  if v_template.created_by=auth.uid() then raise exception 'Template author cannot approve their own response template' using errcode='42501'; end if;
  update own_business.support_response_templates set status=case when p_approve then 'approved' else 'archived' end,
    approved_by=case when p_approve then auth.uid() else null end,
    approved_at=case when p_approve then now() else null end,updated_at=now()
  where id=p_template_id;
end;
$$;

create or replace function private.admin_get_own_support_response_templates(p_locale text default 'all')
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if p_locale not in ('all','bn','en') then raise exception 'Invalid template locale' using errcode='22023'; end if;
  return coalesce((select jsonb_agg(to_jsonb(t) order by t.locale,t.category,t.template_code)
    from own_business.support_response_templates t
    where t.status='approved' and (p_locale='all' or t.locale=p_locale)),'[]'::jsonb);
end;
$$;

create or replace function private.admin_add_own_support_ticket_message(
  p_ticket_id uuid,p_visibility text,p_body text,p_template_id uuid default null
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_ticket own_business.support_tickets%rowtype; v_template own_business.support_response_templates%rowtype; v_id uuid:=gen_random_uuid();
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if p_visibility not in ('internal','customer') or length(btrim(coalesce(p_body,'')))<1 or length(p_body)>5000 then
    raise exception 'Invalid support message' using errcode='22023';
  end if;
  select * into v_ticket from own_business.support_tickets where id=p_ticket_id for update;
  if not found then raise exception 'Support ticket not found' using errcode='P0002'; end if;
  if p_visibility='customer' then
    select * into v_template from own_business.support_response_templates
      where id=p_template_id and status='approved';
    if not found or v_template.body<>p_body then
      raise exception 'Customer-visible responses must use an approved verified template' using errcode='42501';
    end if;
  end if;
  insert into own_business.support_ticket_messages(id,ticket_id,visibility,template_id,body,created_by)
  values(v_id,p_ticket_id,p_visibility,p_template_id,btrim(p_body),auth.uid());
  insert into own_business.support_ticket_events(ticket_id,event_type,reason,actor_id)
  values(p_ticket_id,'note_added',left(p_body,2000),auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_escalate_own_support_ticket(p_ticket_id uuid,p_reason text)
returns void language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_ticket own_business.support_tickets%rowtype; v_priority text;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if length(btrim(coalesce(p_reason,'')))<4 then raise exception 'Escalation reason is required' using errcode='22023'; end if;
  select * into v_ticket from own_business.support_tickets where id=p_ticket_id and status not in ('closed','rejected') for update;
  if not found then raise exception 'Active support ticket not found' using errcode='P0002'; end if;
  v_priority:=case v_ticket.priority when 'low' then 'normal' when 'normal' then 'high' when 'high' then 'urgent' else 'urgent' end;
  update own_business.support_tickets set priority=v_priority,updated_at=now() where id=p_ticket_id;
  insert into own_business.support_ticket_events(ticket_id,event_type,previous_status,new_status,reason,actor_id)
  values(p_ticket_id,'escalated',v_ticket.status,v_ticket.status,left(p_reason,2000),auth.uid());
end;
$$;

create or replace function private.admin_get_own_support_ticket_detail(p_ticket_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  select to_jsonb(t)||jsonb_build_object(
    'events',coalesce((select jsonb_agg(to_jsonb(e) order by e.created_at desc)
      from own_business.support_ticket_events e where e.ticket_id=t.id),'[]'::jsonb),
    'messages',coalesce((select jsonb_agg(jsonb_build_object(
      'id',m.id,'visibility',m.visibility,'body',m.body,'delivery_status',m.delivery_status,
      'template_id',m.template_id,'created_by',m.created_by,'created_at',m.created_at)
      order by m.created_at desc) from own_business.support_ticket_messages m where m.ticket_id=t.id),'[]'::jsonb),
    'sla_state',case when t.sla_target_at is null then 'not_configured'
      when t.sla_target_at<now() and t.status not in ('resolved','closed','rejected') then 'overdue'
      else 'within_target' end
  ) into v_result from own_business.support_tickets t where t.id=p_ticket_id;
  if v_result is null then raise exception 'Support ticket not found' using errcode='P0002'; end if;
  return v_result;
end;
$$;

revoke all on function private.admin_create_own_customer_privacy_request(text,text,text),
  private.admin_review_own_customer_privacy_request(uuid,text,text),
  private.admin_get_own_customer_privacy_requests(text),private.admin_export_own_customer_data(uuid),
  private.admin_create_own_support_response_template(text,text,text,text,text),
  private.admin_review_own_support_response_template(uuid,boolean,text),
  private.admin_get_own_support_response_templates(text),
  private.admin_add_own_support_ticket_message(uuid,text,text,uuid),
  private.admin_escalate_own_support_ticket(uuid,text)
from public,anon,authenticated;
grant execute on function private.admin_create_own_customer_privacy_request(text,text,text),
  private.admin_review_own_customer_privacy_request(uuid,text,text),
  private.admin_get_own_customer_privacy_requests(text),private.admin_export_own_customer_data(uuid),
  private.admin_create_own_support_response_template(text,text,text,text,text),
  private.admin_review_own_support_response_template(uuid,boolean,text),
  private.admin_get_own_support_response_templates(text),
  private.admin_add_own_support_ticket_message(uuid,text,text,uuid),
  private.admin_escalate_own_support_ticket(uuid,text)
to authenticated;

create or replace function public.admin_create_own_customer_privacy_request(p_customer_key text,p_request_type text,p_reason text)
returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_own_customer_privacy_request($1,$2,$3) $$;
create or replace function public.admin_review_own_customer_privacy_request(p_request_id uuid,p_decision text,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_review_own_customer_privacy_request($1,$2,$3) $$;
create or replace function public.admin_get_own_customer_privacy_requests(p_status text default 'all')
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_customer_privacy_requests($1) $$;
create or replace function public.admin_export_own_customer_data(p_request_id uuid)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_export_own_customer_data($1) $$;
create or replace function public.admin_create_own_support_response_template(p_template_code text,p_title text,p_category text,p_locale text,p_body text)
returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_create_own_support_response_template($1,$2,$3,$4,$5) $$;
create or replace function public.admin_review_own_support_response_template(p_template_id uuid,p_approve boolean,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_review_own_support_response_template($1,$2,$3) $$;
create or replace function public.admin_get_own_support_response_templates(p_locale text default 'all')
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_support_response_templates($1) $$;
create or replace function public.admin_add_own_support_ticket_message(p_ticket_id uuid,p_visibility text,p_body text,p_template_id uuid default null)
returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_add_own_support_ticket_message($1,$2,$3,$4) $$;
create or replace function public.admin_escalate_own_support_ticket(p_ticket_id uuid,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_escalate_own_support_ticket($1,$2) $$;

revoke all on function public.admin_create_own_customer_privacy_request(text,text,text),
  public.admin_review_own_customer_privacy_request(uuid,text,text),
  public.admin_get_own_customer_privacy_requests(text),public.admin_export_own_customer_data(uuid),
  public.admin_create_own_support_response_template(text,text,text,text,text),
  public.admin_review_own_support_response_template(uuid,boolean,text),
  public.admin_get_own_support_response_templates(text),
  public.admin_add_own_support_ticket_message(uuid,text,text,uuid),
  public.admin_escalate_own_support_ticket(uuid,text)
from public,anon;
grant execute on function public.admin_create_own_customer_privacy_request(text,text,text),
  public.admin_review_own_customer_privacy_request(uuid,text,text),
  public.admin_get_own_customer_privacy_requests(text),public.admin_export_own_customer_data(uuid),
  public.admin_create_own_support_response_template(text,text,text,text,text),
  public.admin_review_own_support_response_template(uuid,boolean,text),
  public.admin_get_own_support_response_templates(text),
  public.admin_add_own_support_ticket_message(uuid,text,text,uuid),
  public.admin_escalate_own_support_ticket(uuid,text)
to authenticated;
