-- Bounded Own courier reattempt audit read models.
-- Immutable attempts/events remain fully stored; these RPCs return deterministic recent windows with explicit truncation metadata.

create or replace function private.admin_list_own_package_rto_reattempts(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_rows jsonb;
 v_total integer;
 v_limit constant integer:=50;
 v_attempt_limit constant integer:=20;
 v_tracking_limit constant integer:=30;
begin
 if not private.can_manage_orders() then
   raise exception 'Order management permission required' using errcode='42501';
 end if;
 if nullif(btrim(coalesce(p_order_id,'')),'') is null or
   not exists(select 1 from own_business.orders where id=p_order_id) then
   raise exception 'Own order not found' using errcode='P0002';
 end if;

 select count(*)::integer into v_total
 from own_business.order_shipment_package_reattempts r
 where r.order_id=p_order_id;

 select coalesce(jsonb_agg(page.row_json order by page.created_at desc,page.reattempt_id desc),'[]'::jsonb)
 into v_rows
 from (
   select r.id as reattempt_id,r.created_at,
     jsonb_build_object(
       'reattempt_id',r.id,'package_id',r.package_id,'shipment_id',r.shipment_id,
       'manifest_id',r.manifest_id,'manifest_code',m.manifest_code,
       'reattempt_number',r.reattempt_number,'tracking_reference',r.tracking_reference,
       'status',r.status,'version',r.version,'reason',r.reason,'created_at',r.created_at,
       'pickup_confirmed_at',r.pickup_confirmed_at,
       'pickup_confirmation_reference',r.pickup_confirmation_reference,
       'dispatched_at',r.dispatched_at,'dispatch_reference',r.dispatch_reference,
       'delivered_at',r.delivered_at,'delivery_proof_reference',r.delivery_proof_reference,
       'received_by',r.received_by,'returned_at',r.returned_at,
       'package_contents_snapshot',r.package_contents_snapshot,
       'attempts',coalesce((
         select jsonb_agg(jsonb_build_object(
           'attempt_id',a.id,'attempt_number',a.attempt_number,'outcome',a.outcome,
           'recipient_name',a.recipient_name,'receiver_phone',a.receiver_phone,
           'evidence_reference',a.evidence_reference,'note',a.note,'reason',a.reason,
           'attempted_at',a.attempted_at
         ) order by a.attempted_at desc,a.attempt_number desc,a.id desc)
         from (
           select a.* from own_business.order_shipment_package_reattempt_attempts a
           where a.reattempt_id=r.id
           order by a.attempted_at desc,a.attempt_number desc,a.id desc
           limit v_attempt_limit
         ) a
       ),'[]'::jsonb),
       'attempt_total_count',(select count(*)::integer
         from own_business.order_shipment_package_reattempt_attempts a where a.reattempt_id=r.id),
       'attempt_history_truncated',(select count(*)>v_attempt_limit
         from own_business.order_shipment_package_reattempt_attempts a where a.reattempt_id=r.id),
       'tracking_events',coalesce((
         select jsonb_agg(jsonb_build_object(
           'event_id',t.id,'source',t.source,'provider_event_id',t.provider_event_id,
           'event_type',t.event_type,'event_location',t.event_location,'description',t.description,
           'occurred_at',t.occurred_at,'recorded_at',t.recorded_at
         ) order by t.occurred_at desc,t.id desc)
         from (
           select t.* from own_business.order_shipment_tracking_events t
           where t.package_reattempt_id=r.id
           order by t.occurred_at desc,t.id desc
           limit v_tracking_limit
         ) t
       ),'[]'::jsonb),
       'tracking_event_total_count',(select count(*)::integer
         from own_business.order_shipment_tracking_events t where t.package_reattempt_id=r.id),
       'tracking_history_truncated',(select count(*)>v_tracking_limit
         from own_business.order_shipment_tracking_events t where t.package_reattempt_id=r.id)
     ) as row_json
   from own_business.order_shipment_package_reattempts r
   join own_business.courier_manifests m on m.id=r.manifest_id
   where r.order_id=p_order_id
   order by r.created_at desc,r.id desc
   limit v_limit
 ) page;

 return jsonb_build_object(
   'reattempts',v_rows,'total_count',v_total,'page_limit',v_limit,
   'has_more',v_total>v_limit
 );
end $$;

create or replace function private.admin_list_own_package_rto_reattempt_manifests()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
 v_rows jsonb;
 v_total integer;
 v_limit constant integer:=40;
 v_package_limit constant integer:=50;
begin
 if not private.can_manage_orders() then
   raise exception 'Order management permission required' using errcode='42501';
 end if;

 select count(*)::integer into v_total
 from own_business.courier_manifests m
 where exists(
   select 1 from own_business.courier_manifest_package_reattempts mi
   where mi.manifest_id=m.id
 );

 select coalesce(jsonb_agg(page.row_json order by page.created_at desc,page.manifest_id desc),'[]'::jsonb)
 into v_rows
 from (
   select m.id as manifest_id,m.created_at,
     jsonb_build_object(
       'manifest_id',m.id,'manifest_code',m.manifest_code,'courier_id',m.courier_id,
       'courier_snapshot',m.courier_snapshot,'route_code',m.route_code,
       'pickup_scheduled_at',m.pickup_scheduled_at,'status',m.status,'notes',m.notes,
       'version',m.version,'created_at',m.created_at,'pickup_confirmed_at',m.pickup_confirmed_at,
       'pickup_confirmation_reference',m.pickup_confirmation_reference,
       'package_reattempts',coalesce((
         select jsonb_agg(jsonb_build_object(
           'reattempt_id',items.reattempt_id,'package_id',items.package_id,
           'shipment_id',items.shipment_id,'order_id',items.order_id,
           'package_number',items.package_number,'reattempt_number',items.reattempt_number,
           'tracking_reference',items.tracking_reference,'status',items.status,
           'package_contents_snapshot',items.package_contents_snapshot,
           'destination_snapshot',items.destination_snapshot
         ) order by items.order_id,items.package_number,items.reattempt_number,items.reattempt_id)
         from (
           select r.id as reattempt_id,r.package_id,r.shipment_id,r.order_id,
             mi.package_number,r.reattempt_number,r.tracking_reference,r.status,
             mi.package_contents_snapshot,mi.destination_snapshot
           from own_business.courier_manifest_package_reattempts mi
           join own_business.order_shipment_package_reattempts r on r.id=mi.reattempt_id
           where mi.manifest_id=m.id
           order by r.order_id,mi.package_number,r.reattempt_number,r.id
           limit v_package_limit
         ) items
       ),'[]'::jsonb),
       'package_reattempt_total_count',(
         select count(*)::integer from own_business.courier_manifest_package_reattempts mi
         where mi.manifest_id=m.id
       ),
       'history_truncated',(
         select count(*)>v_package_limit from own_business.courier_manifest_package_reattempts mi
         where mi.manifest_id=m.id
       )
     ) as row_json
   from own_business.courier_manifests m
   where exists(
     select 1 from own_business.courier_manifest_package_reattempts mi
     where mi.manifest_id=m.id
   )
   order by m.created_at desc,m.id desc
   limit v_limit
 ) page;

 return jsonb_build_object(
   'manifests',v_rows,'total_count',v_total,'page_limit',v_limit,
   'has_more',v_total>v_limit
 );
end $$;

revoke all on function private.admin_list_own_package_rto_reattempts(text) from public,anon,authenticated;
grant execute on function private.admin_list_own_package_rto_reattempts(text) to authenticated;
revoke all on function public.admin_list_own_package_rto_reattempts(text) from public,anon;
grant execute on function public.admin_list_own_package_rto_reattempts(text) to authenticated;

revoke all on function private.admin_list_own_package_rto_reattempt_manifests() from public,anon,authenticated;
grant execute on function private.admin_list_own_package_rto_reattempt_manifests() to authenticated;
revoke all on function public.admin_list_own_package_rto_reattempt_manifests() from public,anon;
grant execute on function public.admin_list_own_package_rto_reattempt_manifests() to authenticated;

comment on function private.admin_list_own_package_rto_reattempts(text) is
'Returns the newest 50 Own package reattempts for one order, with bounded 20-attempt and 30-tracking-event histories per reattempt and explicit truncation metadata.';
comment on function private.admin_list_own_package_rto_reattempt_manifests() is
'Returns the newest 40 Own reattempt manifests, up to 50 package reattempts per manifest, and explicit truncation metadata. Immutable audit records are not deleted.';
