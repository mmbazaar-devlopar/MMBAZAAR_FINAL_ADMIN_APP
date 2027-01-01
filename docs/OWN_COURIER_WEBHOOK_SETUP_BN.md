# Own Courier Tracking Webhook Setup

## Purpose and trust boundary

The `own-courier-tracking-webhook` Supabase Edge Function accepts courier provider events only after verifying an HMAC-SHA256 signature. It does not accept an ordinary user JWT as a substitute for the provider signature. The Android client never receives or stores a provider webhook secret.

The webhook appends a tracking event to the Own shipment timeline. A tracking event is informational and does not independently mark an order delivered, consume/recover stock, trigger a refund, or move the order lifecycle. Delivery confirmation continues to require the existing proof-of-delivery workflow.

## Per-courier secret

For each configured courier, provision a cryptographically random secret of at least 32 characters in the Supabase Edge Function environment:

- `OWN_COURIER_WEBHOOK_SECRET_<COURIER_CODE>`
- Replace `<COURIER_CODE>` with the uppercase courier code stored in Own Courier Directory; replace every hyphen or other non-alphanumeric character with an underscore for the environment-variable suffix (for example, `BD-FAST` becomes `BD_FAST`).
- Keep the secret only in the provider's webhook configuration and Supabase Edge Function secret store.
- Never put it in Android resources, app preferences, repository files, logs, screenshots or support tickets.

The function also requires the standard Supabase Edge Function environment values `SUPABASE_URL` and `SUPABASE_SERVICE_ROLE_KEY`, which are provided by the Supabase runtime. Do not expose the service-role key to clients.

## Request contract

Method: `POST`

Headers:
- `x-mmb-courier-timestamp`: Unix timestamp in seconds (10 digits).
- `x-mmb-courier-signature`: `sha256=<lowercase-or-uppercase-hex-HMAC>`.

The HMAC-SHA256 input is the exact UTF-8 byte sequence:

```text
<timestamp-header>.<raw-request-body>
```

The timestamp must be within five minutes of server time. The raw body must be at most 64 KiB.

JSON body:
- `courier_code`: configured uppercase Own courier code.
- `tracking_reference`: tracking reference assigned to an Own courier shipment.
- `provider_event_id`: stable unique event identifier from the provider.
- `event_type`: `label_created`, `pickup_scheduled`, `picked_up`, `in_transit`, `out_for_delivery`, `delivery_failed`, `delivery_exception`, `delivered`, `returned_to_origin` or `other`.
- `event_location`: optional text, max 180 characters.
- `description`: required text, max 2,000 characters.
- `occurred_at`: provider event timestamp in ISO-8601 format.

## Idempotency and reconciliation

The database deduplicates provider events by courier ID and provider event ID. Reuse of a provider event ID with a different normalized event fingerprint is rejected. Tracking records are append-only. The RPC verifies that the courier code and tracking reference resolve to a shipment linked to that Own courier.

An accepted `delivered` or `returned_to_origin` tracking event is not proof of delivery and does not update the order or shipment status. An authorized operator must complete the corresponding existing delivery attempt / proof workflow.

## Provider onboarding

The provider must be configured to sign the exact raw body using the shared secret and timestamp format above. Providers that cannot implement this signature contract need a dedicated adapter; do not disable signature verification or expose the service-role key as a workaround. Provider credentials and real endpoint onboarding remain external operational setup.
