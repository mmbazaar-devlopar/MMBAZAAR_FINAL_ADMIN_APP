import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};
const reply = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { ...cors, "Content-Type": "application/json" } });

function productRows(root: any): any[] {
  const data = root?.data;
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.data)) return data.data;
  if (Array.isArray(data?.products)) return data.products;
  if (Array.isArray(root?.products)) return root.products;
  return [];
}
function number(value: unknown): number {
  const parsed = typeof value === "number" ? value : Number(String(value ?? "").replace(/[^0-9.\-]/g, ""));
  return Number.isFinite(parsed) ? parsed : 0;
}
function options(value: unknown): string[] {
  const values = Array.isArray(value) ? value : String(value ?? "").split(/[,;|/\n]+/);
  return [...new Set(values.map(v => String(v).trim()).filter(Boolean))].slice(0, 100);
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return reply({ error: "POST required" }, 405);
  const authorization = req.headers.get("Authorization") || "";
  if (!authorization.startsWith("Bearer ")) return reply({ error: "Authentication required" }, 401);
  const url = Deno.env.get("SUPABASE_URL") || "";
  const anon = Deno.env.get("SUPABASE_ANON_KEY") || "";
  const service = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") || "";
  if (!url || !anon || !service) return reply({ error: "Supabase function secrets are missing" }, 500);

  const userClient = createClient(url, anon, { global: { headers: { Authorization: authorization } } });
  const { data: allowed, error: authError } = await userClient.rpc("admin_can_manage_products");
  if (authError || allowed !== true) return reply({ error: "পণ্য পরিচালনার অনুমতি নেই" }, 403);

  const admin = createClient(url, service, { auth: { persistSession: false, autoRefreshToken: false } });
  let body: any;
  try { body = await req.json(); } catch { return reply({ error: "Invalid JSON body" }, 400); }
  const action = String(body.action || "sync");
  const supplierId = "resellhat";
  const endpoint = "https://resellhat.com/api/v1/products";

  if (action === "configure") {
    const apiKey = String(body.api_key || "").trim();
    if (apiKey.length < 12 || apiKey.length > 512) return reply({ error: "সঠিক ResellHat API Key দিন" }, 400);
    const { error: supplierError } = await admin.from("suppliers").upsert({
      id: supplierId, name: "ResellHat", api_endpoint: endpoint,
      integration_key: "resellhat", business_rules_status: "configured",
      automation_enabled: true, pricing_mode: "manual"
    }, { onConflict: "id" });
    if (supplierError) return reply({ error: supplierError.message }, 500);
    const { error: secretError } = await admin.rpc("resellhat_store_api_key", { p_api_key: apiKey });
    if (secretError) return reply({ error: "API credential secure storage failed" }, 500);
    return reply({ ok: true, message: "ResellHat API নিরাপদে সংরক্ষণ হয়েছে" });
  }

  if (action !== "sync") return reply({ error: "Unsupported action" }, 400);
  const { data: apiKey, error: secretError } = await admin.rpc("resellhat_get_api_key");
  if (secretError || typeof apiKey !== "string" || !apiKey.trim()) {
    return reply({ error: "প্রথমে ResellHat API Key কনফিগার করুন" }, 409);
  }
  const { data: supplier, error: supplierError } = await admin.from("suppliers")
    .select("id,profit_percent").eq("id", supplierId).single();
  if (supplierError || !supplier) return reply({ error: "ResellHat supplier configuration missing" }, 409);

  const runId = crypto.randomUUID();
  const { error: runInsertError } = await admin.from("resellhat_sync_runs").insert({
    id: runId,
    request_id: runId,
    supplier_id: supplierId,
    operation: "catalogue_sync",
    status: "running",
    triggered_by: "admin"
  });
  if (runInsertError) return reply({ error: "Supplier sync history could not be started; catalogue was not changed" }, 500);

  const finishRun = async (
    status: "succeeded" | "failed" | "partial",
    fetchedCount: number,
    importedCount: number,
    skippedCount: number,
    errorCode = "",
    errorMessage = ""
  ) => {
    const { error } = await admin.from("supplier_integration_sync_runs").update({
      status,
      fetched_count: Math.max(0, fetchedCount),
      imported_count: Math.max(0, importedCount),
      skipped_count: Math.max(0, skippedCount),
      error_code: errorCode.slice(0, 80),
      error_message: errorMessage.slice(0, 1000),
      finished_at: new Date().toISOString()
    }).eq("id", runId).eq("status", "running");
    return !error;
  };
  const failRun = async (error: string, httpStatus: number, errorCode: string, fetchedCount = 0, importedCount = 0) => {
    await finishRun(importedCount > 0 ? "partial" : "failed", fetchedCount, importedCount,
      Math.max(0, fetchedCount - importedCount), errorCode, error);
    return reply({ error, run_id: runId, imported: importedCount }, httpStatus);
  };

  const all: any[] = [];
  for (let page = 1; page <= 25; page++) {
    const target = new URL(endpoint);
    target.searchParams.set("per_page", "200");
    target.searchParams.set("page", String(page));
    let response: Response;
    try {
      response = await fetch(target, {
        headers: { Authorization: `Bearer ${apiKey}`, Accept: "application/json" },
        redirect: "error",
        signal: AbortSignal.timeout(30000)
      });
    } catch {
      return await failRun("ResellHat API request failed or timed out", 502, "provider_unreachable", all.length);
    }
    if (!response.ok) return await failRun(`ResellHat API HTTP ${response.status}`, 502, `provider_http_${response.status}`, all.length);
    const type = response.headers.get("content-type") || "";
    if (!type.toLowerCase().includes("application/json")) {
      return await failRun("ResellHat returned non-JSON data", 502, "invalid_provider_content_type", all.length);
    }
    let rows: any[];
    try { rows = productRows(await response.json()); } catch {
      return await failRun("ResellHat returned an unreadable JSON response", 502, "invalid_provider_json", all.length);
    }
    all.push(...rows);
    pagesFetched += 1;
    if (rows.length < 200) break;
    if (page === 25) return await failRun("API pagination exceeded safe limit; no products were imported", 422, "pagination_limit_exceeded", all.length);
  }
  // ResellHat does not provide MM BAZAAR-owned inventory. Never read or write supplier stock here.
  const normalized = all.map(row => ({
    externalId: String(row?.id ?? "").trim(),
    title: String(row?.name || row?.title || "").trim(),
    purchase: number(row?.wholesale_price ?? row?.purchase_price ?? row?.price),
    price: number(row?.retail_price ?? row?.price),
    description: String(row?.description || "").slice(0, 2000),
    category: typeof row?.category === "string" ? row.category : String(row?.category?.name || row?.category?.title || ""),
    image: String(row?.image_url || row?.image || ""),
    sizes: options(row?.sizes), colors: options(row?.colors)
  })).filter(p => p.externalId && p.title && p.purchase > 0);
  // Some supplier pages can repeat an item; Postgres cannot upsert duplicate conflict keys in one batch.
  const valid = [...new Map(normalized.map(product => [product.externalId, product])).values()];
  duplicateCount = Math.max(0, normalized.length - valid.length);
  if (!valid.length) return await failRun("API-তে কোনো বৈধ পণ্য পাওয়া যায়নি", 422, "no_valid_products", all.length);

  const existing = new Map<string, boolean>();
  for (let i = 0; i < valid.length; i += 100) {
    const ids = valid.slice(i, i + 100).map(p => p.externalId);
    const { data, error } = await admin.from("products").select("supplier_product_id,is_active")
      .eq("supplier_id", supplierId).in("supplier_product_id", ids);
    if (error) return await failRun("Existing supplier catalogue could not be loaded", 500, "catalogue_read_failed", all.length);
    for (const row of data || []) existing.set(String(row.supplier_product_id), row.is_active === true);
  }
  const payload = valid.map(p => ({
    title: p.title, purchase_price: p.purchase, price: p.price > 0 ? p.price : p.purchase,
    description: p.description, supplier_category_raw: p.category,
    supplier_id: supplierId, supplier_product_id: p.externalId,
    image_url: p.image, sizes: p.sizes, colors: p.colors,
    is_active: existing.get(p.externalId) ?? false
  }));
  let imported = 0;
  for (let i = 0; i < payload.length; i += 100) {
    const batch = payload.slice(i, i + 100);
    const { error } = await admin.from("products").upsert(batch, {
      onConflict: "supplier_id,supplier_product_id"
    });
    if (error) return await failRun("Supplier catalogue import stopped before all batches completed", 500, "catalogue_import_failed", all.length, imported);
    batch.forEach(product => {
      if (existing.has(String(product.supplier_product_id))) updatedCount += 1;
      else addedCount += 1;
    });
    imported += batch.length;
  }
  const skipped = Math.max(0, all.length - valid.length);
  const historySaved = await finishRun("succeeded", all.length, imported, skipped);
  if (!historySaved) {
    return reply({
      ok: true, fetched: all.length, imported, skipped, run_id: runId,
      warning: "Catalogue sync completed but the final history status could not be saved."
    }, 200);
  }
  return reply({
    ok: true, fetched: all.length, imported, skipped, run_id: runId,
    message: `${imported}টি পণ্য ResellHat থেকে সিঙ্ক হয়েছে। নতুন পণ্য নিষ্ক্রিয় থাকবে; Admin ক্যাটালগ থেকে বেছে সক্রিয় করবেন।`
  });
});
