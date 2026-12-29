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

  const all: any[] = [];
  for (let page = 1; page <= 25; page++) {
    const target = new URL(endpoint);
    target.searchParams.set("per_page", "200");
    target.searchParams.set("page", String(page));
    const response = await fetch(target, {
      headers: { Authorization: `Bearer ${apiKey}`, Accept: "application/json" },
      redirect: "error",
      signal: AbortSignal.timeout(30000)
    });
    if (!response.ok) return reply({ error: `ResellHat API HTTP ${response.status}` }, 502);
    const type = response.headers.get("content-type") || "";
    if (!type.toLowerCase().includes("application/json")) return reply({ error: "ResellHat returned non-JSON data" }, 502);
    const rows = productRows(await response.json());
    all.push(...rows);
    if (rows.length < 200) break;
    if (page === 25) return reply({ error: "API pagination exceeded safe limit; no products were imported" }, 422);
  }
  const normalized = all.map(row => ({
    externalId: String(row?.id ?? "").trim(),
    title: String(row?.name || row?.title || "").trim(),
    purchase: number(row?.wholesale_price ?? row?.purchase_price ?? row?.price),
    price: number(row?.retail_price ?? row?.price),
    description: String(row?.description || "").slice(0, 2000),
    category: typeof row?.category === "string" ? row.category : String(row?.category?.name || row?.category?.title || ""),
    image: String(row?.image_url || row?.image || ""),
    stock: Math.max(0, Math.floor(number(row?.stock ?? row?.quantity ?? row?.qty))),
    sizes: options(row?.sizes), colors: options(row?.colors)
  })).filter(p => p.externalId && p.title && p.purchase > 0);
  // Some supplier pages can repeat an item; Postgres cannot upsert duplicate conflict keys in one batch.
  const valid = [...new Map(normalized.map(product => [product.externalId, product])).values()];
  if (!valid.length) return reply({ error: "API-তে কোনো বৈধ পণ্য পাওয়া যায়নি" }, 422);

  const existing = new Map<string, boolean>();
  for (let i = 0; i < valid.length; i += 100) {
    const ids = valid.slice(i, i + 100).map(p => p.externalId);
    const { data, error } = await admin.from("products").select("supplier_product_id,is_active")
      .eq("supplier_id", supplierId).in("supplier_product_id", ids);
    if (error) return reply({ error: error.message }, 500);
    for (const row of data || []) existing.set(String(row.supplier_product_id), row.is_active === true);
  }
  const payload = valid.map(p => ({
    title: p.title, purchase_price: p.purchase, price: p.price > 0 ? p.price : p.purchase,
    description: p.description, supplier_category_raw: p.category,
    supplier_id: supplierId, supplier_product_id: p.externalId,
    stock: p.stock, image_url: p.image, sizes: p.sizes, colors: p.colors,
    is_active: existing.get(p.externalId) ?? false
  }));
  let imported = 0;
  for (let i = 0; i < payload.length; i += 100) {
    const { error } = await admin.from("products").upsert(payload.slice(i, i + 100), {
      onConflict: "supplier_id,supplier_product_id"
    });
    if (error) return reply({ error: error.message, imported }, 500);
    imported += Math.min(100, payload.length - i);
  }
  return reply({ ok: true, fetched: all.length, imported, message: `${imported}টি পণ্য ResellHat থেকে সিঙ্ক হয়েছে। নতুন পণ্য নিষ্ক্রিয় থাকবে; Admin ক্যাটালগ থেকে বেছে সক্রিয় করবেন।` });
});
