-- Own Business RFQ creation must revalidate vendor lifecycle under row locks.
-- The lock serializes RFQ invitation against concurrent archive/reactivation transitions.
create or replace function private.admin_create_own_purchase_rfq(
  p_requisition_id uuid,
  p_vendor_ids uuid[],
  p_response_due_at date default null,
  p_notes text default ''
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_id uuid:=gen_random_uuid();
  v_no text:='RFQ-'||to_char(clock_timestamp() at time zone 'UTC','YYYYMMDD')||'-'||upper(substr(replace(gen_random_uuid()::text,'-',''),1,8));
  v_req own_business.purchase_requisitions%rowtype;
  v_vendor uuid;
  v_vendor_status text;
begin
  if not private.can_manage_products() then
    raise exception 'Product management permission required' using errcode='42501';
  end if;

  select * into v_req
  from own_business.purchase_requisitions
  where id=p_requisition_id and status='approved'
  for update;
  if not found then
    raise exception 'Only approved requisitions can create an RFQ' using errcode='55000';
  end if;

  if coalesce(array_length(p_vendor_ids,1),0)<1 or array_length(p_vendor_ids,1)>30 then
    raise exception 'Select between 1 and 30 vendors' using errcode='22023';
  end if;
  if exists(select 1 from unnest(p_vendor_ids) selected(id) where id is null) then
    raise exception 'Vendor selection contains an empty identifier' using errcode='22023';
  end if;
  if exists(select 1 from unnest(p_vendor_ids) selected(id) group by id having count(*)>1) then
    raise exception 'Duplicate vendor invitation' using errcode='23505';
  end if;

  -- Deterministic lock order prevents two overlapping RFQs from deadlocking.
  -- Archive/reactivation takes the same vendor row lock, so status cannot change
  -- between this eligibility decision and insertion of the invitation.
  for v_vendor in
    select selected.id
    from unnest(p_vendor_ids) selected(id)
    order by selected.id
  loop
    select status into v_vendor_status
    from own_business.procurement_vendors
    where id=v_vendor
    for update;
    if not found then
      raise exception 'Procurement vendor % not found', v_vendor using errcode='P0002';
    end if;
    if v_vendor_status <> 'active' then
      raise exception 'Vendor % is not eligible for new sourcing (current status: %)', v_vendor, v_vendor_status
        using errcode='55000';
    end if;
  end loop;

  insert into own_business.purchase_rfqs(
    id,rfq_no,requisition_id,response_due_at,notes,created_by
  ) values (
    v_id,v_no,p_requisition_id,p_response_due_at,left(coalesce(p_notes,''),2000),auth.uid()
  );

  insert into own_business.purchase_rfq_vendors(rfq_id,vendor_id)
  select v_id,selected.id from unnest(p_vendor_ids) selected(id);

  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values(
    'rfq',v_id,'created',auth.uid(),
    jsonb_build_object('requisition_id',p_requisition_id,'vendor_count',array_length(p_vendor_ids,1))
  );
  return v_id;
end;
$$;

revoke all on function private.admin_create_own_purchase_rfq(uuid,uuid[],date,text)
from public,anon,authenticated;
grant execute on function private.admin_create_own_purchase_rfq(uuid,uuid[],date,text)
to authenticated;
