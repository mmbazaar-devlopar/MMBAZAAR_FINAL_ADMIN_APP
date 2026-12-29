-- Bind one authenticated account to each independently managed Reseller profile.
-- Expose only that active reseller's published, eligible customer-facing catalogue.
-- Additive migration: no existing reseller, Auth or catalogue records are deleted.

alter table reseller_business.resellers
  add column if not exists auth_user_id uuid
  references auth.users(id) on delete set null;

create unique index if not exists reseller_business_resellers_auth_user_uidx
  on reseller_business.resellers(auth_user_id)
  where auth_user_id is not null;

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

create or replace function private.admin_save_reseller_profile(p_profile jsonb)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_id uuid;
  v_status text;
  v_old text;
  v_name text;
  v_phone text;
  v_markup numeric;
  v_old_markup numeric;
  v_effective_markup numeric;
  v_has_markup boolean := p_profile ? 'markup_percent';
  v_auth_user_id uuid;
  v_has_auth_user_id boolean := p_profile ? 'auth_user_id';
  v_scope text;
  v_min numeric;
  v_max numeric;
begin
  if not private.is_admin() then
    raise exception 'admin access required' using errcode='42501';
  end if;

  v_name := nullif(btrim(p_profile->>'display_name'),'');
  v_phone := nullif(btrim(p_profile->>'phone'),'');
  if v_name is null or v_phone is null then
    raise exception 'reseller name and phone are required';
  end if;
  if length(v_name)>160 or length(v_phone)>40 then
    raise exception 'profile field is too long';
  end if;

  v_status := coalesce(nullif(p_profile->>'status',''),'pending');
  if v_status not in ('pending','approved','active','suspended','rejected') then
    raise exception 'invalid reseller status';
  end if;

  if v_has_markup then
    v_markup := nullif(p_profile->>'markup_percent','')::numeric;
  end if;
  if v_markup is not null and v_markup < 0 then
    raise exception 'invalid reseller markup';
  end if;

  if v_has_auth_user_id then
    v_auth_user_id := nullif(btrim(p_profile->>'auth_user_id'),'')::uuid;
    if v_auth_user_id is not null then
      if not exists (
        select 1
        from auth.users au
        join public.users u on u.id=au.id
        where au.id=v_auth_user_id
          and u.role='customer'
          and not u.is_blocked
      ) then
        raise exception 'Auth account must be an existing, unblocked customer account';
      end if;
      if exists(select 1 from public.staff s where s.uid=v_auth_user_id) then
        raise exception 'Staff accounts cannot be bound as reseller accounts';
      end if;
    end if;
  end if;

  select pricing_scope,pricing_min_percent,pricing_max_percent
    into v_scope,v_min,v_max
  from reseller_business.policy_settings
  where id=true;

  if v_scope='per_reseller' and v_markup is not null
     and (v_min is null or v_max is null or v_markup<v_min or v_markup>v_max) then
    raise exception 'reseller markup outside configured policy';
  end if;

  v_id := nullif(p_profile->>'id','')::uuid;

  if v_id is null then
    v_effective_markup := v_markup;
    if v_scope='per_reseller' and v_status='active' and v_effective_markup is null then
      raise exception 'markup is required before activating this reseller';
    end if;

    insert into reseller_business.resellers(
      display_name,phone,whatsapp,email,address,status,admin_notes,
      markup_percent,auth_user_id,created_by,updated_by
    ) values (
      v_name,v_phone,coalesce(p_profile->>'whatsapp',''),
      coalesce(p_profile->>'email',''),coalesce(p_profile->>'address',''),
      v_status,coalesce(p_profile->>'admin_notes',''),v_effective_markup,
      case when v_has_auth_user_id then v_auth_user_id else null end,
      auth.uid(),auth.uid()
    ) returning id into v_id;

    insert into reseller_business.reseller_status_history(
      reseller_id,old_status,new_status,note,changed_by
    ) values(v_id,null,v_status,'Profile created',auth.uid());
  else
    select status,markup_percent
      into v_old,v_old_markup
    from reseller_business.resellers
    where id=v_id
    for update;

    if not found then
      raise exception 'reseller not found';
    end if;

    v_effective_markup := case when v_has_markup then v_markup else v_old_markup end;
    if v_scope='per_reseller' and v_status='active' and v_effective_markup is null then
      raise exception 'markup is required before activating this reseller';
    end if;
    if v_scope='per_reseller' and v_effective_markup is not null
       and (v_min is null or v_max is null or v_effective_markup<v_min or v_effective_markup>v_max) then
      raise exception 'reseller markup outside configured policy';
    end if;

    update reseller_business.resellers set
      display_name=v_name,
      phone=v_phone,
      whatsapp=coalesce(p_profile->>'whatsapp',''),
      email=coalesce(p_profile->>'email',''),
      address=coalesce(p_profile->>'address',''),
      status=v_status,
      admin_notes=coalesce(p_profile->>'admin_notes',''),
      markup_percent=case when v_has_markup then v_markup else markup_percent end,
      auth_user_id=case when v_has_auth_user_id then v_auth_user_id else auth_user_id end,
      updated_at=now(),
      updated_by=auth.uid()
    where id=v_id;

    if v_old is distinct from v_status then
      insert into reseller_business.reseller_status_history(
        reseller_id,old_status,new_status,note,changed_by
      ) values(v_id,v_old,v_status,'Status changed while saving profile',auth.uid());
    end if;
  end if;

  return jsonb_build_object(
    'id',v_id,
    'status',v_status,
    'markup_percent',v_effective_markup,
    'auth_user_id',case when v_has_auth_user_id then v_auth_user_id else null end
  );
