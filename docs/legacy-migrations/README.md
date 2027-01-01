# Legacy migration references

Files in this directory are preserved for historical review only. They are not executable Supabase migrations and must never be applied directly.

The duplicate-version package migration reference was removed from `supabase/migrations` because its schema conflicts with the canonical `shipment_id/package_label` package model used by migrations `20270101670000_own_order_shipment_packages.sql`, `20270101680000_own_package_tracking_events.sql`, `20270101690000_own_package_delivery_attempts_and_partial_reconciliation.sql`, and `20270101700000_own_shipment_package_contents.sql`.

For any environment where an earlier migration with version `20270101670000` may already have been applied, inspect its recorded schema and migration history before deploying later migrations. No database state is inferred or modified by this repository change.
