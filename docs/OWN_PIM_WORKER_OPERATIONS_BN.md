# Own PIM Worker Operations

## Scope

এই worker কেবল Own Business product information completeness queue process করে। Supplier/Reseller data, queue বা ledger-এর সঙ্গে এর কোনো সংযোগ নেই।

## Required Edge Function secrets

Supabase Edge Function secrets-এ আলাদা secret হিসেবে সেট করতে হবে:

- `OWN_PIM_RECOMPUTE_WORKER_SECRET`: recompute worker invocation-এর জন্য দীর্ঘ, random secret।
- `OWN_MEDIA_SCANNER_WEBHOOK_SECRET`: malware scanner callback HMAC verification-এর জন্য পৃথক secret।

কোনো secret Android app, Git repository, client config বা public build resource-এ রাখা যাবে না।

## Recompute worker invocation

Trusted scheduler থেকে প্রতি ১–৫ মিনিটে POST request পাঠাতে হবে:

- Endpoint: `/functions/v1/own-product-pim-recompute-worker`
- Header: `x-own-pim-worker-secret: [configured secret]`
- Content-Type: `application/json`
- Body: `{"limit":50}` (সর্বোচ্চ ২০০)

Worker response-এ `processed` এবং `failed` count থাকে। Scheduler-এ endpoint response code, latency এবং repeated failures monitor করতে হবে। Secret rotate করলে scheduler এবং Edge Function secret একই সময়ে update করতে হবে।

## Media scanner callback contract

Scanner service callback endpoint:

- Endpoint: `/functions/v1/own-product-media-scan-callback`
- JSON fields: `asset_id`, `scanner_job_id`, `scanner_provider`, `scanner_version`, `sha256`, `verdict`, `detail_code`, `timestamp`, `signature`.
- Verdict: `clean`, `quarantined`, অথবা `scan_failed`.
- Timestamp: Unix seconds; সর্বোচ্চ ৫ মিনিটের freshness window।
- HMAC-SHA256 signature payload: `timestamp.asset_id.scanner_job_id.sha256.verdict`.
- HMAC key: `OWN_MEDIA_SCANNER_WEBHOOK_SECRET`.

Scanner-এর SHA-256 অবশ্যই upload registration-এর SHA-256-এর সঙ্গে মিলতে হবে। Job ID idempotent; একই ID দিয়ে ভিন্ন asset/digest/verdict পাঠালে reject হবে। Quarantined asset স্বয়ংক্রিয়ভাবে clean করা যাবে না।

## Operational safety

- `pending_scan`, `quarantined`, `scan_failed` এবং archived media-এর জন্য signed URL পাওয়া যাবে না।
- Clean asset-এর signed URL ৬০ সেকেন্ডে expire হয়।
- Queue job সর্বোচ্চ ৫ বার automatic retry করে; এরপর `failed` হয় এবং Own PIM queue UI থেকে manual retry করা যায়।
- Worker deployment ও scheduler setup সম্পন্ন না হওয়া পর্যন্ত queue pending থাকবে। এই অবস্থায় PIM completeness UI-এর snapshot পুরোনো থাকতে পারে।
- কোনো database migration, scanner integration বা scheduler setup এই document নিজে থেকে চালায় না; এগুলো deployment operator-এর অনুমোদিত rollout step।
