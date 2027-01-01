-- Consent-safe Own support satisfaction survey and complaint root-cause workflow.
create table if not exists own_business.support_ticket_satisfaction_surveys (
 id uuid primary key default gen_random_uuid(),
 ticket_id uuid not null references own_business.support_tickets(id) on delete restrict,
 order_id text not null default '',
 customer_key text not null references own_business.customer_profiles(customer_key) on delete restrict,
 channel text not null check(channel in ('email','sms','whatsapp','push')),
 consent_event_id uuid not null references own_business.customer_consent_events(id) on delete restrict,
 token_hash text not null unique check(token_hash ~ '^[0-9a-f]{64}$'),
 status text not null default 'queued' check(status in ('queued','sent','answered','failed','expired')),
 expires_at timestamptz not null,
 response_request_id uuid unique,
 rating integer check(rating between 1 and 5),
 reason_code text check(reason_code in ('delivery','product_quality','communication','billing','return_refund','other')),
 comment text not null default '',
 created_by uuid not null references auth.users(id) on delete restrict,
 created_at timestamptz not null default now(),
 sent_at timestamptz,
 responded_at timestamptz,
 version bigint not null default 1,
 check((status='answered' and rating is not null and reason_code is not null and responded_at is not null)
   or status<>'answered')
);
alter table own_business.support_ticket_satisfaction_surveys
 add column if not exists request_id uuid unique,
 add column if not exists request_fingerprint text,
 add column if not exists message_id uuid references own_business.support_ticket_messages(id) on delete restrict;
create index if not exists own_support_ticket_surveys_idx
 on own_business.support_ticket_satisfaction_surveys(ticket_id,created_at desc);

alter table own_business.support_ticket_satisfaction_surveys enable row level security;
revoke all on own_business.support_ticket_satisfaction_surveys from public,anon,authenticated;

alter table own_business.support_notification_outbox
 add column if not exists survey_id uuid references own_business.support_ticket_satisfaction_surveys(id) on delete restrict;

create table if not exists own_business.support_ticket_satisfaction_survey_events (
 id uuid primary key default gen_random_uuid(),
 survey_id uuid not null references own_business.support_ticket_satisfaction_surveys(id) on delete restrict,
 event_type text not null check(event_type in ('invitation_queued','invitation_sent','invitation_failed','response_received','expired')),
 actor_id uuid references auth.users(id) on delete restrict,
 reason text not null default '',
 payload jsonb not null default '{}'::jsonb check(jsonb_typeof(payload)='object'),
 created_at timestamptz not null default now()
);
alter table own_business.support_ticket_satisfaction_survey_events enable row level security;
revoke all on own_business.support_ticket_satisfaction_survey_events from public,anon,authenticated;
drop trigger if exists own_support_survey_events_immutable on own_business.support_ticket_satisfaction_survey_events;
create trigger own_support_survey_events_immutable
 before update or delete on own_business.support_ticket_satisfaction_survey_events
 for each row execute function private.prevent_own_customer_event_mutation();

create or replace function private.prevent_own_support_survey_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 if tg_op='DELETE' then raise exception 'Support satisfaction survey history is retained' using errcode='55000'; end if;
 if new.id is distinct from old.id or new.ticket_id is distinct from old.ticket_id
   or new.order_id is distinct from old.order_id or new.customer_key is distinct from old.customer_key
   or new.channel is distinct from old.channel or new.consent_event_id is distinct from old.consent_event_id
   or new.token_hash is distinct from old.token_hash or new.expires_at is distinct from old.expires_at
   or new.created_by is distinct from old.created_by or new.created_at is distinct from old.created_at then
   raise exception 'Survey identity and invitation snapshot are immutable' using errcode='55000';
 end if;
 if old.status in ('answered','expired','failed') then
   raise exception 'Survey is terminal' using errcode='55000';
 end if;
 if new.version<>old.version+1 or new.status not in ('sent','answered','failed','expired') then
   raise exception 'Invalid survey state transition' using errcode='55000';
 end if;
 if new.status='answered' and (new.response_request_id is null or new.rating is null
   or new.reason_code is null or new.responded_at is null) then
   raise exception 'Survey response is incomplete' using errcode='55000';
 end if;
 return new;
end $$;
drop trigger if exists own_support_survey_guard on own_business.support_ticket_satisfaction_surveys;
create trigger own_support_survey_guard before update or delete
 on own_business.support_ticket_satisfaction_surveys
 for each row execute function private.prevent_own_support_survey_mutation();

create or replace function private.admin_create_own_support_ticket_satisfaction_survey(
 p_request_id uuid,p_ticket_id uuid,p_template_id uuid,p_channel text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_ticket own_business.support_tickets%rowtype;
 v_template own_business.support_response_templates%rowtype;
 v_consent own_business.customer_consent_events%rowtype;
 v_survey_id uuid:=gen_random_uuid();
 v_message_id uuid:=gen_random_uuid();
 v_outbox_id uuid;
 v_token text:=encode(gen_random_bytes(16),'hex');
 v_token_hash text;
 v_body text;
 v_channel text:=lower(btrim(coalesce(p_channel,'')));
 v_fingerprint text;
 v_existing own_business.support_ticket_satisfaction_surveys%rowtype;
 v_existing_outbox uuid;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_ticket_id is null or p_template_id is null
   or v_channel not in ('email','sms','whatsapp','push') then
   raise exception 'Survey invitation details are invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_ticket_id::text,p_template_id::text,v_channel,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:support-survey:'||p_request_id::text,0));
 select * into v_existing from own_business.support_ticket_satisfaction_surveys where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Survey invitation request ID reused with different details' using errcode='23505';
   end if;
   select o.id into v_existing_outbox from own_business.support_notification_outbox o where o.survey_id=v_existing.id;
   return jsonb_build_object('survey_id',v_existing.id,'message_id',v_existing.message_id,'outbox_id',v_existing_outbox);
 end if;
 select * into v_ticket from own_business.support_tickets where id=p_ticket_id for update;
 if not found or v_ticket.status not in ('resolved','closed') then
   raise exception 'Survey invitation requires a resolved or closed support ticket' using errcode='23514';
 end if;
 select * into v_template from own_business.support_response_templates
 where id=p_template_id and status='approved';
 if not found or position('{{survey_token}}' in v_template.body)=0 then
   raise exception 'An approved survey template containing {{survey_token}} is required' using errcode='42501';
 end if;
 select * into v_consent from own_business.customer_consent_events ce
 where private.resolve_own_customer_key(ce.customer_key)=private.resolve_own_customer_key(v_ticket.customer_key)
   and ce.channel=v_channel order by ce.created_at desc,ce.id desc limit 1;
 if not found or not v_consent.granted then
   raise exception 'Latest customer consent does not permit the survey channel' using errcode='42501';
 end if;
 if exists(select 1 from own_business.support_ticket_satisfaction_surveys s
   where s.ticket_id=p_ticket_id and s.status in ('queued','sent','answered')) then
   raise exception 'A satisfaction survey has already been queued or answered for this ticket' using errcode='23505';
 end if;
 v_token_hash:=encode(digest(v_token,'sha256'),'hex');
 v_body:=replace(v_template.body,'{{survey_token}}',v_token);
 insert into own_business.support_ticket_satisfaction_surveys(
   id,request_id,request_fingerprint,message_id,ticket_id,order_id,customer_key,channel,
   consent_event_id,token_hash,expires_at,created_by
 ) values(
   v_survey_id,p_request_id,v_fingerprint,v_message_id,p_ticket_id,v_ticket.order_id,
   v_ticket.customer_key,v_channel,v_consent.id,v_token_hash,now()+interval '7 days',auth.uid()
 );
 insert into own_business.support_ticket_messages(
   id,ticket_id,visibility,template_id,body,delivery_status,created_by
 ) values(v_message_id,p_ticket_id,'customer',p_template_id,v_body,'queued',auth.uid());
 insert into own_business.support_notification_outbox(
   message_id,ticket_id,customer_key,channel,consent_event_id,survey_id
 ) values(v_message_id,p_ticket_id,v_ticket.customer_key,v_channel,v_consent.id,v_survey_id)
 returning id into v_outbox_id;
 insert into own_business.support_notification_events(outbox_id,event_type,actor_id,reason,payload)
 values(v_outbox_id,'queued',auth.uid(),'Consent-gated satisfaction survey invitation queued',
   jsonb_build_object('survey_id',v_survey_id,'channel',v_channel,'consent_event_id',v_consent.id));
 insert into own_business.support_ticket_satisfaction_survey_events(
   survey_id,event_type,actor_id,reason,payload
 ) values(v_survey_id,'invitation_queued',auth.uid(),'Survey invitation queued through approved template',
   jsonb_build_object('ticket_id',p_ticket_id,'channel',v_channel,'expires_at',now()+interval '7 days'));
 return jsonb_build_object('survey_id',v_survey_id,'message_id',v_message_id,'outbox_id',v_outbox_id);
