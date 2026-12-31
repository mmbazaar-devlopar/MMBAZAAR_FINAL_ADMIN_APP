-- Safe Own product duplicate detection and dependency-free soft merge with immutable audit.
create table if not exists own_business.product_merge_registry (
  source_product_id text primary key references own_business.products(id) on delete restrict,
  target_product_id text not null references own_business.products(id) on delete restrict,
  reason text not null check(length(btrim(reason)) between 3 and 500),
  merged_by uuid not null default auth.uid(),
  merged_at timestamptz not null default now(),
  check(source_product_id<>target_product_id)
);
create table if not exists own_business.product_merge_history (
  id bigint generated always as identity primary key,
  source_product_id text not null,
  target_product_id text not null,
  event_type text not null check(event_type in ('merged')),
  reason text not null,
  before_state jsonb not null check(jsonb_typeof(before_state)='object'),
  after_state jsonb not null check(jsonb_typeof(after_state)='object'),
  actor_id uuid not null default auth.uid(),
  occurred_at timestamptz not null default now()
);
alter table own_business.product_merge_registry enable row level security;
alter table own_business.product_merge_history enable row level security;
revoke all on own_business.product_merge_registry,own_business.product_merge_history
from public,anon,authenticated;
grant select on own_business.product_merge_registry,own_business.product_merge_history to authenticated;
drop policy if exists own_product_merge_registry_read on own_business.product_merge_registry;
create policy own_product_merge_registry_read on own_business.product_merge_registry
for select to authenticated using(private.can_manage_products());
drop policy if exists own_product_merge_history_read on own_business.product_merge_history;
create policy own_product_merge_history_read on own_business.product_merge_history
for select to authenticated using(private.can_manage_products());

create or replace function private.admin_list_own_product_duplicate_candidates(
 p_category_id text,p_limit integer default 50
) returns table(
 source_product_id text,source_title text,source_brand text,
 target_product_id text,target_title text,target_brand text,match_type text
)
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
 if not private.can_manage_products() or p_limit<1 or p_limit>100 then
   raise exception 'Own product duplicate search access denied' using errcode='42501';
 end if;
 return query
 select source.id,source.title,coalesce(source.brand,''),
        target.id,target.title,coalesce(target.brand,''),'normalized_title_brand_category'
 from own_business.products source
 join own_business.products target on target.id>source.id
   and target.category_id=source.category_id
   and lower(regexp_replace(btrim(target.title),'\s+',' ','g'))=
       lower(regexp_replace(btrim(source.title),'\s+',' ','g'))
   and lower(btrim(coalesce(target.brand,'')))=lower(btrim(coalesce(source.brand,'')))
 where source.category_id=p_category_id and source.supplier_id='own'
   and target.supplier_id='own' and source.is_active and target.is_active
   and not exists(select 1 from own_business.product_merge_registry m
     where m.source_product_id=source.id or m.source_product_id=target.id)
 order by source.title,source.id,target.id limit p_limit;
end $$;

create or replace function private.admin_preview_own_product_merge(
 p_source_product_id text,p_target_product_id text
) returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare s own_business.products%rowtype; t own_business.products%rowtype;
        blockers jsonb:='[]'::jsonb; counts jsonb;
begin
 if not private.can_manage_products() then raise exception 'Own product merge permission denied' using errcode='42501'; end if;
 select * into s from own_business.products where id=p_source_product_id and supplier_id='own';
 select * into t from own_business.products where id=p_target_product_id and supplier_id='own';
 if not found or s.id is null or t.id is null then raise exception 'Both products must belong to Own Business' using errcode='P0002'; end if;
 if s.id=t.id then raise exception 'Source and target must be different products' using errcode='22023'; end if;
 if not s.is_active or not t.is_active then blockers:=blockers||jsonb_build_array('Both source and target products must be active'); end if;
 if s.category_id is distinct from t.category_id then blockers:=blockers||jsonb_build_array('Products must belong to the same category'); end if;
 if lower(regexp_replace(btrim(s.title),'\s+',' ','g'))<>lower(regexp_replace(btrim(t.title),'\s+',' ','g'))
   or lower(btrim(coalesce(s.brand,'')))<>lower(btrim(coalesce(t.brand,''))) then
   blockers:=blockers||jsonb_build_array('Normalized title and brand do not match');
 end if;
 if exists(select 1 from own_business.product_merge_registry where source_product_id in (s.id,t.id)) then
   blockers:=blockers||jsonb_build_array('A source or target product is already part of a merge');
 end if;

 select jsonb_build_object(
   'stock',s.stock,
   'variants',(select count(*) from public.own_product_variants v where v.product_id=s.id),
   'attribute_values',(select count(*) from public.own_product_attribute_values a where a.product_id=s.id),
   'media',(select count(*) from public.own_product_media m where m.product_id=s.id),
   'media_assets',(select count(*) from public.own_product_media_assets a where a.product_id=s.id),
   'order_items',(select count(*) from own_business.order_items oi where oi.product_id=s.id),
   'inventory_purchases',(select count(*) from own_business.inventory_purchases ip where ip.product_id=s.id),
   'inventory_adjustments',(select count(*) from own_business.inventory_adjustments ia where ia.product_id=s.id),
   'active_import_rows',(select count(*) from public.own_product_pim_import_job_rows r
      join public.own_product_pim_import_jobs j on j.id=r.job_id
      where r.product_id=s.id and j.status in ('previewed','applying'))
 ) into counts;

 if coalesce((counts->>'stock')::numeric,0)<>0 then blockers:=blockers||jsonb_build_array('Source product has stock; inventory must be reconciled separately'); end if;
 if (counts->>'variants')::integer>0 then blockers:=blockers||jsonb_build_array('Source product has variants; variant registry merge is not supported in this safe workflow'); end if;
 if (counts->>'attribute_values')::integer>0 then blockers:=blockers||jsonb_build_array('Source product has PIM attribute values; transfer requires a dedicated attribute conflict review'); end if;
 if (counts->>'media')::integer>0 or (counts->>'media_assets')::integer>0 then blockers:=blockers||jsonb_build_array('Source product has media records; media rights/asset transfer requires separate review'); end if;
 if (counts->>'order_items')::integer>0 then blockers:=blockers||jsonb_build_array('Source product is referenced by historical order items; order snapshots are preserved and cannot be reassigned here'); end if;
 if (counts->>'inventory_purchases')::integer>0 or (counts->>'inventory_adjustments')::integer>0 then blockers:=blockers||jsonb_build_array('Source product has inventory ledger history; stock ledger transfer is not supported in this workflow'); end if;
 if (counts->>'active_import_rows')::integer>0 then blockers:=blockers||jsonb_build_array('Source product is referenced by an active import job'); end if;

 return jsonb_build_object(
   'source_product_id',s.id,'source_title',s.title,'target_product_id',t.id,'target_title',t.title,
   'category_id',s.category_id,'dependency_counts',counts,
   'blockers',blockers,'can_merge',jsonb_array_length(blockers)=0
 );
