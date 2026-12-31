create or replace function private.admin_set_supplier_lifecycle_status(
  p_supplier_id text,p_new_status text,p_reason text,p_next_review_at timestamptz default null
) returns void language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_profile public.supplier_business_profiles%rowtype; v_has_doc boolean; v_has_agreement boolean; v_transition_allowed boolean;
begin
  if not private.can_manage_products() then raise exception 'Supplier management permission required' using errcode='42501'; end if;
  if p_new_status not in ('applicant','under_review','active','restricted','suspended','terminated')
    or length(btrim(coalesce(p_reason,'')))<10 then raise exception 'Supplier status and review reason are required' using errcode='22023'; end if;
  if not exists(select 1 from public.suppliers where id=p_supplier_id) then raise exception 'Supplier not found' using errcode='P0002'; end if;
  insert into public.supplier_business_profiles(supplier_id,created_by,updated_by)
  values(p_supplier_id,auth.uid(),auth.uid()) on conflict(supplier_id) do nothing;
  select * into v_profile from public.supplier_business_profiles where supplier_id=p_supplier_id for update;
  v_transition_allowed:=case v_profile.verification_status
    when 'applicant' then p_new_status='under_review'
    when 'under_review' then p_new_status in ('active','restricted','suspended','terminated')
    when 'active' then p_new_status in ('restricted','suspended','terminated')
    when 'restricted' then p_new_status in ('active','suspended','terminated')
    when 'suspended' then p_new_status in ('active','restricted','terminated')
    when 'terminated' then false
    else false end;
  if not v_transition_allowed then
    raise exception 'Supplier lifecycle transition % -> % is not allowed',v_profile.verification_status,p_new_status using errcode='55000';
  end if;
  if p_new_status='active' then
    select exists(select 1 from public.supplier_kyc_documents where supplier_id=p_supplier_id and status='verified') into v_has_doc;
    select exists(select 1 from public.supplier_agreements where supplier_id=p_supplier_id and status='accepted'
      and (effective_from is null or effective_from<=current_date)
      and (effective_to is null or effective_to>=current_date)) into v_has_agreement;
    if not v_has_doc or not v_has_agreement then
      raise exception 'At least one verified KYC document and one effective accepted agreement are required for activation' using errcode='55000';
    end if;
  end if;
  update public.supplier_business_profiles set verification_status=p_new_status,
    last_reviewed_by=auth.uid(),last_reviewed_at=now(),review_reason=left(p_reason,2000),
    next_review_at=p_next_review_at,updated_by=auth.uid(),updated_at=now()
  where supplier_id=p_supplier_id;
  insert into public.supplier_onboarding_events(supplier_id,event_type,previous_status,new_status,reason,actor_id)
  values(p_supplier_id,'lifecycle_status_changed',v_profile.verification_status,p_new_status,left(p_reason,2000),auth.uid());
end;
$$;