end $$;

create or replace function public.submit_own_customer_satisfaction_survey(
 p_token text,p_request_id uuid,p_rating integer,p_reason_code text,p_comment text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_survey own_business.support_ticket_satisfaction_surveys%rowtype;
 v_token_hash text;
 v_reason text:=lower(btrim(coalesce(p_reason_code,'')));
 v_comment text:=btrim(coalesce(p_comment,''));
begin
 if p_token is null or p_token !~ '^[0-9a-f]{32}$' or p_request_id is null
   or p_rating not between 1 and 5
   or v_reason not in ('delivery','product_quality','communication','billing','return_refund','other')
   or length(v_comment)>2000 then
   raise exception 'Survey response is invalid' using errcode='22023';
 end if;
 v_token_hash:=encode(digest(p_token,'sha256'),'hex');
 select * into v_survey from own_business.support_ticket_satisfaction_surveys
 where token_hash=v_token_hash for update;
 if not found then raise exception 'Survey link is invalid or expired' using errcode='P0002'; end if;
 if v_survey.status='answered' then
   if v_survey.response_request_id=p_request_id and v_survey.rating=p_rating
     and v_survey.reason_code=v_reason and v_survey.comment=v_comment then
     return jsonb_build_object('status','answered','idempotent_replay',true);
   end if;
   raise exception 'Survey has already been answered' using errcode='23505';
 end if;
 if v_survey.status not in ('queued','sent') or v_survey.expires_at<=now() then
   if v_survey.status in ('queued','sent') then
     update own_business.support_ticket_satisfaction_surveys set status='expired',version=version+1
     where id=v_survey.id;
     insert into own_business.support_ticket_satisfaction_survey_events(survey_id,event_type,reason)
     values(v_survey.id,'expired','Survey token expired before response');
   end if;
   return jsonb_build_object('status','expired','idempotent_replay',false);
 end if;
 update own_business.support_ticket_satisfaction_surveys
 set status='answered',response_request_id=p_request_id,rating=p_rating,reason_code=v_reason,
   comment=v_comment,responded_at=now(),version=version+1
 where id=v_survey.id;
 insert into own_business.support_ticket_satisfaction_survey_events(
   survey_id,event_type,reason,payload
 ) values(v_survey.id,'response_received','Customer satisfaction response received',
   jsonb_build_object('rating',p_rating,'reason_code',v_reason));
 return jsonb_build_object('status','answered','idempotent_replay',false);
end $$;
revoke all on function public.submit_own_customer_satisfaction_survey(text,uuid,integer,text,text)
 from public,authenticated;
grant execute on function public.submit_own_customer_satisfaction_survey(text,uuid,integer,text,text)
 to anon,authenticated;

create table if not exists own_business.support_ticket_complaint_root_causes (
 id uuid primary key default gen_random_uuid(),
 ticket_id uuid not null references own_business.support_tickets(id) on delete restrict,
 survey_id uuid references own_business.support_ticket_satisfaction_surveys(id) on delete restrict,
 root_cause_code text not null check(root_cause_code in (
   'delivery','product_quality','communication','billing','return_refund','process','training','other'
 )),
 severity text not null check(severity in ('low','medium','high','critical')),
 description text not null check(length(btrim(description)) between 4 and 2000),
 action_owner uuid references auth.users(id) on delete restrict,
 due_at timestamptz,
 status text not null default 'open' check(status in ('open','in_progress','resolved','cancelled')),
 resolution_note text not null default '',
 created_by uuid not null references auth.users(id) on delete restrict,
 updated_by uuid not null references auth.users(id) on delete restrict,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 version bigint not null default 1
);
create index if not exists own_support_root_cause_queue_idx
 on own_business.support_ticket_complaint_root_causes(status,severity,due_at,created_at desc);
alter table own_business.support_ticket_complaint_root_causes enable row level security;
revoke all on own_business.support_ticket_complaint_root_causes from public,anon,authenticated;

create table if not exists own_business.support_ticket_root_cause_requests (
 request_id uuid primary key,
 request_fingerprint text not null check(length(request_fingerprint)=32),
 root_cause_id uuid not null unique references own_business.support_ticket_complaint_root_causes(id) on delete restrict,
 created_at timestamptz not null default now()
);
alter table own_business.support_ticket_root_cause_requests enable row level security;
revoke all on own_business.support_ticket_root_cause_requests from public,anon,authenticated;
drop trigger if exists own_support_root_cause_requests_immutable on own_business.support_ticket_root_cause_requests;
create trigger own_support_root_cause_requests_immutable before update or delete
 on own_business.support_ticket_root_cause_requests for each row
 execute function private.prevent_own_customer_event_mutation();
create table if not exists own_business.support_ticket_root_cause_events (
 id uuid primary key default gen_random_uuid(),
 root_cause_id uuid not null references own_business.support_ticket_complaint_root_causes(id) on delete restrict,
 event_type text not null check(event_type in ('created','updated','assigned','resolved','cancelled')),
 actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
 reason text not null,
 payload jsonb not null default '{}'::jsonb check(jsonb_typeof(payload)='object'),
 created_at timestamptz not null default now()
);
alter table own_business.support_ticket_root_cause_events enable row level security;
revoke all on own_business.support_ticket_root_cause_events from public,anon,authenticated;
drop trigger if exists own_support_root_cause_events_immutable on own_business.support_ticket_root_cause_events;
create trigger own_support_root_cause_events_immutable before update or delete
 on own_business.support_ticket_root_cause_events for each row
 execute function private.prevent_own_customer_event_mutation();

create or replace function private.admin_create_own_support_ticket_root_cause(
 p_request_id uuid,p_ticket_id uuid,p_survey_id uuid,p_root_cause_code text,
 p_severity text,p_description text,p_action_owner uuid,p_due_at timestamptz
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=gen_random_uuid();v_ticket own_business.support_tickets%rowtype;
 v_fingerprint text;v_existing own_business.support_ticket_root_cause_requests%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_ticket_id is null
   or p_root_cause_code not in ('delivery','product_quality','communication','billing','return_refund','process','training','other')
   or p_severity not in ('low','medium','high','critical')
   or length(btrim(coalesce(p_description,''))) not between 4 and 2000
   or (p_due_at is not null and p_due_at<now()) then
   raise exception 'Complaint root cause details are invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_ticket_id::text,coalesce(p_survey_id::text,''),p_root_cause_code,
   p_severity,p_description,coalesce(p_action_owner::text,''),coalesce(p_due_at::text,''),auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:root-cause:'||p_request_id::text,0));
 select * into v_existing from own_business.support_ticket_root_cause_requests where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Root cause request ID reused with different details' using errcode='23505';
   end if;
   return v_existing.root_cause_id;
 end if;
 select * into v_ticket from own_business.support_tickets where id=p_ticket_id;
 if not found then raise exception 'Support ticket not found' using errcode='P0002'; end if;
 if p_survey_id is not null and not exists(
   select 1 from own_business.support_ticket_satisfaction_surveys s
   where s.id=p_survey_id and s.ticket_id=p_ticket_id and s.status='answered'
 ) then raise exception 'Root cause survey must be an answered survey for this ticket' using errcode='23514'; end if;
 if exists(select 1 from own_business.support_ticket_complaint_root_causes r
   where r.ticket_id=p_ticket_id and r.root_cause_code=p_root_cause_code and r.status in ('open','in_progress')) then
   raise exception 'An active root cause of this type already exists for the ticket' using errcode='23505';
 end if;
 insert into own_business.support_ticket_complaint_root_causes(
   id,ticket_id,survey_id,root_cause_code,severity,description,action_owner,due_at,created_by,updated_by
 ) values(v_id,p_ticket_id,p_survey_id,p_root_cause_code,p_severity,btrim(p_description),p_action_owner,p_due_at,auth.uid(),auth.uid());
 insert into own_business.support_ticket_root_cause_events(root_cause_id,event_type,actor_id,reason,payload)
 values(v_id,'created',auth.uid(),btrim(p_description),
   jsonb_build_object('severity',p_severity,'root_cause_code',p_root_cause_code,'action_owner',p_action_owner,'due_at',p_due_at));
 insert into own_business.support_ticket_root_cause_requests(request_id,request_fingerprint,root_cause_id)
 values(p_request_id,v_fingerprint,v_id);
 insert into own_business.customer_crm_audit(customer_key,entity_type,entity_id,action,actor_id,details)
 values(v_ticket.customer_key,'support_root_cause',v_id::text,'created',auth.uid(),
   jsonb_build_object('ticket_id',p_ticket_id,'survey_id',p_survey_id,'severity',p_severity,'root_cause_code',p_root_cause_code));
 return v_id;
end $$;

create or replace function private.admin_update_own_support_ticket_root_cause(
 p_root_cause_id uuid,p_expected_version bigint,p_status text,p_action_owner uuid,
 p_due_at timestamptz,p_resolution_note text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_row own_business.support_ticket_complaint_root_causes%rowtype;
 v_status text:=lower(btrim(coalesce(p_status,'')));v_note text:=btrim(coalesce(p_resolution_note,''));
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_root_cause_id is null or p_expected_version is null or p_expected_version<1
   or v_status not in ('open','in_progress','resolved','cancelled')
   or length(v_note) not between 4 and 2000
   or (p_due_at is not null and p_due_at<now()) then
   raise exception 'Root cause update is invalid' using errcode='22023';
 end if;
 select * into v_row from own_business.support_ticket_complaint_root_causes
 where id=p_root_cause_id for update;
 if not found or v_row.version<>p_expected_version or v_row.status in ('resolved','cancelled') then
   raise exception 'Root cause is stale or terminal' using errcode='40001';
 end if;
 update own_business.support_ticket_complaint_root_causes set status=v_status,
   action_owner=p_action_owner,due_at=p_due_at,resolution_note=v_note,
   updated_by=auth.uid(),updated_at=now(),version=version+1
 where id=p_root_cause_id;
 insert into own_business.support_ticket_root_cause_events(root_cause_id,event_type,actor_id,reason,payload)
 values(p_root_cause_id,
   case when v_status='resolved' then 'resolved' when v_status='cancelled' then 'cancelled'
     when v_row.action_owner is distinct from p_action_owner then 'assigned' else 'updated' end,
   auth.uid(),v_note,jsonb_build_object('previous_status',v_row.status,'new_status',v_status,
     'previous_owner',v_row.action_owner,'new_owner',p_action_owner,'due_at',p_due_at,
     'previous_version',v_row.version,'next_version',v_row.version+1));
 return jsonb_build_object('root_cause_id',p_root_cause_id,'status',v_status,'version',v_row.version+1);
end $$;

create or replace function private.admin_list_own_support_ticket_root_causes(p_ticket_id uuid default null,p_limit integer default 100)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;v_total integer;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_limit not between 1 and 100 then raise exception 'Root cause limit is invalid' using errcode='22023'; end if;
 select count(*)::integer into v_total from own_business.support_ticket_complaint_root_causes r
 where p_ticket_id is null or r.ticket_id=p_ticket_id;
 select coalesce(jsonb_agg(jsonb_build_object(
   'id',q.id,'ticket_id',q.ticket_id,'survey_id',q.survey_id,'root_cause_code',q.root_cause_code,
   'severity',q.severity,'description',q.description,'action_owner',q.action_owner,'due_at',q.due_at,
   'status',q.status,'resolution_note',q.resolution_note,'version',q.version,
   'created_at',q.created_at,'updated_at',q.updated_at,
   'events',coalesce((select jsonb_agg(jsonb_build_object(
     'event_type',e.event_type,'reason',e.reason,'actor_id',e.actor_id,'created_at',e.created_at)
     order by e.created_at desc,e.id desc)
     from (select e.* from own_business.support_ticket_root_cause_events e
       where e.root_cause_id=q.id order by e.created_at desc,e.id desc limit 30) e),'[]'::jsonb)
 ) order by q.created_at desc,q.id desc),'[]'::jsonb)
 into v_rows from (select * from own_business.support_ticket_complaint_root_causes r
   where p_ticket_id is null or r.ticket_id=p_ticket_id
   order by r.created_at desc,r.id desc limit p_limit) q;
 return jsonb_build_object('items',v_rows,'total_count',v_total,'has_more',v_total>p_limit,'page_limit',p_limit);
end $$;

create or replace function private.admin_claim_own_support_notification_batch(p_limit integer default 20)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $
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
   returning o.id,o.survey_id
 )
 insert into own_business.support_notification_events(outbox_id,event_type,reason,payload)
 select id,'dead_letter','Current customer consent is missing; delivery was blocked.',
   jsonb_build_object('error_code','consent_revoked') from revoked;
 update own_business.support_ticket_satisfaction_surveys s
 set status='failed',version=version+1
 where s.status='queued' and s.id in (
   select o.survey_id from own_business.support_notification_outbox o
   where o.status='dead_letter' and o.last_error_code='consent_revoked' and o.survey_id is not null
 );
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
   'customer_key',c.customer_key,'channel',c.channel,'survey_id',c.survey_id,'attempt',c.attempts,
   'message_body',m.body,'template_id',m.template_id,'consent_event_id',c.consent_event_id
 ) order by c.created_at,c.id),'[]'::jsonb) into v_rows
 from claimed c join own_business.support_ticket_messages m on m.id=c.message_id;
 insert into own_business.support_notification_events(outbox_id,event_type,reason,payload)
 select (row->>'outbox_id')::uuid,'claimed','Notification claimed by service worker',
   jsonb_build_object('attempt',row->>'attempt','channel',row->>'channel')
 from jsonb_array_elements(v_rows) row;
 return jsonb_build_object('items',v_rows,'count',jsonb_array_length(v_rows));
