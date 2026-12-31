import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

const BUCKET = "own-report-exports";
const SIGNED_URL_TTL_SECONDS = 300;

const reply = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), {
    status,
    headers: {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Content-Type": "application/json",
      "Cache-Control": "no-store",
    },
  });

const sha256 = async (value: string): Promise<string> => {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value));
  return Array.from(new Uint8Array(digest))
    .map((byte) => byte.toString(16).padStart(2, "0"))
    .join("");
};

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", {
      headers: {
        "Access-Control-Allow-Origin": "*",
        "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
        "Access-Control-Allow-Methods": "POST, OPTIONS",
      },
    });
  }
  if (req.method !== "POST") return reply({ error: "POST required" }, 405);

  const authorization = req.headers.get("Authorization") || "";
  if (!authorization.startsWith("Bearer ")) return reply({ error: "Authentication required" }, 401);

  const url = Deno.env.get("SUPABASE_URL") || "";
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY") || "";
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") || "";
  if (!url || !anonKey || !serviceKey) return reply({ error: "Own Reports download is not configured" }, 500);

  const userClient = createClient(url, anonKey, {
    global: { headers: { Authorization: authorization } },
    auth: { persistSession: false, autoRefreshToken: false },
  });
  const { data: authData, error: authError } = await userClient.auth.getUser();
  if (authError || !authData.user) return reply({ error: "Valid authenticated user required" }, 401);

  let body: Record<string, unknown>;
  try {
    body = await req.json();
  } catch {
    return reply({ error: "Invalid JSON body" }, 400);
  }
  const exportId = String(body.export_id || "").trim();
  if (!/^[0-9a-f-]{36}$/i.test(exportId)) return reply({ error: "Invalid export identifier" }, 400);

  // The user-JWT RPC checks export ownership/admin permission and re-hashes the immutable stored payload.
  const { data: payload, error: payloadError } = await userClient.rpc(
    "admin_get_own_reports_export_payload",
    { p_export_id: exportId },
  );
  if (payloadError || !payload?.csv_content || !payload?.content_sha256) {
    return reply({ error: "Own Reports export payload access denied or unavailable" }, 403);
  }

  const expectedHash = String(payload.content_sha256).toLowerCase();
  const csv = String(payload.csv_content);
  const localHash = await sha256(csv);
  if (localHash !== expectedHash) {
    return reply({ error: "Own Reports payload hash verification failed" }, 409);
  }

  const serviceClient = createClient(url, serviceKey, {
    auth: { persistSession: false, autoRefreshToken: false },
  });
  const objectPath = `${exportId}/report.csv`;
  const upload = await serviceClient.storage.from(BUCKET).upload(
    objectPath,
    new Blob([csv], { type: "text/csv;charset=utf-8" }),
    { contentType: "text/csv", upsert: false },
  );

  // A retry may find an already-uploaded immutable object; verify its bytes instead of overwriting it.
  if (upload.error) {
    const existing = await serviceClient.storage.from(BUCKET).download(objectPath);
    if (existing.error || !existing.data) {
      return reply({ error: "Could not persist the verified Own Reports export" }, 502);
    }
    const existingText = await existing.data.text();
    if (await sha256(existingText) !== expectedHash) {
      return reply({ error: "Stored Own Reports export object does not match the audited hash" }, 409);
    }
  }

  // Read the stored object back and verify the actual storage bytes before recording delivery.
  const stored = await serviceClient.storage.from(BUCKET).download(objectPath);
  if (stored.error || !stored.data || await sha256(await stored.data.text()) !== expectedHash) {
    return reply({ error: "Stored Own Reports export failed hash verification" }, 409);
  }

  const { data: delivery, error: deliveryError } = await userClient.rpc(
    "admin_record_own_reports_export_delivery",
    {
      p_export_id: exportId,
      p_request_id: crypto.randomUUID(),
      p_object_path: objectPath,
      p_content_sha256: expectedHash,
    },
  );
  if (deliveryError || !delivery?.delivery_id) {
    return reply({ error: "Own Reports delivery audit could not be recorded" }, 403);
  }

  const { data: signed, error: signError } = await serviceClient.storage
    .from(BUCKET)
    .createSignedUrl(objectPath, SIGNED_URL_TTL_SECONDS);
  if (signError || !signed?.signedUrl) {
    return reply({ error: "Could not issue short-lived Own Reports download URL" }, 502);
  }

  return reply({
    export_id: exportId,
    delivery_id: delivery.delivery_id,
    signed_url: signed.signedUrl,
    expires_in_seconds: SIGNED_URL_TTL_SECONDS,
    content_sha256: expectedHash,
    csv_row_count: payload.csv_row_count,
  });
});
