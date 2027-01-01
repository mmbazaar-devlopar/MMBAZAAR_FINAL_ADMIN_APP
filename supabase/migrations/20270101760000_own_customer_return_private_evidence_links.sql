-- Link already-uploaded private Own order evidence to immutable customer return intake.
-- File bytes stay in the existing private own-order-evidence bucket; this migration adds only return-scoped links and audit metadata.

create table if not exists own_business.customer_return_evidence_batches (
  id uuid primary key default gen_random_uuid(),
  request_id uuid not null unique,
  order_id text not null references own_business.orders(id) on delete restrict,
  return_id uuid not null references own_business.customer_returns(id) on delete restrict,
  request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
  reason text not null check(length(btrim(reason)) between 3 and 500),
  actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
  created_at timestamptz not null default now()
);

create table if not exists own_business.customer_return_evidence_attachments (
  id uuid primary key default gen_random_uuid(),
  batch_id uuid not null references own_business.customer_return_evidence_batches(id) on delete restrict,
  order_id text not null references own_business.orders(id) on delete restrict,
  return_id uuid not null references own_business.customer_returns(id) on delete restrict,
  attachment_id uuid not null references own_business.order_attachments(id) on delete restrict,
  created_at timestamptz not null default now(),
  unique(return_id,attachment_id)
);

create index if not exists own_customer_return_evidence_return_idx
 on own_business.customer_return_evidence_attachments(return_id,created_at,id);
create index if not exists own_customer_return_evidence_order_idx
 on own_business.customer_return_evidence_attachments(order_id,created_at desc,id);

alter table own_business.customer_return_evidence_batches enable row level security;
alter table own_business.customer_return_evidence_attachments enable row level security;
revoke all on own_business.customer_return_evidence_batches,
 own_business.customer_return_evidence_attachments from public,anon,authenticated;

drop trigger if exists own_customer_return_evidence_batches_immutable
 on own_business.customer_return_evidence_batches;
create trigger own_customer_return_evidence_batches_immutable
 before update or delete on own_business.customer_return_evidence_batches
 for each row execute function private.prevent_own_customer_return_mutation();

drop trigger if exists own_customer_return_evidence_attachments_immutable
 on own_business.customer_return_evidence_attachments;
create trigger own_customer_return_evidence_attachments_immutable
 before update or delete on own_business.customer_return_evidence_attachments
 for each row execute function private.prevent_own_customer_return_mutation();

