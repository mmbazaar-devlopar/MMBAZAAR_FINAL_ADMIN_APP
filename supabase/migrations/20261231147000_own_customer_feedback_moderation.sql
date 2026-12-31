-- Own Business customer feedback and product review moderation.
create table if not exists own_business.customer_feedback (
  id uuid primary key default gen_random_uuid(),
  customer_key text not null references own_business.customer_profiles(customer_key) on delete restrict,
  order_id text not null default '',
  product_id text not null default '',
  rating smallint not null check (rating between 1 and 5),
  comment text not null default '',
  source text not null check (source in ('website','android_app','phone','social','imported','other')),
  status text not null default 'pending' check (status in ('pending','approved','rejected')),
  created_by uuid not null references auth.users(id),
  reviewed_by uuid references auth.users(id),
  reviewed_at timestamptz,
  review_reason text not null default '',
  created_at timestamptz not null default now(),
  check (length(comment)<=4000)
);
create index if not exists own_customer_feedback_moderation_idx
  on own_business.customer_feedback(status,created_at desc);
create index if not exists own_customer_feedback_product_idx
  on own_business.customer_feedback(product_id,status,created_at desc);
alter table own_business.customer_feedback enable row level security;
revoke all on own_business.customer_feedback from public,anon,authenticated;

create or replace function private.admin_record_own_customer_feedback(
  p_customer_key text,p_rating integer,p_comment text,p_source text,
  p_order_id text default '',p_product_id text default ''
) returns uuid
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_id uuid:=gen_random_uuid();
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if not private.own_customer_key_exists(p_customer_key) then raise exception 'Own customer identity not found' using errcode='P0002'; end if;
  if p_rating not between 1 and 5 or p_source not in ('website','android_app','phone','social','imported','other')
    or length(coalesce(p_comment,''))>4000 then raise exception 'Invalid customer feedback' using errcode='22023'; end if;
  if nullif(btrim(coalesce(p_order_id,'')),'')<>'' then
    if not private.own_order_matches_customer(p_order_id,p_customer_key) then
      raise exception 'Feedback order does not belong to this Own customer' using errcode='42501';
    end if;
    if nullif(btrim(coalesce(p_product_id,'')),'')<>'' and not exists(
      select 1 from public.orders o,
        jsonb_array_elements(case when jsonb_typeof(o.items)='array' then o.items else '[]'::jsonb end) item
      where o.id::text=p_order_id and item->>'id'=p_product_id
        and exists(select 1 from public.products p where p.id=p_product_id and p.supplier_id='own')
    ) then raise exception 'Reviewed product is not part of the Own order' using errcode='22023'; end if;
  elsif nullif(btrim(coalesce(p_product_id,'')),'')<>'' then
    raise exception 'Product review must reference an Own order' using errcode='22023';
  end if;
  insert into own_business.customer_feedback(id,customer_key,order_id,product_id,rating,comment,source,created_by)
  values(v_id,p_customer_key,left(coalesce(p_order_id,''),200),left(coalesce(p_product_id,''),120),
    p_rating,left(coalesce(p_comment,''),4000),p_source,auth.uid());
  insert into own_business.customer_crm_audit(customer_key,entity_type,entity_id,action,actor_id)
  values(p_customer_key,'customer_feedback',v_id::text,'submitted',auth.uid());
  return v_id;
end;
$$;

create or replace function private.admin_review_own_customer_feedback(
  p_feedback_id uuid,p_approve boolean,p_reason text
) returns void language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_feedback own_business.customer_feedback%rowtype;
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if length(btrim(coalesce(p_reason,'')))<4 then raise exception 'Feedback review reason is required' using errcode='22023'; end if;
  select * into v_feedback from own_business.customer_feedback where id=p_feedback_id and status='pending' for update;
  if not found then raise exception 'Pending feedback not found' using errcode='P0002'; end if;
  if v_feedback.created_by=auth.uid() then raise exception 'Feedback author cannot moderate their own submission' using errcode='42501'; end if;
  update own_business.customer_feedback set status=case when p_approve then 'approved' else 'rejected' end,
    reviewed_by=auth.uid(),reviewed_at=now(),review_reason=left(p_reason,2000) where id=p_feedback_id;
  insert into own_business.customer_crm_audit(customer_key,entity_type,entity_id,action,actor_id,details)
  values(v_feedback.customer_key,'customer_feedback',p_feedback_id::text,
    case when p_approve then 'approved' else 'rejected' end,auth.uid(),jsonb_build_object('reason',p_reason));
end;
$$;

create or replace function private.admin_get_own_customer_feedback(p_status text default 'all')
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if not private.can_manage_orders() then raise exception 'Order management permission required' using errcode='42501'; end if;
  if p_status not in ('all','pending','approved','rejected') then raise exception 'Invalid feedback filter' using errcode='22023'; end if;
  return coalesce((select jsonb_agg(to_jsonb(f) order by f.created_at desc)
    from own_business.customer_feedback f where p_status='all' or f.status=p_status),'[]'::jsonb);
end;
$$;

revoke all on function private.admin_record_own_customer_feedback(text,integer,text,text,text,text),
  private.admin_review_own_customer_feedback(uuid,boolean,text),
  private.admin_get_own_customer_feedback(text)
from public,anon,authenticated;
grant execute on function private.admin_record_own_customer_feedback(text,integer,text,text,text,text),
  private.admin_review_own_customer_feedback(uuid,boolean,text),
  private.admin_get_own_customer_feedback(text)
to authenticated;

create or replace function public.admin_record_own_customer_feedback(p_customer_key text,p_rating integer,p_comment text,p_source text,p_order_id text default '',p_product_id text default '')
returns uuid language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_record_own_customer_feedback($1,$2,$3,$4,$5,$6) $$;
create or replace function public.admin_review_own_customer_feedback(p_feedback_id uuid,p_approve boolean,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_review_own_customer_feedback($1,$2,$3) $$;
create or replace function public.admin_get_own_customer_feedback(p_status text default 'all')
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_customer_feedback($1) $$;
revoke all on function public.admin_record_own_customer_feedback(text,integer,text,text,text,text),
  public.admin_review_own_customer_feedback(uuid,boolean,text),
  public.admin_get_own_customer_feedback(text)
from public,anon;
grant execute on function public.admin_record_own_customer_feedback(text,integer,text,text,text,text),
  public.admin_review_own_customer_feedback(uuid,boolean,text),
  public.admin_get_own_customer_feedback(text)
to authenticated;
