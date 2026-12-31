-- Server-side Own OMS queue search and status filtering with stable bounded pagination.
create or replace function private.admin_search_own_orders(
 p_query text default '',
 p_status text default 'all',
 p_offset integer default 0,
 p_limit integer default 50
) returns setof public.orders
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_query text:=lower(btrim(coalesce(p_query,'')));
        v_status text:=lower(btrim(coalesce(p_status,'all')));
begin
 if not private.can_manage_orders() then
   raise exception 'Order management permission required' using errcode='42501';
 end if;
 if length(v_query)>120 or length(v_status)>40 or p_offset<0 or p_limit<1 or p_limit>100 then
   raise exception 'Invalid Own order search request' using errcode='22023';
 end if;
 return query
 select o.*
 from own_business.orders o
 where (v_status='' or v_status='all' or lower(btrim(o.status))=v_status)
   and (
     v_query=''
     or strpos(lower(coalesce(o.id,'')),v_query)>0
     or strpos(lower(coalesce(o.customer_name,'')),v_query)>0
     or strpos(lower(coalesce(o.phone,'')),v_query)>0
     or strpos(lower(coalesce(o.address,'')),v_query)>0
     or strpos(lower(coalesce(o.items::text,'')),v_query)>0
     or exists(
       select 1 from own_business.order_items oi
       join public.own_product_variants v on v.product_id=oi.product_id
       where oi.order_id=o.id and (
         strpos(lower(coalesce(v.sku,'')),v_query)>0
         or strpos(lower(coalesce(v.barcode,'')),v_query)>0
       )
     )
     or exists(
       select 1 from own_business.order_shipments shipment
       where shipment.order_id=o.id and (
         strpos(lower(coalesce(shipment.tracking_reference,'')),v_query)>0
         or strpos(lower(coalesce(shipment.tracking_url,'')),v_query)>0
       )
     )
     or exists(
       select 1 from own_business.customer_collections collection
       where collection.order_id=o.id
         and strpos(lower(coalesce(collection.transaction_ref,'')),v_query)>0
     )
   )
 order by o.created_at desc,o.id desc
 offset p_offset limit p_limit;
end $$;

create or replace function public.admin_search_own_orders(
 p_query text default '',p_status text default 'all',
 p_offset integer default 0,p_limit integer default 50
) returns setof public.orders
language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select * from private.admin_search_own_orders($1,$2,$3,$4) $$;

revoke all on function private.admin_search_own_orders(text,text,integer,integer),
 public.admin_search_own_orders(text,text,integer,integer) from public,anon;
grant execute on function private.admin_search_own_orders(text,text,integer,integer),
 public.admin_search_own_orders(text,text,integer,integer) to authenticated;

create index if not exists own_business_orders_status_created_id_idx
  on own_business.orders(lower(status),created_at desc,id desc);
create index if not exists own_business_order_items_order_idx
  on own_business.order_items(order_id,product_id);
create index if not exists own_order_shipments_tracking_reference_idx
  on own_business.order_shipments(lower(tracking_reference))
  where tracking_reference<>'';
create index if not exists own_customer_collections_transaction_ref_idx
  on own_business.customer_collections(lower(transaction_ref))
  where transaction_ref<>'';

comment on function public.admin_search_own_orders(text,text,integer,integer) is
'Own-only server-side OMS queue search across order/customer/phone/address/items/SKU/barcode/tracking/payment reference with status filter and stable pagination.';
