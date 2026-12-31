-- Privacy-safe Own Reports aggregate for support SLA and customer feedback.
-- Raw customer keys, ticket text and feedback comments are never returned to the reporting client.
create or replace function private.admin_get_own_reports_customer_experience(
  p_from_date date,p_to_date date
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_start timestamptz;
  v_end timestamptz;
  v_support_count integer:=0;
  v_open_count integer:=0;
  v_resolved_count integer:=0;
  v_overdue_count integer:=0;
  v_support_status jsonb:='{}'::jsonb;
  v_feedback_count integer:=0;
  v_approved_count integer:=0;
  v_pending_count integer:=0;
  v_average_rating numeric;
begin
  if not private.can_manage_orders() then
    raise exception 'Own customer support reporting permission required' using errcode='42501';
  end if;
  if p_from_date is null or p_to_date is null or p_from_date>p_to_date or
     p_to_date-p_from_date>366 then
    raise exception 'Own Reports period must be between 1 and 367 days' using errcode='22023';
  end if;
  v_start:=p_from_date::timestamp at time zone 'Asia/Dhaka';
  v_end:=(p_to_date+1)::timestamp at time zone 'Asia/Dhaka';

  select count(*)::integer,
    count(*) filter(where status in ('open','in_progress','waiting_customer'))::integer,
    count(*) filter(where status in ('resolved','closed','rejected'))::integer,
    count(*) filter(where status in ('open','in_progress','waiting_customer')
      and sla_target_at is not null and sla_target_at<now())::integer
  into v_support_count,v_open_count,v_resolved_count,v_overdue_count
  from own_business.support_tickets
  where created_at>=v_start and created_at<v_end;

  select coalesce(jsonb_object_agg(status,total),'{}'::jsonb)
  into v_support_status
  from (
    select status,count(*)::integer as total
    from own_business.support_tickets
    where created_at>=v_start and created_at<v_end
    group by status
  ) grouped_status;

  select count(*)::integer,
    count(*) filter(where status='approved')::integer,
    count(*) filter(where status in ('pending','submitted'))::integer,
    round(avg(rating) filter(where status='approved')::numeric,2)
  into v_feedback_count,v_approved_count,v_pending_count,v_average_rating
  from own_business.customer_feedback
  where created_at>=v_start and created_at<v_end;

  return jsonb_build_object(
    'support_ticket_count',v_support_count,
    'open_support_ticket_count',v_open_count,
    'resolved_support_ticket_count',v_resolved_count,
    'overdue_support_ticket_count',v_overdue_count,
    'support_status_counts',v_support_status,
    'feedback_count',v_feedback_count,
    'approved_feedback_count',v_approved_count,
    'pending_feedback_count',v_pending_count,
    'average_approved_rating',v_average_rating,
    'period_start',p_from_date,
    'period_end',p_to_date,
    'privacy_mode','aggregate_only'
  );
end $$;

revoke all on function private.admin_get_own_reports_customer_experience(date,date)
from public,anon,authenticated;
grant execute on function private.admin_get_own_reports_customer_experience(date,date)
to authenticated;

create or replace function public.admin_get_own_reports_customer_experience(
  p_from_date date,p_to_date date
) returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_reports_customer_experience($1,$2) $$;

revoke all on function public.admin_get_own_reports_customer_experience(date,date)
from public,anon;
grant execute on function public.admin_get_own_reports_customer_experience(date,date)
to authenticated;

comment on function public.admin_get_own_reports_customer_experience(date,date) is
'Returns only Own support SLA and customer feedback aggregates for a bounded local date period; never returns customer identity or free-text content.';
