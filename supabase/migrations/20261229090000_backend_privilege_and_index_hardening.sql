-- Explicitly deny anonymous execution of all admin SECURITY DEFINER RPCs.
revoke execute on function public.admin_record_own_product_purchase(text,integer,numeric,text,text,text) from public,anon;
revoke execute on function public.admin_adjust_own_product_stock(text,integer,text) from public,anon;
revoke execute on function public.admin_get_own_inventory_summary() from public,anon;
revoke execute on function public.admin_get_supplier_fulfillment(text) from public,anon;
revoke execute on function public.admin_save_supplier_fulfillment(text,text,text,text,text,text) from public,anon;
revoke execute on function public.admin_get_supplier_fulfillments(text) from public,anon;
revoke execute on function public.admin_save_supplier_fulfillment_for_supplier(text,text,text,text,text,text,text) from public,anon;
grant execute on function public.admin_record_own_product_purchase(text,integer,numeric,text,text,text) to authenticated;
grant execute on function public.admin_adjust_own_product_stock(text,integer,text) to authenticated;
grant execute on function public.admin_get_own_inventory_summary() to authenticated;
grant execute on function public.admin_get_supplier_fulfillment(text) to authenticated;
grant execute on function public.admin_save_supplier_fulfillment(text,text,text,text,text,text) to authenticated;
grant execute on function public.admin_get_supplier_fulfillments(text) to authenticated;
grant execute on function public.admin_save_supplier_fulfillment_for_supplier(text,text,text,text,text,text,text) to authenticated;

-- Admin-only read access to private operational ledgers; writes stay behind guarded RPCs.
create policy own_inventory_purchases_admin_read on public.own_inventory_purchases
for select to authenticated using (private.can_manage_products());
create policy own_inventory_adjustments_admin_read on public.own_inventory_adjustments
for select to authenticated using (private.can_manage_products());
create policy order_supplier_fulfillment_admin_read on public.order_supplier_fulfillment
for select to authenticated using (private.can_manage_orders());
create policy order_supplier_fulfillment_by_supplier_admin_read on public.order_supplier_fulfillment_by_supplier
for select to authenticated using (private.can_manage_orders());
grant select on public.own_inventory_purchases,public.own_inventory_adjustments,
  public.order_supplier_fulfillment,public.order_supplier_fulfillment_by_supplier
to authenticated;

-- The customer receipt trigger already narrows customer updates. Keep one UPDATE policy.
drop policy if exists chat_messages_customer_receipt_update on public.chat_messages;

-- Cover foreign-key lookups and joins on the fresh, empty schema.
create index if not exists chat_message_stars_chat_idx on public.chat_message_stars(chat_id);
create index if not exists own_customer_collections_recorded_by_idx on public.own_customer_collections(recorded_by);
create index if not exists own_inventory_adjustments_created_by_idx on public.own_inventory_adjustments(created_by);
create index if not exists own_inventory_purchases_created_by_idx on public.own_inventory_purchases(created_by);
create index if not exists own_refunds_processed_by_idx on public.own_refunds(processed_by);
create index if not exists reseller_customer_collections_reseller_idx on public.reseller_customer_collections(reseller_id);
create index if not exists reseller_customer_collections_recorded_by_idx on public.reseller_customer_collections(recorded_by);
create index if not exists reseller_margin_payables_confirmed_by_idx on public.reseller_margin_payables(confirmed_by);
create index if not exists reseller_order_items_product_idx on public.reseller_order_items(product_id);
create index if not exists reseller_payout_allocations_allocated_by_idx on public.reseller_payout_allocations(allocated_by);
create index if not exists reseller_payouts_recorded_by_idx on public.reseller_payouts(recorded_by);
create index if not exists reseller_profiles_approved_by_idx on public.reseller_profiles(approved_by);
create index if not exists supplier_delivery_expenses_recorded_by_idx on public.supplier_delivery_expenses(recorded_by);
create index if not exists supplier_earned_profit_confirmed_by_idx on public.supplier_earned_profit(confirmed_by);
create index if not exists supplier_remittance_allocations_allocated_by_idx on public.supplier_remittance_allocations(allocated_by);
create index if not exists supplier_remittances_created_by_idx on public.supplier_remittances(created_by);
