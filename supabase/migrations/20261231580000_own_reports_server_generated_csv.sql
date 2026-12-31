-- Server-generated Own Reports CSV projection. Hash and exact CSV payload are created and stored together.
create schema if not exists extensions;
create extension if not exists pgcrypto with schema extensions;
alter table private.own_reports_export_events
  add column if not exists csv_content text;

-- Disable the legacy client-hash audit RPC; all new exports must be server-generated.
revoke all on function private.admin_create_own_reports_export_audit(uuid,text,date,date,text,text,integer)
from public,anon,authenticated;
revoke all on function public.admin_create_own_reports_export_audit(uuid,text,date,date,text,text,integer)
from public,anon,authenticated;

create or replace function private.own_reports_csv_cell(p_value text)
returns text language sql immutable
set search_path=pg_catalog,pg_temp
as $$
  select '"' || replace(
    case
      when left(coalesce(p_value,''),1) in ('=','+','-','@',chr(9),chr(13))
        then '''' || coalesce(p_value,'')
      else coalesce(p_value,'')
    end,
    '"','""'
  ) || '"'
$$;
revoke all on function private.own_reports_csv_cell(text) from public,anon,authenticated;

create or replace function private.admin_generate_own_reports_csv_export(
  p_request_id uuid,p_from_date date,p_to_date date,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,extensions,pg_temp
as $$
declare
  v_existing private.own_reports_export_events%rowtype;
  v_fingerprint text;
  v_start timestamptz;
  v_end timestamptz;
  v_order_count integer:=0;
  v_delivered_count integer:=0;
  v_cancelled_count integer:=0;
  v_order_value numeric(14,2):=0;
  v_order_status jsonb:='{}'::jsonb;
  v_refund_status jsonb:='{}'::jsonb;
  v_collection_count integer:=0;
  v_collection_amount numeric(14,2):=0;
  v_expense_count integer:=0;
  v_expense_amount numeric(14,2):=0;
  v_delivery_count integer:=0;
  v_delivery_amount numeric(14,2):=0;
  v_product_count integer:=0;
  v_stock_units bigint:=0;
  v_stock_value numeric(14,2):=0;
  v_purchase_count integer:=0;
  v_purchase_units bigint:=0;
  v_adjustment_count integer:=0;
  v_adjustment_net_units bigint:=0;
  v_average_delivery_hours numeric(12,2);
  v_delivery_samples integer:=0;
  v_customer jsonb;
  v_returns jsonb;
  v_rows jsonb;
  v_csv text;
  v_hash text;
  v_row_count integer:=0;
  v_export_id uuid;
  v_created_at timestamptz;
begin
  if not private.can_manage_orders() or not private.can_manage_products() or not private.can_manage_finance() then
    raise exception 'Own Reports server export permission required' using errcode='42501';
  end if;
  if p_request_id is null or p_from_date is null or p_to_date is null or p_from_date>p_to_date or
     p_to_date-p_from_date>366 or length(btrim(coalesce(p_reason,''))) not between 3 and 500 then
    raise exception 'Own Reports server export request is invalid' using errcode='22023';
  end if;
  v_fingerprint:=md5(concat_ws('|','own_operational_summary',p_from_date::text,p_to_date::text,
    btrim(p_reason),auth.uid()::text));
  perform pg_advisory_xact_lock(hashtextextended(p_request_id::text,0));
  select * into v_existing from private.own_reports_export_events where request_id=p_request_id;
  if found then
    if v_existing.request_fingerprint<>v_fingerprint then
      raise exception 'Own Reports export request ID reused' using errcode='23505';
    end if;
    if v_existing.csv_content is null then
      raise exception 'Legacy export audit has no server-generated CSV payload' using errcode='22023';
    end if;
    return jsonb_build_object(
      'export_id',v_existing.id,'created_at',v_existing.created_at,
      'content_sha256',v_existing.content_sha256,'csv_row_count',v_existing.csv_row_count,
      'csv_content',v_existing.csv_content,'idempotent_replay',true
    );
  end if;

  v_start:=p_from_date::timestamp at time zone 'Asia/Dhaka';
  v_end:=(p_to_date+1)::timestamp at time zone 'Asia/Dhaka';

  select count(*)::integer,
    count(*) filter(where lower(status)='delivered')::integer,
    count(*) filter(where lower(status) in ('cancelled','canceled'))::integer,
    coalesce(sum(total_amount),0)::numeric(14,2)
  into v_order_count,v_delivered_count,v_cancelled_count,v_order_value
  from own_business.orders
  where created_at>=v_start and created_at<v_end;

  select coalesce(jsonb_object_agg(status,total),'{}'::jsonb)
  into v_order_status
  from (
    select lower(status) status,count(*)::integer total
    from own_business.orders
    where created_at>=v_start and created_at<v_end
    group by lower(status)
  ) order_statuses;

  select coalesce(jsonb_object_agg(refund_status,total),'{}'::jsonb)
  into v_refund_status
  from (
    select lower(refund_status) refund_status,count(*)::integer total
    from own_business.orders
    where created_at>=v_start and created_at<v_end
      and nullif(btrim(coalesce(refund_status,'')),'') is not null
    group by lower(refund_status)
  ) refund_statuses;

  select count(*)::integer,coalesce(sum(amount),0)::numeric(14,2)
  into v_collection_count,v_collection_amount
  from own_business.customer_collections
  where created_at>=v_start and created_at<v_end;

  select count(*)::integer,coalesce(sum(amount),0)::numeric(14,2)
  into v_expense_count,v_expense_amount
  from own_business.expenses
  where created_at>=v_start and created_at<v_end;

  select count(*)::integer,coalesce(sum(amount),0)::numeric(14,2)
  into v_delivery_count,v_delivery_amount
  from own_business.delivery_expenses
  where incurred_at>=v_start and incurred_at<v_end;

  select count(*)::integer,coalesce(sum(stock),0)::bigint,
    coalesce(sum(coalesce(stock,0)*coalesce(purchase_price,0)),0)::numeric(14,2)
  into v_product_count,v_stock_units,v_stock_value
  from own_business.products;

  select count(*)::integer,coalesce(sum(quantity),0)::bigint
  into v_purchase_count,v_purchase_units
  from own_business.inventory_purchases
  where created_at>=v_start and created_at<v_end;

  select count(*)::integer,coalesce(sum(quantity_delta),0)::bigint
  into v_adjustment_count,v_adjustment_net_units
  from own_business.inventory_adjustments
  where created_at>=v_start and created_at<v_end;

  select count(*)::integer,
    round(avg(extract(epoch from (delivered.delivered_at-o.created_at))/3600)::numeric,2)
  into v_delivery_samples,v_average_delivery_hours
  from own_business.orders o
  cross join lateral (
    select max((event->>'at')::timestamptz) delivered_at
    from jsonb_array_elements(
      case when jsonb_typeof(o.status_history)='array' then o.status_history else '[]'::jsonb end
    ) event
    where lower(event->>'status')='delivered'
  ) delivered
  where o.created_at>=v_start and o.created_at<v_end
    and delivered.delivered_at is not null and delivered.delivered_at>=o.created_at;

  v_customer:=private.admin_get_own_reports_customer_experience(p_from_date,p_to_date);
  v_returns:=private.admin_get_own_reports_return_refund_summary(p_from_date,p_to_date);

  with report_rows(sort_order,metric,value,unit,caveat) as (
    values
      (1,'orders',v_order_count::text,'count','Own order created_at in selected period'),
      (2,'delivered_orders',v_delivered_count::text,'count','Stored order status is delivered'),
      (3,'cancelled_orders',v_cancelled_count::text,'count','Stored order status is cancelled'),
      (4,'stored_order_value',v_order_value::text,'BDT','Stored order snapshot; not recognized revenue'),
      (5,'actual_collections',v_collection_count::text,'count','Actual customer collection ledger rows'),
      (6,'actual_collected_amount',v_collection_amount::text,'BDT','Actual customer collection ledger amount'),
      (7,'business_expense_records',v_expense_count::text,'count','Own business expense ledger rows'),
      (8,'business_expense_amount',v_expense_amount::text,'BDT','Own business expense ledger amount'),
      (9,'delivery_cost_records',v_delivery_count::text,'count','Actual delivery expense ledger rows'),
      (10,'actual_delivery_cost',v_delivery_amount::text,'BDT','Actual incurred delivery expense amount'),
      (11,'inventory_products',v_product_count::text,'count','Current Own inventory snapshot'),
      (12,'current_stock_units',v_stock_units::text,'units','Current Own inventory snapshot'),
      (13,'current_stock_value',v_stock_value::text,'BDT','Current inventory snapshot; not profit'),
      (14,'inventory_purchase_records',v_purchase_count::text,'count','Own inventory purchase ledger rows in period'),
      (15,'inventory_purchase_units',v_purchase_units::text,'units','Own inventory purchase ledger'),
      (16,'inventory_adjustment_records',v_adjustment_count::text,'count','Own inventory adjustment ledger rows in period'),
      (17,'inventory_adjustment_net_units',v_adjustment_net_units::text,'units','Signed quantity delta from adjustment ledger'),
      (18,'support_tickets',coalesce(v_customer->>'support_ticket_count','0'),'count','Server aggregate only; no customer PII'),
      (19,'open_support_tickets',coalesce(v_customer->>'open_support_ticket_count','0'),'count','Server aggregate only; no customer PII'),
      (20,'resolved_support_tickets',coalesce(v_customer->>'resolved_support_ticket_count','0'),'count','Server aggregate only; no customer PII'),
      (21,'overdue_support_tickets',coalesce(v_customer->>'overdue_support_ticket_count','0'),'count','Stored SLA target and current status'),
      (22,'feedback_records',coalesce(v_customer->>'feedback_count','0'),'count','Server aggregate only; no customer PII or free text'),
      (23,'approved_feedback',coalesce(v_customer->>'approved_feedback_count','0'),'count','Server aggregate only'),
      (24,'pending_feedback',coalesce(v_customer->>'pending_feedback_count','0'),'count','Server aggregate only'),
      (25,'average_approved_rating',coalesce(v_customer->>'average_approved_rating',''),'rating_0_to_5','Approved feedback only'),
      (26,'return_receipts',coalesce(v_returns->>'return_count','0'),'count','Return intake created_at in selected period'),
      (27,'return_line_items',coalesce(v_returns->>'return_item_count','0'),'count','Return items for intake in selected period'),
      (28,'returned_units',coalesce(v_returns->>'returned_units','0'),'units','Return items for intake in selected period'),
      (29,'pending_qc_units',coalesce(v_returns->>'pending_qc_units_for_period_returns','0'),'units','Current pending QC for period return intake'),
      (30,'qc_reviewed_items',coalesce(v_returns->>'qc_item_count','0'),'count','QC event timestamp in selected period'),
      (31,'qc_accepted_units',coalesce(v_returns->>'accepted_qc_units','0'),'units','QC event timestamp in selected period'),
      (32,'qc_rejected_units',coalesce(v_returns->>'rejected_qc_units','0'),'units','QC event timestamp in selected period'),
      (33,'actual_refund_records',coalesce(v_returns->>'refund_count','0'),'count','Actual refund processed_at in selected period'),
      (34,'actual_refund_amount',coalesce(v_returns->>'actual_refund_amount','0'),'BDT','Actual recorded refund ledger; no inferred refund'),
      (35,'customer_return_restock_receipts',coalesce(v_returns->>'customer_return_restock_receipt_count','0'),'count','Return stock recovery receipt created_at in selected period'),
      (36,'customer_return_restocked_units',coalesce(v_returns->>'customer_return_restocked_units','0'),'units','Accepted return recovery items only'),
      (37,'average_delivery_lead_time_hours',coalesce(v_average_delivery_hours::text,''),'hours','Only orders with stored delivered status event'),
      (38,'delivery_lead_time_sample_count',v_delivery_samples::text,'count','Orders with a valid created-to-delivered interval'),
      (39,'orders_with_refund_status',(
        select count(*)::text from own_business.orders
        where created_at>=v_start and created_at<v_end
          and nullif(btrim(coalesce(refund_status,'')),'') is not null
      ),'count','Order-level refund flag; not physical return count'),
      (40,'accounting_boundary','No profit, recognized revenue or cash balance is calculated.','note','Accounting definitions are not inferred'),
      (41,'privacy_boundary','Support and feedback are server-aggregated; no customer PII or free text is exported.','note','PII-free projection'),
      (42,'export_projection_scope','Server-generated core ledger projection; stock movement inactivity proxy is excluded.','note','The on-screen activity proxy is not part of this server CSV.')
    union all
    select 100+row_number() over(order by key)::integer,
      'order_status_'||key,value,'count','Own order status aggregate'
    from jsonb_each_text(v_order_status)
    union all
    select 200+row_number() over(order by key)::integer,
      'refund_status_'||key,value,'count','Own order refund status aggregate'
    from jsonb_each_text(v_refund_status)
    union all
    select 300+row_number() over(order by key)::integer,
      'support_status_'||key,value,'count','Server aggregate only; no customer PII'
    from jsonb_each_text(coalesce(v_customer->'support_status_counts','{}'::jsonb))
  )
  select
    '"metric","value","unit","period_start","period_end","source_or_caveat"' || E'\n' ||
    coalesce(string_agg(
      private.own_reports_csv_cell(metric)||','||
      private.own_reports_csv_cell(value)||','||
      private.own_reports_csv_cell(unit)||','||
      private.own_reports_csv_cell(p_from_date::text)||','||
      private.own_reports_csv_cell(p_to_date::text)||','||
      private.own_reports_csv_cell(caveat),
      E'\n' order by sort_order
    ),''),
    (count(*)+1)::integer
  into v_csv,v_row_count
  from report_rows;

  v_hash:=encode(digest(convert_to(v_csv,'UTF8'),'sha256'),'hex');
  insert into private.own_reports_export_events(
    request_id,request_fingerprint,report_type,from_date,to_date,reason,
    content_sha256,csv_row_count,csv_content,actor_id
  ) values(
    p_request_id,v_fingerprint,'own_operational_summary',p_from_date,p_to_date,
    btrim(p_reason),v_hash,v_row_count,v_csv,auth.uid()
  ) returning id,created_at into v_export_id,v_created_at;

  return jsonb_build_object(
    'export_id',v_export_id,'created_at',v_created_at,
    'content_sha256',v_hash,'csv_row_count',v_row_count,
    'csv_content',v_csv,'idempotent_replay',false
  );
end $$;

revoke all on function private.admin_generate_own_reports_csv_export(uuid,date,date,text)
from public,anon,authenticated;
grant execute on function private.admin_generate_own_reports_csv_export(uuid,date,date,text)
to authenticated;

create or replace function public.admin_generate_own_reports_csv_export(
  p_request_id uuid,p_from_date date,p_to_date date,p_reason text
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_generate_own_reports_csv_export($1,$2,$3,$4) $$;

revoke all on function public.admin_generate_own_reports_csv_export(uuid,date,date,text)
from public,anon;
grant execute on function public.admin_generate_own_reports_csv_export(uuid,date,date,text)
to authenticated;

comment on function public.admin_generate_own_reports_csv_export(uuid,date,date,text) is
'Builds an aggregate-only Own Business CSV on the server, hashes the exact content and stores the payload with immutable export audit metadata.';
