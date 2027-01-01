-- Read-only Own courier scorecard based only on recorded shipment and finance evidence.
create or replace function private.admin_get_own_courier_performance()
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb; v_finance boolean:=private.can_manage_finance();
begin
 if not private.can_manage_orders() then
   raise exception 'Own courier performance access requires order management permission' using errcode='42501';
 end if;
 select coalesce(jsonb_agg(jsonb_build_object(
   'courier',private.own_courier_snapshot(c),
   'shipment_count',coalesce(sm.shipment_count,0),
   'dispatched_count',coalesce(sm.dispatched_count,0),
   'delivered_count',coalesce(sm.delivered_count,0),
   'return_to_origin_count',coalesce(sm.rto_count,0),
   'terminal_count',coalesce(sm.terminal_count,0),
   'delivery_success_rate',sm.delivery_success_rate,
   'average_delivery_hours',sm.average_delivery_hours,
   'total_attempt_count',coalesce(am.total_attempt_count,0),
   'failed_attempt_count',coalesce(am.failed_attempt_count,0),
   'tracking_event_count',coalesce(tm.tracking_event_count,0),
   'sla_evaluable_count',coalesce(sm.sla_evaluable_count,0),
   'sla_on_time_count',coalesce(sm.sla_on_time_count,0),
   'sla_on_time_rate',sm.sla_on_time_rate,
   'missing_sla_snapshot_count',coalesce(sm.missing_sla_snapshot_count,0),
   'missing_delivery_timestamp_count',coalesce(sm.missing_delivery_timestamp_count,0),
   'claim_count',coalesce(cm.claim_count,0),
   'approved_claim_amount',case when v_finance then coalesce(cm.approved_claim_amount,0) else null end,
   'recovered_claim_amount',case when v_finance then coalesce(cm.recovered_claim_amount,0) else null end,
   'cod_settlement_count',case when v_finance then coalesce(fm.cod_settlement_count,0) else null end,
   'cod_fee_variance',case when v_finance then coalesce(fm.cod_fee_variance,0) else null end,
   'cod_remittance_variance',case when v_finance then coalesce(fm.cod_remittance_variance,0) else null end,
   'coverage',coalesce((select jsonb_agg(jsonb_build_object(
     'coverage_id',sc.id,'district',sc.district,'area',sc.area,'postal_code',sc.postal_code,
     'status',sc.status,'delivery_fee',sc.delivery_fee,'remote_area_surcharge',sc.remote_area_surcharge,
     'cod_fixed_fee',sc.cod_fixed_fee,'cod_percentage',sc.cod_percentage,
     'minimum_sla_days',sc.minimum_sla_days,'maximum_sla_days',sc.maximum_sla_days,
     'shipment_count',(select count(*) from own_business.order_shipments s where s.courier_coverage_id=sc.id)
   ) order by lower(sc.district),lower(sc.area),sc.id)
   from own_business.courier_service_coverage sc where sc.courier_id=c.id),'[]'::jsonb)
 ) order by lower(c.name),c.id),'[]'::jsonb)
 into v_rows
 from own_business.couriers c
 left join lateral (
   select count(*)::integer shipment_count,
     count(*) filter(where s.status='dispatched')::integer dispatched_count,
     count(*) filter(where s.status='delivered')::integer delivered_count,
     count(*) filter(where s.status='returned_to_origin')::integer rto_count,
     count(*) filter(where s.status in ('delivered','returned_to_origin'))::integer terminal_count,
     case when count(*) filter(where s.status in ('delivered','returned_to_origin'))=0 then null
       else round(100.0*count(*) filter(where s.status='delivered')/
         nullif(count(*) filter(where s.status in ('delivered','returned_to_origin')),0),2) end delivery_success_rate,
     round(avg(extract(epoch from (s.delivered_at-s.dispatched_at))/3600.0)
       filter(where s.status='delivered' and s.dispatched_at is not null and s.delivered_at is not null),2) average_delivery_hours,
     count(*) filter(where s.status='delivered' and s.dispatched_at is not null and s.delivered_at is not null
       and coalesce(s.courier_coverage_snapshot->>'maximum_sla_days','') ~ '^[0-9]+$')::integer sla_evaluable_count,
     count(*) filter(where s.status='delivered' and s.dispatched_at is not null and s.delivered_at is not null
       and coalesce(s.courier_coverage_snapshot->>'maximum_sla_days','') ~ '^[0-9]+$'
       and s.delivered_at<=s.dispatched_at+((s.courier_coverage_snapshot->>'maximum_sla_days')::integer*interval '1 day'))::integer sla_on_time_count,
     case when count(*) filter(where s.status='delivered' and s.dispatched_at is not null and s.delivered_at is not null
       and coalesce(s.courier_coverage_snapshot->>'maximum_sla_days','') ~ '^[0-9]+$')=0 then null
       else round(100.0*count(*) filter(where s.status='delivered' and s.dispatched_at is not null and s.delivered_at is not null
       and coalesce(s.courier_coverage_snapshot->>'maximum_sla_days','') ~ '^[0-9]+$'
       and s.delivered_at<=s.dispatched_at+((s.courier_coverage_snapshot->>'maximum_sla_days')::integer*interval '1 day'))/
       nullif(count(*) filter(where s.status='delivered' and s.dispatched_at is not null and s.delivered_at is not null
       and coalesce(s.courier_coverage_snapshot->>'maximum_sla_days','') ~ '^[0-9]+$'),0),2) end sla_on_time_rate,
     count(*) filter(where s.status='delivered' and coalesce(s.courier_coverage_snapshot->>'maximum_sla_days','') !~ '^[0-9]+$')::integer missing_sla_snapshot_count,
     count(*) filter(where s.status='delivered' and (s.dispatched_at is null or s.delivered_at is null))::integer missing_delivery_timestamp_count
   from own_business.order_shipments s where s.courier_id=c.id
 ) sm on true
 left join lateral (
   select count(*)::integer total_attempt_count,
     count(*) filter(where a.outcome<>'delivered')::integer failed_attempt_count
   from own_business.order_delivery_attempts a
   join own_business.order_shipments s on s.id=a.shipment_id
   where s.courier_id=c.id
 ) am on true
 left join lateral (
   select count(*)::integer tracking_event_count
   from own_business.order_shipment_tracking_events t where t.courier_id=c.id
 ) tm on true
 left join lateral (
   select count(*)::integer claim_count,
     sum(coalesce(cl.approved_amount,0))::numeric(14,2) approved_claim_amount,
     sum(cl.recovered_amount)::numeric(14,2) recovered_claim_amount
   from own_business.courier_claims cl where cl.courier_id=c.id
 ) cm on true
 left join lateral (
   select count(*)::integer cod_settlement_count,
     sum(coalesce(cs.fee_variance,0))::numeric(14,2) cod_fee_variance,
     sum(cs.variance)::numeric(14,2) cod_remittance_variance
   from own_business.customer_collection_settlements cs
   where cs.courier_id=c.id and cs.settlement_type='cod_courier'
 ) fm on true;
 return jsonb_build_object(
   'generated_at',now(),
   'period','all_time',
   'finance_metrics_available',v_finance,
   'couriers',v_rows,
   'courier_count',jsonb_array_length(v_rows),
   'definitions',jsonb_build_object(
     'delivery_success_rate','Delivered / (Delivered + Return to Origin) × 100; null without terminal shipments.',
     'sla_on_time_rate','Delivered shipments within saved maximum SLA / SLA-evaluable delivered shipments × 100.',
     'average_delivery_hours','Average dispatched_at to delivered_at duration for delivered shipments with both timestamps.',
     'cod_fee_variance','Actual courier fee minus contractual fee calculated at settlement from shipment coverage snapshots.',
     'cod_remittance_variance','Actual received amount minus expected net remittance.'
   )
 );
end $$;

revoke all on function private.admin_get_own_courier_performance() from public,anon,authenticated;
grant execute on function private.admin_get_own_courier_performance() to authenticated;

create or replace function public.admin_get_own_courier_performance()
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_courier_performance() $$;
revoke all on function public.admin_get_own_courier_performance() from public,anon;
grant execute on function public.admin_get_own_courier_performance() to authenticated;

comment on function public.admin_get_own_courier_performance() is
'Read-only all-time Own courier scorecard. Finance amounts are returned only when the caller also has finance permission; missing SLA evidence is counted, never guessed.';
