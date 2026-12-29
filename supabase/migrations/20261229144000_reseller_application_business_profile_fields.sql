-- Keep reseller application business details as first-class Reseller-owned profile fields.
alter table reseller_business.resellers
  add column if not exists business_name text not null default '',
  add column if not exists website_url text not null default '';

create or replace function private.reseller_apply_impl(p_profile jsonb)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_email text;
  v_name text;
  v_phone text;
  v_business text;
  v_website text;
  v_address text;
  v_id uuid;
  v_status text;
  v_created boolean := false;
begin
  if v_uid is null then raise exception 'authentication required' using errcode='42501'; end if;
  if p_profile is null or jsonb_typeof(p_profile) <> 'object' then raise exception 'application profile is invalid'; end if;
  select au.email into v_email from auth.users au where au.id=v_uid;
  if v_email is null then raise exception 'authenticated account not found'; end if;
  if not exists (
    select 1 from public.users u where u.id=v_uid and u.role='customer' and not u.is_blocked
  ) or exists(select 1 from public.staff s where s.uid=v_uid) then
    raise exception 'account is not eligible for reseller application' using errcode='42501';
  end if;
  v_name := nullif(btrim(coalesce(p_profile->>'name',p_profile->>'display_name','')),'');
  v_phone := nullif(btrim(coalesce(p_profile->>'phone','')),'');
  v_business := nullif(btrim(coalesce(p_profile->>'business_name','')),'');
  v_website := nullif(btrim(coalesce(p_profile->>'website_url','')),'');
  v_address := nullif(btrim(coalesce(p_profile->>'address','')),'');
  if v_name is null or length(v_name) not between 2 and 160
     or v_phone is null or length(v_phone) not between 5 and 40
     or v_business is null or length(v_business)>160 then
    raise exception 'name, phone and business name are required';
  end if;
  if v_website is not null and (length(v_website)>500 or v_website !~* '^https?://') then
    raise exception 'website URL must use http or https';
  end if;
  select r.id,r.status into v_id,v_status from reseller_business.resellers r where r.auth_user_id=v_uid limit 1;
  if v_id is not null then
    return jsonb_build_object('id',v_id,'status',v_status,'already_applied',true);
  end if;
  insert into reseller_business.resellers(
    display_name,phone,whatsapp,email,address,business_name,website_url,
    status,admin_notes,auth_user_id,created_by,updated_by
  ) values (
    v_name,v_phone,v_phone,v_email,coalesce(v_address,''),v_business,coalesce(v_website,''),
    'pending','Website application',v_uid,v_uid,v_uid
  )
  on conflict (auth_user_id) where auth_user_id is not null do nothing
  returning id,status into v_id,v_status;
  if v_id is not null then
    v_created := true;
    insert into reseller_business.reseller_status_history(
      reseller_id,old_status,new_status,note,changed_by
    ) values(v_id,null,'pending','Reseller Website application submitted',v_uid);
  else
    select r.id,r.status into v_id,v_status from reseller_business.resellers r where r.auth_user_id=v_uid limit 1;
  end if;
  return jsonb_build_object('id',v_id,'status',v_status,'already_applied',not v_created);
end
$$;

create or replace function private.reseller_get_my_profile_impl()
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare v_result jsonb;
begin
  if auth.uid() is null then raise exception 'authentication required' using errcode='42501'; end if;
  select jsonb_build_object(
    'id',r.id,'display_name',r.display_name,'business_name',r.business_name,
    'website_url',r.website_url,'phone',r.phone,'whatsapp',r.whatsapp,
    'email',r.email,'address',r.address,'status',r.status,'markup_percent',r.markup_percent,
    'created_at',r.created_at,'updated_at',r.updated_at
  ) into v_result
  from reseller_business.resellers r where r.auth_user_id=auth.uid();
  return coalesce(v_result,'{}'::jsonb);
end
$$;
revoke all on function private.reseller_apply_impl(jsonb) from public,anon,authenticated;
revoke all on function private.reseller_get_my_profile_impl() from public,anon,authenticated;
revoke all on function public.reseller_apply(jsonb) from public,anon;
revoke all on function public.reseller_get_my_profile() from public,anon;
grant execute on function public.reseller_apply(jsonb) to authenticated;
grant execute on function public.reseller_get_my_profile() to authenticated;