end $;

create or replace function private.admin_record_own_support_notification_result(
 p_outbox_id uuid,p_success boolean,p_provider_reference text,p_error_code text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $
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
 if v_row.survey_id is not null then
   if p_success then
     update own_business.support_ticket_satisfaction_surveys
     set status='sent',sent_at=now(),version=version+1 where id=v_row.survey_id and status='queued';
     insert into own_business.support_ticket_satisfaction_survey_events(
       survey_id,event_type,reason,payload
     ) values(v_row.survey_id,'invitation_sent',left(p_reason,1000),
       jsonb_build_object('provider_reference',btrim(p_provider_reference),'channel',v_row.channel));
   elsif v_status='dead_letter' then
     update own_business.support_ticket_satisfaction_surveys
     set status='failed',version=version+1 where id=v_row.survey_id and status='queued';
     insert into own_business.support_ticket_satisfaction_survey_events(
       survey_id,event_type,reason,payload
     ) values(v_row.survey_id,'invitation_failed',left(p_reason,1000),
       jsonb_build_object('error_code',btrim(p_error_code),'attempts',v_row.attempts));
   end if;
 end if;
 return jsonb_build_object('outbox_id',p_outbox_id,'status',v_status,'attempts',v_row.attempts);
end $;

-- Ticket detail projection includes satisfaction and complaint root causes.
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
     'delivery_status',coalesce(o.status,m.delivery_status),'channel',o.channel,
     'outbox_id',o.id,'attempts',o.attempts,'last_error_code',o.last_error_code,
     'next_attempt_at',o.next_attempt_at,'template_id',m.template_id,
     'created_by',m.created_by,'created_at',m.created_at)
     order by m.created_at desc)
     from own_business.support_ticket_messages m
     left join own_business.support_notification_outbox o on o.message_id=m.id
     where m.ticket_id=t.id),'[]'::jsonb),
   'sla_state',case when t.sla_target_at is null then 'not_configured'
     when t.sla_target_at<now() and t.status not in ('resolved','closed','rejected') then 'overdue'
     else 'within_target' end,
   'call_attempts',coalesce((select jsonb_agg(jsonb_build_object(
     'id',a.id,'outcome',a.outcome,'contact_channel',a.contact_channel,
     'duration_seconds',a.duration_seconds,'follow_up_at',a.follow_up_at,
     'note',a.note,'actor_id',a.actor_id,'attempted_at',a.attempted_at)
     order by a.attempted_at desc,a.id desc)
     from (select a.* from own_business.support_ticket_call_attempts a
       where a.ticket_id=t.id order by a.attempted_at desc,a.id desc limit 50) a),'[]'::jsonb),
   'call_attempts_total_count',(select count(*)::integer from own_business.support_ticket_call_attempts a where a.ticket_id=t.id),
   'call_attempts_truncated',(select count(*)>50 from own_business.support_ticket_call_attempts a where a.ticket_id=t.id),
   'surveys',coalesce((select jsonb_agg(jsonb_build_object(
     'id',s.id,'channel',s.channel,'status',s.status,'rating',s.rating,
     'reason_code',s.reason_code,'comment',s.comment,'expires_at',s.expires_at,
     'created_at',s.created_at,'sent_at',s.sent_at,'responded_at',s.responded_at)
     order by s.created_at desc,s.id desc)
     from own_business.support_ticket_satisfaction_surveys s where s.ticket_id=t.id),'[]'::jsonb),
   'root_causes',coalesce((select jsonb_agg(jsonb_build_object(
     'id',r.id,'survey_id',r.survey_id,'root_cause_code',r.root_cause_code,
     'severity',r.severity,'description',r.description,'action_owner',r.action_owner,
     'due_at',r.due_at,'status',r.status,'resolution_note',r.resolution_note,
     'version',r.version,'created_at',r.created_at,'updated_at',r.updated_at)
     order by r.created_at desc,r.id desc)
     from own_business.support_ticket_complaint_root_causes r where r.ticket_id=t.id),'[]'::jsonb)
 ) into v_result from own_business.support_tickets t where t.id=p_ticket_id;
 if v_result is null then raise exception 'Support ticket not found' using errcode='P0002'; end if;
 return v_result;
