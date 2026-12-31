-- Protect the approved supplier invoice source snapshot and its line evidence.
-- Status-only lifecycle transitions remain possible; source facts and approved lines do not.

create or replace function private.guard_own_supplier_invoice_snapshot_mutation()
returns trigger
language plpgsql
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
begin
  if tg_op='DELETE' then
    if old.status='approved' or exists (
      select 1 from own_business.supplier_payables p where p.invoice_id=old.id
    ) then
      raise exception 'Approved supplier invoice is immutable while its payable snapshot exists'
        using errcode='55000';
    end if;
    return old;
  end if;

  if old.status='approved' or exists (
    select 1 from own_business.supplier_payables p where p.invoice_id=old.id
  ) then
    if row(
      new.id,new.invoice_no,new.vendor_id,new.purchase_order_id,new.invoice_date,new.due_date,
      new.subtotal,new.freight_cost,new.tax_amount,new.total_amount,new.vendor_reference,
      new.note,new.status,new.created_by,new.created_at
    ) is distinct from row(
      old.id,old.invoice_no,old.vendor_id,old.purchase_order_id,old.invoice_date,old.due_date,
      old.subtotal,old.freight_cost,old.tax_amount,old.total_amount,old.vendor_reference,
      old.note,old.status,old.created_by,old.created_at
    ) then
      raise exception 'Approved supplier invoice source facts cannot be changed'
        using errcode='55000';
    end if;
  end if;
  return new;
end;
$$;

create or replace function private.guard_own_supplier_invoice_line_mutation()
returns trigger
language plpgsql
security definer
set search_path=pg_catalog,public,private,own_business,pg_temp
as $$
declare
  v_old_invoice_id uuid;
  v_new_invoice_id uuid;
begin
  if tg_op in ('UPDATE','DELETE') then
    v_old_invoice_id:=old.invoice_id;
    if exists (
      select 1 from own_business.supplier_invoices i
      where i.id=v_old_invoice_id and i.status='approved'
    ) or exists (
      select 1 from own_business.supplier_payables p where p.invoice_id=v_old_invoice_id
    ) then
      raise exception 'Approved supplier invoice lines are immutable while their payable snapshot exists'
        using errcode='55000';
    end if;
  end if;

  if tg_op in ('INSERT','UPDATE') then
    v_new_invoice_id:=new.invoice_id;
    if exists (
      select 1 from own_business.supplier_invoices i
      where i.id=v_new_invoice_id and i.status='approved'
    ) or exists (
      select 1 from own_business.supplier_payables p where p.invoice_id=v_new_invoice_id
    ) then
      raise exception 'Approved supplier invoice lines are immutable while their payable snapshot exists'
        using errcode='55000';
    end if;
  end if;

  if tg_op='DELETE' then return old; end if;
  return new;
end;
$$;

drop trigger if exists own_supplier_invoice_snapshot_immutable
  on own_business.supplier_invoices;
create trigger own_supplier_invoice_snapshot_immutable
before update or delete on own_business.supplier_invoices
for each row execute function private.guard_own_supplier_invoice_snapshot_mutation();

drop trigger if exists own_supplier_invoice_lines_snapshot_immutable
  on own_business.supplier_invoice_items;
create trigger own_supplier_invoice_lines_snapshot_immutable
before insert or update or delete on own_business.supplier_invoice_items
for each row execute function private.guard_own_supplier_invoice_line_mutation();

revoke all on function private.guard_own_supplier_invoice_snapshot_mutation()
from public,anon,authenticated;
revoke all on function private.guard_own_supplier_invoice_line_mutation()
from public,anon,authenticated;

comment on function private.guard_own_supplier_invoice_snapshot_mutation() is
'Prevents edits or deletion of approved Own supplier invoice source facts while allowing status-only lifecycle transitions.';
comment on function private.guard_own_supplier_invoice_line_mutation() is
'Prevents insert, update or deletion of Own supplier invoice lines after approval/payable creation.';
