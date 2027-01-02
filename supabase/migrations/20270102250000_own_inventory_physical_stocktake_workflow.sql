-- Own physical stocktake workflow foundation. Expected quantities stay server-side.
create table if not exists private.own_stocktake_sessions(
 id uuid primary key default gen_random_uuid(),
 bin_id uuid not null references own_business.warehouse_locations(id) on delete restrict,
 purpose text not null check(length(btrim(purpose)) between 3 and 500),
 status text not null default 'counting' check(status in('counting','review','approved','applied')),
 started_by uuid not null references auth.users(id), started_at timestamptz not null default now(),
 approved_by uuid references auth.users(id), approved_at timestamptz, applied_at timestamptz
);
create table if not exists private.own_stocktake_lines(
 id uuid primary key default gen_random_uuid(),
 session_id uuid not null references private.own_stocktake_sessions(id) on delete restrict,
 product_id text not null references own_business.products(id) on delete restrict,
 product_title text not null, aggregate_snapshot integer not null check(aggregate_snapshot>=0),
 bin_snapshot integer not null check(bin_snapshot>=0),
 first_count integer check(first_count>=0), first_counter uuid references auth.users(id),
 recount integer check(recount>=0), recount_counter uuid references auth.users(id),
 final_count integer check(final_count>=0), investigator uuid references auth.users(id),
 investigation_reason text, approved_count integer check(approved_count>=0),
 status text not null default 'pending' check(status in('pending','recount','investigation','approval','approved','applied')),
 adjustment_id uuid, applied_at timestamptz, unique(session_id,product_id)
);
create table if not exists private.own_stocktake_events(
 id uuid primary key default gen_random_uuid(),
 session_id uuid not null references private.own_stocktake_sessions(id),
 line_id uuid references private.own_stocktake_lines(id),
 event_type text not null, actor_id uuid not null references auth.users(id),
 quantity integer, reason text, details jsonb not null default '{}'::jsonb, created_at timestamptz not null default now()
);
alter table private.own_stocktake_sessions enable row level security;
alter table private.own_stocktake_lines enable row level security;
alter table private.own_stocktake_events enable row level security;
revoke all on private.own_stocktake_sessions,private.own_stocktake_lines,private.own_stocktake_events from public,anon,authenticated;
create or replace function private.prevent_own_stocktake_event_mutation()
returns trigger language plpgsql set search_path=pg_catalog,pg_temp
as $$ begin raise exception 'Stocktake events are append-only' using errcode='55000'; end $$;
drop trigger if exists own_stocktake_events_immutable on private.own_stocktake_events;
create trigger own_stocktake_events_immutable before update or delete on private.own_stocktake_events
for each row execute function private.prevent_own_stocktake_event_mutation();

create or replace function private.admin_start_own_stocktake(p_bin_id uuid,p_purpose text)
returns jsonb language plpgsql security definer set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_session uuid; v_count integer;
begin
 if not private.can_manage_products() then raise exception 'Inventory permission required' using errcode='42501'; end if;
 if p_bin_id is null or length(btrim(coalesce(p_purpose,''))) not between 3 and 500 then raise exception 'Bin and purpose required' using errcode='22023'; end if;
 perform 1 from own_business.warehouse_locations l join own_business.warehouses w on w.id=l.warehouse_id
 where l.id=p_bin_id and l.location_type='bin' and l.status='active' and w.status='active' for share of l,w;
 if not found then raise exception 'Active Own bin required' using errcode='55000'; end if;
 if exists(select 1 from private.own_stocktake_sessions where bin_id=p_bin_id and status<>'applied') then
  raise exception 'Unfinished stocktake exists for this bin' using errcode='23505'; end if;
 insert into private.own_stocktake_sessions(bin_id,purpose,started_by) values(p_bin_id,btrim(p_purpose),auth.uid()) returning id into v_session;
 insert into private.own_stocktake_lines(session_id,product_id,product_title,aggregate_snapshot,bin_snapshot)
 select v_session,p.id,p.title,coalesce(p.stock,0),private.own_bin_stock_balance(p_bin_id,p.id)
 from own_business.products p where p.supplier_id='own' order by lower(p.title),p.id;
 get diagnostics v_count=row_count;
 insert into private.own_stocktake_events(session_id,event_type,actor_id,reason,details)
 values(v_session,'session_started',auth.uid(),btrim(p_purpose),jsonb_build_object('bin_id',p_bin_id,'lines',v_count));
 return jsonb_build_object('session_id',v_session,'line_count',v_count,'status','counting');
