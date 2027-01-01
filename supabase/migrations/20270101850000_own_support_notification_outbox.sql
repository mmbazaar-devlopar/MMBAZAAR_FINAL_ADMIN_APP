-- Own customer notification outbox with consent-gated enqueue, bounded retries and dead-letter state.
create table if not exists own_business.support_ticket_message_requests (
 request_id uuid primary key,
 request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
 message_id uuid not null unique references own_business.support_ticket_messages(id) on delete restrict,
 created_at timestamptz not null default now()
);
alter table own_business.support_ticket_message_requests enable row level security;
revoke all on own_business.support_ticket_message_requests from public,anon,authenticated;
drop trigger if exists own_support_ticket_message_requests_immutable on own_business.support_ticket_message_requests;
create trigger own_support_ticket_message_requests_immutable
 before update or delete on own_business.support_ticket_message_requests
 for each row execute function private.prevent_own_customer_event_mutation();

create table if not exists own_business.support_notification_outbox (
 id uuid primary key default gen_random_uuid(),
 message_id uuid not null unique references own_business.support_ticket_messages(id) on delete restrict,
 ticket_id uuid not null references own_business.support_tickets(id) on delete restrict,
 customer_key text not null references own_business.customer_profiles(customer_key) on delete restrict,
 channel text not null check(channel in ('email','sms','whatsapp','push')),
 consent_event_id uuid not null references own_business.customer_consent_events(id) on delete restrict,
 status text not null default 'queued' check(status in ('queued','sending','sent','failed','dead_letter')),
 attempts integer not null default 0 check(attempts between 0 and 5),
 max_attempts integer not null default 5 check(max_attempts=5),
 next_attempt_at timestamptz not null default now(),
 lease_expires_at timestamptz,
 provider_reference text not null default '',
 last_error_code text not null default '',
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now()
);
create index if not exists own_support_notification_due_idx
 on own_business.support_notification_outbox(status,next_attempt_at,created_at);
create index if not exists own_support_notification_ticket_idx
 on own_business.support_notification_outbox(ticket_id,created_at desc);
alter table own_business.support_notification_outbox enable row level security;
revoke all on own_business.support_notification_outbox from public,anon,authenticated;

create table if not exists own_business.support_notification_events (
 id uuid primary key default gen_random_uuid(),
 outbox_id uuid not null references own_business.support_notification_outbox(id) on delete restrict,
 event_type text not null check(event_type in ('queued','claimed','sent','failed','retry_scheduled','dead_letter','manual_retry')),
 actor_id uuid references auth.users(id) on delete restrict,
 reason text not null default '',
 payload jsonb not null default '{}'::jsonb check(jsonb_typeof(payload)='object'),
 created_at timestamptz not null default now()
);
alter table own_business.support_notification_events enable row level security;
revoke all on own_business.support_notification_events from public,anon,authenticated;
drop trigger if exists own_support_notification_events_immutable on own_business.support_notification_events;
create trigger own_support_notification_events_immutable
 before update or delete on own_business.support_notification_events
 for each row execute function private.prevent_own_customer_event_mutation();

create or replace function private.prevent_own_support_notification_outbox_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 if tg_op='DELETE' then raise exception 'Support notification outbox is retained for audit' using errcode='55000'; end if;
 if new.id is distinct from old.id or new.message_id is distinct from old.message_id
   or new.ticket_id is distinct from old.ticket_id or new.customer_key is distinct from old.customer_key
   or new.channel is distinct from old.channel or new.consent_event_id is distinct from old.consent_event_id
   or new.created_at is distinct from old.created_at then
   raise exception 'Support notification outbox identity is immutable' using errcode='55000';
 end if;
 if new.attempts<old.attempts or new.attempts>old.max_attempts then
   raise exception 'Support notification attempts cannot decrease or exceed the maximum' using errcode='55000';
 end if;
 if old.status='sent' or old.status='dead_letter' then
   raise exception 'Sent and dead-letter notifications are terminal' using errcode='55000';
 end if;
 return new;
