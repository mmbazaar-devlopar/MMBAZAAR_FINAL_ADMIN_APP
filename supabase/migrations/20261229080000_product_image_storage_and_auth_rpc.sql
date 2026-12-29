-- Product image storage is public-read and service-role-write only.
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values('product-images','product-images',true,5242880,
  array['image/jpeg','image/png','image/webp','image/avif']::text[])
on conflict(id) do update set
  public=excluded.public,
  file_size_limit=excluded.file_size_limit,
  allowed_mime_types=excluded.allowed_mime_types;

drop policy if exists product_images_public_read on storage.objects;
create policy product_images_public_read on storage.objects
for select to anon,authenticated using(bucket_id='product-images');

create or replace function public.admin_can_manage_products()
returns boolean
language sql stable security invoker
set search_path = public, private, pg_temp
as $$ select private.can_manage_products() $$;
revoke all on function public.admin_can_manage_products() from public,anon;
grant execute on function public.admin_can_manage_products() to authenticated;
