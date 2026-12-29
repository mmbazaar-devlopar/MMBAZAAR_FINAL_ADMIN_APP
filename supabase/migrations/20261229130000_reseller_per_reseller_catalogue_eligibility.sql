-- Reseller-specific catalogue eligibility and pricing snapshots.
-- Additive migration: existing Reseller profiles/catalogue records remain intact.

alter table reseller_business.resellers
  add column if not exists markup_percent numeric(7,3);

do $$
begin
  if not exists (
    select 1 from pg_constraint
    where conname = 'resellers_markup_percent_check'
      and conrelid = 'reseller_business.resellers'::regclass
  ) then
    alter table reseller_business.resellers
      add constraint resellers_markup_percent_check
      check (markup_percent is null or markup_percent >= 0);
  end if;
end $$;

create table if not exists reseller_business.reseller_catalogue_access (
  id uuid primary key default gen_random_uuid(),
  reseller_id uuid not null references reseller_business.resellers(id) on delete restrict,
  catalogue_product_id uuid not null references reseller_business.catalogue_products(id) on delete restrict,
  eligible boolean not null default false,
  markup_percent numeric(7,3),
  customer_price numeric(14,2),
  delivery_charge numeric(14,2),
  updated_at timestamptz not null default now(),
  updated_by uuid references auth.users(id),
  unique(reseller_id, catalogue_product_id),
  check (markup_percent is null or markup_percent >= 0),
  check (customer_price is null or customer_price >= 0),
  check (delivery_charge is null or delivery_charge >= 0)
);
create index if not exists reseller_catalogue_access_reseller_idx
  on reseller_business.reseller_catalogue_access(reseller_id, eligible);
alter table reseller_business.reseller_catalogue_access enable row level security;
revoke all on reseller_business.reseller_catalogue_access from anon, authenticated;

-- Admin-only profile read includes the existing append-only status history.
create or replace function private.admin_get_reseller_profiles()
returns jsonb language plpgsql security definer set search_path = ''
as $$
begin
  if not private.is_admin() then raise exception 'admin access required' using errcode='42501'; end if;
  return jsonb_build_object('items',coalesce((
    select jsonb_agg(jsonb_build_object(
      'id',r.id,'display_name',r.display_name,'phone',r.phone,'whatsapp',r.whatsapp,
      'email',r.email,'address',r.address,'status',r.status,'admin_notes',r.admin_notes,
      'markup_percent',r.markup_percent,'created_at',r.created_at,'updated_at',r.updated_at,
      'history',coalesce((select jsonb_agg(jsonb_build_object(
        'old_status',h.old_status,'new_status',h.new_status,'note',h.note,'changed_at',h.changed_at
      ) order by h.changed_at desc)
      from reseller_business.reseller_status_history h where h.reseller_id=r.id),'[]'::jsonb)
    ) order by r.updated_at desc)
    from reseller_business.resellers r
  ),'[]'::jsonb));
end $$;

create or replace function private.admin_save_reseller_profile(p_profile jsonb)
returns jsonb language plpgsql security definer set search_path = ''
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
  v_scope text;
  v_min numeric;
  v_max numeric;