end $$;
drop trigger if exists own_support_notification_outbox_guard on own_business.support_notification_outbox;
create trigger own_support_notification_outbox_guard
 before update or delete on own_business.support_notification_outbox
 for each row execute function private.prevent_own_support_notification_outbox_mutation();

create or replace function private.admin_add_own_support_ticket_message_v2(
 p_request_id uuid,p_ticket_id uuid,p_visibility text,p_body text,p_template_id uuid,p_channel text
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_ticket own_business.support_tickets%rowtype;
 v_template own_business.support_response_templates%rowtype;
 v_consent own_business.customer_consent_events%rowtype;
 v_message_id uuid:=gen_random_uuid();
 v_channel text:=lower(btrim(coalesce(p_channel,'')));
 v_body text:=btrim(coalesce(p_body,''));
 v_fingerprint text;
 v_existing own_business.support_ticket_message_requests%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_ticket_id is null or p_visibility not in ('internal','customer')
   or length(v_body)<1 or length(v_body)>5000 then
   raise exception 'Invalid support message request' using errcode='22023';
 end if;
 if p_visibility='customer' and v_channel not in ('email','sms','whatsapp','push') then
   raise exception 'Customer-visible support messages require an explicit approved channel' using errcode='22023';
 end if;
 if p_visibility='internal' and v_channel<>'' then
   raise exception 'Internal notes cannot be queued for customer delivery' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_ticket_id::text,p_visibility,v_body,
   coalesce(p_template_id::text,''),v_channel,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:support-message:'||p_request_id::text,0));
 select * into v_existing from own_business.support_ticket_message_requests where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Support message request ID reused with different details' using errcode='23505';
   end if;
   return v_existing.message_id;
 end if;
 select * into v_ticket from own_business.support_tickets where id=p_ticket_id for update;
 if not found or v_ticket.status in ('closed','rejected') then
   raise exception 'Active support ticket not found' using errcode='P0002';
 end if;
 if p_visibility='customer' then
   select * into v_template from own_business.support_response_templates
   where id=p_template_id and status='approved';
   if not found or v_template.body<>v_body then
     raise exception 'Customer-visible responses must use an approved verified template' using errcode='42501';
   end if;
   select * into v_consent from own_business.customer_consent_events
   where private.resolve_own_customer_key(customer_key)=private.resolve_own_customer_key(v_ticket.customer_key)
     and channel=v_channel
   order by created_at desc,id desc limit 1;
   if not found or not v_consent.granted then
     raise exception 'Latest customer consent does not permit this notification channel' using errcode='42501';
   end if;
 end if;
 insert into own_business.support_ticket_messages(
   id,ticket_id,visibility,template_id,body,delivery_status,created_by
 ) values(
   v_message_id,p_ticket_id,p_visibility,p_template_id,v_body,
   case when p_visibility='customer' then 'queued' else 'not_sent' end,auth.uid()
 );
 insert into own_business.support_ticket_message_requests(request_id,request_fingerprint,message_id)
 values(p_request_id,v_fingerprint,v_message_id);
 if p_visibility='customer' then
   insert into own_business.support_notification_outbox(
     message_id,ticket_id,customer_key,channel,consent_event_id
   ) values(v_message_id,p_ticket_id,v_ticket.customer_key,v_channel,v_consent.id);
   insert into own_business.support_notification_events(outbox_id,event_type,actor_id,reason,payload)
   select id,'queued',auth.uid(),'Consent-gated support notification queued',
     jsonb_build_object('channel',v_channel,'consent_event_id',v_consent.id)
   from own_business.support_notification_outbox where message_id=v_message_id;
 end if;
 insert into own_business.support_ticket_events(ticket_id,event_type,reason,actor_id)
 values(p_ticket_id,'note_added',case when p_visibility='internal' then left(v_body,2000)
   else 'Customer-visible approved template queued through consent-gated notification outbox' end,auth.uid());
 return v_message_id;
end $$;

create or replace function private.admin_list_own_support_notification_queue(
 p_status text default 'all',p_limit integer default 100
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;v_total integer;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_status not in ('all','queued','sending','sent','failed','dead_letter') or p_limit not between 1 and 100 then
   raise exception 'Invalid support notification queue filter' using errcode='22023';
 end if;
 select count(*)::integer into v_total from own_business.support_notification_outbox o
 where p_status='all' or o.status=p_status;
 select coalesce(jsonb_agg(jsonb_build_object(
   'outbox_id',q.id,'ticket_id',q.ticket_id,'message_id',q.message_id,
   'channel',q.channel,'status',q.status,'attempts',q.attempts,'max_attempts',q.max_attempts,
   'next_attempt_at',q.next_attempt_at,'provider_reference',q.provider_reference,
   'last_error_code',q.last_error_code,'created_at',q.created_at,
   'ticket_number',t.ticket_no,'customer_key',q.customer_key
 ) order by q.created_at desc,q.id desc),'[]'::jsonb)
 into v_rows
 from (select * from own_business.support_notification_outbox o
   where p_status='all' or o.status=p_status
   order by o.created_at desc,o.id desc limit p_limit) q
 join own_business.support_tickets t on t.id=q.ticket_id;
 return jsonb_build_object('items',v_rows,'total_count',v_total,'has_more',v_total>p_limit,'page_limit',p_limit);
end $$;

create or replace function private.admin_retry_own_support_notification(p_outbox_id uuid,p_reason text)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_row own_business.support_notification_outbox%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_outbox_id is null or length(btrim(coalesce(p_reason,'')))<4 then
   raise exception 'Notification retry reason is required' using errcode='22023';
 end if;
 select * into v_row from own_business.support_notification_outbox where id=p_outbox_id for update;
 if not found or v_row.status<>'failed' or v_row.attempts>=v_row.max_attempts then
   raise exception 'Only retryable failed notifications can be manually retried' using errcode='55000';
 end if;
 update own_business.support_notification_outbox set status='queued',next_attempt_at=now(),
   lease_expires_at=null,last_error_code='',updated_at=now() where id=p_outbox_id;
 insert into own_business.support_notification_events(outbox_id,event_type,actor_id,reason,payload)
 values(p_outbox_id,'manual_retry',auth.uid(),left(p_reason,1000),
   jsonb_build_object('attempts',v_row.attempts,'previous_status',v_row.status));
 return jsonb_build_object('outbox_id',p_outbox_id,'status','queued');
end $$;

-- Service-role worker boundary: claim and record provider outcomes; the admin UI never sends messages.
create or replace function private.admin_claim_own_support_notification_batch(p_limit integer default 20)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;
begin
 if auth.role()<>'service_role' then raise exception 'Notification worker service role required' using errcode='42501'; end if;
 if p_limit not between 1 and 100 then raise exception 'Invalid notification worker batch size' using errcode='22023'; end if;
 with expired as (
   update own_business.support_notification_outbox o
   set status='dead_letter',last_error_code='worker_lease_expired',updated_at=now()
   where o.status='sending' and o.lease_expires_at<=now() and o.attempts>=o.max_attempts
   returning o.id
 )
 insert into own_business.support_notification_events(outbox_id,event_type,reason,payload)
 select id,'dead_letter','Worker lease expired after maximum delivery attempts.',
   jsonb_build_object('error_code','worker_lease_expired') from expired;
 with revoked as (
   update own_business.support_notification_outbox o
   set status='dead_letter',last_error_code='consent_revoked',updated_at=now()
   where o.status in ('queued','failed')
     and coalesce((
       select ce.granted from own_business.customer_consent_events ce
       where private.resolve_own_customer_key(ce.customer_key)=private.resolve_own_customer_key(o.customer_key)
         and ce.channel=o.channel
       order by ce.created_at desc,ce.id desc limit 1
     ),false)=false
   returning o.id
 )
 insert into own_business.support_notification_events(outbox_id,event_type,reason,payload)
 select id,'dead_letter','Current customer consent is missing; delivery was blocked.',
   jsonb_build_object('error_code','consent_revoked') from revoked;
 with due as (
   select o.id from own_business.support_notification_outbox o
   where (
     (o.status in ('queued','failed') and o.next_attempt_at<=now())
     or (o.status='sending' and o.lease_expires_at<=now())
   ) and o.attempts<o.max_attempts
   order by o.next_attempt_at,o.created_at,o.id
   for update skip locked limit p_limit
 ), claimed as (
   update own_business.support_notification_outbox o set
     status='sending',attempts=o.attempts+1,lease_expires_at=now()+interval '10 minutes',updated_at=now()
   from due where o.id=due.id
   returning o.*
 )
 select coalesce(jsonb_agg(jsonb_build_object(
   'outbox_id',c.id,'ticket_id',c.ticket_id,'message_id',c.message_id,
   'customer_key',c.customer_key,'channel',c.channel,'attempt',c.attempts,
   'message_body',m.body,'template_id',m.template_id,'consent_event_id',c.consent_event_id
 ) order by c.created_at,c.id),'[]'::jsonb) into v_rows
 from claimed c join own_business.support_ticket_messages m on m.id=c.message_id;
 insert into own_business.support_notification_events(outbox_id,event_type,reason,payload)
 select (row->>'outbox_id')::uuid,'claimed','Notification claimed by service worker',
   jsonb_build_object('attempt',row->>'attempt','channel',row->>'channel')
 from jsonb_array_elements(v_rows) row;
 return jsonb_build_object('items',v_rows,'count',jsonb_array_length(v_rows));
end $$;

create or replace function private.admin_record_own_support_notification_result(
 p_outbox_id uuid,p_success boolean,p_provider_reference text,p_error_code text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_row own_business.support_notification_outbox%rowtype;v_status text;v_next timestamptz;
begin
 if auth.role()<>'service_role' then raise exception 'Notification worker service role required' using errcode='42501'; end if;
 if p_outbox_id is null or length(btrim(coalesce(p_reason,'')))<4
   or length(coalesce(p_provider_reference,''))>300 or length(coalesce(p_error_code,''))>120
   or (p_success and length(btrim(coalesce(p_provider_reference,'')))=0) then
   raise exception 'Notification provider result is invalid' using errcode='22023';
 end if;
 select * into v_row from own_business.support_notification_outbox where id=p_outbox_id for update;
 if not found or v_row.status<>'sending' then raise exception 'Notification is not in sending state' using errcode='40001'; end if;
 if p_success then
   v_status:='sent';v_next:=v_row.next_attempt_at;
 else
   v_status:=case when v_row.attempts>=v_row.max_attempts then 'dead_letter' else 'failed' end;
   v_next:=now()+case v_row.attempts when 1 then interval '5 minutes'
     when 2 then interval '15 minutes' when 3 then interval '1 hour' else interval '4 hours' end;
 end if;
 update own_business.support_notification_outbox set status=v_status,
   provider_reference=case when p_success then btrim(p_provider_reference) else provider_reference end,
   last_error_code=case when p_success then '' else btrim(p_error_code) end,
   next_attempt_at=v_next,lease_expires_at=null,updated_at=now() where id=p_outbox_id;
 insert into own_business.support_notification_events(outbox_id,event_type,reason,payload)
 values(p_outbox_id,
   case when p_success then 'sent' when v_status='dead_letter' then 'dead_letter' else 'failed' end,
   left(p_reason,1000),jsonb_build_object('provider_reference',case when p_success then btrim(p_provider_reference) else '' end,
     'error_code',case when p_success then '' else btrim(p_error_code) end,
     'attempts',v_row.attempts,'status',v_status));
 return jsonb_build_object('outbox_id',p_outbox_id,'status',v_status,'attempts',v_row.attempts);
end $$;

-- Preserve the immutable message row; effective delivery state is projected from the outbox.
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
     'id',m.id,'visibility',m.visibility,'body',m.body,
     'delivery_status',coalesce(o.status,m.delivery_status),
     'channel',o.channel,'outbox_id',o.id,'attempts',o.attempts,
     'last_error_code',o.last_error_code,'next_attempt_at',o.next_attempt_at,
     'template_id',m.template_id,'created_by',m.created_by,'created_at',m.created_at)
     order by m.created_at desc)
     from own_business.support_ticket_messages m
     left join own_business.support_notification_outbox o on o.message_id=m.id
     where m.ticket_id=t.id),'[]'::jsonb),
   'sla_state',case when t.sla_target_at is null then 'not_configured'
     when t.sla_target_at<now() and t.status not in ('resolved','closed','rejected') then 'overdue'
     else 'within_target' end,
   'call_attempts',coalesce((
     select jsonb_agg(jsonb_build_object(
       'id',a.id,'outcome',a.outcome,'contact_channel',a.contact_channel,
       'duration_seconds',a.duration_seconds,'follow_up_at',a.follow_up_at,
       'note',a.note,'actor_id',a.actor_id,'attempted_at',a.attempted_at)
       order by a.attempted_at desc,a.id desc)
     from (select a.* from own_business.support_ticket_call_attempts a
       where a.ticket_id=t.id order by a.attempted_at desc,a.id desc limit 50) a
   ),'[]'::jsonb),
   'call_attempts_total_count',(select count(*)::integer from own_business.support_ticket_call_attempts a where a.ticket_id=t.id),
   'call_attempts_truncated',(select count(*)>50 from own_business.support_ticket_call_attempts a where a.ticket_id=t.id)
 ) into v_result from own_business.support_tickets t where t.id=p_ticket_id;
 if v_result is null then raise exception 'Support ticket not found' using errcode='P0002'; end if;
 return v_result;
