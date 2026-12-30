import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};
const reply = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), {
    status,
    headers: { ...cors, "Content-Type": "application/json" },
  });

const BUCKET = "reseller-collection-evidence";
const MAX_BYTES = 10 * 1024 * 1024;
const ALLOWED_MIME = new Set([
  "application/pdf", "image/jpeg", "image/png", "image/webp", "text/csv", "text/plain",
]);
const ALLOWED_TYPES = new Set([
  "payment_receipt", "bank_statement", "mobile_wallet_receipt", "cash_receipt", "other",
]);
function hex(bytes: ArrayBuffer): string {
  return [...new Uint8Array(bytes)].map((value) => value.toString(16).padStart(2, "0")).join("");
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return reply({ error: "POST required" }, 405);
  const authorization = req.headers.get("Authorization") || "";
  if (!authorization.startsWith("Bearer ")) return reply({ error: "Authentication required" }, 401);

  const url = Deno.env.get("SUPABASE_URL") || "";
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY") || "";
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") || "";
  if (!url || !anonKey || !serviceKey) return reply({ error: "Reseller collection evidence function is not configured" }, 500);

  const userClient = createClient(url, anonKey, {
    global: { headers: { Authorization: authorization } },
    auth: { persistSession: false, autoRefreshToken: false },
  });
  const { data: authData, error: authError } = await userClient.auth.getUser();
  if (authError || !authData.user) return reply({ error: "Valid authenticated user required" }, 401);

  let body: Record<string, unknown>;
  try { body = await req.json(); } catch { return reply({ error: "Invalid JSON body" }, 400); }
  const requestId = String(body.request_id || "").trim();
  const collectionEventId = String(body.collection_event_id || "").trim();
  const orderId = String(body.order_id || "").trim();
  const resellerId = String(body.reseller_id || "").trim();
  const objectPath = String(body.storage_object_path || "").trim();
  const fileName = String(body.file_name || "").trim();
  const mimeType = String(body.mime_type || "").trim().toLowerCase();
  const expectedSha256 = String(body.sha256 || "").trim().toLowerCase();
  const evidenceType = String(body.evidence_type || "").trim();
  const note = String(body.note || "").trim();

  if (!/^[0-9a-f-]{36}$/i.test(requestId) ||
      !/^[0-9a-f-]{36}$/i.test(collectionEventId) ||
      !/^[0-9a-f-]{36}$/i.test(orderId) ||
      !/^[0-9a-f-]{36}$/i.test(resellerId)) {
    return reply({ error: "Invalid collection event/order/reseller identifier" }, 400);
  }
  if (!objectPath.startsWith(`reseller-collections/${collectionEventId}/`) ||
      objectPath.includes("..") || objectPath.startsWith("/")) {
    return reply({ error: "Evidence object path is outside this collection event" }, 400);
  }
  if (!fileName || fileName.length > 240 || !ALLOWED_MIME.has(mimeType) ||
      !/^[0-9a-f]{64}$/.test(expectedSha256) || note.length > 2000 ||
      !ALLOWED_TYPES.has(evidenceType)) {
    return reply({ error: "Collection evidence metadata is invalid" }, 400);
  }

  const { data: access, error: accessError } = await userClient.rpc(
    "admin_get_reseller_collection_evidence_access",
    { p_collection_event_id: collectionEventId },
  );
  if (accessError || !access ||
      access.collection_event_id !== collectionEventId ||
      access.order_id !== orderId || access.reseller_id !== resellerId) {
    return reply({ error: "Reseller collection event access denied" }, 403);
  }

  const { data: blob, error: downloadError } = await userClient.storage.from(BUCKET).download(objectPath);
  if (downloadError || !blob) return reply({ error: "Private collection evidence object could not be read" }, 403);
  if (blob.size < 1 || blob.size > MAX_BYTES) return reply({ error: "Evidence file size is outside the allowed range" }, 413);
  const actualSha256 = hex(await crypto.subtle.digest("SHA-256", await blob.arrayBuffer()));
  if (actualSha256 !== expectedSha256) return reply({ error: "Uploaded collection evidence SHA-256 mismatch" }, 409);

  const adminClient = createClient(url, serviceKey, {
    auth: { persistSession: false, autoRefreshToken: false },
  });
  const { data: registered, error: registerError } = await adminClient.rpc(
    "admin_register_reseller_collection_evidence",
    {
      p_request_id: requestId,
      p_collection_event_id: collectionEventId,
      p_order_id: orderId,
      p_reseller_id: resellerId,
      p_evidence_type: evidenceType,
      p_file_name: fileName,
      p_mime_type: mimeType,
      p_byte_size: blob.size,
      p_sha256: actualSha256,
      p_storage_object_path: objectPath,
      p_note: note,
      p_uploaded_by: authData.user.id,
    },
  );
  if (registerError || !registered) return reply({ error: "Reseller collection evidence registration failed" }, 409);
  return reply({ evidence: registered, sha256_verified: true });
});
