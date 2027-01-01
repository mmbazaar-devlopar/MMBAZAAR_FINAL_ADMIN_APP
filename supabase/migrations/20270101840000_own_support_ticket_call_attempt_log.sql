-- Immutable support-ticket phone call attempt ledger with bounded detail projection.
create table if not exists own_business.support_ticket_call_attempts (
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null unique,
 request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
 ticket_id uuid not null references own_business.support_tickets(id) on delete restrict,
 outcome text not null check(outcome in (
   'connected','no_answer','busy','voicemail','wrong_number','callback_requested','customer_declined','not_applicable'
 )),
 contact_channel text not null default 'phone' check(contact_channel='phone'),
 duration_seconds integer not null default 0 check(duration_seconds between 0 and 3600),
 follow_up_at timestamptz,
 note text not null check(length(btrim(note)) between 4 and 2000),
 actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
 attempted_at timestamptz not null default now(),
 created_at timestamptz not null default now(),
 check((outcome='callback_requested' and follow_up_at is not null) or outcome<>'callback_requested')
);
create index if not exists own_support_ticket_call_attempts_idx
 on own_business.support_ticket_call_attempts(ticket_id,attempted_at desc,id desc);
alter table own_business.support_ticket_call_attempts enable row level security;
revoke all on own_business.support_ticket_call_attempts from public,anon,authenticated;
drop trigger if exists own_support_ticket_call_attempts_immutable on own_business.support_ticket_call_attempts;
create trigger own_support_ticket_call_attempts_immutable
 before update or delete on own_business.support_ticket_call_attempts
 for each row execute function private.prevent_own_customer_event_mutation();

create or replace function private.admin_record_own_support_ticket_call_attempt(
 p_request_id uuid,p_ticket_id uuid,p_outcome text,p_duration_seconds integer,
 p_follow_up_at timestamptz,p_note text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_ticket own_business.support_tickets%rowtype;
 v_existing own_business.support_ticket_call_attempts%rowtype;
 v_attempt own_business.support_ticket_call_attempts%rowtype;
 v_outcome text:=lower(btrim(coalesce(p_outcome,'')));
 v_note text:=btrim(coalesce(p_note,''));
 v_fingerprint text;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or p_ticket_id is null
   or v_outcome not in ('connected','no_answer','busy','voicemail','wrong_number','callback_requested','customer_declined','not_applicable')
   or p_duration_seconds is null or p_duration_seconds not between 0 and 3600
   or length(v_note) not between 4 and 2000
   or (v_outcome='callback_requested' and (p_follow_up_at is null or p_follow_up_at<=now()))
   or (p_follow_up_at is not null and p_follow_up_at<=now()) then
   raise exception 'Support call attempt details are invalid' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_ticket_id::text,v_outcome,p_duration_seconds::text,
   coalesce(p_follow_up_at::text,''),v_note,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:support-call-attempt:'||p_request_id::text,0));
 select * into v_existing from own_business.support_ticket_call_attempts where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Call attempt request ID reused with different details' using errcode='23505';
   end if;
   return jsonb_build_object('attempt_id',v_existing.id,'ticket_id',v_existing.ticket_id,'idempotent_replay',true);
 end if;
 select * into v_ticket from own_business.support_tickets where id=p_ticket_id for update;
 if not found then raise exception 'Support ticket not found' using errcode='P0002'; end if;
 if v_ticket.status in ('closed','rejected') then
   raise exception 'Closed or rejected support tickets cannot receive call attempts' using errcode='55000';
 end if;
 insert into own_business.support_ticket_call_attempts(
   request_id,request_fingerprint,ticket_id,outcome,duration_seconds,follow_up_at,note,actor_id
 ) values(
   p_request_id,v_fingerprint,p_ticket_id,v_outcome,p_duration_seconds,p_follow_up_at,v_note,auth.uid()
 ) returning * into v_attempt;
 insert into own_business.customer_crm_audit(customer_key,entity_type,entity_id,action,actor_id,details)
 values(v_ticket.customer_key,'support_ticket_call_attempt',v_attempt.id::text,'call_attempt_recorded',auth.uid(),
   jsonb_build_object('ticket_id',p_ticket_id,'outcome',v_outcome,
     'duration_seconds',p_duration_seconds,'follow_up_at',p_follow_up_at,'note',v_note));
 return jsonb_build_object('attempt_id',v_attempt.id,'ticket_id',p_ticket_id,'idempotent_replay',false);
end $$;

create or replace function private.admin_get_own_support_ticket_detail(p_ticket_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 select to_jsonb(t)||jsonb_build_object(
   'events',coalesce((
     select jsonb_agg(to_jsonb(e) order by e.created_at desc)
     from own_business.support_ticket_events e where e.ticket_id=t.id
   ),'[]'::jsonb),
   'messages',coalesce((
     select jsonb_agg(jsonb_build_object(
       'id',m.id,'visibility',m.visibility,'body',m.body,'delivery_status',m.delivery_status,
       'template_id',m.template_id,'created_by',m.created_by,'created_at',m.created_at)
       order by m.created_at desc)
     from own_business.support_ticket_messages m where m.ticket_id=t.id
   ),'[]'::jsonb),
   'sla_state',case when t.sla_target_at is null then 'not_configured'
     when t.sla_target_at<now() and t.status not in ('resolved','closed','rejected') then 'overdue'
     else 'within_target' end,
   'call_attempts',coalesce((
     select jsonb_agg(jsonb_build_object(
       'id',a.id,'outcome',a.outcome,'contact_channel',a.contact_channel,
       'duration_seconds',a.duration_seconds,'follow_up_at',a.follow_up_at,
       'note',a.note,'actor_id',a.actor_id,'attempted_at',a.attempted_at)
       order by a.attempted_at desc,a.id desc)
     from (
       select a.* from own_business.support_ticket_call_attempts a
       where a.ticket_id=t.id order by a.attempted_at desc,a.id desc limit 50
     ) a
   ),'[]'::jsonb),
   'call_attempts_total_count',(
     select count(*)::integer from own_business.support_ticket_call_attempts a where a.ticket_id=t.id
   ),
   'call_attempts_truncated',(
     select count(*)>50 from own_business.support_ticket_call_attempts a where a.ticket_id=t.id
   )
 ) into v_result from own_business.support_tickets t where t.id=p_ticket_id;
 if v_result is null then raise exception 'Support ticket not found' using errcode='P0002'; end if;
 return v_result;
end $$;

revoke all on function private.admin_record_own_support_ticket_call_attempt(uuid,uuid,text,integer,timestamptz,text)
 from public,anon,authenticated;
grant execute on function private.admin_record_own_support_ticket_call_attempt(uuid,uuid,text,integer,timestamptz,text)
 to authenticated;
create or replace function public.admin_record_own_support_ticket_call_attempt(
 p_request_id uuid,p_ticket_id uuid,p_outcome text,p_duration_seconds integer,
 p_follow_up_at timestamptz,p_note text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_record_own_support_ticket_call_attempt($1,$2,$3,$4,$5,$6) $$;
revoke all on function public.admin_record_own_support_ticket_call_attempt(uuid,uuid,text,integer,timestamptz,text)
 from public,anon;
grant execute on function public.admin_record_own_support_ticket_call_attempt(uuid,uuid,text,integer,timestamptz,text)
 to authenticated;

revoke all on function private.admin_get_own_support_ticket_detail(uuid) from public,anon,authenticated;
grant execute on function private.admin_get_own_support_ticket_detail(uuid) to authenticated;
