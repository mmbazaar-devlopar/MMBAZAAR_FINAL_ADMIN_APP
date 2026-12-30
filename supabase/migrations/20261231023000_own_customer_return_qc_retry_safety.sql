-- Make immutable return QC recording safely retryable after uncertain network responses.
create or replace function private.admin_record_own_customer_return_qc(
  p_return_id uuid,
  p_items jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
declare
  v_order_id text;
  v_item record;
  v_return_item own_business.customer_return_items%rowtype;
  v_existing own_business.customer_return_qc%rowtype;
  v_count integer := 0;
  v_existing_count integer := 0;
begin
  if not private.can_manage_orders() then
    raise exception 'Order management permission required' using errcode = '42501';
  end if;
  if p_return_id is null or p_items is null or jsonb_typeof(p_items) <> 'array'
     or jsonb_array_length(p_items) not between 1 and 100 then
    raise exception 'Return QC lines are required' using errcode = '22023';
  end if;
  select order_id into v_order_id
  from own_business.customer_returns
  where id = p_return_id for update;
  if not found then
    raise exception 'Own customer return not found' using errcode = 'P0002';
  end if;
  if exists (
    select 1 from jsonb_array_elements(p_items) item
    where nullif(btrim(item->>'return_item_id'), '') is null
       or coalesce(item->>'accepted_quantity', '') !~ '^[0-9]{1,9}$'
       or coalesce(item->>'rejected_quantity', '') !~ '^[0-9]{1,9}$'
       or coalesce(item->>'condition', '') not in ('good', 'damaged', 'incomplete', 'other')
       or nullif(btrim(coalesce(item->>'reason', '')), '') is null
       or char_length(coalesce(item->>'reason', '')) > 2000
  ) then
    raise exception 'Return QC decision details are invalid' using errcode = '22023';
  end if;
  if (select count(*) from jsonb_array_elements(p_items))
     <> (select count(distinct item->>'return_item_id') from jsonb_array_elements(p_items) item) then
    raise exception 'Duplicate return QC item is not allowed' using errcode = '22023';
  end if;

  -- An exact replay of an already committed immutable QC batch is a no-op.
  select count(*) into v_existing_count
  from jsonb_array_elements(p_items) item
  join own_business.customer_return_qc qc
    on qc.return_item_id = (item->>'return_item_id')::uuid
   and qc.accepted_quantity = (item->>'accepted_quantity')::integer
   and qc.rejected_quantity = (item->>'rejected_quantity')::integer
   and qc.condition = item->>'condition'
   and qc.reason = btrim(item->>'reason')
  join own_business.customer_return_items ri
    on ri.id = qc.return_item_id and ri.return_id = p_return_id;

  if v_existing_count > 0 then
    if v_existing_count <> jsonb_array_length(p_items) then
      raise exception 'Return QC batch partially conflicts with immutable prior decisions'
        using errcode = '23505';
    end if;
    return private.admin_get_own_order_returns(v_order_id);
  end if;

  for v_item in
    select (item->>'return_item_id')::uuid as return_item_id,
           (item->>'accepted_quantity')::integer as accepted_quantity,
           (item->>'rejected_quantity')::integer as rejected_quantity,
           item->>'condition' as condition,
           btrim(item->>'reason') as reason
    from jsonb_array_elements(p_items) item
    order by item->>'return_item_id'
  loop
    select * into v_return_item
    from own_business.customer_return_items ri
    where ri.id = v_item.return_item_id and ri.return_id = p_return_id
    for update;
    if not found then
      raise exception 'QC line does not belong to this return'
        using errcode = 'P0002';
    end if;
    if v_item.accepted_quantity + v_item.rejected_quantity <> v_return_item.returned_quantity
       or (v_item.accepted_quantity > 0 and v_item.condition <> 'good')
       or (v_item.accepted_quantity = 0 and v_item.condition = 'good') then
      raise exception 'Accepted and rejected quantities must equal returned quantity and match condition'
        using errcode = '22023';
    end if;
    insert into own_business.customer_return_qc(
      return_item_id, accepted_quantity, rejected_quantity,
      condition, reason, qc_by
    ) values (
      v_return_item.id, v_item.accepted_quantity, v_item.rejected_quantity,
      v_item.condition, v_item.reason, auth.uid()
    );
    v_count := v_count + 1;
  end loop;

  insert into own_business.customer_return_events(
    order_id, return_id, event_type, actor_id, reason, payload
  ) values (
    v_order_id, p_return_id, 'return_qc_recorded', auth.uid(),
    'Customer return line QC recorded',
    jsonb_build_object('qc_line_count', v_count)
  );
  return private.admin_get_own_order_returns(v_order_id);
end;
$$;

revoke all on function private.admin_record_own_customer_return_qc(uuid,jsonb)
from public, anon, authenticated;
grant execute on function private.admin_record_own_customer_return_qc(uuid,jsonb)
to authenticated;
