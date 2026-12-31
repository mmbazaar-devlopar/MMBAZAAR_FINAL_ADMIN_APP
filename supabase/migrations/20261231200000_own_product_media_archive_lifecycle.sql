-- Keep private binary asset visibility aligned with the Own media metadata lifecycle.
create or replace function private.own_product_media_asset_archive_trigger()
returns trigger language plpgsql security definer
set search_path=pg_catalog,public,private,pg_temp
as $$
begin
  if old.is_active is distinct from new.is_active then
    update public.own_product_media_assets
      set archived_at=case when new.is_active then null else coalesce(archived_at,now()) end
      where media_id=new.id;
  end if;
  return new;
end $$;

drop trigger if exists own_product_media_asset_archive_sync on public.own_product_media;
create trigger own_product_media_asset_archive_sync
after update of is_active on public.own_product_media
for each row execute function private.own_product_media_asset_archive_trigger();

revoke all on function private.own_product_media_asset_archive_trigger() from public,anon,authenticated;
comment on function private.own_product_media_asset_archive_trigger() is
'Automatically archives/restores Own private media asset metadata with its parent media record.';
