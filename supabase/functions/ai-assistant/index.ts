// Supabase Edge Function: ai-assistant
// Direct multi-turn fact-checking guidance via server-side Gemini (no login required).

import { buildCorsHeaders, checkRateLimit, jsonResponse, resolveClientKey } from "../_shared/security.ts";

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: buildCorsHeaders(req) });
  }
  if (req.method !== "POST") {
    return jsonResponse(req, { error: "Method not allowed" }, 405);
  }

  const geminiApiKey = Deno.env.get("GEMINI_API_KEY");
  if (!geminiApiKey) {
    return jsonResponse(req, { error: "Server GEMINI_API_KEY secret is not configured." }, 500);
  }

  const rateKey = resolveClientKey(req);
  if (!checkRateLimit(`chat:${rateKey}`, 30, 60_000)) {
    return jsonResponse(req, { error: "Chat rate limit reached; please wait a moment." }, 429);
  }

  const body = await req.json().catch(() => null);
  const message = typeof body?.message === "string" ? body.message.trim() : "";
  if (!message || message.length > 2000) {
    return jsonResponse(req, { error: "Message must be 1-2000 characters." }, 400);
  }

  const history = Array.isArray(body?.history) ? body.history.slice(-8) : [];
  const transcript = history
    .map((m: { isUser?: boolean; text?: string }) => `${m?.isUser ? "User" : "Assistant"}: ${String(m?.text || "").slice(0, 600)}`)
    .join("\n");

  const systemPrompt =
    "You are an objective AI fact-checking & media-literacy assistant. Explain lateral reading, claim verification steps, source reliability checks, and framing bias. NEVER invent citations, URLs, statistics, or facts. Clearly state uncertainty when evidence is unavailable.";

  const aiResp = await fetch(
    `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${geminiApiKey}`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        contents: [
          {
            parts: [
              {
                text: `${systemPrompt}\n\n${transcript ? `Conversation so far:\n${transcript}\n\n` : ""}User: ${message}`,
              },
            ],
          },
        ],
        generationConfig: { temperature: 0.3 },
      }),
    }
  );

  if (!aiResp.ok) {
    return jsonResponse(req, { error: "Upstream assistant request failed." }, 502);
  }

  const aiJson = await aiResp.json();
  const reply = String(aiJson?.candidates?.[0]?.content?.parts?.[0]?.text || "").trim();
  if (!reply) {
    return jsonResponse(req, { error: "Assistant returned an empty response." }, 502);
  }

  return jsonResponse(req, { reply });
});
