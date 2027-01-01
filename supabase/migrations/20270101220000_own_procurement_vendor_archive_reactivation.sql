-- Own Business vendor archive/reactivation lifecycle.
-- Historical procurement references remain attached to the same vendor row.
create or replace function private.admin_transition_own_procurement_vendor(
  p_vendor_id uuid, p_target_status text, p_reason text
) returns uuid
language plpgsql security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare v_vendor own_business.procurement_vendors%rowtype; v_action text;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;
  if p_target_status not in ('active','archived') then
    raise exception 'Unsupported vendor lifecycle target' using errcode='22023';
  end if;
  if nullif(btrim(p_reason),'') is null or length(p_reason)>1000 then
    raise exception 'A vendor lifecycle reason is required' using errcode='22023';
  end if;
  select * into v_vendor from own_business.procurement_vendors where id=p_vendor_id for update;
  if not found then raise exception 'Procurement vendor not found' using errcode='P0002'; end if;
  if v_vendor.status=p_target_status then
    raise exception 'Vendor already has the requested lifecycle status' using errcode='55000';
  end if;
  if p_target_status='active' and v_vendor.status<>'archived' then
    raise exception 'Only archived vendors can be reactivated' using errcode='55000';
  end if;
  v_action := case when p_target_status='archived' then 'archived' else 'reactivated' end;
  update own_business.procurement_vendors
    set status=p_target_status, updated_by=auth.uid(), updated_at=now()
    where id=p_vendor_id;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('vendor',p_vendor_id,v_action,auth.uid(),
    jsonb_build_object('previous_status',v_vendor.status,'new_status',p_target_status,
      'reason',btrim(p_reason),'vendor_code',v_vendor.vendor_code));
  return p_vendor_id;
end;
$$;
revoke all on function private.admin_transition_own_procurement_vendor(uuid,text,text)
from public, anon, authenticated;
grant execute on function private.admin_transition_own_procurement_vendor(uuid,text,text) to authenticated;

create or replace function public.admin_transition_own_procurement_vendor(
  p_vendor_id uuid, p_target_status text, p_reason text
) returns uuid language sql security invoker
set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_transition_own_procurement_vendor($1,$2,$3) $$;
revoke all on function public.admin_transition_own_procurement_vendor(uuid,text,text) from public, anon;
grant execute on function public.admin_transition_own_procurement_vendor(uuid,text,text) to authenticated;

-- Archived vendors remain visible for history and explicit reactivation.
create or replace function private.admin_get_own_procurement_vendors()
returns jsonb language plpgsql stable security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;
  return coalesce((
    select jsonb_agg(to_jsonb(v) order by
      case when v.status='active' then 0 when v.status='on_hold' then 1 else 2 end,
      lower(v.legal_name))
    from (select id,vendor_code,legal_name,display_name,contact_name,phone,email,address,
      payment_terms_days,minimum_order_value,lead_time_days,status
      from own_business.procurement_vendors) v
  ),'[]'::jsonb);
end;
$$;
revoke all on function private.admin_get_own_procurement_vendors() from public, anon, authenticated;
grant execute on function private.admin_get_own_procurement_vendors() to authenticated;
