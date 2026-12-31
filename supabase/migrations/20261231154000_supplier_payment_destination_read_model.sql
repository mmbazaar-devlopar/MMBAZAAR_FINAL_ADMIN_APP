create or replace function private.admin_save_supplier_payment_destination(
  p_supplier_id text,p_provider_key text,p_beneficiary_name text,
  p_masked_identifier text,p_secret_reference text
) returns uuid language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_id uuid; v_secret text:=btrim(coalesce(p_secret_reference,''));
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id)
    or p_provider_key not in ('bank','bkash','nagad','rocket','cash')
    or length(coalesce(p_beneficiary_name,''))>160 or length(coalesce(p_masked_identifier,''))>80
    or v_secret !~ '^(vault|secret)://[A-Za-z0-9/_-]{3,200}$' then
    raise exception 'Invalid supplier payment destination; full account numbers or raw credentials are not accepted' using errcode='22023';
  end if;
  insert into public.supplier_payment_destinations(
    supplier_id,provider_key,beneficiary_name,masked_identifier,secret_reference,created_by
  ) values(p_supplier_id,p_provider_key,left(btrim(p_beneficiary_name),160),
    left(btrim(p_masked_identifier),80),v_secret,auth.uid())
  returning id into v_id;
  insert into public.supplier_payment_destination_events(destination_id,event_type,reason,actor_id)
  values(v_id,'created','Payment destination submitted for verification',auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_get_supplier_payment_destinations(p_supplier_id text)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  return coalesce((select jsonb_agg(jsonb_build_object(
    'id',d.id,'supplier_id',d.supplier_id,'provider_key',d.provider_key,
    'beneficiary_name',d.beneficiary_name,'masked_identifier',d.masked_identifier,
    'status',d.status,'verified_at',d.verified_at,'review_reason',d.review_reason
  ) order by d.created_at desc) from public.supplier_payment_destinations d where d.supplier_id=p_supplier_id),'[]'::jsonb);
end;
$$;
