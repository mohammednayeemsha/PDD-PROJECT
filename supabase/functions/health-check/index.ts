// Supabase Edge Function: health-check
// Verifies environment configuration and database reachability without exposing secrets.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";
import { buildCorsHeaders, jsonResponse } from "../_shared/security.ts";

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: buildCorsHeaders(req) });
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const supabaseAnonKey = Deno.env.get("SUPABASE_ANON_KEY");
  const geminiConfigured = Boolean(Deno.env.get("GEMINI_API_KEY"));
  const mlApiConfigured = Boolean(Deno.env.get("ML_API_URL"));

  let databaseReachable = false;
  if (supabaseUrl && supabaseAnonKey) {
    try {
      const supabase = createClient(supabaseUrl, supabaseAnonKey);
      const { error } = await supabase.from("regional_reports").select("id", { count: "exact", head: true });
      databaseReachable = !error || error.code === "42501"; // RLS active = DB reachable
    } catch {
      databaseReachable = false;
    }
  }

  const healthy = Boolean(supabaseUrl && supabaseAnonKey && geminiConfigured && databaseReachable);
  return jsonResponse(
    req,
    {
      status: healthy ? "ok" : "degraded",
      timestamp: new Date().toISOString(),
      checks: {
        supabaseUrlConfigured: Boolean(supabaseUrl),
        supabaseAnonKeyConfigured: Boolean(supabaseAnonKey),
        geminiConfigured,
        mlApiConfigured,
        databaseReachable,
      },
    },
    healthy ? 200 : 503
  );
});
