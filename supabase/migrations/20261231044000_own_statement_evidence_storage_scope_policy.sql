-- Storage RLS delegates import ownership checks to a narrowly scoped SECURITY DEFINER predicate.
create or replace function private.can_access_own_statement_import(p_import_id text)
returns boolean
language sql
stable
security definer
set search_path = pg_catalog, public, private, own_business, pg_temp
as $$
  select private.can_manage_finance()
    and exists (
      select 1 from own_business.collection_statement_imports i
      where i.id::text=p_import_id
    )
$$;
revoke all on function private.can_access_own_statement_import(text) from public,anon;
grant execute on function private.can_access_own_statement_import(text) to authenticated;

drop policy if exists own_statement_evidence_objects_insert on storage.objects;
create policy own_statement_evidence_objects_insert on storage.objects
for insert to authenticated
with check (
  bucket_id='own-collection-statement-evidence'
  and (storage.foldername(name))[1]='own-statements'
  and private.can_access_own_statement_import((storage.foldername(name))[2])
);

drop policy if exists own_statement_evidence_objects_select on storage.objects;
create policy own_statement_evidence_objects_select on storage.objects
for select to authenticated
using (
  bucket_id='own-collection-statement-evidence'
  and (storage.foldername(name))[1]='own-statements'
  and private.can_access_own_statement_import((storage.foldername(name))[2])
);
