create or replace function private.admin_export_own_customer_data(p_request_id uuid)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_request own_business.customer_privacy_requests%rowtype; v_result jsonb;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  select * into v_request from own_business.customer_privacy_requests
    where id=p_request_id and request_type='access_export' and status='approved' for update;
  if not found then raise exception 'Approved customer access/export request required' using errcode='42501'; end if;
  select private.admin_get_own_customer_profile(v_request.customer_key) into v_result;
  update own_business.customer_privacy_requests set status='completed',completed_at=now() where id=p_request_id;
  return v_result;
end;
$$;