end $$;

revoke all on function private.admin_add_own_support_ticket_message_v2(uuid,uuid,text,text,uuid,text),
 private.admin_list_own_support_notification_queue(text,integer),
 private.admin_retry_own_support_notification(uuid,text),
 private.admin_claim_own_support_notification_batch(integer),
 private.admin_record_own_support_notification_result(uuid,boolean,text,text,text)
 from public,anon,authenticated;
grant execute on function private.admin_add_own_support_ticket_message_v2(uuid,uuid,text,text,uuid,text),
 private.admin_list_own_support_notification_queue(text,integer),
 private.admin_retry_own_support_notification(uuid,text)
 to authenticated;
-- Service-role worker boundary is explicit; authenticated app users cannot claim or record provider outcomes.
grant execute on function private.admin_claim_own_support_notification_batch(integer),
 private.admin_record_own_support_notification_result(uuid,boolean,text,text,text)
 to service_role;
create or replace function public.admin_add_own_support_ticket_message_v2(
 p_request_id uuid,p_ticket_id uuid,p_visibility text,p_body text,p_template_id uuid,p_channel text
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_add_own_support_ticket_message_v2($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_list_own_support_notification_queue(
 p_status text default 'all',p_limit integer default 100
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_support_notification_queue($1,$2) $$;
create or replace function public.admin_retry_own_support_notification(p_outbox_id uuid,p_reason text)
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_retry_own_support_notification($1,$2) $$;
revoke all on function public.admin_add_own_support_ticket_message_v2(uuid,uuid,text,text,uuid,text),
 public.admin_list_own_support_notification_queue(text,integer),
 public.admin_retry_own_support_notification(uuid,text)
 from public,anon;
grant execute on function public.admin_add_own_support_ticket_message_v2(uuid,uuid,text,text,uuid,text),
 public.admin_list_own_support_notification_queue(text,integer),
 public.admin_retry_own_support_notification(uuid,text)
 to authenticated;

create or replace function public.admin_claim_own_support_notification_batch(p_limit integer default 20)
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $ select private.admin_claim_own_support_notification_batch($1) $;
create or replace function public.admin_record_own_support_notification_result(
 p_outbox_id uuid,p_success boolean,p_provider_reference text,p_error_code text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $ select private.admin_record_own_support_notification_result($1,$2,$3,$4,$5) $;
revoke all on function public.admin_claim_own_support_notification_batch(integer),
 public.admin_record_own_support_notification_result(uuid,boolean,text,text,text)
 from public,anon,authenticated;
grant execute on function public.admin_claim_own_support_notification_batch(integer),
 public.admin_record_own_support_notification_result(uuid,boolean,text,text,text)
 to service_role;

comment on table own_business.support_notification_outbox is
'Consent-gated Own customer support notification outbox. Admin UI can enqueue/retry but only service-role workers can claim and record provider delivery results.';