end $$;

revoke all on function private.admin_create_own_support_ticket_satisfaction_survey(uuid,uuid,uuid,text),
 private.admin_create_own_support_ticket_root_cause(uuid,uuid,uuid,text,text,text,uuid,timestamptz),
 private.admin_update_own_support_ticket_root_cause(uuid,bigint,text,uuid,timestamptz,text),
 private.admin_list_own_support_ticket_root_causes(uuid,integer)
 from public,anon,authenticated;
grant execute on function private.admin_create_own_support_ticket_satisfaction_survey(uuid,uuid,uuid,text),
 private.admin_create_own_support_ticket_root_cause(uuid,uuid,uuid,text,text,text,uuid,timestamptz),
 private.admin_update_own_support_ticket_root_cause(uuid,bigint,text,uuid,timestamptz,text),
 private.admin_list_own_support_ticket_root_causes(uuid,integer)
 to authenticated;
create or replace function public.admin_create_own_support_ticket_satisfaction_survey(
 p_request_id uuid,p_ticket_id uuid,p_template_id uuid,p_channel text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_create_own_support_ticket_satisfaction_survey($1,$2,$3,$4) $$;
create or replace function public.admin_create_own_support_ticket_root_cause(
 p_request_id uuid,p_ticket_id uuid,p_survey_id uuid,p_root_cause_code text,
 p_severity text,p_description text,p_action_owner uuid,p_due_at timestamptz
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_create_own_support_ticket_root_cause($1,$2,$3,$4,$5,$6,$7,$8) $$;
create or replace function public.admin_update_own_support_ticket_root_cause(
 p_root_cause_id uuid,p_expected_version bigint,p_status text,p_action_owner uuid,
 p_due_at timestamptz,p_resolution_note text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_update_own_support_ticket_root_cause($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_list_own_support_ticket_root_causes(p_ticket_id uuid default null,p_limit integer default 100)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_support_ticket_root_causes($1,$2) $$;
revoke all on function public.admin_create_own_support_ticket_satisfaction_survey(uuid,uuid,uuid,text),
 public.admin_create_own_support_ticket_root_cause(uuid,uuid,uuid,text,text,text,uuid,timestamptz),
 public.admin_update_own_support_ticket_root_cause(uuid,bigint,text,uuid,timestamptz,text),
 public.admin_list_own_support_ticket_root_causes(uuid,integer)
 from public,anon;
grant execute on function public.admin_create_own_support_ticket_satisfaction_survey(uuid,uuid,uuid,text),
 public.admin_create_own_support_ticket_root_cause(uuid,uuid,uuid,text,text,text,uuid,timestamptz),
 public.admin_update_own_support_ticket_root_cause(uuid,bigint,text,uuid,timestamptz,text),
 public.admin_list_own_support_ticket_root_causes(uuid,integer)
 to authenticated;

comment on table own_business.support_ticket_satisfaction_surveys is
'Consent-gated one-time customer satisfaction surveys linked to resolved Own support tickets.';
),
 root_cause_id uuid not null unique references own_business.support_ticket_complaint_root_causes(id) on delete restrict,
 created_at timestamptz not null default now()
);
alter table own_business.support_ticket_root_cause_requests enable row level security;
revoke all on own_business.support_ticket_root_cause_requests from public,anon,authenticated;
drop trigger if exists own_support_root_cause_requests_immutable on own_business.support_ticket_root_cause_requests;
create trigger own_support_root_cause_requests_immutable before update or delete
 on own_business.support_ticket_root_cause_requests for each row
 execute function private.prevent_own_customer_event_mutation();
alter table own_business.support_ticket_satisfaction_surveys enable row level security;
revoke all on own_business.support_ticket_satisfaction_surveys from public,anon,authenticated;

alter table own_business.support_notification_outbox
 add column if not exists survey_id uuid references own_business.support_ticket_satisfaction_surveys(id) on delete restrict;

create table if not exists own_business.support_ticket_satisfaction_survey_events (
 id uuid primary key default gen_random_uuid(),
 survey_id uuid not null references own_business.support_ticket_satisfaction_surveys(id) on delete restrict,
 event_type text not null check(event_type in ('invitation_queued','invitation_sent','invitation_failed','response_received','expired')),
 actor_id uuid references auth.users(id) on delete restrict,
 reason text not null default '',
 payload jsonb not null default '{}'::jsonb check(jsonb_typeof(payload)='object'),
 created_at timestamptz not null default now()
);
alter table own_business.support_ticket_satisfaction_survey_events enable row level security;
revoke all on own_business.support_ticket_satisfaction_survey_events from public,anon,authenticated;
drop trigger if exists own_support_survey_events_immutable on own_business.support_ticket_satisfaction_survey_events;
create trigger own_support_survey_events_immutable
 before update or delete on own_business.support_ticket_satisfaction_survey_events
 for each row execute function private.prevent_own_customer_event_mutation();

create or replace function private.prevent_own_support_survey_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 if tg_op='DELETE' then raise exception 'Support satisfaction survey history is retained' using errcode='55000'; end if;
 if new.id is distinct from old.id or new.ticket_id is distinct from old.ticket_id
   or new.order_id is distinct from old.order_id or new.customer_key is distinct from old.customer_key
   or new.channel is distinct from old.channel or new.consent_event_id is distinct from old.consent_event_id
   or new.token_hash is distinct from old.token_hash or new.expires_at is distinct from old.expires_at
   or new.created_by is distinct from old.created_by or new.created_at is distinct from old.created_at then
   raise exception 'Survey identity and invitation snapshot are immutable' using errcode='55000';
 end if;
 if old.status in ('answered','expired','failed') then
   raise exception 'Survey is terminal' using errcode='55000';
 end if;
 if new.version<>old.version+1 or new.status not in ('sent','answered','failed','expired') then
   raise exception 'Invalid survey state transition' using errcode='55000';
 end if;
 if new.status='answered' and (new.response_request_id is null or new.rating is null
   or new.reason_code is null or new.responded_at is null) then
   raise exception 'Survey response is incomplete' using errcode='55000';
 end if;
 return new;
end $$;
drop trigger if exists own_support_survey_guard on own_business.support_ticket_satisfaction_surveys;
create trigger own_support_survey_guard before update or delete
 on own_business.support_ticket_satisfaction_surveys
 for each row execute function private.prevent_own_support_survey_mutation();

create or replace function private.admin_create_own_support_ticket_satisfaction_survey(
 p_request_id uuid,p_ticket_id uuid,p_template_id uuid,p_channel text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_ticket own_business.support_tickets%rowtype;
 v_template own_business.support_response_templates%rowtype;
 v_consent own_business.customer_consent_events%rowtype;
 v_survey_id uuid:=gen_random_uuid();
 v_message_id uuid:=gen_random_uuid();
 v_outbox_id uuid;
 v_token text:=encode(gen_random_bytes(16),'hex');
 v_token_hash text;
 v_body text;
 v_channel text:=lower(btrim(coalesce(p_channel,'')));
 v_existing own_business.support_notification_outbox%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_ticket_id is null or p_template_id is null
   or v_channel not in ('email','sms','whatsapp','push') then
   raise exception 'Survey invitation details are invalid' using errcode='22023';
 end if;
 select * into v_ticket from own_business.support_tickets where id=p_ticket_id for update;
 if not found or v_ticket.status not in ('resolved','closed') then
   raise exception 'Survey invitation requires a resolved or closed support ticket' using errcode='23514';
 end if;
 select * into v_template from own_business.support_response_templates
 where id=p_template_id and status='approved';
 if not found or position('{{survey_token}}' in v_template.body)=0 then
   raise exception 'An approved survey template containing {{survey_token}} is required' using errcode='42501';
 end if;
 select * into v_consent from own_business.customer_consent_events ce
 where private.resolve_own_customer_key(ce.customer_key)=private.resolve_own_customer_key(v_ticket.customer_key)
   and ce.channel=v_channel order by ce.created_at desc,ce.id desc limit 1;
 if not found or not v_consent.granted then
   raise exception 'Latest customer consent does not permit the survey channel' using errcode='42501';
 end if;
 if exists(select 1 from own_business.support_ticket_satisfaction_surveys s
   where s.ticket_id=p_ticket_id and s.status in ('queued','sent','answered')) then
   raise exception 'A satisfaction survey has already been queued or answered for this ticket' using errcode='23505';
 end if;
 v_token_hash:=encode(digest(v_token,'sha256'),'hex');
 v_body:=replace(v_template.body,'{{survey_token}}',v_token);
 insert into own_business.support_ticket_satisfaction_surveys(
   id,ticket_id,order_id,customer_key,channel,consent_event_id,token_hash,expires_at,created_by
 ) values(
   v_survey_id,p_ticket_id,v_ticket.order_id,v_ticket.customer_key,v_channel,v_consent.id,
   v_token_hash,now()+interval '7 days',auth.uid()
 );
 insert into own_business.support_ticket_messages(
   id,ticket_id,visibility,template_id,body,delivery_status,created_by
 ) values(v_message_id,p_ticket_id,'customer',p_template_id,v_body,'queued',auth.uid());
 insert into own_business.support_notification_outbox(
   message_id,ticket_id,customer_key,channel,consent_event_id,survey_id
 ) values(v_message_id,p_ticket_id,v_ticket.customer_key,v_channel,v_consent.id,v_survey_id)
 returning id into v_outbox_id;
 insert into own_business.support_notification_events(outbox_id,event_type,actor_id,reason,payload)
 values(v_outbox_id,'queued',auth.uid(),'Consent-gated satisfaction survey invitation queued',
   jsonb_build_object('survey_id',v_survey_id,'channel',v_channel,'consent_event_id',v_consent.id));
 insert into own_business.support_ticket_satisfaction_survey_events(
   survey_id,event_type,actor_id,reason,payload
 ) values(v_survey_id,'invitation_queued',auth.uid(),'Survey invitation queued through approved template',
   jsonb_build_object('ticket_id',p_ticket_id,'channel',v_channel,'expires_at',now()+interval '7 days'));
 return jsonb_build_object('survey_id',v_survey_id,'message_id',v_message_id,'outbox_id',v_outbox_id);
end $$;

create or replace function public.submit_own_customer_satisfaction_survey(
 p_token text,p_request_id uuid,p_rating integer,p_reason_code text,p_comment text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_survey own_business.support_ticket_satisfaction_surveys%rowtype;
 v_token_hash text;
 v_reason text:=lower(btrim(coalesce(p_reason_code,'')));
 v_comment text:=btrim(coalesce(p_comment,''));
begin
 if p_token is null or p_token !~ '^[0-9a-f]{32}$' or p_request_id is null
   or p_rating not between 1 and 5
   or v_reason not in ('delivery','product_quality','communication','billing','return_refund','other')
   or length(v_comment)>2000 then
   raise exception 'Survey response is invalid' using errcode='22023';
 end if;
 v_token_hash:=encode(digest(p_token,'sha256'),'hex');
 select * into v_survey from own_business.support_ticket_satisfaction_surveys
 where token_hash=v_token_hash for update;
 if not found then raise exception 'Survey link is invalid or expired' using errcode='P0002'; end if;
 if v_survey.status='answered' then
   if v_survey.response_request_id=p_request_id and v_survey.rating=p_rating
     and v_survey.reason_code=v_reason and v_survey.comment=v_comment then
     return jsonb_build_object('status','answered','idempotent_replay',true);
   end if;
   raise exception 'Survey has already been answered' using errcode='23505';
 end if;
 if v_survey.status not in ('queued','sent') or v_survey.expires_at<=now() then
   if v_survey.status in ('queued','sent') then
     update own_business.support_ticket_satisfaction_surveys set status='expired',version=version+1
     where id=v_survey.id;
     insert into own_business.support_ticket_satisfaction_survey_events(survey_id,event_type,reason)
     values(v_survey.id,'expired','Survey token expired before response');
   end if;
   raise exception 'Survey link is no longer active' using errcode='55000';
 end if;
 update own_business.support_ticket_satisfaction_surveys
 set status='answered',response_request_id=p_request_id,rating=p_rating,reason_code=v_reason,
   comment=v_comment,responded_at=now(),version=version+1
 where id=v_survey.id;
 insert into own_business.support_ticket_satisfaction_survey_events(
   survey_id,event_type,reason,payload
 ) values(v_survey.id,'response_received','Customer satisfaction response received',
   jsonb_build_object('rating',p_rating,'reason_code',v_reason));
 return jsonb_build_object('status','answered','idempotent_replay',false);
end $$;
revoke all on function public.submit_own_customer_satisfaction_survey(text,uuid,integer,text,text)
 from public,authenticated;
grant execute on function public.submit_own_customer_satisfaction_survey(text,uuid,integer,text,text)
 to anon,authenticated;

create table if not exists own_business.support_ticket_complaint_root_causes (
 id uuid primary key default gen_random_uuid(),
 ticket_id uuid not null references own_business.support_tickets(id) on delete restrict,
 survey_id uuid references own_business.support_ticket_satisfaction_surveys(id) on delete restrict,
 root_cause_code text not null check(root_cause_code in (
   'delivery','product_quality','communication','billing','return_refund','process','training','other'
 )),
 severity text not null check(severity in ('low','medium','high','critical')),
 description text not null check(length(btrim(description)) between 4 and 2000),
 action_owner uuid references auth.users(id) on delete restrict,
 due_at timestamptz,
 status text not null default 'open' check(status in ('open','in_progress','resolved','cancelled')),
 resolution_note text not null default '',
 created_by uuid not null references auth.users(id) on delete restrict,
 updated_by uuid not null references auth.users(id) on delete restrict,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 version bigint not null default 1
);
create index if not exists own_support_root_cause_queue_idx
 on own_business.support_ticket_complaint_root_causes(status,severity,due_at,created_at desc);
alter table own_business.support_ticket_complaint_root_causes enable row level security;
revoke all on own_business.support_ticket_complaint_root_causes from public,anon,authenticated;

create table if not exists own_business.support_ticket_root_cause_events (
 id uuid primary key default gen_random_uuid(),
 root_cause_id uuid not null references own_business.support_ticket_complaint_root_causes(id) on delete restrict,
 event_type text not null check(event_type in ('created','updated','assigned','resolved','cancelled')),
 actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
 reason text not null,
 payload jsonb not null default '{}'::jsonb check(jsonb_typeof(payload)='object'),
 created_at timestamptz not null default now()
);
alter table own_business.support_ticket_root_cause_events enable row level security;
revoke all on own_business.support_ticket_root_cause_events from public,anon,authenticated;
drop trigger if exists own_support_root_cause_events_immutable on own_business.support_ticket_root_cause_events;
create trigger own_support_root_cause_events_immutable before update or delete
 on own_business.support_ticket_root_cause_events for each row
 execute function private.prevent_own_customer_event_mutation();

create or replace function private.admin_create_own_support_ticket_root_cause(
 p_request_id uuid,p_ticket_id uuid,p_survey_id uuid,p_root_cause_code text,
 p_severity text,p_description text,p_action_owner uuid,p_due_at timestamptz
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=gen_random_uuid();v_ticket own_business.support_tickets%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_ticket_id is null
   or p_root_cause_code not in ('delivery','product_quality','communication','billing','return_refund','process','training','other')
   or p_severity not in ('low','medium','high','critical')
   or length(btrim(coalesce(p_description,''))) not between 4 and 2000
   or (p_due_at is not null and p_due_at<now()) then
   raise exception 'Complaint root cause details are invalid' using errcode='22023';
 end if;
 select * into v_ticket from own_business.support_tickets where id=p_ticket_id;
 if not found then raise exception 'Support ticket not found' using errcode='P0002'; end if;
 if p_survey_id is not null and not exists(
   select 1 from own_business.support_ticket_satisfaction_surveys s
   where s.id=p_survey_id and s.ticket_id=p_ticket_id and s.status='answered'
 ) then raise exception 'Root cause survey must be an answered survey for this ticket' using errcode='23514'; end if;
 if exists(select 1 from own_business.support_ticket_complaint_root_causes r
   where r.ticket_id=p_ticket_id and r.root_cause_code=p_root_cause_code and r.status in ('open','in_progress')) then
   raise exception 'An active root cause of this type already exists for the ticket' using errcode='23505';
 end if;
 insert into own_business.support_ticket_complaint_root_causes(
   id,ticket_id,survey_id,root_cause_code,severity,description,action_owner,due_at,created_by,updated_by
 ) values(v_id,p_ticket_id,p_survey_id,p_root_cause_code,p_severity,btrim(p_description),p_action_owner,p_due_at,auth.uid(),auth.uid());
 insert into own_business.support_ticket_root_cause_events(root_cause_id,event_type,actor_id,reason,payload)
 values(v_id,'created',auth.uid(),btrim(p_description),
   jsonb_build_object('severity',p_severity,'root_cause_code',p_root_cause_code,'action_owner',p_action_owner,'due_at',p_due_at));
 insert into own_business.customer_crm_audit(customer_key,entity_type,entity_id,action,actor_id,details)
 values(v_ticket.customer_key,'support_root_cause',v_id::text,'created',auth.uid(),
   jsonb_build_object('ticket_id',p_ticket_id,'survey_id',p_survey_id,'severity',p_severity,'root_cause_code',p_root_cause_code));
 return v_id;
end $$;

create or replace function private.admin_update_own_support_ticket_root_cause(
 p_root_cause_id uuid,p_expected_version bigint,p_status text,p_action_owner uuid,
 p_due_at timestamptz,p_resolution_note text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_row own_business.support_ticket_complaint_root_causes%rowtype;
 v_status text:=lower(btrim(coalesce(p_status,'')));v_note text:=btrim(coalesce(p_resolution_note,''));
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_root_cause_id is null or p_expected_version is null or p_expected_version<1
   or v_status not in ('open','in_progress','resolved','cancelled')
   or length(v_note) not between 4 and 2000
   or (p_due_at is not null and p_due_at<now()) then
   raise exception 'Root cause update is invalid' using errcode='22023';
 end if;
 select * into v_row from own_business.support_ticket_complaint_root_causes
 where id=p_root_cause_id for update;
 if not found or v_row.version<>p_expected_version or v_row.status in ('resolved','cancelled') then
   raise exception 'Root cause is stale or terminal' using errcode='40001';
 end if;
 update own_business.support_ticket_complaint_root_causes set status=v_status,
   action_owner=p_action_owner,due_at=p_due_at,resolution_note=v_note,
   updated_by=auth.uid(),updated_at=now(),version=version+1
 where id=p_root_cause_id;
 insert into own_business.support_ticket_root_cause_events(root_cause_id,event_type,actor_id,reason,payload)
 values(p_root_cause_id,
   case when v_status='resolved' then 'resolved' when v_status='cancelled' then 'cancelled'
     when v_row.action_owner is distinct from p_action_owner then 'assigned' else 'updated' end,
   auth.uid(),v_note,jsonb_build_object('previous_status',v_row.status,'new_status',v_status,
     'previous_owner',v_row.action_owner,'new_owner',p_action_owner,'due_at',p_due_at,
     'previous_version',v_row.version,'next_version',v_row.version+1));
 return jsonb_build_object('root_cause_id',p_root_cause_id,'status',v_status,'version',v_row.version+1);
end $$;

create or replace function private.admin_list_own_support_ticket_root_causes(p_ticket_id uuid default null,p_limit integer default 100)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;v_total integer;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_limit not between 1 and 100 then raise exception 'Root cause limit is invalid' using errcode='22023'; end if;
 select count(*)::integer into v_total from own_business.support_ticket_complaint_root_causes r
 where p_ticket_id is null or r.ticket_id=p_ticket_id;
 select coalesce(jsonb_agg(jsonb_build_object(
   'id',q.id,'ticket_id',q.ticket_id,'survey_id',q.survey_id,'root_cause_code',q.root_cause_code,
   'severity',q.severity,'description',q.description,'action_owner',q.action_owner,'due_at',q.due_at,
   'status',q.status,'resolution_note',q.resolution_note,'version',q.version,
   'created_at',q.created_at,'updated_at',q.updated_at,
   'events',coalesce((select jsonb_agg(jsonb_build_object(
     'event_type',e.event_type,'reason',e.reason,'actor_id',e.actor_id,'created_at',e.created_at)
     order by e.created_at desc,e.id desc)
     from (select e.* from own_business.support_ticket_root_cause_events e
       where e.root_cause_id=q.id order by e.created_at desc,e.id desc limit 30) e),'[]'::jsonb)
 ) order by q.created_at desc,q.id desc),'[]'::jsonb)
 into v_rows from (select * from own_business.support_ticket_complaint_root_causes r
   where p_ticket_id is null or r.ticket_id=p_ticket_id
   order by r.created_at desc,r.id desc limit p_limit) q;
 return jsonb_build_object('items',v_rows,'total_count',v_total,'has_more',v_total>p_limit,'page_limit',p_limit);
end $$;

-- Ticket detail projection includes satisfaction and complaint root causes.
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
     'delivery_status',coalesce(o.status,m.delivery_status),'channel',o.channel,
     'outbox_id',o.id,'attempts',o.attempts,'last_error_code',o.last_error_code,
     'next_attempt_at',o.next_attempt_at,'template_id',m.template_id,
     'created_by',m.created_by,'created_at',m.created_at)
     order by m.created_at desc)
     from own_business.support_ticket_messages m
     left join own_business.support_notification_outbox o on o.message_id=m.id
     where m.ticket_id=t.id),'[]'::jsonb),
   'sla_state',case when t.sla_target_at is null then 'not_configured'
     when t.sla_target_at<now() and t.status not in ('resolved','closed','rejected') then 'overdue'
     else 'within_target' end,
   'call_attempts',coalesce((select jsonb_agg(jsonb_build_object(
     'id',a.id,'outcome',a.outcome,'contact_channel',a.contact_channel,
     'duration_seconds',a.duration_seconds,'follow_up_at',a.follow_up_at,
     'note',a.note,'actor_id',a.actor_id,'attempted_at',a.attempted_at)
     order by a.attempted_at desc,a.id desc)
     from (select a.* from own_business.support_ticket_call_attempts a
       where a.ticket_id=t.id order by a.attempted_at desc,a.id desc limit 50) a),'[]'::jsonb),
   'call_attempts_total_count',(select count(*)::integer from own_business.support_ticket_call_attempts a where a.ticket_id=t.id),
   'call_attempts_truncated',(select count(*)>50 from own_business.support_ticket_call_attempts a where a.ticket_id=t.id),
   'surveys',coalesce((select jsonb_agg(jsonb_build_object(
     'id',s.id,'channel',s.channel,'status',s.status,'rating',s.rating,
     'reason_code',s.reason_code,'comment',s.comment,'expires_at',s.expires_at,
     'created_at',s.created_at,'sent_at',s.sent_at,'responded_at',s.responded_at)
     order by s.created_at desc,s.id desc)
     from own_business.support_ticket_satisfaction_surveys s where s.ticket_id=t.id),'[]'::jsonb),
   'root_causes',coalesce((select jsonb_agg(jsonb_build_object(
     'id',r.id,'survey_id',r.survey_id,'root_cause_code',r.root_cause_code,
     'severity',r.severity,'description',r.description,'action_owner',r.action_owner,
     'due_at',r.due_at,'status',r.status,'resolution_note',r.resolution_note,
     'version',r.version,'created_at',r.created_at,'updated_at',r.updated_at)
     order by r.created_at desc,r.id desc)
     from own_business.support_ticket_complaint_root_causes r where r.ticket_id=t.id),'[]'::jsonb)
 ) into v_result from own_business.support_tickets t where t.id=p_ticket_id;
 if v_result is null then raise exception 'Support ticket not found' using errcode='P0002'; end if;
 return v_result;
end $$;

revoke all on function private.admin_create_own_support_ticket_satisfaction_survey(uuid,uuid,uuid,text),
 private.admin_create_own_support_ticket_root_cause(uuid,uuid,uuid,text,text,text,uuid,timestamptz),
 private.admin_update_own_support_ticket_root_cause(uuid,bigint,text,uuid,timestamptz,text),
 private.admin_list_own_support_ticket_root_causes(uuid,integer)
 from public,anon,authenticated;
grant execute on function private.admin_create_own_support_ticket_satisfaction_survey(uuid,uuid,uuid,text),
 private.admin_create_own_support_ticket_root_cause(uuid,uuid,uuid,text,text,text,uuid,timestamptz),
 private.admin_update_own_support_ticket_root_cause(uuid,bigint,text,uuid,timestamptz,text),
 private.admin_list_own_support_ticket_root_causes(uuid,integer)
 to authenticated;
create or replace function public.admin_create_own_support_ticket_satisfaction_survey(
 p_request_id uuid,p_ticket_id uuid,p_template_id uuid,p_channel text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_create_own_support_ticket_satisfaction_survey($1,$2,$3,$4) $$;
create or replace function public.admin_create_own_support_ticket_root_cause(
 p_request_id uuid,p_ticket_id uuid,p_survey_id uuid,p_root_cause_code text,
 p_severity text,p_description text,p_action_owner uuid,p_due_at timestamptz
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_create_own_support_ticket_root_cause($1,$2,$3,$4,$5,$6,$7,$8) $$;
create or replace function public.admin_update_own_support_ticket_root_cause(
 p_root_cause_id uuid,p_expected_version bigint,p_status text,p_action_owner uuid,
 p_due_at timestamptz,p_resolution_note text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_update_own_support_ticket_root_cause($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_list_own_support_ticket_root_causes(p_ticket_id uuid default null,p_limit integer default 100)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_support_ticket_root_causes($1,$2) $$;
revoke all on function public.admin_create_own_support_ticket_satisfaction_survey(uuid,uuid,uuid,text),
 public.admin_create_own_support_ticket_root_cause(uuid,uuid,uuid,text,text,text,uuid,timestamptz),
 public.admin_update_own_support_ticket_root_cause(uuid,bigint,text,uuid,timestamptz,text),
 public.admin_list_own_support_ticket_root_causes(uuid,integer)
 from public,anon;
grant execute on function public.admin_create_own_support_ticket_satisfaction_survey(uuid,uuid,uuid,text),
 public.admin_create_own_support_ticket_root_cause(uuid,uuid,uuid,text,text,text,uuid,timestamptz),
 public.admin_update_own_support_ticket_root_cause(uuid,bigint,text,uuid,timestamptz,text),
 public.admin_list_own_support_ticket_root_causes(uuid,integer)
 to authenticated;

comment on table own_business.support_ticket_satisfaction_surveys is
'Consent-gated one-time customer satisfaction surveys linked to resolved Own support tickets.';
