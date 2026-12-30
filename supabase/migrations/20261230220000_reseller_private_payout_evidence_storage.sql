-- Private payout evidence objects. Storage access is finance-only and short-lived signed URLs
-- are minted by the authenticated client after the database permission check.
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values (
  'reseller-payout-evidence','reseller-payout-evidence',false,10485760,
  array['application/pdf','image/jpeg','image/png','image/webp']
)
on conflict (id) do update set
  public=false,file_size_limit=10485760,
  allowed_mime_types=excluded.allowed_mime_types;

drop policy if exists reseller_payout_evidence_objects_finance_insert on storage.objects;
create policy reseller_payout_evidence_objects_finance_insert on storage.objects
  for insert to authenticated
  with check (
    bucket_id='reseller-payout-evidence'
    and (storage.foldername(name))[1]='reseller-payouts'
    and private.can_manage_finance()
  );

drop policy if exists reseller_payout_evidence_objects_finance_select on storage.objects;
create policy reseller_payout_evidence_objects_finance_select on storage.objects
  for select to authenticated
  using (
    bucket_id='reseller-payout-evidence'
    and (storage.foldername(name))[1]='reseller-payouts'
    and private.can_manage_finance()
  );

drop policy if exists reseller_payout_evidence_objects_finance_delete on storage.objects;
create policy reseller_payout_evidence_objects_finance_delete on storage.objects
  for delete to authenticated
  using (
    bucket_id='reseller-payout-evidence'
    and (storage.foldername(name))[1]='reseller-payouts'
    and private.can_manage_finance()
  );
