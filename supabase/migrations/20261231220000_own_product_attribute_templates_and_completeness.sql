-- Own category-specific attribute templates and versioned product completeness snapshots.
create table if not exists public.own_product_attribute_templates (
  id text primary key default gen_random_uuid()::text,
  category_id text not null,
  name text not null,
  description text not null default '',
  required_attribute_ids jsonb not null default '[]'::jsonb
    check (jsonb_typeof(required_attribute_ids)='array'),
  version integer not null default 1 check(version>0),
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint own_pim_template_name check(length(btrim(name)) between 1 and 100)
);
create unique index if not exists own_pim_one_active_template_per_category
  on public.own_product_attribute_templates(category_id) where is_active;
create table if not exists public.own_product_attribute_template_history (
  id bigint generated always as identity primary key,
  template_id text not null references public.own_product_attribute_templates(id) on delete restrict,
  before_state jsonb,
  after_state jsonb not null,
  version integer not null,
  actor_id uuid not null default auth.uid(),
  occurred_at timestamptz not null default now()
);
create table if not exists public.own_product_pim_completeness_snapshots (
  id bigint generated always as identity primary key,
  product_id text not null references public.products(id) on delete restrict,
  category_id text,
  template_id text references public.own_product_attribute_templates(id) on delete restrict,
  template_version integer not null default 0,
  required_count integer not null,
  completed_count integer not null,
  missing_attribute_ids jsonb not null check(jsonb_typeof(missing_attribute_ids)='array'),
  completeness_percent numeric(5,2) not null check(completeness_percent between 0 and 100),
  rule_fingerprint text not null,
  actor_id uuid not null default auth.uid(),
  evaluated_at timestamptz not null default now()
);
create index if not exists own_product_pim_completeness_product_idx
  on public.own_product_pim_completeness_snapshots(product_id,evaluated_at desc);

alter table public.own_product_attribute_templates enable row level security;
alter table public.own_product_attribute_template_history enable row level security;
alter table public.own_product_pim_completeness_snapshots enable row level security;
revoke all on public.own_product_attribute_templates,public.own_product_attribute_template_history,
 public.own_product_pim_completeness_snapshots from public,anon,authenticated;
grant select on public.own_product_attribute_templates,public.own_product_attribute_template_history,
 public.own_product_pim_completeness_snapshots to authenticated;
drop policy if exists own_pim_templates_read on public.own_product_attribute_templates;
create policy own_pim_templates_read on public.own_product_attribute_templates
for select to authenticated using(private.can_manage_products());
drop policy if exists own_pim_template_history_read on public.own_product_attribute_template_history;
create policy own_pim_template_history_read on public.own_product_attribute_template_history
for select to authenticated using(private.can_manage_products());
drop policy if exists own_pim_completeness_read on public.own_product_pim_completeness_snapshots;
create policy own_pim_completeness_read on public.own_product_pim_completeness_snapshots
for select to authenticated using(private.own_pim_product_allowed(product_id));

create or replace function private.own_pim_template_history_trigger()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  insert into public.own_product_attribute_template_history(template_id,before_state,after_state,version)
  values(new.id,case when tg_op='INSERT' then null else to_jsonb(old) end,to_jsonb(new),new.version);
  return new;
end $$;
drop trigger if exists own_pim_template_history_write on public.own_product_attribute_templates;
create trigger own_pim_template_history_write after insert or update
on public.own_product_attribute_templates for each row execute function private.own_pim_template_history_trigger();

