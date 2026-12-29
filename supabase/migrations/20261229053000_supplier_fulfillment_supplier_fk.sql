alter table public.order_supplier_fulfillment_by_supplier
  add constraint order_supplier_fulfillment_by_supplier_supplier_id_fkey
  foreign key (supplier_id) references public.suppliers(id) on delete restrict;
