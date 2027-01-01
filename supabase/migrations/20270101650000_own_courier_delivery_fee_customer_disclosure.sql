-- Preserve explicit customer delivery-fee disclosure and consent before courier dispatch.
alter table own_business.order_shipments
 add column if not exists quoted_delivery_fee numeric(14,2),
 add column if not exists quoted_remote_area_surcharge numeric(14,2),
 add column if not exists quoted_delivery_total numeric(14,2),
 add column if not exists customer_consent_channel text,
 add column if not exists customer_consent_reference text,
 add column if not exists customer_consented_at timestamptz,
 add column if not exists customer_consented_by uuid references auth.users(id) on delete restrict;

alter table own_business.order_shipments
 drop constraint if exists own_order_shipment_customer_disclosure_values;
alter table own_business.order_shipments
 add constraint own_order_shipment_customer_disclosure_values check(
   (quoted_delivery_fee is null or quoted_delivery_fee>=0) and
   (quoted_remote_area_surcharge is null or quoted_remote_area_surcharge>=0) and
   (quoted_delivery_total is null or quoted_delivery_total>=0) and
   (customer_consent_channel is null or customer_consent_channel in ('phone','sms','whatsapp','in_person','other')) and
   (customer_consent_reference is null or length(customer_consent_reference)<=200)
 );

create or replace function private.guard_own_order_shipment_customer_disclosure()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_delivery numeric; v_remote numeric;
begin
 if new.carrier_type='courier' then
   if new.customer_consented_at is not null then
     v_delivery:=coalesce((new.courier_coverage_snapshot->>'delivery_fee')::numeric,0);
     v_remote:=coalesce((new.courier_coverage_snapshot->>'remote_area_surcharge')::numeric,0);
     if new.quoted_delivery_fee is distinct from v_delivery or
        new.quoted_remote_area_surcharge is distinct from v_remote or
        new.quoted_delivery_total is distinct from (v_delivery+v_remote) or
        new.customer_consent_channel is null or
        nullif(btrim(coalesce(new.customer_consent_reference,'')),'') is null or
        new.customer_consented_by is null then
       raise exception 'Customer delivery-fee disclosure must match the saved courier coverage snapshot' using errcode='23514';
     end if;
   end if;
   if new.status in ('dispatched','delivered','returned_to_origin') and
      (new.customer_consented_at is null or new.customer_consent_channel is null or
       nullif(btrim(coalesce(new.customer_consent_reference,'')),'') is null) then
     raise exception 'Customer delivery-fee disclosure and consent are required before courier dispatch' using errcode='23514';
   end if;
 elsif new.quoted_delivery_fee is not null or new.quoted_remote_area_surcharge is not null or
       new.quoted_delivery_total is not null or new.customer_consent_channel is not null or
       new.customer_consent_reference is not null or new.customer_consented_at is not null or
       new.customer_consented_by is not null then
   raise exception 'Manual shipment cannot carry courier fee disclosure fields' using errcode='23514';
 end if;
 if tg_op='UPDATE' and old.status in ('dispatched','delivered','returned_to_origin') and
   (new.quoted_delivery_fee is distinct from old.quoted_delivery_fee or
    new.quoted_remote_area_surcharge is distinct from old.quoted_remote_area_surcharge or
    new.quoted_delivery_total is distinct from old.quoted_delivery_total or
    new.customer_consent_channel is distinct from old.customer_consent_channel or
    new.customer_consent_reference is distinct from old.customer_consent_reference or
    new.customer_consented_at is distinct from old.customer_consented_at or
    new.customer_consented_by is distinct from old.customer_consented_by) then
   raise exception 'Customer delivery-fee disclosure is immutable after dispatch' using errcode='55000';
 end if;
 return new;
end $$;
revoke all on function private.guard_own_order_shipment_customer_disclosure() from public,anon,authenticated;
drop trigger if exists own_order_shipment_customer_disclosure_guard on own_business.order_shipments;
create trigger own_order_shipment_customer_disclosure_guard
before insert or update on own_business.order_shipments
for each row execute function private.guard_own_order_shipment_customer_disclosure();