create or replace function private.admin_save_own_product_attribute_template(
 p_template_id text,p_category_id text,p_name text,p_description text,
 p_required_attribute_ids jsonb,p_expected_version integer
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v public.own_product_attribute_templates%rowtype; item text;
begin
  if not private.can_manage_products() then raise exception 'অনুমতি নেই' using errcode='42501'; end if;
  if nullif(btrim(p_category_id),'') is null or nullif(btrim(p_name),'') is null or
     jsonb_typeof(p_required_attribute_ids)<>'array' or p_expected_version is null or p_expected_version<0 then
    raise exception 'Template fields সঠিক নয়' using errcode='22023';
  end if;
  for item in select jsonb_array_elements_text(p_required_attribute_ids) loop
    if not exists(select 1 from public.own_product_attribute_definitions d
      where d.id=item and d.is_active and (d.category_id is null or d.category_id=p_category_id)) then
      raise exception 'Template-এ অজানা বা category-বহির্ভূত attribute আছে' using errcode='22023';
    end if;
  end loop;
  if jsonb_array_length(p_required_attribute_ids) <>
     (select count(distinct jsonb_array_elements_text) from jsonb_array_elements_text(p_required_attribute_ids)) then
    raise exception 'একই attribute একাধিকবার দেওয়া যাবে না' using errcode='22023';
  end if;
  if nullif(btrim(coalesce(p_template_id,'')),'') is null then
    if p_expected_version<>0 then raise exception 'নতুন template version শূন্য হতে হবে' using errcode='22023'; end if;
    insert into public.own_product_attribute_templates(category_id,name,description,required_attribute_ids)
    values(btrim(p_category_id),btrim(p_name),btrim(coalesce(p_description,'')),p_required_attribute_ids)
    returning * into v;
  else
    update public.own_product_attribute_templates set
      category_id=btrim(p_category_id),name=btrim(p_name),description=btrim(coalesce(p_description,'')),
      required_attribute_ids=p_required_attribute_ids,version=version+1,updated_at=now()
    where id=p_template_id and version=p_expected_version returning * into v;
    if not found then raise exception 'Template পরিবর্তিত হয়েছে; reload করে আবার চেষ্টা করুন' using errcode='40001'; end if;
  end if;
  return to_jsonb(v);
end $$;

create or replace function private.admin_get_own_product_pim_overview(p_product_id text)
returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_category text; v_template public.own_product_attribute_templates%rowtype;
        v_required jsonb; v_missing jsonb; v_required_count integer; v_completed integer;
        v_percent numeric(5,2); v_fingerprint text; v_snapshot public.own_product_pim_completeness_snapshots%rowtype;
begin
  if not private.own_pim_product_allowed(p_product_id) then
    raise exception 'Own PIM permission denied' using errcode='42501';
  end if;
  select category_id into v_category from public.products where id=p_product_id and supplier_id='own';
  select * into v_template from public.own_product_attribute_templates
    where category_id=coalesce(v_category,'') and is_active limit 1;
  if found then
    v_required:=v_template.required_attribute_ids;
  else
    select coalesce(jsonb_agg(d.id order by d.sort_order,d.display_name),'[]'::jsonb)
      into v_required from public.own_product_attribute_definitions d
      where d.is_active and d.is_required and (d.category_id is null or d.category_id=v_category);
  end if;

  select count(*)::integer into v_required_count
    from jsonb_array_elements_text(v_required);
  select coalesce(jsonb_agg(required.id),'[]'::jsonb)
    into v_missing
  from jsonb_array_elements_text(v_required) required(id)
  where not exists(
    select 1 from public.own_product_attribute_values val
    where val.product_id=p_product_id and val.attribute_id=required.id
      and val.value<>'null'::jsonb and val.value<>'""'::jsonb
      and case when jsonb_typeof(val.value)='array' then jsonb_array_length(val.value)>0 else true end
  );
  v_completed:=greatest(v_required_count-jsonb_array_length(v_missing),0);
  v_percent:=case when v_required_count=0 then 100 else round(v_completed*100.0/v_required_count,2) end;
  v_fingerprint:=md5(jsonb_build_object(
    'category_id',v_category,'template_id',v_template.id,'template_version',coalesce(v_template.version,0),
    'required',v_required,'missing',v_missing
  )::text);
  select * into v_snapshot from public.own_product_pim_completeness_snapshots
    where product_id=p_product_id order by evaluated_at desc,id desc limit 1;
  if not found or v_snapshot.rule_fingerprint<>v_fingerprint then
    insert into public.own_product_pim_completeness_snapshots(
      product_id,category_id,template_id,template_version,required_count,completed_count,
      missing_attribute_ids,completeness_percent,rule_fingerprint
    ) values(p_product_id,v_category,v_template.id,coalesce(v_template.version,0),
      v_required_count,v_completed,v_missing,v_percent,v_fingerprint) returning * into v_snapshot;
  end if;
  return jsonb_build_object(
    'category_id',v_category,
    'template',case when v_template.id is null then null else to_jsonb(v_template) end,
    'completeness',jsonb_build_object(
      'product_id',v_snapshot.product_id,'template_id',v_snapshot.template_id,
      'template_version',v_snapshot.template_version,'required_count',v_snapshot.required_count,
      'completed_count',v_snapshot.completed_count,'missing_attribute_ids',v_snapshot.missing_attribute_ids,
      'completeness_percent',v_snapshot.completeness_percent,'evaluated_at',v_snapshot.evaluated_at
    )
  );
end $$;

create or replace function public.admin_save_own_product_attribute_template(
 p_template_id text,p_category_id text,p_name text,p_description text,
 p_required_attribute_ids jsonb,p_expected_version integer
) returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_save_own_product_attribute_template($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_get_own_product_pim_overview(p_product_id text)
returns jsonb language sql security invoker set search_path=public,private,pg_temp
as $$ select private.admin_get_own_product_pim_overview($1) $$;

revoke all on function private.own_pim_template_history_trigger(),
 private.admin_save_own_product_attribute_template(text,text,text,text,jsonb,integer),
 private.admin_get_own_product_pim_overview(text),
 public.admin_save_own_product_attribute_template(text,text,text,text,jsonb,integer),
 public.admin_get_own_product_pim_overview(text) from public,anon;
grant execute on function private.admin_save_own_product_attribute_template(text,text,text,text,jsonb,integer),
 private.admin_get_own_product_pim_overview(text),
 public.admin_save_own_product_attribute_template(text,text,text,text,jsonb,integer),
 public.admin_get_own_product_pim_overview(text) to authenticated;

comment on table public.own_product_attribute_templates is
'Own category-specific PIM required attribute templates with optimistic version and immutable history.';
comment on table public.own_product_pim_completeness_snapshots is
'Versioned, immutable rule-fingerprint snapshots of Own product required attribute completeness.';