begin
  if not private.is_admin() then raise exception 'admin access required' using errcode='42501'; end if;
  v_name := nullif(btrim(p_profile->>'display_name'),'');
  v_phone := nullif(btrim(p_profile->>'phone'),'');
  if v_name is null or v_phone is null then raise exception 'reseller name and phone are required'; end if;
  if length(v_name)>160 or length(v_phone)>40 then raise exception 'profile field is too long'; end if;
  v_status := coalesce(nullif(p_profile->>'status',''),'pending');
  if v_status not in ('pending','approved','active','suspended','rejected') then
    raise exception 'invalid reseller status';
  end if;
  if v_has_markup then v_markup := nullif(p_profile->>'markup_percent','')::numeric; end if;
  if v_markup is not null and v_markup < 0 then raise exception 'invalid reseller markup'; end if;
  select pricing_scope,pricing_min_percent,pricing_max_percent
    into v_scope,v_min,v_max from reseller_business.policy_settings limit 1;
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
      display_name,phone,whatsapp,email,address,status,admin_notes,markup_percent,created_by,updated_by
    ) values (
      v_name,v_phone,coalesce(p_profile->>'whatsapp',''),coalesce(p_profile->>'email',''),
      coalesce(p_profile->>'address',''),v_status,coalesce(p_profile->>'admin_notes',''),
      v_effective_markup,auth.uid(),auth.uid()
    ) returning id into v_id;
    insert into reseller_business.reseller_status_history(
      reseller_id,old_status,new_status,note,changed_by
    ) values(v_id,null,v_status,'Profile created',auth.uid());
  else
    select status,markup_percent into v_old,v_old_markup
      from reseller_business.resellers where id=v_id for update;
    if not found then raise exception 'reseller not found'; end if;
    v_effective_markup := case when v_has_markup then v_markup else v_old_markup end;
    if v_scope='per_reseller' and v_status='active' and v_effective_markup is null then
      raise exception 'markup is required before activating this reseller';
    end if;
    if v_scope='per_reseller' and v_effective_markup is not null
       and (v_min is null or v_max is null or v_effective_markup<v_min or v_effective_markup>v_max) then
      raise exception 'reseller markup outside configured policy';
    end if;
    update reseller_business.resellers set
      display_name=v_name,phone=v_phone,whatsapp=coalesce(p_profile->>'whatsapp',''),
      email=coalesce(p_profile->>'email',''),address=coalesce(p_profile->>'address',''),
      status=v_status,admin_notes=coalesce(p_profile->>'admin_notes',''),
      markup_percent=case when v_has_markup then v_markup else markup_percent end,
      updated_at=now(),updated_by=auth.uid()
    where id=v_id;
    if v_old is distinct from v_status then
      insert into reseller_business.reseller_status_history(
        reseller_id,old_status,new_status,note,changed_by
      ) values(v_id,v_old,v_status,'Status changed while saving profile',auth.uid());
    end if;
  end if;
  return jsonb_build_object('id',v_id,'status',v_status,'markup_percent',v_effective_markup);
end $$;

create or replace function private.admin_get_reseller_product_access(p_reseller_id uuid)
returns jsonb language plpgsql security definer set search_path = ''
as $$
declare v_reseller jsonb;
begin
  if not private.is_admin() then raise exception 'admin access required' using errcode='42501'; end if;
  select jsonb_build_object(
    'id',r.id,'display_name',r.display_name,'status',r.status,'markup_percent',r.markup_percent
  ) into v_reseller from reseller_business.resellers r where r.id=p_reseller_id;
  if v_reseller is null then raise exception 'reseller not found'; end if;
  return jsonb_build_object(
    'reseller',v_reseller,
    'pricing_configured',coalesce((select pricing_configured from reseller_business.policy_settings limit 1),false),
    'delivery_configured',coalesce((select delivery_configured from reseller_business.policy_settings limit 1),false),
    'items',coalesce((
      select jsonb_agg(jsonb_build_object(
        'catalogue_product_id',p.id,'source_sector',p.source_sector,
        'source_product_id',p.source_product_id,'title',p.title,
        'source_base_price',p.source_base_price,'product_markup_percent',p.markup_percent,
        'published',p.published,'eligible',coalesce(a.eligible,false),
        'markup_percent',a.markup_percent,'customer_price',a.customer_price,
        'delivery_charge',a.delivery_charge
      ) order by p.title)
      from reseller_business.catalogue_products p
      left join reseller_business.reseller_catalogue_access a
        on a.catalogue_product_id=p.id and a.reseller_id=p_reseller_id
      where p.published=true
    ),'[]'::jsonb)
  );
end $$;

create or replace function private.admin_save_reseller_product_access(
  p_reseller_id uuid,p_catalogue_product_id uuid,p_eligible boolean,
  p_markup_percent_override numeric default null,p_delivery_charge_override numeric default null
)
returns jsonb language plpgsql security definer set search_path = ''
as $$
declare
  v_status text;
  v_reseller_markup numeric;
  v_product record;
  v_scope text;
  v_min numeric;
  v_max numeric;
  v_default numeric;
  v_pricing_configured boolean;
  v_delivery_configured boolean;
  v_delivery_scope text;
  v_default_delivery numeric;
  v_markup numeric;
  v_customer_price numeric;
  v_delivery numeric;
