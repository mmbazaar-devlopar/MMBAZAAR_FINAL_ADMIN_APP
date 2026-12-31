import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

const reply = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });

function fromHex(value: string): Uint8Array | null {
  if (!/^[0-9a-f]{64}$/i.test(value)) return null;
  const bytes = new Uint8Array(32);
  for (let i = 0; i < 32; i++) bytes[i] = parseInt(value.slice(i * 2, i * 2 + 2), 16);
  return bytes;
}

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") return reply({ error: "POST required" }, 405);
  const secret = Deno.env.get("OWN_MEDIA_SCANNER_WEBHOOK_SECRET") || "";
  const url = Deno.env.get("SUPABASE_URL") || "";
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") || "";
  if (!secret || !url || !serviceKey) return reply({ error: "Scanner callback is not configured" }, 500);

  let body: Record<string, unknown>;
  try { body = await req.json(); }
  catch { return reply({ error: "Invalid JSON body" }, 400); }

  const assetId = String(body.asset_id || "").trim();
  const scannerJobId = String(body.scanner_job_id || "").trim();
  const scannerProvider = String(body.scanner_provider || "").trim();
  const scannerVersion = String(body.scanner_version || "").trim();
  const sha256 = String(body.sha256 || "").trim().toLowerCase();
  const verdict = String(body.verdict || "").trim();
  const detailCode = String(body.detail_code || "").trim();
  const timestamp = String(body.timestamp || "").trim();
  const signature = fromHex(String(body.signature || "").trim());
  if (!/^[0-9a-f-]{36}$/i.test(assetId) || !scannerJobId || scannerJobId.length > 180 ||
      !scannerProvider || scannerProvider.length > 80 || !/^[0-9a-f]{64}$/.test(sha256) ||
      !new Set(["clean","quarantined","scan_failed"]).has(verdict) ||
      !/^\d{10}$/.test(timestamp) || !signature) {
    return reply({ error: "Invalid scan callback fields" }, 400);
  }
  const sentAt = Number(timestamp);
  if (!Number.isFinite(sentAt) || Math.abs(Math.floor(Date.now() / 1000) - sentAt) > 300) {
    return reply({ error: "Expired scanner callback timestamp" }, 401);
  }

  const signedPayload = [timestamp, assetId, scannerJobId, sha256, verdict].join(".");
  const key = await crypto.subtle.importKey(
    "raw", new TextEncoder().encode(secret), { name: "HMAC", hash: "SHA-256" }, false, ["verify"],
  );
  const valid = await crypto.subtle.verify("HMAC", key, signature, new TextEncoder().encode(signedPayload));
  if (!valid) return reply({ error: "Invalid scanner signature" }, 401);

  const serviceClient = createClient(url, serviceKey, {
    auth: { persistSession: false, autoRefreshToken: false },
  });
  const { data, error } = await serviceClient.rpc("admin_apply_own_product_media_scan_result", {
    p_asset_id: assetId,
    p_scanner_job_id: scannerJobId,
    p_scanner_provider: scannerProvider,
    p_scanner_version: scannerVersion || null,
    p_file_sha256: sha256,
    p_verdict: verdict,
    p_detail_code: detailCode || null,
  });
  if (error || !data) return reply({ error: "Scan result could not be applied" }, 409);
  return reply({ result: data });
});