end $$;

create or replace function private.admin_get_own_stocktake(p_session_id uuid)
returns jsonb language plpgsql stable security definer set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_session jsonb; v_lines jsonb;
begin
 if not private.can_manage_products() then raise exception 'Inventory permission required' using errcode='42501'; end if;
 select to_jsonb(s) into v_session from private.own_stocktake_sessions s where id=p_session_id;
 if v_session is null then raise exception 'Stocktake not found' using errcode='P0002'; end if;
 select coalesce(jsonb_agg(jsonb_build_object('line_id',id,'product_id',product_id,'product_title',product_title,
 'status',status,'first_count',first_count,'recount',recount,'final_count',final_count,'approved_count',approved_count)
 order by lower(product_title),product_id),'[]'::jsonb) into v_lines
 from private.own_stocktake_lines where session_id=p_session_id;
 return jsonb_build_object('session',v_session,'lines',v_lines);
end $$;

create or replace function private.admin_submit_own_stocktake_count(p_line_id uuid,p_quantity integer)
returns jsonb language plpgsql security definer set search_path=pg_catalog,public,private,pg_temp
as $$
declare l private.own_stocktake_lines%rowtype; v_status text;
begin
 if not private.can_manage_products() then raise exception 'Inventory permission required' using errcode='42501'; end if;
 if p_quantity is null or p_quantity<0 then raise exception 'Count must be zero or greater' using errcode='22023'; end if;
 select * into l from private.own_stocktake_lines where id=p_line_id for update;
 if not found or l.status<>'pending' then raise exception 'Initial count not allowed' using errcode='55000'; end if;
 v_status:=case when p_quantity=l.bin_snapshot then 'approval' else 'recount' end;
 update private.own_stocktake_lines set first_count=p_quantity,first_counter=auth.uid(),status=v_status where id=p_line_id;
 insert into private.own_stocktake_events(session_id,line_id,event_type,actor_id,quantity)
 values(l.session_id,p_line_id,'blind_count_submitted',auth.uid(),p_quantity);
 return jsonb_build_object('status',v_status);
end $$;

create or replace function private.admin_submit_own_stocktake_recount(p_line_id uuid,p_quantity integer)
returns jsonb language plpgsql security definer set search_path=pg_catalog,public,private,pg_temp
as $$
declare l private.own_stocktake_lines%rowtype; v_status text;
begin
 if not private.can_manage_products() then raise exception 'Inventory permission required' using errcode='42501'; end if;
 if p_quantity is null or p_quantity<0 then raise exception 'Recount must be zero or greater' using errcode='22023'; end if;
 select * into l from private.own_stocktake_lines where id=p_line_id for update;
 if not found or l.status<>'recount' or l.first_counter=auth.uid() then raise exception 'Independent recount required' using errcode='42501'; end if;
 v_status:=case when p_quantity<>l.first_count then 'investigation' else 'approval' end;
 update private.own_stocktake_lines set recount=p_quantity,recount_counter=auth.uid(),status=v_status where id=p_line_id;
 insert into private.own_stocktake_events(session_id,line_id,event_type,actor_id,quantity)
 values(l.session_id,p_line_id,'independent_recount_submitted',auth.uid(),p_quantity);
 return jsonb_build_object('status',v_status);
end $$;

