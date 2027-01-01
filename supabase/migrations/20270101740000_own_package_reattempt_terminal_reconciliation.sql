-- Reconcile package RTO reattempt terminal outcomes into the canonical shipment/order aggregate.
-- Original package and manifest snapshots remain immutable; no stock/payment/refund/collection writes occur.

create or replace function private.admin_record_own_package_rto_reattempt_attempt(
 p_request_id uuid,p_order_id text,p_reattempt_id uuid,p_expected_version bigint,
 p_outcome text,p_recipient_name text,p_receiver_phone text,p_evidence_reference text,
 p_note text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_lifecycle own_business.order_lifecycle%rowtype;
 v_shipment own_business.order_shipments%rowtype;
 v_reattempt own_business.order_shipment_package_reattempts%rowtype;
 v_existing own_business.order_shipment_package_reattempt_attempts%rowtype;
 v_attempt own_business.order_shipment_package_reattempt_attempts%rowtype;
 v_outcome text:=lower(btrim(coalesce(p_outcome,'')));
 v_recipient text:=btrim(coalesce(p_recipient_name,''));
 v_phone text:=btrim(coalesce(p_receiver_phone,''));
 v_evidence text:=btrim(coalesce(p_evidence_reference,''));
 v_note text:=btrim(coalesce(p_note,''));
 v_reason text:=btrim(coalesce(p_reason,''));
 v_fingerprint text;
 v_next_status text;
 v_total integer:=0;
 v_delivered integer:=0;
 v_returned integer:=0;
 v_next_header_status text;
 v_transition jsonb;
begin
 if not private.can_manage_orders() then
   raise exception 'Order management permission required' using errcode='42501';
 end if;
 if p_request_id is null or nullif(btrim(coalesce(p_order_id,'')),'') is null
   or p_reattempt_id is null or p_expected_version is null or p_expected_version<1
   or v_outcome not in ('delivered','failed','recipient_unavailable','address_issue','refused','return_to_origin')
   or length(v_recipient)>160 or length(v_phone)>80 or length(v_evidence)>500
   or length(v_note)>2000 or length(v_reason) not between 1 and 2000
   or (v_outcome='delivered' and (v_recipient='' or v_evidence='')) then
   raise exception 'Package reattempt delivery attempt is invalid' using errcode='22023';
 end if;

 v_fingerprint:=md5(concat_ws('|',p_order_id,p_reattempt_id::text,p_expected_version::text,
   v_outcome,v_recipient,v_phone,v_evidence,v_note,v_reason,auth.uid()::text));
 perform pg_advisory_xact_lock(hashtextextended('own:package_reattempt_attempt:'||p_request_id::text,0));
 select * into v_existing
 from own_business.order_shipment_package_reattempt_attempts
 where request_id=p_request_id;
 if found then
   if v_existing.request_fingerprint<>v_fingerprint then
     raise exception 'Delivery attempt request ID reused with different details' using errcode='23505';
   end if;
   return jsonb_build_object(
     'attempt_id',v_existing.id,'reattempt_id',v_existing.reattempt_id,
     'idempotent_replay',true
   );
 end if;

 -- Match the lock order used by the canonical package delivery path.
 select * into v_lifecycle
 from own_business.order_lifecycle
 where order_id=p_order_id for update;
 if not found or v_lifecycle.current_status not in ('dispatched','partially_delivered','returned_to_origin') then
   raise exception 'Order lifecycle is not ready for package reattempt reconciliation' using errcode='40001';
 end if;
 select * into v_shipment
 from own_business.order_shipments
 where order_id=p_order_id for update;
 if not found or v_shipment.status not in ('dispatched','partially_delivered','returned_to_origin') then
   raise exception 'Shipment is not in a package delivery state' using errcode='40001';
 end if;
 if v_lifecycle.current_status is distinct from v_shipment.status then
   raise exception 'Order and shipment delivery states are not aligned; refresh and reconcile before recording the attempt' using errcode='40001';
 end if;

 select * into v_reattempt
 from own_business.order_shipment_package_reattempts
 where id=p_reattempt_id and order_id=p_order_id and shipment_id=v_shipment.id
 for update;
 if not found or v_reattempt.status<>'dispatched' or v_reattempt.version<>p_expected_version then
   raise exception 'Only the current dispatched reattempt can receive a delivery attempt' using errcode='40001';
 end if;

 v_next_status:=case
   when v_outcome='delivered' then 'delivered'
   when v_outcome='return_to_origin' then 'returned_to_origin'
   else 'dispatched'
 end;

 insert into own_business.order_shipment_package_reattempt_attempts(
   request_id,request_fingerprint,reattempt_id,order_id,attempt_number,outcome,
   recipient_name,receiver_phone,evidence_reference,note,reason,attempted_by
 ) values(
   p_request_id,v_fingerprint,p_reattempt_id,p_order_id,
   coalesce((
     select max(a.attempt_number)+1
     from own_business.order_shipment_package_reattempt_attempts a
     where a.reattempt_id=p_reattempt_id
   ),1),
   v_outcome,v_recipient,v_phone,v_evidence,v_note,v_reason,auth.uid()
 ) returning * into v_attempt;

 update own_business.order_shipment_package_reattempts
 set status=v_next_status,
   delivered_at=case when v_next_status='delivered' then now() else null end,
   delivery_proof_reference=case when v_next_status='delivered' then v_evidence else '' end,
   received_by=case when v_next_status='delivered' then v_recipient else '' end,
   returned_at=case when v_next_status='returned_to_origin' then now() else null end,
   version=version+1,updated_at=now()
 where id=p_reattempt_id
 returning * into v_reattempt;

 insert into private.own_package_reattempt_events(
   request_id,request_fingerprint,reattempt_id,event_type,previous_snapshot,next_snapshot,reason,actor_id
 ) values(
   gen_random_uuid(),md5(concat_ws('|',v_attempt.id::text,v_outcome,v_reattempt.version::text)),
   p_reattempt_id,
   case when v_next_status='delivered' then 'delivered'
     when v_next_status='returned_to_origin' then 'returned_to_origin'
     else 'delivery_attempt_recorded' end,
   jsonb_build_object('status','dispatched','version',p_expected_version),
   jsonb_build_object('status',v_next_status,'version',v_reattempt.version,
     'attempt_id',v_attempt.id,'outcome',v_outcome,'attempt_number',v_attempt.attempt_number),
   v_reason,auth.uid()
 );

 -- Latest reattempt status overrides the original package's historical RTO status.
 select count(*)::integer,
   count(*) filter(where effective_status='delivered')::integer,
   count(*) filter(where effective_status='returned_to_origin')::integer
 into v_total,v_delivered,v_returned
 from (
   select p.id,
     coalesce((
       select r.status
       from own_business.order_shipment_package_reattempts r
       where r.package_id=p.id
       order by r.reattempt_number desc,r.created_at desc,r.id desc
       limit 1
     ),p.status) as effective_status
   from own_business.order_shipment_packages p
   where p.shipment_id=v_shipment.id
 ) effective_packages;

 if v_total>0 and v_delivered=v_total then
   v_next_header_status:='delivered';
 elsif v_total>0 and v_returned=v_total then
   v_next_header_status:='returned_to_origin';
 elsif v_delivered>0 then
   v_next_header_status:='partially_delivered';
 else
   v_next_header_status:=v_shipment.status;
 end if;

 if v_next_header_status is distinct from v_shipment.status then
   if v_next_header_status='delivered' then
     update own_business.order_shipments
     set status='delivered',delivered_by=auth.uid(),delivered_at=now(),
       delivery_proof_reference='package-reattempt-proof-set:'||p_reattempt_id::text,
       received_by='Package-level proof records including courier reattempts',
       version=version+1,updated_by=auth.uid(),updated_at=now()
     where id=v_shipment.id;
   elsif v_next_header_status='returned_to_origin' then
     update own_business.order_shipments
     set status='returned_to_origin',returned_by=auth.uid(),returned_at=now(),
       version=version+1,updated_by=auth.uid(),updated_at=now()
     where id=v_shipment.id;
   else
     update own_business.order_shipments
     set status='partially_delivered',version=version+1,
       updated_by=auth.uid(),updated_at=now()
     where id=v_shipment.id;
   end if;

   v_transition:=private.admin_transition_own_order_status(
     p_order_id,v_lifecycle.current_status,v_lifecycle.version,v_next_header_status,
     case when v_next_header_status='delivered'
       then 'All shipment packages are delivered using original or latest courier reattempt proof.'
       when v_next_header_status='returned_to_origin'
       then 'All shipment packages have returned to origin after their latest courier attempts.'
       else 'At least one package is delivered; remaining packages are in progress or returned.'
     end
   );
 else
   -- Keep the canonical shipment version moving with the package aggregate snapshot.
   update own_business.order_shipments
   set version=version+1,updated_by=auth.uid(),updated_at=now()
   where id=v_shipment.id;
 end if;

 insert into own_business.order_shipment_events(
   order_id,shipment_id,event_type,actor_id,reason,payload
 ) values(
   p_order_id,v_shipment.id,
   case when v_next_status='delivered' then 'package_delivery_confirmed'
     when v_next_status='returned_to_origin' then 'package_return_to_origin'
     else 'package_delivery_attempt' end,
   auth.uid(),v_reason,
   jsonb_build_object(
     'package_id',v_reattempt.package_id,'reattempt_id',p_reattempt_id,
     'attempt_id',v_attempt.id,'attempt_number',v_attempt.attempt_number,'outcome',v_outcome,
     'delivered_packages',v_delivered,'returned_packages',v_returned,
     'total_packages',v_total,'shipment_status',v_next_header_status,
     'aggregate_source','latest_package_reattempt_status'
   )
 );

 return jsonb_build_object(
   'attempt_id',v_attempt.id,'reattempt_id',p_reattempt_id,
   'status',v_reattempt.status,'version',v_reattempt.version,
   'shipment_status',v_next_header_status,
   'delivered_packages',v_delivered,'returned_packages',v_returned,
   'total_packages',v_total,'lifecycle',v_transition,'idempotent_replay',false
 );
end $$;

-- Expose both immutable source status and effective status in the existing package read model.
create or replace function private.admin_list_own_order_shipment_packages(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() then
   raise exception 'Order management permission required' using errcode='42501';
 end if;
 if not exists(select 1 from own_business.orders where id=p_order_id) then
   raise exception 'Own order not found' using errcode='P0002';
 end if;

 select jsonb_build_object(
  'packages',coalesce((
    select jsonb_agg(jsonb_build_object(
      'package_id',p.id,'package_number',p.package_number,'package_label',p.package_label,
      'tracking_reference',p.tracking_reference,'weight_grams',p.weight_grams,
      'length_mm',p.length_mm,'width_mm',p.width_mm,'height_mm',p.height_mm,
      'status',p.status,
      'effective_status',coalesce((
        select r.status from own_business.order_shipment_package_reattempts r
        where r.package_id=p.id
        order by r.reattempt_number desc,r.created_at desc,r.id desc limit 1
      ),p.status),
      'effective_reattempt_id',(
        select r.id from own_business.order_shipment_package_reattempts r
        where r.package_id=p.id
        order by r.reattempt_number desc,r.created_at desc,r.id desc limit 1
      ),
      'effective_tracking_reference',coalesce((
        select r.tracking_reference from own_business.order_shipment_package_reattempts r
        where r.package_id=p.id
        order by r.reattempt_number desc,r.created_at desc,r.id desc limit 1
      ),p.tracking_reference),
      'effective_delivered_at',coalesce((
        select r.delivered_at from own_business.order_shipment_package_reattempts r
        where r.package_id=p.id
        order by r.reattempt_number desc,r.created_at desc,r.id desc limit 1
      ),p.delivered_at),
      'effective_delivery_proof_reference',coalesce((
        select r.delivery_proof_reference from own_business.order_shipment_package_reattempts r
        where r.package_id=p.id
        order by r.reattempt_number desc,r.created_at desc,r.id desc limit 1
      ),p.delivery_proof_reference),
      'effective_received_by',coalesce((
        select r.received_by from own_business.order_shipment_package_reattempts r
        where r.package_id=p.id
        order by r.reattempt_number desc,r.created_at desc,r.id desc limit 1
      ),p.received_by),
      'effective_returned_at',coalesce((
        select r.returned_at from own_business.order_shipment_package_reattempts r
        where r.package_id=p.id
        order by r.reattempt_number desc,r.created_at desc,r.id desc limit 1
      ),p.returned_at),
      'version',p.version,'delivered_at',p.delivered_at,
      'delivery_proof_reference',p.delivery_proof_reference,'received_by',p.received_by,
      'returned_at',p.returned_at,
      'rto_return_id',(select pr.return_id from own_business.order_shipment_package_returns pr where pr.package_id=p.id),
      'items',coalesce((
        select jsonb_agg(jsonb_build_object(
          'order_item_id',pi.order_item_id,'product_id',pi.product_id,
          'product_title',pi.product_title_snapshot,'quantity',pi.quantity_snapshot,
          'unit_price',pi.unit_price_snapshot
        ) order by pi.order_item_id)
        from own_business.order_shipment_package_items pi where pi.package_id=p.id
      ),'[]'::jsonb),
      'attempts',coalesce((
        select jsonb_agg(jsonb_build_object(
          'attempt_id',a.id,'attempt_number',a.attempt_number,'outcome',a.outcome,
          'recipient_name',a.recipient_name,'evidence_reference',a.evidence_reference,
          'note',a.note,'reason',a.reason,'attempted_at',a.attempted_at
        ) order by a.attempted_at desc,a.attempt_number desc)
        from own_business.order_shipment_package_attempts a where a.package_id=p.id
      ),'[]'::jsonb)
    ) order by p.package_number)
    from own_business.order_shipment_packages p where p.order_id=p_order_id
  ),'[]'::jsonb),
  'events',coalesce((
    select jsonb_agg(jsonb_build_object(
      'event_type',e.event_type,'reason',e.reason,'created_at',e.created_at
    ) order by e.created_at desc,e.id desc)
    from private.own_order_shipment_package_events e
    join own_business.order_shipments s on s.id=e.shipment_id
    where s.order_id=p_order_id
  ),'[]'::jsonb)
 ) into v_result;
 return v_result;
end $$;

revoke all on function private.admin_record_own_package_rto_reattempt_attempt(
 uuid,text,uuid,bigint,text,text,text,text,text,text
) from public,anon,authenticated;
grant execute on function private.admin_record_own_package_rto_reattempt_attempt(
 uuid,text,uuid,bigint,text,text,text,text,text,text
) to authenticated;
revoke all on function private.admin_list_own_order_shipment_packages(text)
from public,anon,authenticated;
grant execute on function private.admin_list_own_order_shipment_packages(text)
to authenticated;

comment on function private.admin_record_own_package_rto_reattempt_attempt(
 uuid,text,uuid,bigint,text,text,text,text,text,text
) is
'Records an immutable package reattempt delivery outcome and reconciles the latest reattempt status into the canonical Own shipment/order package aggregate without repeating stock, payment, refund or collection postings.';
