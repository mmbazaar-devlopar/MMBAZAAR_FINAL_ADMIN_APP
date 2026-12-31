-- Own Business PIM: attribute dictionary, product values and media rights metadata.
-- No Supplier/Reseller catalogue or inventory/finance data is stored here.

create table if not exists public.own_product_attribute_definitions (
  id text primary key default gen_random_uuid()::text,
  category_id text,
  attribute_key text not null,
  display_name text not null,
  data_type text not null check (data_type in ('text','number','boolean','choice','multi_choice')),
  allowed_values jsonb not null default '[]'::jsonb check (jsonb_typeof(allowed_values) = 'array'),
  is_required boolean not null default false,
  is_active boolean not null default true,
  sort_order integer not null default 0,
  version integer not null default 1 check (version > 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint own_attribute_key_format check (attribute_key ~ '^[a-z][a-z0-9_]{1,47}$'),
  constraint own_attribute_name_length check (length(btrim(display_name)) between 1 and 80)
);
create unique index if not exists own_product_attribute_key_category_uq
  on public.own_product_attribute_definitions(coalesce(category_id, ''), lower(attribute_key));

create table if not exists public.own_product_attribute_values (
  product_id text not null references public.products(id) on delete restrict,
  attribute_id text not null references public.own_product_attribute_definitions(id) on delete restrict,
  value jsonb not null,
  version integer not null default 1 check (version > 0),
  updated_by uuid not null default auth.uid(),
  updated_at timestamptz not null default now(),
  primary key(product_id, attribute_id)
);
create table if not exists public.own_product_attribute_history (
  id bigint generated always as identity primary key,
  product_id text not null references public.products(id) on delete restrict,
  attribute_id text not null references public.own_product_attribute_definitions(id) on delete restrict,
  before_value jsonb,
  after_value jsonb,
  version integer not null,
  actor_id uuid not null default auth.uid(),
  occurred_at timestamptz not null default now()
);

create table if not exists public.own_product_attribute_definition_history (
  id bigint generated always as identity primary key,
  attribute_id text not null references public.own_product_attribute_definitions(id) on delete restrict,
  before_state jsonb,
  after_state jsonb not null,
  version integer not null,
  actor_id uuid not null default auth.uid(),
  occurred_at timestamptz not null default now()
);

create table if not exists public.own_product_media (
  id text primary key default gen_random_uuid()::text,
  product_id text not null references public.products(id) on delete restrict,
  media_type text not null check (media_type in ('image','video','document')),
  source_url text not null,
  alt_text text not null default '',
  source_name text not null,
  usage_rights text not null check (usage_rights in ('owned','licensed','permission_granted','public_domain','unknown')),
  rights_reference text,
  rights_expires_at date,
  sort_order integer not null default 0,
  is_active boolean not null default true,
  version integer not null default 1 check (version > 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint own_product_media_https check (source_url ~ '^https://'),
  constraint own_product_media_source_length check (length(btrim(source_name)) between 1 and 120),
  constraint own_product_media_alt_length check (length(alt_text) <= 300),
  constraint own_product_media_rights_ref check (usage_rights = 'unknown' or nullif(btrim(coalesce(rights_reference,'')), '') is not null or usage_rights = 'owned')
);
create index if not exists own_product_media_product_sort_idx
  on public.own_product_media(product_id, is_active, sort_order, created_at);

create table if not exists public.own_product_media_history (
  id bigint generated always as identity primary key,
  media_id text not null references public.own_product_media(id) on delete restrict,
  product_id text not null references public.products(id) on delete restrict,
  before_state jsonb,
  after_state jsonb not null,
  version integer not null,
  actor_id uuid not null default auth.uid(),
  occurred_at timestamptz not null default now()
);
create index if not exists own_product_media_history_media_idx
  on public.own_product_media_history(media_id, occurred_at desc);

create or replace function private.own_pim_history_trigger()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $
begin
  if tg_table_name='own_product_attribute_definitions' then
    insert into public.own_product_attribute_definition_history(attribute_id,before_state,after_state,version)
    values(new.id,case when tg_op='INSERT' then null else to_jsonb(old) end,to_jsonb(new),new.version);
  else
    insert into public.own_product_media_history(media_id,product_id,before_state,after_state,version)
    values(new.id,new.product_id,case when tg_op='INSERT' then null else to_jsonb(old) end,to_jsonb(new),new.version);
  end if;
  return new;
end $;

drop trigger if exists own_pim_attribute_history_write on public.own_product_attribute_definitions;
create trigger own_pim_attribute_history_write after insert or update
on public.own_product_attribute_definitions for each row execute function private.own_pim_history_trigger();
drop trigger if exists own_pim_media_history_write on public.own_product_media;
create trigger own_pim_media_history_write after insert or update
on public.own_product_media for each row execute function private.own_pim_history_trigger();

create or replace function private.own_pim_product_allowed(p_product_id text)
returns boolean language sql stable security definer
set search_path = pg_catalog, public, private, pg_temp
as $$ select private.can_manage_products() and exists (
  select 1 from public.products p where p.id = p_product_id and p.supplier_id = 'own'
) $$;

alter table public.own_product_attribute_definitions enable row level security;
alter table public.own_product_attribute_values enable row level security;
alter table public.own_product_attribute_history enable row level security;
alter table public.own_product_media enable row level security;
alter table public.own_product_attribute_definition_history enable row level security;
alter table public.own_product_media_history enable row level security;
revoke all on public.own_product_attribute_definitions, public.own_product_attribute_values,
  public.own_product_attribute_history, public.own_product_media,
  public.own_product_attribute_definition_history, public.own_product_media_history from public, anon, authenticated;
grant select on public.own_product_attribute_definitions, public.own_product_attribute_values,
  public.own_product_attribute_history, public.own_product_media,
  public.own_product_attribute_definition_history, public.own_product_media_history to authenticated;

drop policy if exists own_pim_definitions_read on public.own_product_attribute_definitions;
create policy own_pim_definitions_read on public.own_product_attribute_definitions
for select to authenticated using (private.can_manage_products());
drop policy if exists own_pim_values_read on public.own_product_attribute_values;
create policy own_pim_values_read on public.own_product_attribute_values
for select to authenticated using (private.own_pim_product_allowed(product_id));
drop policy if exists own_pim_history_read on public.own_product_attribute_history;
create policy own_pim_history_read on public.own_product_attribute_history
for select to authenticated using (private.own_pim_product_allowed(product_id));
drop policy if exists own_pim_attribute_definition_history_read on public.own_product_attribute_definition_history;
create policy own_pim_attribute_definition_history_read on public.own_product_attribute_definition_history
for select to authenticated using (private.can_manage_products());
drop policy if exists own_pim_media_history_read on public.own_product_media_history;
create policy own_pim_media_history_read on public.own_product_media_history
for select to authenticated using (private.own_pim_product_allowed(product_id));
drop policy if exists own_pim_media_read on public.own_product_media;
create policy own_pim_media_read on public.own_product_media
for select to authenticated using (private.own_pim_product_allowed(product_id));

create or replace function private.admin_list_own_pim_attributes(p_product_id text)
returns jsonb language plpgsql stable security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
begin
  if not private.own_pim_product_allowed(p_product_id) then
    raise exception 'নিজস্ব পণ্যের PIM access নেই' using errcode = '42501';
  end if;
  return jsonb_build_object(
    'definitions', coalesce((select jsonb_agg(to_jsonb(d) order by d.sort_order,d.display_name)
      from public.own_product_attribute_definitions d
      join public.products p on p.id=p_product_id
      where d.is_active and (d.category_id is null or d.category_id=p.category_id)), '[]'::jsonb),
    'values', coalesce((select jsonb_agg(jsonb_build_object(
      'attribute_id',v.attribute_id,'value',v.value,'version',v.version))
      from public.own_product_attribute_values v where v.product_id=p_product_id), '[]'::jsonb)
  );
end $$;

create or replace function private.admin_save_own_pim_attribute(
  p_attribute_id text, p_category_id text, p_attribute_key text, p_display_name text,
  p_data_type text, p_allowed_values jsonb, p_is_required boolean, p_sort_order integer,
  p_expected_version integer
) returns jsonb language plpgsql security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare v public.own_product_attribute_definitions%rowtype;
begin
  if not private.can_manage_products() then raise exception 'অনুমতি নেই' using errcode='42501'; end if;
  if p_data_type not in ('text','number','boolean','choice','multi_choice') or
     jsonb_typeof(coalesce(p_allowed_values,'[]'::jsonb)) <> 'array' then
    raise exception 'Attribute type বা allowed values সঠিক নয়' using errcode='22023';
  end if;
  if p_data_type in ('choice','multi_choice') and jsonb_array_length(coalesce(p_allowed_values,'[]'::jsonb))=0 then
    raise exception 'Choice attribute-এর allowed values আবশ্যক' using errcode='22023';
  end if;
  if nullif(btrim(p_attribute_key),'') is null or p_attribute_key !~ '^[a-z][a-z0-9_]{1,47}$'
     or nullif(btrim(p_display_name),'') is null then
    raise exception 'Attribute key/name সঠিক নয়' using errcode='22023';
  end if;
  if nullif(btrim(coalesce(p_attribute_id,'')),'') is null then
    if coalesce(p_expected_version,0) <> 0 then raise exception 'নতুন attribute version শূন্য হতে হবে' using errcode='22023'; end if;
    insert into public.own_product_attribute_definitions(
      category_id,attribute_key,display_name,data_type,allowed_values,is_required,sort_order
    ) values (p_category_id,lower(btrim(p_attribute_key)),btrim(p_display_name),p_data_type,
      coalesce(p_allowed_values,'[]'::jsonb),coalesce(p_is_required,false),coalesce(p_sort_order,0))
    returning * into v;
  else
    update public.own_product_attribute_definitions set
      category_id=p_category_id,attribute_key=lower(btrim(p_attribute_key)),
      display_name=btrim(p_display_name),data_type=p_data_type,
      allowed_values=coalesce(p_allowed_values,'[]'::jsonb),
      is_required=coalesce(p_is_required,false),sort_order=coalesce(p_sort_order,0),
      version=version+1,updated_at=now()
    where id=p_attribute_id and version=p_expected_version returning * into v;
    if not found then raise exception 'Attribute পরিবর্তিত হয়েছে; reload করে চেষ্টা করুন' using errcode='40001'; end if;
  end if;
  return to_jsonb(v);
end $$;

create or replace function private.admin_save_own_pim_values(p_product_id text,p_values jsonb)
returns jsonb language plpgsql security definer
set search_path = pg_catalog, public, private, pg_temp
as $$
declare item record; definition public.own_product_attribute_definitions%rowtype;
        old_value jsonb; next_version integer; scalar text;
begin
  if not private.own_pim_product_allowed(p_product_id) then raise exception 'নিজস্ব পণ্যের PIM access নেই' using errcode='42501'; end if;
  if jsonb_typeof(p_values) <> 'object' then raise exception 'Attribute values object হতে হবে' using errcode='22023'; end if;
  if exists (
    select 1 from public.own_product_attribute_definitions d
    join public.products p on p.id=p_product_id
    where d.is_active and d.is_required
      and (d.category_id is null or d.category_id=p.category_id)
      and (
        (not (p_values ? d.id) and not exists(
          select 1 from public.own_product_attribute_values existing
          where existing.product_id=p_product_id and existing.attribute_id=d.id
            and existing.value<>'null'::jsonb and existing.value<>'""'::jsonb
            and case when jsonb_typeof(existing.value)='array' then jsonb_array_length(existing.value)>0 else true end
        ))
        or p_values->d.id='null'::jsonb or p_values->d.id='""'::jsonb
        or case when jsonb_typeof(p_values->d.id)='array' then jsonb_array_length(p_values->d.id)=0 else false end
      )
  ) then raise exception 'আবশ্যিক product attribute পূরণ করা হয়নি' using errcode='22023'; end if;
  for item in select key,value from jsonb_each(p_values) loop
    select * into definition from public.own_product_attribute_definitions
      where id=item.key and is_active;
    if not found then raise exception 'অজানা বা নিষ্ক্রিয় attribute' using errcode='22023'; end if;
    if definition.category_id is not null and not exists (
      select 1 from public.products p where p.id=p_product_id and p.category_id=definition.category_id
    ) then raise exception 'এই category-তে attribute প্রযোজ্য নয়' using errcode='22023'; end if;
    if definition.is_required and (item.value='null'::jsonb or item.value='""'::jsonb) then
      raise exception 'আবশ্যিক attribute পূরণ করুন: %',definition.display_name using errcode='22023';
    end if;
    scalar := case when jsonb_typeof(item.value)='string' then item.value#>>'{}' else item.value::text end;
    if item.value <> 'null'::jsonb then
      if definition.data_type='number' and (jsonb_typeof(item.value)<>'number' or (item.value#>>'{}')::numeric < 0) then
        raise exception 'সংখ্যাগত attribute সঠিক নয়: %',definition.display_name using errcode='22023';
      elsif definition.data_type='boolean' and jsonb_typeof(item.value)<>'boolean' then
        raise exception 'Boolean attribute সঠিক নয়: %',definition.display_name using errcode='22023';
      elsif definition.data_type in ('choice','multi_choice') and definition.data_type='choice'
        and not (definition.allowed_values ? scalar) then
        raise exception 'অনুমোদিত option নির্বাচন করুন: %',definition.display_name using errcode='22023';
      elsif definition.data_type='multi_choice' and case
        when jsonb_typeof(item.value)<>'array' then true
        else exists(select 1 from jsonb_array_elements_text(item.value) x
          where not (definition.allowed_values ? x))
      end then raise exception 'অনুমোদিত options নির্বাচন করুন: %',definition.display_name using errcode='22023';
      end if;
    end if;
    select value,version into old_value,next_version from public.own_product_attribute_values
      where product_id=p_product_id and attribute_id=item.key for update;
    if not found then old_value:=null; next_version:=0; end if;
    if old_value is distinct from item.value then
      next_version:=next_version+1;
      insert into public.own_product_attribute_history(product_id,attribute_id,before_value,after_value,version)
      values(p_product_id,item.key,old_value,item.value,next_version);
      insert into public.own_product_attribute_values(product_id,attribute_id,value,version)
      values(p_product_id,item.key,item.value,next_version)
      on conflict(product_id,attribute_id) do update set value=excluded.value,
        version=excluded.version,updated_by=auth.uid(),updated_at=now();
    end if;
  end loop;
  return private.admin_list_own_pim_attributes(p_product_id);
end $$;

create or replace function private.admin_list_own_product_media(p_product_id text)
returns setof public.own_product_media language plpgsql stable security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
 if not private.own_pim_product_allowed(p_product_id) then raise exception 'অনুমতি নেই' using errcode='42501'; end if;
 return query select * from public.own_product_media where product_id=p_product_id
   order by sort_order,created_at,id;
end $$;

create or replace function private.admin_save_own_product_media(
 p_media_id text,p_product_id text,p_media_type text,p_source_url text,p_alt_text text,
 p_source_name text,p_usage_rights text,p_rights_reference text,p_rights_expires_at date,
 p_sort_order integer,p_is_active boolean,p_expected_version integer
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v public.own_product_media%rowtype;
begin
 if not private.own_pim_product_allowed(p_product_id) then raise exception 'অনুমতি নেই' using errcode='42501'; end if;
 if p_media_type not in ('image','video','document') or p_usage_rights not in ('owned','licensed','permission_granted','public_domain','unknown')
   or p_source_url !~ '^https://' or nullif(btrim(p_source_name),'') is null then
   raise exception 'Media type, HTTPS source বা rights তথ্য সঠিক নয়' using errcode='22023';
 end if;
 if p_usage_rights<>'unknown' and p_usage_rights<>'owned' and nullif(btrim(coalesce(p_rights_reference,'')),'') is null then
   raise exception 'License/permission reference আবশ্যক' using errcode='22023';
 end if;
 if nullif(btrim(coalesce(p_media_id,'')),'') is null then
   if coalesce(p_expected_version,0)<>0 then raise exception 'নতুন media version শূন্য হতে হবে' using errcode='22023'; end if;
   insert into public.own_product_media(product_id,media_type,source_url,alt_text,source_name,
     usage_rights,rights_reference,rights_expires_at,sort_order,is_active)
   values(p_product_id,p_media_type,p_source_url,btrim(coalesce(p_alt_text,'')),btrim(p_source_name),
     p_usage_rights,nullif(btrim(coalesce(p_rights_reference,'')),''),p_rights_expires_at,
     coalesce(p_sort_order,0),coalesce(p_is_active,true)) returning * into v;
 else
   update public.own_product_media set media_type=p_media_type,source_url=p_source_url,
     alt_text=btrim(coalesce(p_alt_text,'')),source_name=btrim(p_source_name),usage_rights=p_usage_rights,
     rights_reference=nullif(btrim(coalesce(p_rights_reference,'')),''),
     rights_expires_at=p_rights_expires_at,sort_order=coalesce(p_sort_order,0),
     is_active=coalesce(p_is_active,true),version=version+1,updated_at=now()
   where id=p_media_id and product_id=p_product_id and version=p_expected_version returning * into v;
   if not found then raise exception 'Media পরিবর্তিত হয়েছে; reload করে চেষ্টা করুন' using errcode='40001'; end if;
 end if;
 return to_jsonb(v);
end $$;

create or replace function public.admin_list_own_pim_attributes(p_product_id text)
returns jsonb language sql stable security invoker set search_path=public,private,pg_temp
as $$ select private.admin_list_own_pim_attributes($1) $$;
create or replace function public.admin_save_own_pim_attribute(
 p_attribute_id text,p_category_id text,p_attribute_key text,p_display_name text,p_data_type text,
 p_allowed_values jsonb,p_is_required boolean,p_sort_order integer,p_expected_version integer
) returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_save_own_pim_attribute($1,$2,$3,$4,$5,$6,$7,$8,$9) $$;
create or replace function public.admin_save_own_pim_values(p_product_id text,p_values jsonb)
returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_save_own_pim_values($1,$2) $$;
create or replace function public.admin_list_own_product_media(p_product_id text)
returns setof public.own_product_media language sql stable security invoker set search_path=public,private,pg_temp
as $$ select * from private.admin_list_own_product_media($1) $$;
create or replace function public.admin_save_own_product_media(
 p_media_id text,p_product_id text,p_media_type text,p_source_url text,p_alt_text text,p_source_name text,
 p_usage_rights text,p_rights_reference text,p_rights_expires_at date,p_sort_order integer,
 p_is_active boolean,p_expected_version integer
) returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_save_own_product_media($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12) $$;

revoke all on function private.own_pim_history_trigger(), private.own_pim_product_allowed(text),
 private.admin_list_own_pim_attributes(text),
 private.admin_save_own_pim_attribute(text,text,text,text,text,jsonb,boolean,integer,integer),
 private.admin_save_own_pim_values(text,jsonb),
 private.admin_list_own_product_media(text),
 private.admin_save_own_product_media(text,text,text,text,text,text,text,text,date,integer,boolean,integer)
from public,anon;
grant execute on function private.admin_list_own_pim_attributes(text),
 private.admin_save_own_pim_attribute(text,text,text,text,text,jsonb,boolean,integer,integer),
 private.admin_save_own_pim_values(text,jsonb),
 private.admin_list_own_product_media(text),
 private.admin_save_own_product_media(text,text,text,text,text,text,text,text,date,integer,boolean,integer)
to authenticated;
revoke all on function public.admin_list_own_pim_attributes(text),
 public.admin_save_own_pim_attribute(text,text,text,text,text,jsonb,boolean,integer,integer),
 public.admin_save_own_pim_values(text,jsonb),public.admin_list_own_product_media(text),
 public.admin_save_own_product_media(text,text,text,text,text,text,text,text,date,integer,boolean,integer)
from public,anon;
grant execute on function public.admin_list_own_pim_attributes(text),
 public.admin_save_own_pim_attribute(text,text,text,text,text,jsonb,boolean,integer,integer),
 public.admin_save_own_pim_values(text,jsonb),public.admin_list_own_product_media(text),
 public.admin_save_own_product_media(text,text,text,text,text,text,text,text,date,integer,boolean,integer)
to authenticated;

comment on table public.own_product_attribute_definitions is 'Own Business-only PIM attribute dictionary and category mapping.';
comment on table public.own_product_media is 'Own Business-only product media metadata with source and usage-rights declarations; binary upload is a separate controlled workflow.';
