import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

const reply = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json", "Cache-Control": "no-store" },
  });

function fromHex(value: string): Uint8Array | null {
  if (!/^[0-9a-f]{64}$/i.test(value)) return null;
  const bytes = new Uint8Array(32);
  for (let index = 0; index < bytes.length; index++) {
    bytes[index] = Number.parseInt(value.slice(index * 2, index * 2 + 2), 16);
  }
  return bytes;
}

Deno.serve(async (request: Request) => {
  if (request.method !== "POST") return reply({ error: "POST required" }, 405);

  const rawBody = await request.text();
  if (rawBody.length < 2 || rawBody.length > 64 * 1024) {
    return reply({ error: "Webhook payload size is invalid" }, 413);
  }

  const timestampHeader = request.headers.get("x-mmb-courier-timestamp") || "";
  const signatureHeader = request.headers.get("x-mmb-courier-signature") || "";
  if (!/^\d{10}$/.test(timestampHeader) || !signatureHeader.startsWith("sha256=")) {
    return reply({ error: "Signed courier webhook headers are required" }, 401);
  }
  const timestamp = Number(timestampHeader);
  if (!Number.isSafeInteger(timestamp) || Math.abs(Date.now() / 1000 - timestamp) > 300) {
    return reply({ error: "Courier webhook timestamp is outside the allowed window" }, 401);
  }

  let body: Record<string, unknown>;
  try {
    const parsed: unknown = JSON.parse(rawBody);
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
      return reply({ error: "Webhook JSON object required" }, 400);
    }
    body = parsed as Record<string, unknown>;
  } catch {
    return reply({ error: "Invalid JSON body" }, 400);
  }

  const courierCode = String(body.courier_code || "").trim().toUpperCase();
  const trackingReference = String(body.tracking_reference || "").trim();
  const providerEventId = String(body.provider_event_id || "").trim();
  const eventType = String(body.event_type || "").trim().toLowerCase();
  const eventLocation = String(body.event_location || "").trim();
  const description = String(body.description || "").trim();
  const occurredAt = String(body.occurred_at || "").trim();
  const allowedEvents = new Set([
    "label_created", "pickup_scheduled", "picked_up", "in_transit",
    "out_for_delivery", "delivery_failed", "delivery_exception",
    "delivered", "returned_to_origin", "other",
  ]);

  if (!/^[A-Z0-9][A-Z0-9_-]{1,29}$/.test(courierCode) ||
      trackingReference.length < 1 || trackingReference.length > 160 ||
      providerEventId.length < 1 || providerEventId.length > 180 ||
      !allowedEvents.has(eventType) || eventLocation.length > 180 ||
      description.length < 1 || description.length > 2000 ||
      !Number.isFinite(Date.parse(occurredAt)) ||
      Date.parse(occurredAt) > Date.now() + 5 * 60 * 1000) {
    return reply({ error: "Courier tracking event fields are invalid" }, 400);
  }

  const secretSuffix = courierCode.replace(/[^A-Z0-9]/g, "_");
  const secret = Deno.env.get("OWN_COURIER_WEBHOOK_SECRET_" + secretSuffix) || "";
  if (secret.length < 32) {
    return reply({ error: "Courier webhook signing secret is not configured" }, 503);
  }
  const signature = fromHex(signatureHeader.slice("sha256=".length));
  if (!signature) return reply({ error: "Invalid signature encoding" }, 401);

  const key = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["verify"],
  );
  const signedPayload = new TextEncoder().encode(timestampHeader + "." + rawBody);
  const validSignature = await crypto.subtle.verify("HMAC", key, signature, signedPayload);
  if (!validSignature) return reply({ error: "Courier webhook signature is invalid" }, 401);

  const url = Deno.env.get("SUPABASE_URL") || "";
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") || "";
  if (!url || !serviceRoleKey) {
    return reply({ error: "Courier webhook service is not configured" }, 503);
  }

  const admin = createClient(url, serviceRoleKey, {
    auth: { persistSession: false, autoRefreshToken: false },
  });
  const { data, error } = await admin.rpc("admin_ingest_own_courier_package_tracking_event", {
    p_request_id: crypto.randomUUID(),
    p_courier_code: courierCode,
    p_tracking_reference: trackingReference,
    p_provider_event_id: providerEventId,
    p_event_type: eventType,
    p_event_location: eventLocation,
    p_description: description,
    p_occurred_at: new Date(Date.parse(occurredAt)).toISOString(),
    p_provider_payload: body,
  });
  if (error || !data) {
    return reply({ error: "Courier tracking event could not be registered" }, 409);
  }
  return reply({ accepted: true, duplicate: Boolean(data.duplicate), event_id: data.event_id });
});
