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

const BUCKET = "own-collection-statement-evidence";
const MAX_BYTES = 10 * 1024 * 1024;
const ALLOWED_MIME = new Set([
  "application/pdf",
  "image/jpeg",
  "image/png",
  "image/webp",
  "text/csv",
  "text/plain",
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
  if (!url || !anonKey || !serviceKey) return reply({ error: "Storage verification function is not configured" }, 500);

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

  const requestId = String(body.request_id || "").trim();
  const importId = String(body.import_id || "").trim();
  const objectPath = String(body.storage_object_path || "").trim();
  const fileName = String(body.file_name || "").trim();
  const mimeType = String(body.mime_type || "").trim().toLowerCase();
  const expectedSha256 = String(body.sha256 || "").trim().toLowerCase();
  const evidenceType = String(body.evidence_type || "").trim();
  const description = String(body.description || "").trim();
  const collisionGroup = String(body.collision_group_fingerprint || "").trim() || null;

  if (!/^[0-9a-f-]{36}$/i.test(requestId) || !/^[0-9a-f-]{36}$/i.test(importId)) {
    return reply({ error: "Invalid request or import identifier" }, 400);
  }
  if (!objectPath.startsWith("own-statements/" + importId + "/") || objectPath.includes("..") || objectPath.startsWith("/")) {
    return reply({ error: "Evidence object path is outside this Own statement import" }, 400);
  }
  if (!fileName || fileName.length > 240 || !ALLOWED_MIME.has(mimeType)) {
    return reply({ error: "Evidence filename or MIME type is not allowed" }, 400);
  }
  if (!/^[0-9a-f]{64}$/.test(expectedSha256) || description.length > 2000) {
    return reply({ error: "Evidence SHA-256 or description is invalid" }, 400);
  }
  if (!new Set(["statement_document", "transaction_receipt", "collision_support", "other"]).has(evidenceType)) {
    return reply({ error: "Unsupported evidence type" }, 400);
  }
  if (collisionGroup && !/^[0-9a-f]{32}$/.test(collisionGroup)) {
    return reply({ error: "Invalid collision group fingerprint" }, 400);
  }

  // This finance-protected RPC proves the caller can read the target Own import.
  const { data: importData, error: importError } = await userClient.rpc(
    "admin_get_own_collection_statement_import",
    { p_import_id: importId },
  );
  if (importError || !importData || importData.import_id !== importId) {
    return reply({ error: "Own Finance permission required or statement import not found" }, 403);
  }

  // Download under the caller JWT so Storage RLS is enforced before privileged registration.
  const { data: blob, error: downloadError } = await userClient.storage.from(BUCKET).download(objectPath);
  if (downloadError || !blob) return reply({ error: "Private evidence object could not be read" }, 403);
  if (blob.size < 1 || blob.size > MAX_BYTES) return reply({ error: "Evidence file size is outside the allowed range" }, 413);

  const actualSha256 = hex(await crypto.subtle.digest("SHA-256", await blob.arrayBuffer()));
  if (actualSha256 !== expectedSha256) {
    return reply({ error: "Uploaded evidence SHA-256 does not match the selected source file" }, 409);
  }

  const adminClient = createClient(url, serviceKey, {
    auth: { persistSession: false, autoRefreshToken: false },
  });
  const { data: registered, error: registerError } = await adminClient.rpc(
    "admin_register_own_statement_evidence",
    {
      p_request_id: requestId,
      p_import_id: importId,
      p_collision_group_fingerprint: collisionGroup,
      p_evidence_type: evidenceType,
      p_file_name: fileName,
      p_mime_type: mimeType,
      p_byte_size: blob.size,
      p_sha256: actualSha256,
      p_storage_object_path: objectPath,
      p_description: description,
      p_actor_id: authData.user.id,
    },
  );
  if (registerError || !registered) {
    return reply({ error: "Evidence metadata registration failed" }, 409);
  }

  return reply({ evidence: registered, sha256_verified: true });
});