begin
  if not private.is_admin() then raise exception 'admin access required' using errcode='42501'; end if;
  select status,markup_percent into v_status,v_reseller_markup
    from reseller_business.resellers where id=p_reseller_id;
  if not found then raise exception 'reseller not found'; end if;
  select id,source_base_price,markup_percent,delivery_charge_override,published
    into v_product from reseller_business.catalogue_products where id=p_catalogue_product_id;
  if not found then raise exception 'catalogue product not found'; end if;

  if not p_eligible then
    insert into reseller_business.reseller_catalogue_access(
      reseller_id,catalogue_product_id,eligible,updated_at,updated_by
    ) values(p_reseller_id,p_catalogue_product_id,false,now(),auth.uid())
    on conflict(reseller_id,catalogue_product_id) do update
      set eligible=false,updated_at=now(),updated_by=auth.uid();
    return jsonb_build_object('eligible',false);
  end if;

  if v_status <> 'active' then raise exception 'only active resellers can receive products'; end if;
  if not v_product.published then raise exception 'product is not published in Reseller catalogue'; end if;

  select pricing_scope,pricing_min_percent,pricing_max_percent,default_markup_percent,
         pricing_configured,delivery_configured,delivery_charge_scope,default_delivery_charge
    into v_scope,v_min,v_max,v_default,v_pricing_configured,v_delivery_configured,
         v_delivery_scope,v_default_delivery
    from reseller_business.policy_settings limit 1;
  if not coalesce(v_pricing_configured,false) or not coalesce(v_delivery_configured,false) then
    raise exception 'pricing and delivery policies must be configured first';
  end if;

  v_markup := case v_scope
    when 'global' then v_default
    when 'per_reseller' then v_reseller_markup
    when 'per_product' then v_product.markup_percent
    when 'per_reseller_product' then p_markup_percent_override
    else null
  end;
  if v_markup is null then raise exception 'markup is required for the selected pricing scope'; end if;
  if v_min is null or v_max is null or v_markup<v_min or v_markup>v_max then
    raise exception 'markup outside configured policy';
  end if;
  if p_delivery_charge_override is not null then
    v_delivery := p_delivery_charge_override;
  elsif v_delivery_scope='per_product' then
    v_delivery := coalesce(v_product.delivery_charge_override,v_default_delivery);
  else
    v_delivery := v_default_delivery;
  end if;
  if v_delivery is null or v_delivery<0 then raise exception 'delivery charge is not configured'; end if;
  v_customer_price := round(v_product.source_base_price*(1+v_markup/100),2);

  insert into reseller_business.reseller_catalogue_access(
    reseller_id,catalogue_product_id,eligible,markup_percent,customer_price,delivery_charge,updated_at,updated_by
  ) values(
    p_reseller_id,p_catalogue_product_id,true,v_markup,v_customer_price,v_delivery,now(),auth.uid()
  )
  on conflict(reseller_id,catalogue_product_id) do update set
    eligible=true,markup_percent=excluded.markup_percent,customer_price=excluded.customer_price,
    delivery_charge=excluded.delivery_charge,updated_at=now(),updated_by=auth.uid();

  return jsonb_build_object(
    'eligible',true,'markup_percent',v_markup,'customer_price',v_customer_price,
    'delivery_charge',v_delivery
  );
end $$;

create or replace function public.admin_get_reseller_product_access(p_reseller_id uuid)
returns jsonb language sql security definer set search_path = ''
as $$ select private.admin_get_reseller_product_access(p_reseller_id) $$;

create or replace function public.admin_save_reseller_product_access(
  p_reseller_id uuid,p_catalogue_product_id uuid,p_eligible boolean,
  p_markup_percent_override numeric default null,p_delivery_charge_override numeric default null
)
returns jsonb language sql security definer set search_path = ''
as $$ select private.admin_save_reseller_product_access(
  p_reseller_id,p_catalogue_product_id,p_eligible,p_markup_percent_override,p_delivery_charge_override
) $$;

revoke all on function private.admin_get_reseller_product_access(uuid) from public,anon,authenticated;
revoke all on function private.admin_save_reseller_product_access(uuid,uuid,boolean,numeric,numeric) from public,anon,authenticated;
revoke all on function public.admin_get_reseller_product_access(uuid) from public,anon;
revoke all on function public.admin_save_reseller_product_access(uuid,uuid,boolean,numeric,numeric) from public,anon;
grant execute on function public.admin_get_reseller_product_access(uuid) to authenticated;
grant execute on function public.admin_save_reseller_product_access(uuid,uuid,boolean,numeric,numeric) to authenticated;
