alter table public.supplier_payment_destinations
  add column if not exists review_reason text not null default '';

create table if not exists public.supplier_payment_destination_events (
  id uuid primary key default gen_random_uuid(),
  destination_id uuid not null references public.supplier_payment_destinations(id) on delete restrict,
  event_type text not null check (event_type in ('created','verified','disabled','rejected')),
  reason text not null default '',
  actor_id uuid references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists supplier_payment_destination_events_idx
  on public.supplier_payment_destination_events(destination_id,created_at desc);
alter table public.supplier_payment_destination_events enable row level security;
revoke all on public.supplier_payment_destination_events from public,anon,authenticated;

create or replace function private.admin_review_supplier_payment_destination(
  p_destination_id uuid,p_decision text,p_reason text
) returns void language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
declare v_destination public.supplier_payment_destinations%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'Finance permission required' using errcode='42501'; end if;
  if p_decision not in ('verified','disabled','rejected') or length(btrim(coalesce(p_reason,'')))<4 then
    raise exception 'Payment destination decision and reason are required' using errcode='22023';
  end if;
  select * into v_destination from public.supplier_payment_destinations
    where id=p_destination_id and status='pending' for update;
  if not found then raise exception 'Pending supplier payment destination not found' using errcode='P0002'; end if;
  if v_destination.created_by=auth.uid() then raise exception 'Destination creator cannot verify their own payment destination' using errcode='42501'; end if;
  update public.supplier_payment_destinations set status=p_decision,
    verified_by=case when p_decision='verified' then auth.uid() else null end,
    verified_at=case when p_decision='verified' then now() else null end,
    review_reason=left(p_reason,2000)
  where id=p_destination_id;
  insert into public.supplier_payment_destination_events(destination_id,event_type,reason,actor_id)
  values(p_destination_id,p_decision,left(p_reason,2000),auth.uid());
end;
$$;
revoke all on function private.admin_review_supplier_payment_destination(uuid,text,text) from public,anon,authenticated;
grant execute on function private.admin_review_supplier_payment_destination(uuid,text,text) to authenticated;
create or replace function public.admin_review_supplier_payment_destination(p_destination_id uuid,p_decision text,p_reason text)
returns void language sql security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_review_supplier_payment_destination($1,$2,$3) $$;
revoke all on function public.admin_review_supplier_payment_destination(uuid,text,text) from public,anon;
grant execute on function public.admin_review_supplier_payment_destination(uuid,text,text) to authenticated;
