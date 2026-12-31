-- PII-masked Own OMS exports with explicit grant path and append-only export audit.
create table if not exists private.own_order_pii_export_grants (
  user_id uuid primary key references auth.users(id) on delete cascade,
  granted_by uuid not null references auth.users(id) on delete restrict,
  reason text not null check(length(btrim(reason)) between 3 and 500),
  granted_at timestamptz not null default now(),
  revoked_at timestamptz
);
revoke all on private.own_order_pii_export_grants from public,anon,authenticated;

create or replace function private.can_export_own_order_pii()
returns boolean language sql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
 select private.can_manage_orders() and exists(
   select 1 from private.own_order_pii_export_grants g
   where g.user_id=auth.uid() and g.revoked_at is null
 )
$$;

create table if not exists own_business.order_export_events (
  id uuid primary key default gen_random_uuid(),
  actor_id uuid not null default auth.uid() references auth.users(id) on delete restrict,
  columns text[] not null,
  filters jsonb not null default '{}'::jsonb check(jsonb_typeof(filters)='object'),
  row_count integer not null check(row_count between 0 and 1000),
  included_pii boolean not null default false,
  reason text not null check(length(btrim(reason)) between 3 and 500),
  occurred_at timestamptz not null default now()
);
alter table own_business.order_export_events enable row level security;
revoke all on own_business.order_export_events from public,anon,authenticated;
drop policy if exists own_order_export_events_read on own_business.order_export_events;
create policy own_order_export_events_read on own_business.order_export_events
for select to authenticated using(private.can_manage_orders());
create index if not exists own_order_export_events_actor_idx
 on own_business.order_export_events(actor_id,occurred_at desc);

create or replace function private.reject_own_order_export_event_mutation()
returns trigger language plpgsql
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$ begin raise exception 'Own order export audit is append-only' using errcode='55000'; end $$;
drop trigger if exists own_order_export_events_immutable on own_business.order_export_events;
create trigger own_order_export_events_immutable before update or delete on own_business.order_export_events
for each row execute function private.reject_own_order_export_event_mutation();

create or replace function private.admin_export_own_orders(
 p_status text default 'all',
 p_from timestamptz default null,
 p_to timestamptz default null,
 p_columns text[] default array['order_id','status','created_at','total_amount','item_count'],
 p_include_pii boolean default false,
 p_reason text default '',
 p_limit integer default 1000
) returns jsonb language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_allowed text[]:=array['order_id','status','created_at','total_amount','item_count','payment_method','customer_name','phone','address'];
        v_pii text[]:=array['customer_name','phone','address'];
        v_rows jsonb;v_count integer;v_total integer;v_truncated boolean;v_export_id uuid;v_has_pii boolean;
begin
 if not private.can_manage_orders() then raise exception 'Own order export permission denied' using errcode='42501'; end if;
 if p_limit<1 or p_limit>1000 or length(btrim(coalesce(p_reason,''))) not between 3 and 500 then
   raise exception 'Invalid export limit or missing reason' using errcode='22023';
 end if;
 if p_from is not null and p_to is not null and p_from>p_to then
   raise exception 'Export start date must not be after end date' using errcode='22023';
 end if;
 if p_columns is null or coalesce(array_length(p_columns,1),0)<1 or array_length(p_columns,1)>9
   or cardinality(p_columns)<>(select count(distinct c) from unnest(p_columns) c)
   or exists(select 1 from unnest(p_columns) c where not c=any(v_allowed)) then
   raise exception 'Export columns contain unsupported or duplicate values' using errcode='22023';
 end if;
 if not 'order_id'=any(p_columns) then raise exception 'Order ID is a required export column' using errcode='22023'; end if;
 v_has_pii:=p_columns && v_pii;
 if v_has_pii and (not p_include_pii or not private.can_export_own_order_pii()) then
   raise exception 'Sensitive customer export requires an explicit PII export grant' using errcode='42501';
 end if;
 if p_include_pii and not private.can_export_own_order_pii() then
   raise exception 'Sensitive customer export requires an explicit PII export grant' using errcode='42501';
 end if;

 with filtered as (
   select o.id,o.status,o.created_at,o.total_amount,o.payment_method,o.customer_name,o.phone,o.address,
     (select count(*)::integer from own_business.order_items oi where oi.order_id=o.id) item_count
   from own_business.orders o
   where (coalesce(p_status,'all') in ('','all') or lower(o.status)=lower(p_status))
     and (p_from is null or o.created_at>=p_from)
     and (p_to is null or o.created_at<=p_to)
   order by o.created_at desc,o.id desc
   limit p_limit+1
 )
 select count(*)::integer,
   coalesce(jsonb_agg(
     (select jsonb_object_agg(k,v) from jsonb_each(jsonb_build_object(
       'order_id',id,'status',status,'created_at',created_at,'total_amount',total_amount,
       'item_count',item_count,'payment_method',payment_method,
       'customer_name',customer_name,'phone',phone,'address',address
     )) e(k,v) where k=any(p_columns))
     order by created_at desc,id desc
   ) filter(where rn<=p_limit),'[]'::jsonb)
 into v_total,v_rows
 from (select filtered.*,row_number() over(order by created_at desc,id desc) rn from filtered) q;
 v_count:=least(v_total,p_limit);
 v_truncated:=v_total>p_limit;

 insert into own_business.order_export_events(actor_id,columns,filters,row_count,included_pii,reason)
 values(auth.uid(),p_columns,jsonb_build_object('status',coalesce(p_status,'all'),'from',p_from,'to',p_to),
   v_count,v_has_pii,btrim(p_reason)) returning id into v_export_id;
 return jsonb_build_object(
   'export_id',v_export_id,'columns',to_jsonb(p_columns),'rows',v_rows,
   'row_count',v_count,'truncated',v_truncated
 );
end $$;

create or replace function public.admin_export_own_orders(
 p_status text default 'all',p_from timestamptz default null,p_to timestamptz default null,
 p_columns text[] default array['order_id','status','created_at','total_amount','item_count'],
 p_include_pii boolean default false,p_reason text default '',p_limit integer default 1000
) returns jsonb language sql security invoker set search_path=public,private,own_business,pg_temp
as $$ select private.admin_export_own_orders($1,$2,$3,$4,$5,$6,$7) $$;

revoke all on function private.admin_export_own_orders(text,timestamptz,timestamptz,text[],boolean,text,integer),
 public.admin_export_own_orders(text,timestamptz,timestamptz,text[],boolean,text,integer) from public,anon;
grant execute on function private.admin_export_own_orders(text,timestamptz,timestamptz,text[],boolean,text,integer),
 public.admin_export_own_orders(text,timestamptz,timestamptz,text[],boolean,text,integer) to authenticated;

comment on table private.own_order_pii_export_grants is
'Explicit operator-level grant list for customer PII export. Grants are managed only through trusted database administration.';
comment on table own_business.order_export_events is
'Append-only audit of Own OMS exports including columns, filters, PII inclusion, row count, actor and reason.';
