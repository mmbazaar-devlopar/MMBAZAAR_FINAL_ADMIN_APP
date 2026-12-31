-- Own Business supplier payable subledger; approval creates an immutable invoice-linked payable fact.
create table if not exists own_business.supplier_payables (
  id uuid primary key default gen_random_uuid(),
  invoice_id uuid not null unique references own_business.supplier_invoices(id) on delete restrict,
  vendor_id uuid not null references own_business.procurement_vendors(id) on delete restrict,
  vendor_name_snapshot text not null,
  invoice_number_snapshot text not null,
  amount numeric(16,2) not null check (amount > 0),
  paid_amount numeric(16,2) not null default 0 check (paid_amount >= 0 and paid_amount <= amount),
  outstanding_amount numeric(16,2) generated always as (amount-paid_amount) stored,
  due_date date,
  status text not null default 'open' check (status in ('open','partially_paid','paid','void')),
  created_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists own_supplier_payables_status_due_idx
  on own_business.supplier_payables(status,due_date,created_at desc);
create index if not exists own_supplier_payables_vendor_created_idx
  on own_business.supplier_payables(vendor_id,created_at desc);

create table if not exists own_business.supplier_payable_events (
  id uuid primary key default gen_random_uuid(),
  payable_id uuid not null references own_business.supplier_payables(id) on delete restrict,
  event_type text not null check (event_type in ('invoice_approved','payment_recorded','credit_note','reversal','adjustment')),
  amount numeric(16,2) not null check (amount > 0),
  reference text not null default '',
  reason text not null default '',
  actor_id uuid references auth.users(id),
  created_at timestamptz not null default now()
);
create index if not exists own_supplier_payable_events_payable_idx
  on own_business.supplier_payable_events(payable_id,created_at desc);

alter table own_business.supplier_payables enable row level security;
alter table own_business.supplier_payable_events enable row level security;
revoke all on own_business.supplier_payables, own_business.supplier_payable_events
from public,anon,authenticated;

create or replace function private.admin_review_own_supplier_invoice(
  p_invoice_id uuid,p_decision text,p_reason text default ''
) returns void
language plpgsql security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_invoice own_business.supplier_invoices%rowtype;
  v_vendor own_business.procurement_vendors%rowtype;
  v_payable_id uuid;
  v_existing own_business.supplier_payables%rowtype;
begin
  if not private.can_manage_finance() then raise exception 'Finance approval permission required' using errcode='42501'; end if;
  if p_decision not in ('approve','dispute') then raise exception 'Invalid invoice decision' using errcode='22023'; end if;
  if p_decision='dispute' and nullif(btrim(p_reason),'') is null then raise exception 'Dispute reason is required' using errcode='22023'; end if;
  select * into v_invoice from own_business.supplier_invoices where id=p_invoice_id for update;
  if not found or v_invoice.status not in ('matched','variance','disputed','approved') then
    raise exception 'Invoice is not reviewable' using errcode='55000';
  end if;
  if p_decision='approve' and v_invoice.status='variance' and nullif(btrim(p_reason),'') is null then
    raise exception 'Variance override requires an explicit reason' using errcode='22023';
  end if;
  if p_decision='approve' then
    select * into v_vendor from own_business.procurement_vendors where id=v_invoice.vendor_id;
    if not found then raise exception 'Invoice vendor not found' using errcode='P0002'; end if;
    update own_business.supplier_invoices set status='approved' where id=p_invoice_id and status<>'approved';
    insert into own_business.supplier_payables(
      invoice_id,vendor_id,vendor_name_snapshot,invoice_number_snapshot,amount,due_date,created_by
    ) values (
      v_invoice.id,v_invoice.vendor_id,v_vendor.legal_name,v_invoice.invoice_no,
      v_invoice.total_amount,v_invoice.due_date,auth.uid()
    ) on conflict(invoice_id) do nothing returning id into v_payable_id;
    if v_payable_id is not null then
      insert into own_business.supplier_payable_events(payable_id,event_type,amount,reference,reason,actor_id)
      values(v_payable_id,'invoice_approved',v_invoice.total_amount,v_invoice.invoice_no,left(coalesce(p_reason,''),2000),auth.uid());
    else
      select * into v_existing from own_business.supplier_payables where invoice_id=v_invoice.id;
      if not found or v_existing.amount<>v_invoice.total_amount or v_existing.vendor_id<>v_invoice.vendor_id then
        raise exception 'Existing payable does not match the approved invoice snapshot' using errcode='23514';
      end if;
    end if;
  else
    update own_business.supplier_invoices set status='disputed' where id=p_invoice_id and status<>'approved';
  end if;
  insert into own_business.procurement_audit(entity_type,entity_id,action,actor_id,details)
  values('supplier_invoice',p_invoice_id,case when p_decision='approve' then 'approved_payable_posted' else 'disputed' end,
    auth.uid(),jsonb_build_object('reason',left(coalesce(p_reason,''),2000),'previous_status',v_invoice.status,'payable_id',v_payable_id));
end;
$$;

create or replace function private.admin_get_own_supplier_payables(
  p_status text default 'all',
  p_offset integer default 0,
  p_limit integer default 50
) returns jsonb
language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_rows jsonb;
begin
  if not private.can_manage_finance() then raise exception 'Finance access required' using errcode='42501'; end if;
  if p_status not in ('all','open','partially_paid','paid','void') or p_offset<0 or p_limit not between 1 and 100 then
    raise exception 'Invalid payable page request' using errcode='22023';
  end if;
  select coalesce(jsonb_agg(to_jsonb(x) order by x.created_at desc,x.id desc),'[]'::jsonb)
    into v_rows
  from (
    select p.id,p.invoice_id,p.vendor_id,p.vendor_name_snapshot,p.invoice_number_snapshot,
      p.amount,p.paid_amount,p.outstanding_amount,p.due_date,p.status,p.created_at,
      case when p.due_date is null or p.outstanding_amount=0 then 0
        else greatest(current_date-p.due_date,0) end as overdue_days
    from own_business.supplier_payables p
    where p_status='all' or p.status=p_status
    order by p.created_at desc,p.id desc offset p_offset limit p_limit
  ) x;
  return jsonb_build_object('items',v_rows,'total_count',(
    select count(*) from own_business.supplier_payables p where p_status='all' or p.status=p_status
  ));
end;
$$;

create or replace function private.admin_get_own_supplier_payable_detail(p_payable_id uuid)
returns jsonb language plpgsql stable security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_finance() then raise exception 'Finance access required' using errcode='42501'; end if;
  select to_jsonb(p)||jsonb_build_object(
    'events',coalesce((select jsonb_agg(to_jsonb(e) order by e.created_at desc)
      from own_business.supplier_payable_events e where e.payable_id=p.id),'[]'::jsonb)
  ) into v_result from own_business.supplier_payables p where p.id=p_payable_id;
  if v_result is null then raise exception 'Supplier payable not found' using errcode='P0002'; end if;
  return v_result;
end;
$$;

revoke all on function private.admin_get_own_supplier_payables(text,integer,integer),
  private.admin_get_own_supplier_payable_detail(uuid)
from public,anon,authenticated;
grant execute on function private.admin_get_own_supplier_payables(text,integer,integer),
  private.admin_get_own_supplier_payable_detail(uuid)
to authenticated;

create or replace function public.admin_get_own_supplier_payables(
  p_status text default 'all',p_offset integer default 0,p_limit integer default 50
) returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_supplier_payables($1,$2,$3) $$;
create or replace function public.admin_get_own_supplier_payable_detail(p_payable_id uuid)
returns jsonb language sql stable security invoker set search_path=pg_catalog,public,private,pg_temp
as $$ select private.admin_get_own_supplier_payable_detail($1) $$;
revoke all on function public.admin_get_own_supplier_payables(text,integer,integer),
  public.admin_get_own_supplier_payable_detail(uuid) from public,anon;
grant execute on function public.admin_get_own_supplier_payables(text,integer,integer),
  public.admin_get_own_supplier_payable_detail(uuid) to authenticated;

comment on table own_business.supplier_payables is
'Own Business vendor payable subledger. One immutable invoice approval snapshot per supplier invoice; payments are not executed by invoice approval.';
comment on table own_business.supplier_payable_events is
'Append-only Own Business payable event history; invoice approval is recorded here before any payment workflow exists.';
