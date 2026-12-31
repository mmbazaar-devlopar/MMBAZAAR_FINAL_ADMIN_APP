import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

function constantTimeEqual(left: string, right: string): boolean {
  if (left.length !== right.length) return false;
  let diff = 0;
  for (let i = 0; i < left.length; i++) diff |= left.charCodeAt(i) ^ right.charCodeAt(i);
  return diff === 0;
}

const reply = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") return reply({ error: "POST required" }, 405);
  const expectedSecret = Deno.env.get("OWN_PIM_RECOMPUTE_WORKER_SECRET") || "";
  const providedSecret = req.headers.get("x-own-pim-worker-secret") || "";
  if (!expectedSecret || !providedSecret || !constantTimeEqual(providedSecret, expectedSecret)) {
    return reply({ error: "Trusted worker authentication required" }, 401);
  }
  const url = Deno.env.get("SUPABASE_URL") || "";
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") || "";
  if (!url || !serviceKey) return reply({ error: "Own PIM worker is not configured" }, 500);

  let limit = 50;
  if (req.headers.get("content-type")?.includes("application/json")) {
    try {
      const body = await req.json();
      const requested = Number(body?.limit ?? 50);
      if (Number.isInteger(requested)) limit = requested;
    } catch {
      return reply({ error: "Invalid worker payload" }, 400);
    }
  }
  if (limit < 1 || limit > 200) return reply({ error: "Worker limit must be between 1 and 200" }, 400);

  const serviceClient = createClient(url, serviceKey, {
    auth: { persistSession: false, autoRefreshToken: false },
  });
  const { data, error } = await serviceClient.rpc("admin_process_own_pim_completeness_jobs", {
    p_limit: limit,
  });
  if (error || !data) return reply({ error: "Own PIM completeness batch failed" }, 409);
  return reply({ result: data });
});
