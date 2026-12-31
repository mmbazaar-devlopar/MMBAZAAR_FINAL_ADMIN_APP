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

const BUCKET = "own-product-media";
const MAX_BYTES = 25 * 1024 * 1024;
const MIME_EXTENSIONS: Record<string, string> = {
  "image/jpeg": "jpg",
  "image/png": "png",
  "image/webp": "webp",
  "video/mp4": "mp4",
  "application/pdf": "pdf",
};

function decodeBase64(value: string): Uint8Array {
  const normalized = value.replace(/^data:[^,]+,/, "").replace(/\s/g, "");
  if (!normalized || normalized.length > Math.ceil(MAX_BYTES * 4 / 3) + 8 ||
      !/^[A-Za-z0-9+/]*={0,2}$/.test(normalized)) {
    throw new Error("Invalid or oversized base64 payload");
  }
  const binary = atob(normalized);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
  return bytes;
}

function hasExpectedSignature(bytes: Uint8Array, mime: string): boolean {
  if (mime === "image/jpeg") return bytes.length >= 3 && bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff;
  if (mime === "image/png") return bytes.length >= 8 &&
    [0x89,0x50,0x4e,0x47,0x0d,0x0a,0x1a,0x0a].every((v,i) => bytes[i] === v);
  if (mime === "image/webp") return bytes.length >= 12 &&
    String.fromCharCode(...bytes.slice(0,4)) === "RIFF" &&
    String.fromCharCode(...bytes.slice(8,12)) === "WEBP";
  if (mime === "application/pdf") return bytes.length >= 5 && String.fromCharCode(...bytes.slice(0,5)) === "%PDF-";
  if (mime === "video/mp4") return bytes.length >= 12 && String.fromCharCode(...bytes.slice(4,8)) === "ftyp";
  return false;
}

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
  if (!url || !anonKey || !serviceKey) return reply({ error: "Own media upload is not configured" }, 500);

  const userClient = createClient(url, anonKey, {
    global: { headers: { Authorization: authorization } },
    auth: { persistSession: false, autoRefreshToken: false },
  });
  const { data: authData, error: authError } = await userClient.auth.getUser();
  if (authError || !authData.user) return reply({ error: "Valid authenticated user required" }, 401);

  let body: Record<string, unknown>;
  try { body = await req.json(); }
  catch { return reply({ error: "Invalid JSON body" }, 400); }

  const productId = String(body.product_id || "").trim();
  const mediaId = String(body.media_id || "").trim();
  const fileName = String(body.file_name || "").trim();
  const mimeType = String(body.mime_type || "").trim().toLowerCase();
  const encoded = String(body.file_base64 || "");
  if (!/^[A-Za-z0-9_-]{1,128}$/.test(productId) || !/^[0-9a-f-]{36}$/i.test(mediaId)) {
    return reply({ error: "Invalid Own product or media identifier" }, 400);
  }
  if (!fileName || fileName.length > 240 || !MIME_EXTENSIONS[mimeType]) {
    return reply({ error: "File name or MIME type is not allowed" }, 400);
  }

  // The authenticated RPC checks both MANAGE_PRODUCTS and Own product ownership.
  const { data: pimAccess, error: pimError } = await userClient.rpc(
    "admin_list_own_pim_attributes", { p_product_id: productId },
  );
  if (pimError || !pimAccess) return reply({ error: "Own product permission required" }, 403);

  let bytes: Uint8Array;
  try { bytes = decodeBase64(encoded); }
  catch { return reply({ error: "Invalid or oversized media payload" }, 413); }
  if (bytes.length < 1 || bytes.length > MAX_BYTES) return reply({ error: "Media size must be between 1 byte and 25 MB" }, 413);
  if (!hasExpectedSignature(bytes, mimeType)) return reply({ error: "File signature does not match the declared MIME type" }, 415);

  const sha256 = hex(await crypto.subtle.digest("SHA-256", bytes));
  const assetId = crypto.randomUUID();
  const objectPath = `own-products/${productId}/${assetId}.${MIME_EXTENSIONS[mimeType]}`;
  const serviceClient = createClient(url, serviceKey, {
    auth: { persistSession: false, autoRefreshToken: false },
  });

  const { error: uploadError } = await serviceClient.storage.from(BUCKET).upload(
    objectPath, bytes, { contentType: mimeType, cacheControl: "0", upsert: false },
  );
  if (uploadError) return reply({ error: "Private media upload failed" }, 502);

  const { data: registered, error: registerError } = await userClient.rpc(
    "admin_register_own_product_media_asset",
    {
      p_asset_id: assetId,
      p_product_id: productId,
      p_media_id: mediaId,
      p_storage_object_path: objectPath,
      p_file_name: fileName,
      p_mime_type: mimeType,
      p_byte_size: bytes.length,
      p_sha256: sha256,
    },
  );
  if (registerError || !registered) {
    await serviceClient.storage.from(BUCKET).remove([objectPath]);
    return reply({ error: "Media metadata registration failed; uploaded object was rolled back" }, 409);
  }

  // No signed URL is issued until a separate malware scanner marks scan_status=clean.
  return reply({ asset: registered, scan_status: "pending_scan", access: "withheld_until_scan_clean" }, 202);
});
