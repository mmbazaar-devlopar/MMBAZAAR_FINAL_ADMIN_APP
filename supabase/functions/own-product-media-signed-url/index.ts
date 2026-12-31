import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

const reply = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), {
    status,
    headers: {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Content-Type": "application/json",
    },
  });

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
    "Access-Control-Allow-Methods": "POST, OPTIONS",
  }});
  if (req.method !== "POST") return reply({ error: "POST required" }, 405);
  const authorization = req.headers.get("Authorization") || "";
  if (!authorization.startsWith("Bearer ")) return reply({ error: "Authentication required" }, 401);

  const url = Deno.env.get("SUPABASE_URL") || "";
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY") || "";
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") || "";
  if (!url || !anonKey || !serviceKey) return reply({ error: "Signed media access is not configured" }, 500);

  const userClient = createClient(url, anonKey, {
    global: { headers: { Authorization: authorization } },
    auth: { persistSession: false, autoRefreshToken: false },
  });
  const { data: authData, error: authError } = await userClient.auth.getUser();
  if (authError || !authData.user) return reply({ error: "Valid authenticated user required" }, 401);

  let body: Record<string, unknown>;
  try { body = await req.json(); }
  catch { return reply({ error: "Invalid JSON body" }, 400); }
  const assetId = String(body.asset_id || "").trim();
  if (!/^[0-9a-f-]{36}$/i.test(assetId)) return reply({ error: "Invalid asset identifier" }, 400);

  // This user-JWT RPC enforces Own product ownership, MANAGE_PRODUCTS, active media and clean scan state.
  const { data: asset, error: assetError } = await userClient.rpc(
    "admin_get_own_product_media_asset", { p_asset_id: assetId },
  );
  if (assetError || !asset || asset.scan_status !== "clean") {
    return reply({ error: "Clean active Own media permission required" }, 403);
  }

  const serviceClient = createClient(url, serviceKey, {
    auth: { persistSession: false, autoRefreshToken: false },
  });
  const { data: signed, error: signError } = await serviceClient.storage
    .from("own-product-media")
    .createSignedUrl(String(asset.storage_object_path), 60);
  if (signError || !signed?.signedUrl) return reply({ error: "Could not issue short-lived media access" }, 502);

  return reply({
    asset_id: assetId,
    signed_url: signed.signedUrl,
    expires_in_seconds: 60,
    mime_type: asset.mime_type,
    file_name: asset.file_name,
    scan_status: "clean",
  });
});
