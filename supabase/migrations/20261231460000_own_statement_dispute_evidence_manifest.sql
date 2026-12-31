-- Statement dispute evidence manifest export. Raw private evidence files are never embedded.
create table if not exists own_business.collection_statement_dispute_export_events (
  id uuid primary key default gen_random_uuid(),
  dispute_id uuid not null references own_business.collection_statement_disputes(id) on delete restrict,
  actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
  evidence_count integer not null check(evidence_count between 0 and 100),
  reason text not null check(length(btrim(reason)) between 3 and 500),
  occurred_at timestamptz not null default now()
);
alter table own_business.collection_statement_dispute_export_events enable row level security;
revoke all on own_business.collection_statement_dispute_export_events from public,anon,authenticated;
drop policy if exists own_statement_dispute_export_events_read on own_business.collection_statement_dispute_export_events;
create policy own_statement_dispute_export_events_read on own_business.collection_statement_dispute_export_events
for select to authenticated using(private.can_manage_finance());

create or replace function private.reject_own_statement_dispute_export_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Dispute evidence export audit is append-only' using errcode='55000'; end $$;
drop trigger if exists own_statement_dispute_export_events_immutable on own_business.collection_statement_dispute_export_events;
create trigger own_statement_dispute_export_events_immutable before update or delete
on own_business.collection_statement_dispute_export_events for each row
execute function private.reject_own_statement_dispute_export_mutation();

create or replace function private.admin_export_own_statement_dispute_manifest(
 p_dispute_id uuid,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_dispute own_business.collection_statement_disputes%rowtype;
        v_status text;v_case_events jsonb;v_evidence jsonb;v_workflow_events jsonb;
        v_workflow own_business.collection_statement_dispute_workflow%rowtype;
        v_evidence_count integer;v_export_id uuid;
begin
 if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
 if length(btrim(coalesce(p_reason,''))) not between 3 and 500 then
   raise exception 'Evidence manifest export reason is required' using errcode='22023';
 end if;
 select * into v_dispute from own_business.collection_statement_disputes where id=p_dispute_id;
 if not found then raise exception 'Statement dispute not found' using errcode='P0002'; end if;
 select e.new_status into v_status from own_business.collection_statement_dispute_events e
 where e.dispute_id=p_dispute_id order by e.created_at desc,e.id desc limit 1;
 select * into v_workflow from own_business.collection_statement_dispute_workflow where dispute_id=p_dispute_id;
 select coalesce(jsonb_agg(jsonb_build_object(
   'event_id',e.id,'event_type',e.event_type,'previous_status',e.previous_status,
   'new_status',e.new_status,'note',e.note,'actor_id',e.actor_id,'created_at',e.created_at
 ) order by e.created_at,e.id),'[]'::jsonb) into v_case_events
 from own_business.collection_statement_dispute_events e where e.dispute_id=p_dispute_id;
 select count(*)::integer,coalesce(jsonb_agg(jsonb_build_object(
   'evidence_id',e.id,'file_name',e.file_name,'mime_type',e.mime_type,
   'byte_size',e.byte_size,'sha256',e.sha256,'evidence_type',e.evidence_type,
   'description',e.description,'sha256_verified_at',e.sha256_verified_at,
   'submitted_by',e.submitted_by,'created_at',e.created_at,
   'status',e.status,'archived_at',e.archived_at,
   'linked_by',l.actor_id,'linked_at',l.created_at,'link_note',l.note
 ) order by l.created_at,l.id),'[]'::jsonb) into v_evidence_count,v_evidence
 from own_business.collection_statement_dispute_evidence l
 join own_business.collection_statement_evidence e on e.id=l.evidence_id
 where l.dispute_id=p_dispute_id;
 select coalesce(jsonb_agg(jsonb_build_object(
   'event_id',e.id,'event_type',e.event_type,'actor_id',e.actor_id,
   'reason',e.reason,'before_state',e.before_state,'after_state',e.after_state,'created_at',e.created_at
 ) order by e.created_at,e.id),'[]'::jsonb) into v_workflow_events
 from own_business.collection_statement_dispute_workflow_events e where e.dispute_id=p_dispute_id;
 insert into own_business.collection_statement_dispute_export_events(dispute_id,evidence_count,reason)
 values(p_dispute_id,v_evidence_count,btrim(p_reason)) returning id into v_export_id;
 return jsonb_build_object(
   'export_id',v_export_id,'exported_at',now(),'exported_by',auth.uid(),'reason',btrim(p_reason),
   'dispute',jsonb_build_object('dispute_id',v_dispute.id,'import_id',v_dispute.import_id,
     'statement_row_id',v_dispute.statement_row_id,'collection_id',v_dispute.collection_id,
     'dispute_type',v_dispute.dispute_type,'subject',v_dispute.subject,
     'description',v_dispute.description,'opened_by',v_dispute.opened_by,
     'opened_at',v_dispute.opened_at,'status',coalesce(v_status,'open')),
   'workflow',jsonb_build_object('assignee_id',v_workflow.assignee_id,
     'priority',coalesce(v_workflow.priority,'normal'),'sla_due_at',v_workflow.sla_due_at,
     'escalation_level',coalesce(v_workflow.escalation_level,0),'version',coalesce(v_workflow.version,0)),
   'case_events',v_case_events,'workflow_events',v_workflow_events,'evidence',v_evidence,
   'evidence_count',v_evidence_count,'raw_files_included',false
 );
end $$;

create or replace function public.admin_export_own_statement_dispute_manifest(p_dispute_id uuid,p_reason text)
returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_export_own_statement_dispute_manifest($1,$2) $$;

revoke all on function private.admin_export_own_statement_dispute_manifest(uuid,text),
 public.admin_export_own_statement_dispute_manifest(uuid,text) from public,anon;
grant execute on function private.admin_export_own_statement_dispute_manifest(uuid,text),
 public.admin_export_own_statement_dispute_manifest(uuid,text) to authenticated;

comment on table own_business.collection_statement_dispute_export_events is
'Append-only audit for dispute evidence manifest exports. Raw private evidence objects remain behind signed URL authorization.';
