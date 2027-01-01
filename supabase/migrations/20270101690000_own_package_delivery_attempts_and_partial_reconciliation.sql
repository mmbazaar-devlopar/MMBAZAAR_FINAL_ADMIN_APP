-- Package-level delivery attempts with aggregate Own order lifecycle reconciliation.
alter table own_business.order_lifecycle
 drop constraint if exists order_lifecycle_current_status_check;
alter table own_business.order_lifecycle
 add constraint order_lifecycle_current_status_check check(current_status in (
   'pending','confirmed','processing','packed','dispatched','partially_delivered',
   'delivered','returned_to_origin','cancelled'
 ));
alter table own_business.order_lifecycle_events
 drop constraint if exists order_lifecycle_events_from_status_check;
alter table own_business.order_lifecycle_events
 add constraint order_lifecycle_events_from_status_check check(from_status is null or from_status in (
   'pending','confirmed','processing','packed','dispatched','partially_delivered',
   'delivered','returned_to_origin','cancelled'
 ));
alter table own_business.order_lifecycle_events
 drop constraint if exists order_lifecycle_events_to_status_check;
alter table own_business.order_lifecycle_events
 add constraint order_lifecycle_events_to_status_check check(to_status in (
   'pending','confirmed','processing','packed','dispatched','partially_delivered',
   'delivered','returned_to_origin','cancelled'
 ));
alter table own_business.order_shipments
 drop constraint if exists order_shipments_status_check;
alter table own_business.order_shipments
 add constraint order_shipments_status_check check(status in (
   'prepared','dispatched','partially_delivered','delivered','returned_to_origin'
 ));

alter table own_business.order_shipment_events
 drop constraint if exists order_shipment_events_event_type_check;
alter table own_business.order_shipment_events
 add constraint order_shipment_events_event_type_check check(event_type in (
   'shipment_prepared','shipment_updated','shipment_dispatched','delivery_attempt_failed',
   'delivery_confirmed','return_to_origin','package_delivery_confirmed',
   'package_return_to_origin','package_delivery_attempt'
 ));

create table if not exists own_business.order_shipment_package_attempts (
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null unique,
 request_fingerprint text not null check(request_fingerprint ~ '^[0-9a-f]{32}$'),
 order_id text not null references own_business.orders(id) on delete restrict,
 shipment_id uuid not null references own_business.order_shipments(id) on delete restrict,
 package_id uuid not null references own_business.order_shipment_packages(id) on delete restrict,
 attempt_number integer not null check(attempt_number>0),
 outcome text not null check(outcome in ('delivered','failed','recipient_unavailable','address_issue','refused','return_to_origin')),
 recipient_name text not null default '',
 receiver_phone text not null default '',
 evidence_reference text not null default '',
 note text not null default '',
 reason text not null check(length(btrim(reason)) between 1 and 2000),
 attempted_by uuid not null references auth.users(id) on delete restrict,
 attempted_at timestamptz not null default now(),
 unique(package_id,attempt_number),
 check(outcome<>'delivered' or (length(btrim(recipient_name))>0 and length(btrim(evidence_reference))>0))
);
create index if not exists own_shipment_package_attempts_order_idx
 on own_business.order_shipment_package_attempts(order_id,attempted_at desc);
alter table own_business.order_shipment_package_attempts enable row level security;
revoke all on own_business.order_shipment_package_attempts from public,anon,authenticated;

create or replace function private.prevent_own_package_attempt_mutation()
returns trigger language plpgsql set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Package delivery attempts are immutable' using errcode='55000'; end $$;
revoke all on function private.prevent_own_package_attempt_mutation() from public,anon,authenticated;
drop trigger if exists own_package_attempts_immutable on own_business.order_shipment_package_attempts;
create trigger own_package_attempts_immutable before update or delete
on own_business.order_shipment_package_attempts for each row
execute function private.prevent_own_package_attempt_mutation();