end
$$;

create or replace function private.current_final_reseller_id()
returns uuid
language sql
stable
security definer
set search_path = 'pg_catalog','reseller_business','public','private','pg_temp'
as $$
  select r.id
  from reseller_business.resellers r
  join public.users u on u.id=r.auth_user_id
  where r.auth_user_id=(select auth.uid())
    and r.status='active'
    and u.role='customer'
    and not u.is_blocked
    and not exists(select 1 from public.staff s where s.uid=r.auth_user_id)
  limit 1
$$;

revoke all on function private.current_final_reseller_id() from public,anon,authenticated;

create or replace function private.reseller_get_my_catalogue_impl()
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  v_reseller_id uuid;
  v_reseller jsonb;
  v_pricing_configured boolean;
  v_delivery_configured boolean;
  v_delivery_scope text;
  v_items jsonb;
begin
  if auth.uid() is null then
    raise exception 'authentication required' using errcode='42501';
  end if;

  v_reseller_id := private.current_final_reseller_id();
  if v_reseller_id is null then
    raise exception 'active reseller account is not linked' using errcode='42501';
  end if;

  select jsonb_build_object('id',r.id,'display_name',r.display_name)
    into v_reseller
  from reseller_business.resellers r
  where r.id=v_reseller_id;

  select coalesce(p.pricing_configured,false),coalesce(p.delivery_configured,false),p.delivery_charge_scope
    into v_pricing_configured,v_delivery_configured,v_delivery_scope
  from reseller_business.policy_settings p
  where p.id=true;

  if not coalesce(v_pricing_configured,false) or not coalesce(v_delivery_configured,false) then
    raise exception 'reseller catalogue pricing or delivery policy is not configured';
  end if;

  select coalesce(jsonb_agg(jsonb_build_object(
    'id',p.id,
    'title',p.title,
    'brand',p.brand,
    'category',p.category,
    'description',p.description,
    'image_url',p.image_url,
    'markup_percent',a.markup_percent,
    'customer_price',a.customer_price,
    'delivery_charge',a.delivery_charge
  ) order by p.title),'[]'::jsonb)
  into v_items
  from reseller_business.reseller_catalogue_access a
  join reseller_business.catalogue_products p on p.id=a.catalogue_product_id
  where a.reseller_id=v_reseller_id
    and a.eligible=true
    and p.published=true
    and a.customer_price is not null
    and a.delivery_charge is not null;

  return jsonb_build_object(
    'reseller',v_reseller,
    'delivery_charge_scope',v_delivery_scope,
    'items',v_items
  );
end
$$;

revoke all on function private.reseller_get_my_catalogue_impl() from public,anon,authenticated;

create or replace function public.reseller_get_my_catalogue()
returns jsonb
language sql
stable
security definer
set search_path = 'pg_catalog','public','private','pg_temp'
as $$
  select private.reseller_get_my_catalogue_impl()
$$;

revoke all on function public.reseller_get_my_catalogue() from public,anon;
grant execute on function public.reseller_get_my_catalogue() to authenticated;