create or replace function private.admin_link_own_customer_return_evidence(
 p_order_id text,p_request_id uuid,p_attachment_ids uuid[],p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_return own_business.customer_returns%rowtype;
 v_existing own_business.customer_return_evidence_batches%rowtype;
 v_batch own_business.customer_return_evidence_batches%rowtype;
 v_ids uuid[];
 v_fingerprint text;
 v_count integer;
begin
 if not private.can_manage_orders() then
   raise exception 'Order return evidence permission denied' using errcode='42501';
 end if;
 if nullif(btrim(coalesce(p_order_id,'')),'') is null or p_request_id is null
   or p_attachment_ids is null or cardinality(p_attachment_ids) not between 1 and 10
   or array_position(p_attachment_ids,null) is not null
   or length(btrim(coalesce(p_reason,''))) not between 3 and 500 then
   raise exception 'Return evidence link request is invalid' using errcode='22023';
 end if;
 select array_agg(id order by id) into v_ids from (select distinct unnest(p_attachment_ids) id) x;
 if cardinality(v_ids)<>cardinality(p_attachment_ids) then
   raise exception 'Duplicate return evidence attachments are not allowed' using errcode='22023';
 end if;

 select * into v_return
 from own_business.customer_returns r
 where r.order_id=p_order_id and r.request_id=p_request_id and r.created_by=auth.uid()
 for update;
 if not found then
   raise exception 'Customer return request not found for this Own order and operator' using errcode='P0002';
 end if;

 v_fingerprint:=md5(jsonb_build_object(
   'order_id',p_order_id,'return_id',v_return.id,
   'attachment_ids',to_jsonb(v_ids),'reason',btrim(p_reason)
 )::text);

 perform pg_advisory_xact_lock(hashtextextended('own:return:evidence:'||p_request_id::text,0));
 select * into v_existing
 from own_business.customer_return_evidence_batches b
 where b.request_id=p_request_id;
 if found then
   if v_existing.return_id<>v_return.id or v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Return evidence request ID was reused with different details' using errcode='23505';
   end if;
   return jsonb_build_object('return_id',v_return.id,'batch_id',v_existing.id,
     'linked_count',(select count(*) from own_business.customer_return_evidence_attachments a where a.batch_id=v_existing.id),
     'idempotent_replay',true);
 end if;

 select count(*)::integer into v_count
 from own_business.order_attachments a
 where a.id=any(v_ids) and a.order_id=p_order_id and a.status='available';
 if v_count<>cardinality(v_ids) then
   raise exception 'Every return evidence attachment must be an available private attachment of this Own order' using errcode='42501';
 end if;

 insert into own_business.customer_return_evidence_batches(
   request_id,order_id,return_id,request_fingerprint,reason,actor_id
 ) values(p_request_id,p_order_id,v_return.id,v_fingerprint,btrim(p_reason),auth.uid())
 returning * into v_batch;

 insert into own_business.customer_return_evidence_attachments(
   batch_id,order_id,return_id,attachment_id
 )
 select v_batch.id,p_order_id,v_return.id,id from unnest(v_ids) id order by id;

 insert into own_business.customer_return_events(
   order_id,return_id,event_type,actor_id,reason,payload
 ) values(
   p_order_id,v_return.id,'return_received',auth.uid(),
   'Private return evidence linked: '||btrim(p_reason),
   jsonb_build_object('evidence_batch_id',v_batch.id,'attachment_ids',to_jsonb(v_ids),
     'evidence_attachment_count',cardinality(v_ids))
 );

 return jsonb_build_object('return_id',v_return.id,'batch_id',v_batch.id,
   'linked_count',cardinality(v_ids),'idempotent_replay',false);
end $$;

create or replace function private.admin_list_own_customer_return_evidence(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;
begin
 if not private.can_manage_orders() then
   raise exception 'Order return evidence read permission denied' using errcode='42501';
 end if;
 if nullif(btrim(coalesce(p_order_id,'')),'') is null or
   not exists(select 1 from own_business.orders where id=p_order_id) then
   raise exception 'Own order not found' using errcode='P0002';
 end if;
 select coalesce(jsonb_agg(jsonb_build_object(
   'return_id',a.return_id,'attachment_id',a.id,'file_name',a.file_name,
   'mime_type',a.mime_type,'byte_size',a.byte_size,'sha256',a.sha256,
   'uploaded_by',a.uploaded_by,'uploaded_at',a.uploaded_at,
   'linked_at',link.created_at
 ) order by link.created_at desc,link.id desc),'[]'::jsonb)
 into v_rows
 from (
   select * from own_business.customer_return_evidence_attachments
   where order_id=p_order_id
   order by created_at desc,id desc
   limit 500
 ) link
 join own_business.order_attachments a on a.id=link.attachment_id and a.status='available';
 return jsonb_build_object('evidence',v_rows);
end $$;

revoke all on function private.admin_link_own_customer_return_evidence(text,uuid,uuid[],text)
 from public,anon,authenticated;
grant execute on function private.admin_link_own_customer_return_evidence(text,uuid,uuid[],text)
 to authenticated;
create or replace function public.admin_link_own_customer_return_evidence(
 p_order_id text,p_request_id uuid,p_attachment_ids uuid[],p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_link_own_customer_return_evidence($1,$2,$3,$4) $$;
revoke all on function public.admin_link_own_customer_return_evidence(text,uuid,uuid[],text)
 from public,anon;
grant execute on function public.admin_link_own_customer_return_evidence(text,uuid,uuid[],text)
 to authenticated;

revoke all on function private.admin_list_own_customer_return_evidence(text)
 from public,anon,authenticated;
grant execute on function private.admin_list_own_customer_return_evidence(text)
 to authenticated;
create or replace function public.admin_list_own_customer_return_evidence(p_order_id text)
returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_list_own_customer_return_evidence($1) $$;
revoke all on function public.admin_list_own_customer_return_evidence(text)
 from public,anon;
grant execute on function public.admin_list_own_customer_return_evidence(text)
 to authenticated;

comment on table own_business.customer_return_evidence_attachments is
'Immutable links from Own customer return cases to already uploaded, checksum-verified private Own order evidence attachments.';