create or replace function private.admin_save_own_order_shipment_with_customer_consent(
 p_order_id text,p_expected_lifecycle_version bigint,p_expected_shipment_version bigint,
 p_carrier_type text,p_courier_id uuid,p_coverage_id uuid,p_carrier_name text,
 p_carrier_contact text default '',p_tracking_reference text default '',
 p_tracking_url text default '',p_dispatch_note text default '',
 p_customer_consent_channel text default '',p_customer_consent_reference text default ''
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb; v_shipment own_business.order_shipments%rowtype;
 v_channel text:=lower(btrim(coalesce(p_customer_consent_channel,'')));
 v_reference text:=btrim(coalesce(p_customer_consent_reference,''));
 v_delivery numeric; v_remote numeric;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 if lower(btrim(coalesce(p_carrier_type,'')))='courier' then
   if v_channel not in ('phone','sms','whatsapp','in_person','other') or length(v_reference) not between 1 and 200 then
     raise exception 'Customer disclosure channel and reference are required for courier shipment' using errcode='22023';
   end if;
 else
   if v_channel<>'' or v_reference<>'' then
     raise exception 'Manual carrier shipment cannot store courier disclosure data' using errcode='22023';
   end if;
 end if;
 -- Clear a previous prepared quote before replacing its courier/coverage snapshot.
 -- The new quote and consent are written atomically below in this transaction.
 update own_business.order_shipments set
   quoted_delivery_fee=null,quoted_remote_area_surcharge=null,quoted_delivery_total=null,
   customer_consent_channel=null,customer_consent_reference=null,
   customer_consented_at=null,customer_consented_by=null
 where order_id=p_order_id and status='prepared';
 v_result:=private.admin_save_own_order_shipment_with_courier(
   p_order_id,p_expected_lifecycle_version,p_expected_shipment_version,p_carrier_type,
   p_courier_id,p_coverage_id,p_carrier_name,p_carrier_contact,p_tracking_reference,
   p_tracking_url,p_dispatch_note
 );
 select * into v_shipment from own_business.order_shipments where order_id=p_order_id for update;
 if not found then raise exception 'Prepared shipment not found after save' using errcode='P0002'; end if;
 if v_shipment.carrier_type='courier' then
   v_delivery:=coalesce((v_shipment.courier_coverage_snapshot->>'delivery_fee')::numeric,0);
   v_remote:=coalesce((v_shipment.courier_coverage_snapshot->>'remote_area_surcharge')::numeric,0);
   update own_business.order_shipments set
     quoted_delivery_fee=v_delivery,quoted_remote_area_surcharge=v_remote,
     quoted_delivery_total=v_delivery+v_remote,customer_consent_channel=v_channel,
     customer_consent_reference=v_reference,customer_consented_at=now(),
     customer_consented_by=auth.uid()
   where id=v_shipment.id;
 else
   update own_business.order_shipments set
     quoted_delivery_fee=null,quoted_remote_area_surcharge=null,quoted_delivery_total=null,
     customer_consent_channel=null,customer_consent_reference=null,
     customer_consented_at=null,customer_consented_by=null
   where id=v_shipment.id;
 end if;
 return private.admin_get_own_order_shipment(p_order_id);
end $$;

create or replace function private.admin_get_own_shipment_customer_disclosure(p_order_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
 if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
 select jsonb_build_object(
  'quoted_delivery_fee',s.quoted_delivery_fee,
  'quoted_remote_area_surcharge',s.quoted_remote_area_surcharge,
  'quoted_delivery_total',s.quoted_delivery_total,
  'customer_consent_channel',s.customer_consent_channel,
  'customer_consent_reference',s.customer_consent_reference,
  'customer_consented_at',s.customer_consented_at,
  'customer_consented_by',s.customer_consented_by
 ) into v_result from own_business.order_shipments s where s.order_id=p_order_id;
 return coalesce(v_result,'{}'::jsonb);
end $$;

revoke all on function private.admin_save_own_order_shipment_with_customer_consent(
 text,bigint,bigint,text,uuid,uuid,text,text,text,text,text,text,text),
 private.admin_get_own_shipment_customer_disclosure(text)
from public,anon,authenticated;
grant execute on function private.admin_save_own_order_shipment_with_customer_consent(
 text,bigint,bigint,text,uuid,uuid,text,text,text,text,text,text,text),
 private.admin_get_own_shipment_customer_disclosure(text)
to authenticated;

create or replace function public.admin_save_own_order_shipment_with_customer_consent(
 p_order_id text,p_expected_lifecycle_version bigint,p_expected_shipment_version bigint,
 p_carrier_type text,p_courier_id uuid,p_coverage_id uuid,p_carrier_name text,
 p_carrier_contact text default '',p_tracking_reference text default '',
 p_tracking_url text default '',p_dispatch_note text default '',
 p_customer_consent_channel text default '',p_customer_consent_reference text default ''
) returns jsonb language sql security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_save_own_order_shipment_with_customer_consent(
 $1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13
) $$;

create or replace function public.admin_get_own_shipment_customer_disclosure(p_order_id text)
returns jsonb language sql stable security invoker
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ select private.admin_get_own_shipment_customer_disclosure($1) $$;

revoke all on function public.admin_save_own_order_shipment_with_customer_consent(
 text,bigint,bigint,text,uuid,uuid,text,text,text,text,text,text,text),
 public.admin_get_own_shipment_customer_disclosure(text)
from public,anon;
grant execute on function public.admin_save_own_order_shipment_with_customer_consent(
 text,bigint,bigint,text,uuid,uuid,text,text,text,text,text,text,text),
 public.admin_get_own_shipment_customer_disclosure(text)
to authenticated;

comment on column own_business.order_shipments.quoted_delivery_total is
'Explicit courier delivery fee plus remote-area surcharge disclosed to the customer; never silently added to order payable or payment collections.';