end $$;

create or replace function private.admin_merge_own_products(
 p_source_product_id text,p_target_product_id text,p_reason text
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare s own_business.products%rowtype; preview jsonb; before_state jsonb; after_state jsonb;
begin
 if not private.can_manage_products() then raise exception 'Own product merge permission denied' using errcode='42501'; end if;
 if length(btrim(coalesce(p_reason,'')))<3 or length(btrim(p_reason))>500 then
   raise exception 'Merge reason must contain 3–500 characters' using errcode='22023';
 end if;
 perform 1 from own_business.products where id in (p_source_product_id,p_target_product_id) for update;
 preview:=private.admin_preview_own_product_merge(p_source_product_id,p_target_product_id);
 if not coalesce((preview->>'can_merge')::boolean,false) then
   raise exception 'Product merge blocked by dependency or identity conflicts' using errcode='22023',detail=preview->'blockers';
 end if;
 select * into s from own_business.products where id=p_source_product_id;
 before_state:=jsonb_build_object(
   'id',s.id,'title',s.title,'brand',s.brand,'category_id',s.category_id,
   'is_active',s.is_active,'stock',s.stock,'price',s.price,'old_price',s.old_price
 );
 update own_business.products set is_active=false,updated_at=now()
 where id=p_source_product_id and supplier_id='own' and is_active;
 if not found then raise exception 'Source product changed during merge preview; reload and retry' using errcode='40001'; end if;
 after_state:=before_state||jsonb_build_object(
   'is_active',false,'merged_into_product_id',p_target_product_id
 );
 insert into own_business.product_merge_registry(source_product_id,target_product_id,reason)
 values(p_source_product_id,p_target_product_id,btrim(p_reason));
 insert into own_business.product_merge_history(
   source_product_id,target_product_id,event_type,reason,before_state,after_state
 ) values(p_source_product_id,p_target_product_id,'merged',btrim(p_reason),before_state,after_state);
 return jsonb_build_object(
   'source_product_id',p_source_product_id,'target_product_id',p_target_product_id,
   'status','merged','before_state',before_state,'after_state',after_state
 );
end $$;

create or replace function public.admin_list_own_product_duplicate_candidates(p_category_id text,p_limit integer default 50)
returns table(source_product_id text,source_title text,source_brand text,target_product_id text,target_title text,target_brand text,match_type text)
language sql stable security invoker set search_path=public,private,own_business,pg_temp
as $$ select * from private.admin_list_own_product_duplicate_candidates($1,$2) $$;
create or replace function public.admin_preview_own_product_merge(p_source_product_id text,p_target_product_id text)
returns jsonb language sql stable security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_preview_own_product_merge($1,$2) $$;
create or replace function public.admin_merge_own_products(p_source_product_id text,p_target_product_id text,p_reason text)
returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_merge_own_products($1,$2,$3) $$;

revoke all on function private.admin_list_own_product_duplicate_candidates(text,integer),
 private.admin_preview_own_product_merge(text,text),
 private.admin_merge_own_products(text,text,text),
 public.admin_list_own_product_duplicate_candidates(text,integer),
 public.admin_preview_own_product_merge(text,text),
 public.admin_merge_own_products(text,text,text) from public,anon;
grant execute on function private.admin_list_own_product_duplicate_candidates(text,integer),
 private.admin_preview_own_product_merge(text,text),
 private.admin_merge_own_products(text,text,text),
 public.admin_list_own_product_duplicate_candidates(text,integer),
 public.admin_preview_own_product_merge(text,text),
 public.admin_merge_own_products(text,text,text) to authenticated;

comment on table own_business.product_merge_registry is
'Soft merge mapping for dependency-free Own duplicate products. Source rows remain present and inactive; no historical order or inventory references are rewritten.';
comment on table own_business.product_merge_history is
'Append-only before/after audit for safe Own product soft merges.';
