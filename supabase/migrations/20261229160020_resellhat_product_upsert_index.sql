drop index if exists public.products_supplier_external_id_uidx;
create unique index products_supplier_external_id_uidx
  on public.products (supplier_id, supplier_product_id);