create or replace function private.admin_resolve_own_stocktake_investigation(p_line_id uuid,p_final_quantity integer,p_reason text)
returns jsonb language plpgsql security definer set search_path=pg_catalog,public,private,pg_temp
as $$
declare l private.own_stocktake_lines%rowtype;
begin
 if not private.can_manage_products() then raise exception 'Inventory permission required' using errcode='42501'; end if;
 if p_final_quantity is null or p_final_quantity<0 or length(btrim(coalesce(p_reason,''))) not between 10 and 1000 then raise exception 'Final count and investigation reason required' using errcode='22023'; end if;
 select * into l from private.own_stocktake_lines where id=p_line_id for update;
 if not found or l.status<>'investigation' or auth.uid() in(l.first_counter,l.recount_counter) then raise exception 'Independent investigation required' using errcode='42501'; end if;
 update private.own_stocktake_lines set final_count=p_final_quantity,investigator=auth.uid(),investigation_reason=btrim(p_reason),status='approval' where id=p_line_id;
 insert into private.own_stocktake_events(session_id,line_id,event_type,actor_id,quantity,reason)
 values(l.session_id,p_line_id,'investigation_resolved',auth.uid(),p_final_quantity,btrim(p_reason));
 return jsonb_build_object('status','approval');
end $$;

create or replace function private.admin_approve_own_stocktake_line(p_line_id uuid,p_reason text)
returns jsonb language plpgsql security definer set search_path=pg_catalog,public,private,pg_temp
as $$
declare l private.own_stocktake_lines%rowtype; v_count integer;
begin
 if not private.can_manage_products() then raise exception 'Inventory approval permission required' using errcode='42501'; end if;
 if length(btrim(coalesce(p_reason,''))) not between 10 and 1000 then raise exception 'Approval reason required' using errcode='22023'; end if;
 select * into l from private.own_stocktake_lines where id=p_line_id for update;
 if not found or l.status<>'approval' or auth.uid()=coalesce(l.investigator,l.recount_counter,l.first_counter) then raise exception 'Independent approval required' using errcode='42501'; end if;
 v_count:=coalesce(l.final_count,l.recount,l.first_count);
 update private.own_stocktake_lines set approved_count=v_count,status='approved' where id=p_line_id;
 insert into private.own_stocktake_events(session_id,line_id,event_type,actor_id,quantity,reason)
 values(l.session_id,p_line_id,'line_approved',auth.uid(),v_count,btrim(p_reason));
 return jsonb_build_object('status','approved','approved_count',v_count);
end $$;

create or replace function private.admin_apply_own_stocktake_line(p_line_id uuid)
returns jsonb language plpgsql security definer set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare l private.own_stocktake_lines%rowtype; s private.own_stocktake_sessions%rowtype;
 v_stock integer; v_bin integer; v_delta integer; v_adjustment uuid;
begin
 if not private.can_manage_products() then raise exception 'Inventory permission required' using errcode='42501'; end if;
 select * into l from private.own_stocktake_lines where id=p_line_id for update;
 if not found or l.status not in('approved','applied') then raise exception 'Approved line required' using errcode='55000'; end if;
 if l.status='applied' then return jsonb_build_object('status','applied','adjustment_id',l.adjustment_id,'replay',true); end if;
 select * into s from private.own_stocktake_sessions where id=l.session_id for update;
 select coalesce(stock,0) into v_stock from own_business.products where id=l.product_id and supplier_id='own' for update;
 v_bin:=private.own_bin_stock_balance(s.bin_id,l.product_id);
 if v_stock<>l.aggregate_snapshot or v_bin<>l.bin_snapshot then raise exception 'Stock changed since count; recount required' using errcode='40001'; end if;
 v_delta:=l.approved_count-l.bin_snapshot;
 if v_delta<>0 then
  v_adjustment:=private.admin_adjust_own_product_stock_with_bin(gen_random_uuid(),l.product_id,s.bin_id,v_delta,
   'Approved physical stocktake '||s.id::text||': '||coalesce(l.investigation_reason,'independent count approval'));
 end if;
 update private.own_stocktake_lines set status='applied',adjustment_id=v_adjustment,applied_at=now() where id=p_line_id;
 insert into private.own_stocktake_events(session_id,line_id,event_type,actor_id,quantity,details)
 values(l.session_id,p_line_id,case when v_delta=0 then 'count_confirmed_no_change' else 'adjustment_applied' end,
 auth.uid(),l.approved_count,jsonb_build_object('delta',v_delta,'adjustment_id',v_adjustment));
 if not exists(select 1 from private.own_stocktake_lines where session_id=l.session_id and status<>'applied') then
  update private.own_stocktake_sessions set status='applied',applied_at=now() where id=l.session_id;
 end if;
 return jsonb_build_object('status','applied','adjustment_id',v_adjustment,'delta',v_delta,'replay',false);
