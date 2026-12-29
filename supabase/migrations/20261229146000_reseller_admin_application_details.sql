-- Admin profile list must show the website application details stored on reseller_business.resellers.
create or replace function private.admin_get_reseller_profiles()
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
begin
  if not private.is_admin() then
    raise exception 'admin access required' using errcode='42501';
  end if;
  return jsonb_build_object('items',coalesce((
    select jsonb_agg(jsonb_build_object(
      'id',r.id,
      'display_name',r.display_name,
      'business_name',r.business_name,
      'website_url',r.website_url,
      'phone',r.phone,
      'whatsapp',r.whatsapp,
      'email',r.email,
      'address',r.address,
      'status',r.status,
      'admin_notes',r.admin_notes,
      'markup_percent',r.markup_percent,
      'auth_user_id',r.auth_user_id,
      'created_at',r.created_at,
      'updated_at',r.updated_at,
      'history',coalesce((
        select jsonb_agg(jsonb_build_object(
          'old_status',h.old_status,
          'new_status',h.new_status,
          'note',h.note,
          'changed_at',h.changed_at
        ) order by h.changed_at desc)
        from reseller_business.reseller_status_history h
        where h.reseller_id=r.id
      ),'[]'::jsonb)
    ) order by r.updated_at desc)
    from reseller_business.resellers r
  ),'[]'::jsonb));
end
$$;
revoke all on function private.admin_get_reseller_profiles() from public,anon,authenticated;
revoke all on function public.admin_get_reseller_profiles() from public,anon;
grant execute on function public.admin_get_reseller_profiles() to authenticated;
