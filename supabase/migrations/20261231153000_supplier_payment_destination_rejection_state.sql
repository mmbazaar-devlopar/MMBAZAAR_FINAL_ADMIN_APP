alter table public.supplier_payment_destinations
  drop constraint if exists supplier_payment_destinations_status_check;
alter table public.supplier_payment_destinations
  add constraint supplier_payment_destinations_status_check
  check (status in ('pending','verified','disabled','rejected'));
