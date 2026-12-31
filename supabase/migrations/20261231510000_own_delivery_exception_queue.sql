-- Read-only Own delivery exception queue for failed attempts and return-to-origin.
create or replace function private.admin_list_own_delivery_exceptions(
 p_query text default '',p_outcome text default 'all',p_offset integer default 0,p_limit integer default 50
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_query text:=lower(btrim(coalesce(p_query,'')));v_total integer;v_rows jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if length(v_query)>120 or p_offset<0 or p_limit<1 or p_limit>100
   or p_outcome not in ('all','failed','recipient_unavailable','address_issue','refused','return_to_origin') then
   raise exception 'Invalid delivery exception queue filter' using errcode='22023';
 end if;
 with latest_attempt as (
   select distinct on(a.shipment_id) a.shipment_id,a.outcome,a.attempted_at,
     a.evidence_attachment_id,a.note,a.attempt_number
   from own_business.order_delivery_attempts a
   order by a.shipment_id,a.attempted_at desc,a.attempt_number desc
 ), filtered as (
   select s.id shipment_id,s.order_id,s.carrier,s.tracking_reference,s.status shipment_status,
     la.outcome,la.attempted_at,la.evidence_attachment_id,la.note,
     coalesce(la.attempt_number,0) attempt_count
   from own_business.order_shipments s
   left join latest_attempt la on la.shipment_id=s.id
   where ((la.outcome is not null and la.outcome<>'delivered') or s.status='return_to_origin')
     and (p_outcome='all' or coalesce(la.outcome,s.status)=p_outcome)
     and (
       v_query='' or strpos(lower(coalesce(s.order_id,'')),v_query)>0
       or strpos(lower(coalesce(s.carrier,'')),v_query)>0
       or strpos(lower(coalesce(s.tracking_reference,'')),v_query)>0
       or strpos(lower(coalesce(s.status,'')),v_query)>0
       or strpos(lower(coalesce(la.note,'')),v_query)>0
     )
 )
 select count(*)::integer into v_total from filtered;
 select coalesce(jsonb_agg(jsonb_build_object(
   'shipment_id',q.shipment_id,'order_id',q.order_id,'carrier',q.carrier,
   'tracking_reference',q.tracking_reference,'shipment_status',q.shipment_status,
   'latest_outcome',q.outcome,'last_attempt_at',q.attempted_at,
   'evidence_attachment_id',q.evidence_attachment_id,'latest_note',q.note,
   'attempt_count',q.attempt_count
 ) order by q.attempted_at desc nulls last,q.shipment_id),'[]'::jsonb) into v_rows
 from (
   select * from filtered order by attempted_at desc nulls last,shipment_id
   offset p_offset limit p_limit
 ) q;
 return jsonb_build_object('total_count',v_total,'offset',p_offset,'limit',p_limit,'rows',v_rows);
end $$;

create or replace function public.admin_list_own_delivery_exceptions(
 p_query text default '',p_outcome text default 'all',p_offset integer default 0,p_limit integer default 50
) returns jsonb language sql stable security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_list_own_delivery_exceptions($1,$2,$3,$4) $$;

revoke all on function private.admin_list_own_delivery_exceptions(text,text,integer,integer),
 public.admin_list_own_delivery_exceptions(text,text,integer,integer) from public,anon;
grant execute on function private.admin_list_own_delivery_exceptions(text,text,integer,integer),
 public.admin_list_own_delivery_exceptions(text,text,integer,integer) to authenticated;

comment on function public.admin_list_own_delivery_exceptions(text,text,integer,integer) is
'Read-only paginated Own delivery exception queue. It never mutates shipment or order lifecycle state.';