create or replace function private.admin_transition_own_order_status(
  p_order_id text,
  p_expected_status text,
  p_expected_version bigint,
  p_next_status text,
  p_reason text
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_order_status text;
  v_current_status text;
  v_next_status text := lower(btrim(coalesce(p_next_status, '')));
  v_expected_status text := lower(btrim(coalesce(p_expected_status, '')));
  v_version bigint;
  v_reason text := btrim(coalesce(p_reason, ''));
  v_event_id uuid;
  v_initialized boolean := false;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null
     or v_expected_status = '' or v_next_status = ''
     or p_expected_version is null or p_expected_version < 1
     or v_reason = '' or char_length(v_reason) > 2000 then
    raise exception 'Invalid order transition request' using errcode = '22023';
  end if;
  if v_next_status not in ('pending', 'confirmed', 'processing', 'packed', 'dispatched', 'partially_delivered', 'delivered', 'returned_to_origin', 'cancelled') then
    raise exception 'Unsupported Own Business order status' using errcode = '22023';
  end if;

  select lower(btrim(coalesce(o.status, '')))
    into v_order_status
    from own_business.orders o
   where o.id = p_order_id
   for update;
  if not found then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;

  select l.current_status, l.version
    into v_current_status, v_version
    from own_business.order_lifecycle l
   where l.order_id = p_order_id
   for update;

  if not found then
    v_current_status := case v_order_status
      when 'pending' then 'pending'
      when 'new' then 'pending'
      when 'placed' then 'pending'
      when 'order placed' then 'pending'
      when 'confirmed' then 'confirmed'
      when 'accepted' then 'confirmed'
      when 'processing' then 'processing'
      when 'in progress' then 'processing'
      when 'packed' then 'packed'
      when 'dispatched' then 'dispatched'
      when 'shipped' then 'dispatched'
      when 'partially_delivered' then 'partially_delivered'
      when 'returned_to_origin' then 'returned_to_origin'
      when 'delivered' then 'delivered'
      when 'completed' then 'delivered'
      when 'cancelled' then 'cancelled'
      when 'canceled' then 'cancelled'
      else null
    end;
    if v_current_status is null then
      raise exception 'Legacy order status is not mapped; manual lifecycle migration is required'
        using errcode = '22023';
    end if;

    insert into own_business.order_lifecycle(order_id, current_status, version, updated_by)
    values (p_order_id, v_current_status, 1, auth.uid())
    on conflict (order_id) do nothing;

    select l.current_status, l.version
      into v_current_status, v_version
      from own_business.order_lifecycle l
     where l.order_id = p_order_id
     for update;
    v_initialized := true;

    insert into own_business.order_lifecycle_events(
      order_id, from_status, to_status, event_type, version, reason, actor_id
    )
    select p_order_id, v_order_status, v_current_status, 'legacy_initialized',
           v_version, 'Lifecycle initialized from existing Own order status', auth.uid()
    where not exists (
      select 1 from own_business.order_lifecycle_events e
       where e.order_id = p_order_id and e.event_type = 'legacy_initialized'
    );
  end if;

  if v_current_status <> v_expected_status
     or (v_version <> p_expected_version and not (v_initialized and p_expected_version = 0 and v_version = 1)) then
    raise exception 'Order status changed; refresh the order before retrying'
      using errcode = '40001',
            detail = jsonb_build_object(
              'current_status', v_current_status,
              'current_version', v_version
            )::text;
  end if;

  if not (
    (v_current_status = 'pending' and v_next_status in ('confirmed', 'cancelled'))
    or (v_current_status = 'confirmed' and v_next_status in ('processing', 'cancelled'))
    or (v_current_status = 'processing' and v_next_status in ('packed', 'cancelled'))
    or (v_current_status = 'packed' and v_next_status in ('dispatched', 'cancelled'))
    or (v_current_status = 'dispatched' and v_next_status in ('partially_delivered', 'delivered', 'returned_to_origin'))
    or (v_current_status = 'partially_delivered' and v_next_status = 'delivered')
  ) then
    raise exception 'Transition from % to % is not allowed', v_current_status, v_next_status
      using errcode = '22023';
  end if;

  update own_business.order_lifecycle
     set current_status = v_next_status,
         version = version + 1,
         updated_by = auth.uid(),
         updated_at = now()
   where order_id = p_order_id
   returning version into v_version;

  update own_business.orders
     set status = v_next_status
   where id = p_order_id;

  insert into own_business.order_lifecycle_events(
    order_id, from_status, to_status, event_type, version, reason, actor_id
  ) values (
    p_order_id, v_current_status, v_next_status, 'status_transition',
    v_version, v_reason, auth.uid()
  ) returning id into v_event_id;

  return jsonb_build_object(
    'order_id', p_order_id, 'status', v_next_status,
    'version', v_version, 'event_id', v_event_id
  );
end;
$$;

create or replace function private.admin_get_own_order_lifecycle(
  p_order_id text
)
returns jsonb
language plpgsql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_order_status text;
  v_status text;
  v_version bigint;
  v_result jsonb;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if nullif(btrim(coalesce(p_order_id, '')), '') is null then
    raise exception 'Order ID is required' using errcode = '22023';
  end if;

  select lower(btrim(coalesce(o.status, '')))
    into v_order_status
    from own_business.orders o
   where o.id = p_order_id;
  if not found then
    raise exception 'Own Business order not found' using errcode = 'P0002';
  end if;

  select l.current_status, l.version
    into v_status, v_version
    from own_business.order_lifecycle l
   where l.order_id = p_order_id;

  if v_status is null then
    v_status := case v_order_status
      when 'pending' then 'pending'
      when 'new' then 'pending'
      when 'placed' then 'pending'
      when 'order placed' then 'pending'
      when 'confirmed' then 'confirmed'
      when 'accepted' then 'confirmed'
      when 'processing' then 'processing'
      when 'in progress' then 'processing'
      when 'packed' then 'packed'
      when 'dispatched' then 'dispatched'
      when 'shipped' then 'dispatched'
      when 'delivered' then 'delivered'
      when 'completed' then 'delivered'
      when 'cancelled' then 'cancelled'
      when 'canceled' then 'cancelled'
      else null
    end;
    v_version := 0;
  end if;

  select jsonb_build_object(
    'order_id', p_order_id,
    'status', v_status,
    'version', v_version,
    'can_transition', v_status in ('pending', 'confirmed', 'processing', 'packed', 'dispatched'),
    'events', coalesce((
      select jsonb_agg(jsonb_build_object(
        'event_id', e.id,
        'from_status', e.from_status,
        'to_status', e.to_status,
        'event_type', e.event_type,
        'version', e.version,
        'reason', e.reason,
        'actor_id', e.actor_id,
        'created_at', e.created_at
      ) order by e.created_at desc, e.id desc)
      from own_business.order_lifecycle_events e
      where e.order_id = p_order_id
    ), '[]'::jsonb)
  ) into v_result;

  return v_result;
end;
$$;



create or replace function private.admin_record_own_package_delivery_attempt(
 p_request_id uuid,p_order_id text,p_expected_lifecycle_version bigint,p_expected_shipment_version bigint,
 p_package_id uuid,p_expected_package_version bigint,p_outcome text,p_recipient_name text,
 p_receiver_phone text,p_evidence_reference text,p_note text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_lifecycle own_business.order_lifecycle%rowtype;
 v_shipment own_business.order_shipments%rowtype;
 v_package own_business.order_shipment_packages%rowtype;
 v_attempt_number integer; v_attempt_id uuid; v_outcome text:=lower(btrim(coalesce(p_outcome,'')));
 v_recipient text:=btrim(coalesce(p_recipient_name,'')); v_evidence text:=btrim(coalesce(p_evidence_reference,''));
 v_reason text:=btrim(coalesce(p_reason,'')); v_transition jsonb;
 v_total integer; v_delivered integer; v_returned integer;
 v_next_header_status text; v_proof_set_reference text; v_fingerprint text;
 v_existing own_business.order_shipment_package_attempts%rowtype;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if p_request_id is null or nullif(btrim(coalesce(p_order_id,'')),'') is null or p_package_id is null or
   p_expected_lifecycle_version is null or p_expected_shipment_version is null or
   p_expected_package_version is null or p_expected_lifecycle_version<1 or
   p_expected_shipment_version<1 or p_expected_package_version<1 or
   v_outcome not in ('delivered','failed','recipient_unavailable','address_issue','refused','return_to_origin') or
   length(v_reason) not between 1 and 2000 or length(v_recipient)>150 or
   length(coalesce(p_receiver_phone,''))>32 or length(v_evidence)>500 or length(coalesce(p_note,''))>2000 then
   raise exception 'Package delivery attempt details are invalid' using errcode='22023';
 end if;
 if v_outcome='delivered' and (v_recipient='' or v_evidence='') then
   raise exception 'Delivered package requires recipient and proof reference' using errcode='22023';
 end if;
 v_fingerprint:=md5(concat_ws('|',p_order_id,p_expected_lifecycle_version::text,
   p_expected_shipment_version::text,p_package_id::text,p_expected_package_version::text,
   v_outcome,v_recipient,coalesce(p_receiver_phone,''),v_evidence,coalesce(p_note,''),v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:package_delivery_attempt:'||p_request_id::text,0));
 select * into v_existing from own_business.order_shipment_package_attempts where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Package delivery attempt request ID reused with different details' using errcode='23505';
   end if;
   return jsonb_build_object('attempt_id',v_existing.id,'package_id',v_existing.package_id,'idempotent_replay',true);
 end if;

 select * into v_lifecycle from own_business.order_lifecycle
 where order_id=p_order_id for update;
 if not found or v_lifecycle.current_status not in ('dispatched','partially_delivered') or
   v_lifecycle.version<>p_expected_lifecycle_version then
   raise exception 'Order lifecycle is not ready or has changed' using errcode='40001';
 end if;
 select * into v_shipment from own_business.order_shipments
 where order_id=p_order_id for update;
 if not found or v_shipment.status not in ('dispatched','partially_delivered') or
   v_shipment.version<>p_expected_shipment_version then
   raise exception 'Shipment is not dispatched or has changed' using errcode='40001';
 end if;
 select * into v_package from own_business.order_shipment_packages
 where id=p_package_id and shipment_id=v_shipment.id for update;
 if not found or v_package.status<>'dispatched' or v_package.version<>p_expected_package_version then
   raise exception 'Package is not dispatched or has changed' using errcode='40001';
 end if;
 select coalesce(max(attempt_number),0)+1 into v_attempt_number
 from own_business.order_shipment_package_attempts where package_id=p_package_id;
 insert into own_business.order_shipment_package_attempts(
   request_id,request_fingerprint,order_id,shipment_id,package_id,attempt_number,outcome,
   recipient_name,receiver_phone,evidence_reference,note,reason,attempted_by
 ) values(
   p_request_id,v_fingerprint,
   p_order_id,v_shipment.id,p_package_id,v_attempt_number,v_outcome,v_recipient,
   btrim(coalesce(p_receiver_phone,'')),v_evidence,btrim(coalesce(p_note,'')),v_reason,auth.uid()
 ) returning id into v_attempt_id;

 if v_outcome='delivered' then
   update own_business.order_shipment_packages set status='delivered',delivered_at=now(),
     delivery_proof_reference=v_evidence,received_by=v_recipient,version=version+1,
     updated_by=auth.uid(),updated_at=now() where id=p_package_id;
 elsif v_outcome='return_to_origin' then
   update own_business.order_shipment_packages set status='returned_to_origin',returned_at=now(),
     version=version+1,updated_by=auth.uid(),updated_at=now() where id=p_package_id;
 else
   update own_business.order_shipment_packages set version=version+1,
     updated_by=auth.uid(),updated_at=now() where id=p_package_id;
 end if;

 v_next_header_status:=v_shipment.status;
 select count(*)::integer,
   count(*) filter(where status='delivered')::integer,
   count(*) filter(where status='returned_to_origin')::integer
 into v_total,v_delivered,v_returned
 from own_business.order_shipment_packages where shipment_id=v_shipment.id;

 if v_total>0 and v_delivered=v_total then
   v_next_header_status:='delivered';
   v_proof_set_reference:='package-proof-set:'||v_attempt_id::text;
   update own_business.order_shipments set status='delivered',delivered_by=auth.uid(),
     delivered_at=now(),delivery_proof_reference=v_proof_set_reference,
     received_by='Package-level proof records',version=version+1,
     updated_by=auth.uid(),updated_at=now() where id=v_shipment.id;
   v_transition:=private.admin_transition_own_order_status(
     p_order_id,v_lifecycle.current_status,v_lifecycle.version,'delivered',
     'All shipment packages have recorded delivery proof.'
   );
 elsif v_total>0 and v_returned=v_total then
   v_next_header_status:='returned_to_origin';
   update own_business.order_shipments set status='returned_to_origin',returned_by=auth.uid(),
     returned_at=now(),version=version+1,updated_by=auth.uid(),updated_at=now()
   where id=v_shipment.id;
   v_transition:=private.admin_transition_own_order_status(
     p_order_id,v_lifecycle.current_status,v_lifecycle.version,'returned_to_origin',
     'All shipment packages have returned to origin.'
   );
 elsif v_delivered>0 and v_shipment.status='dispatched' then
   v_next_header_status:='partially_delivered';
   update own_business.order_shipments set status='partially_delivered',version=version+1,
     updated_by=auth.uid(),updated_at=now() where id=v_shipment.id;
   v_transition:=private.admin_transition_own_order_status(
     p_order_id,'dispatched',v_lifecycle.version,'partially_delivered',
     'One or more packages delivered; remaining packages are still in progress or returned.'
   );
 else
   update own_business.order_shipments set version=version+1,updated_by=auth.uid(),updated_at=now()
   where id=v_shipment.id;
 end if;

 insert into own_business.order_shipment_events(
   order_id,shipment_id,event_type,actor_id,reason,payload
 ) values(
   p_order_id,v_shipment.id,
   case when v_outcome='delivered' then 'package_delivery_confirmed'
        when v_outcome='return_to_origin' then 'package_return_to_origin'
        else 'package_delivery_attempt' end,
   auth.uid(),v_reason,
   jsonb_build_object('package_id',p_package_id,'package_number',v_package.package_number,
     'attempt_id',v_attempt_id,'attempt_number',v_attempt_number,'outcome',v_outcome,
     'delivered_packages',v_delivered,'returned_packages',v_returned,'total_packages',v_total,
     'shipment_status',v_next_header_status)
 );
 return jsonb_build_object(
   'attempt_id',v_attempt_id,'package_id',p_package_id,'shipment_status',v_next_header_status,
   'delivered_packages',v_delivered,'returned_packages',v_returned,'total_packages',v_total,
   'lifecycle',v_transition,'shipment_snapshot',private.admin_get_own_order_shipment(p_order_id)
 );
end $$;

create or replace function private.admin_list_own_order_shipment_packages(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then
   raise exception 'Own order not found' using errcode='P0002';
 end if;
 select jsonb_build_object(
  'packages',coalesce((select jsonb_agg(jsonb_build_object(
    'package_id',p.id,'package_number',p.package_number,'package_label',p.package_label,
    'tracking_reference',p.tracking_reference,'weight_grams',p.weight_grams,
    'length_mm',p.length_mm,'width_mm',p.width_mm,'height_mm',p.height_mm,
    'status',p.status,'version',p.version,'delivered_at',p.delivered_at,
    'delivery_proof_reference',p.delivery_proof_reference,'received_by',p.received_by,
    'returned_at',p.returned_at,
    'attempts',coalesce((select jsonb_agg(jsonb_build_object(
      'attempt_id',a.id,'attempt_number',a.attempt_number,'outcome',a.outcome,
      'recipient_name',a.recipient_name,'evidence_reference',a.evidence_reference,
      'note',a.note,'reason',a.reason,'attempted_at',a.attempted_at)
      order by a.attempted_at desc,a.attempt_number desc)
      from own_business.order_shipment_package_attempts a where a.package_id=p.id),'[]'::jsonb)
   ) order by p.package_number) from own_business.order_shipment_packages p where p.order_id=p_order_id),'[]'::jsonb),
  'events',coalesce((select jsonb_agg(jsonb_build_object(
    'event_type',e.event_type,'reason',e.reason,'created_at',e.created_at)
    order by e.created_at desc) from private.own_order_shipment_package_events e
    join own_business.order_shipments s on s.id=e.shipment_id where s.order_id=p_order_id),'[]'::jsonb)
 ) into v_result;
 return v_result;
end $$;

revoke all on function private.admin_record_own_package_delivery_attempt(
 uuid,text,bigint,bigint,uuid,bigint,text,text,text,text,text,text
) from public,anon,authenticated;
grant execute on function private.admin_record_own_package_delivery_attempt(
 uuid,text,bigint,bigint,uuid,bigint,text,text,text,text,text,text
) to authenticated;

create or replace function public.admin_record_own_package_delivery_attempt(
 p_request_id uuid,p_order_id text,p_expected_lifecycle_version bigint,p_expected_shipment_version bigint,
 p_package_id uuid,p_expected_package_version bigint,p_outcome text,p_recipient_name text,
 p_receiver_phone text,p_evidence_reference text,p_note text,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $ select private.admin_record_own_package_delivery_attempt(
 $1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12
) $;
revoke all on function public.admin_record_own_package_delivery_attempt(
 uuid,text,bigint,bigint,uuid,bigint,text,text,text,text,text,text
) from public,anon;
grant execute on function public.admin_record_own_package_delivery_attempt(
 uuid,text,bigint,bigint,uuid,bigint,text,text,text,text,text,text
) to authenticated;

comment on table own_business.order_shipment_package_attempts is
'Immutable package-level delivery attempts and proof references. Order lifecycle advances only after package-level aggregate conditions are met.';