end $$;

create or replace function public.admin_start_own_stocktake(p_bin_id uuid,p_purpose text)
returns jsonb language sql security invoker set search_path=pg_catalog,public,private,pg_temp as $$ select private.admin_start_own_stocktake($1,$2) $$;
create or replace function public.admin_get_own_stocktake(p_session_id uuid)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp as $$ select private.admin_get_own_stocktake($1) $$;
create or replace function public.admin_submit_own_stocktake_count(p_line_id uuid,p_quantity integer)
returns jsonb language sql security invoker set search_path=pg_catalog,public,private,pg_temp as $$ select private.admin_submit_own_stocktake_count($1,$2) $$;
create or replace function public.admin_submit_own_stocktake_recount(p_line_id uuid,p_quantity integer)
returns jsonb language sql security invoker set search_path=pg_catalog,public,private,pg_temp as $$ select private.admin_submit_own_stocktake_recount($1,$2) $$;
create or replace function public.admin_resolve_own_stocktake_investigation(p_line_id uuid,p_final_quantity integer,p_reason text)
returns jsonb language sql security invoker set search_path=pg_catalog,public,private,pg_temp as $$ select private.admin_resolve_own_stocktake_investigation($1,$2,$3) $$;
create or replace function public.admin_approve_own_stocktake_line(p_line_id uuid,p_reason text)
returns jsonb language sql security invoker set search_path=pg_catalog,public,private,pg_temp as $$ select private.admin_approve_own_stocktake_line($1,$2) $$;
create or replace function public.admin_apply_own_stocktake_line(p_line_id uuid)
returns jsonb language sql security invoker set search_path=pg_catalog,public,private,pg_temp as $$ select private.admin_apply_own_stocktake_line($1) $$;
revoke all on function private.prevent_own_stocktake_event_mutation() from public,anon,authenticated;
revoke all on function private.admin_start_own_stocktake(uuid,text),private.admin_get_own_stocktake(uuid),
 private.admin_submit_own_stocktake_count(uuid,integer),private.admin_submit_own_stocktake_recount(uuid,integer),
 private.admin_resolve_own_stocktake_investigation(uuid,integer,text),private.admin_approve_own_stocktake_line(uuid,text),
 private.admin_apply_own_stocktake_line(uuid) from public,anon,authenticated;
grant execute on function private.admin_start_own_stocktake(uuid,text),private.admin_get_own_stocktake(uuid),
 private.admin_submit_own_stocktake_count(uuid,integer),private.admin_submit_own_stocktake_recount(uuid,integer),
 private.admin_resolve_own_stocktake_investigation(uuid,integer,text),private.admin_approve_own_stocktake_line(uuid,text),
 private.admin_apply_own_stocktake_line(uuid) to authenticated;
revoke all on function public.admin_start_own_stocktake(uuid,text),public.admin_get_own_stocktake(uuid),
 public.admin_submit_own_stocktake_count(uuid,integer),public.admin_submit_own_stocktake_recount(uuid,integer),
 public.admin_resolve_own_stocktake_investigation(uuid,integer,text),public.admin_approve_own_stocktake_line(uuid,text),
 public.admin_apply_own_stocktake_line(uuid) from public,anon;
grant execute on function public.admin_start_own_stocktake(uuid,text),public.admin_get_own_stocktake(uuid),
 public.admin_submit_own_stocktake_count(uuid,integer),public.admin_submit_own_stocktake_recount(uuid,integer),
 public.admin_resolve_own_stocktake_investigation(uuid,integer,text),public.admin_approve_own_stocktake_line(uuid,text),
 public.admin_apply_own_stocktake_line(uuid) to authenticated;
