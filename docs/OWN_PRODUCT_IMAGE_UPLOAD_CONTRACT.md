# Own Product Image Upload Contract

**Capability:** OWN-002 — Own Business Products  
**Target branch:** `main`  
**Backend:** deployed Supabase Edge Function `admin-image-upload`, version 4  
**Inspection:** read-only live function source and metadata, 2026-12-29

## Verified deployed contract

- Function status: ACTIVE; `verify_jwt=true`; HTTP POST only (OPTIONS is supported for CORS).
- Endpoint: `/functions/v1/admin-image-upload`.
- The function requires a Bearer JWT and calls `admin_can_manage_products()` through a user-scoped Supabase client. A false result or RPC error returns HTTP 403.
- Request JSON:
  - `content_type`: exactly `image/jpeg`.
  - `image_base64`: raw Base64, without a data-URL prefix.
- The encoded field is limited to 7 MiB; decoded image bytes must be non-empty and at most 5 MiB. The server verifies JPEG magic bytes before conversion.
- The function stores the original JPEG plus WebP and AVIF derivatives in the public `product-images` bucket. It returns `public_url` (WebP), `avif_url`, `original_url`, `path`, `avif_path`, `original_path`, `format` and byte counts.
- The Edge Function uses its server-side service-role credential internally. The Android app must never receive or send that credential.

## Target implementation

- Own Products calls the function through the existing `AuthenticatedSupabaseRestGateway`; shared Auth owns the bearer token, refresh and request serialization.
- The adapter validates the JPEG signature and 5 MiB maximum before sending. Base64 encoding is isolated behind `OwnProductImageEncoder`.
- The adapter validates HTTPS public-storage URLs and expected bucket paths in the response. The product catalogue stores the returned WebP `public_url` in `own_products.image_url`; AVIF and original variants remain available in the upload result for future presentation use.
- The presentation controller owns the upload state and updates only the current product draft's image URL. It does not write product rows during upload.
- The catalogue view exposes an `onSelectImage()` action. Activity Result picker registration, URI reading/JPEG normalization and host callback wiring are not yet integrated because the product screen is not routed until backend authorization issues are resolved.

## Safety and lifecycle notes

- No live function invocation, storage write, database write or backend deployment was performed in this batch.
- The Edge Function creates storage objects before a product row references them. If a user uploads an image and later abandons the draft or the product save fails, an orphaned image may remain. No deletion/cleanup contract was found or added; do not silently delete storage objects.
- `OwnProductImageContentReader` now implements bounded URI reading (25 MiB source cap), bounds-first decoding/downsampling (2048 px maximum dimension), EXIF orientation/mirroring and JPEG compression to at most 5 MiB. It is not yet called by a picker host. Activity Result registration, lifecycle wiring and real-device EXIF/large-image/low-memory tests remain required before exposure.
- A successful HTTP response is not proof of actual storage permission or runtime integration. Authenticated positive/negative permission tests remain NOT RUN.

## Required tests

- Reject empty, oversized and non-JPEG payloads before network access.
- Verify the exact function path, POST method and JSON keys.
- Verify WebP/AVIF/original response mapping and reject invalid URLs/paths.
- Verify 401/403 remain permission-denied states.
- Verify upload cancellation resets UI state and does not mutate product/inventory data.
- Verify an authenticated authorized user can upload and an unauthorized role is denied in staging before routing the screen.


## Target image processing implementation checkpoint

Target now includes `OwnProductImageContentReader` and AndroidX ExifInterface 1.4.1. The processor accepts a URI from a future host, reads a bounded source, applies EXIF orientation, downsamples and compresses to the Edge Function's 5 MiB decoded limit. It does not request storage permissions, retain the URI, upload or mutate product data.

The Android picker/host is not integrated. Compilation and device tests are NOT RUN. The product screen remains unrouted pending verified server-side authorization. No backend/storage/database change.
