// Supabase Edge Function: analyze-news
// Handles TEXT, URL (SSRF-protected fetch), and IMAGE (multimodal) news verification via server-side Gemini.
// Optional ML_API_URL integration for scikit-learn TF-IDF + Logistic Regression baseline scores.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";
import {
  buildCorsHeaders,
  checkRateLimit,
  jsonResponse,
  resolveClientKey,
  stripHtmlToArticleText,
  validatePublicHttpUrl,
} from "../_shared/security.ts";

const VALID_CATEGORIES = new Set([
  "VERIFIED",
  "LIKELY_TRUE",
  "MISLEADING",
  "LIKELY_FALSE",
  "UNVERIFIED",
]);
const ALLOWED_IMAGE_MIME = new Set(["image/jpeg", "image/png", "image/webp"]);
const MAX_IMAGE_BASE64_LEN = 4_500_000; // ~3.3 MB raw image

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: buildCorsHeaders(req) });
  }
  if (req.method !== "POST") {
    return jsonResponse(req, { error: "Method not allowed" }, 405);
  }

  const authHeader = req.headers.get("Authorization") || "";
  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const supabaseAnonKey = Deno.env.get("SUPABASE_ANON_KEY");
  const geminiApiKey = Deno.env.get("GEMINI_API_KEY");
  const mlApiUrl = Deno.env.get("ML_API_URL") || "";

  if (!geminiApiKey) {
    return jsonResponse(req, { error: "Server GEMINI_API_KEY secret is not configured." }, 500);
  }

  let supabase: ReturnType<typeof createClient> | null = null;
  let userId: string | null = null;
  if (supabaseUrl && supabaseAnonKey && authHeader) {
    const token = authHeader.replace(/^Bearer\s+/i, "").trim();
    if (token && token !== supabaseAnonKey) {
      supabase = createClient(supabaseUrl, supabaseAnonKey, {
        global: { headers: { Authorization: authHeader } },
      });
      const { data: userData } = await supabase.auth.getUser().catch(() => ({ data: { user: null } }));
      userId = userData?.user?.id ?? null;
    }
  }

  const rateKey = resolveClientKey(req, userId);
  if (!checkRateLimit(`analyze:${rateKey}`, 20, 60_000)) {
    return jsonResponse(req, { error: "Rate limit exceeded. Please wait a minute before retrying." }, 429);
  }

  const body = await req.json().catch(() => null);
  if (!body || typeof body !== "object") {
    return jsonResponse(req, { error: "Invalid JSON payload." }, 400);
  }

  const inputType = String(body.inputType || "TEXT").toUpperCase();
  if (!["TEXT", "URL", "IMAGE"].includes(inputType)) {
    return jsonResponse(req, { error: "inputType must be TEXT, URL, or IMAGE." }, 400);
  }

  const region = typeof body.region === "string" && body.region.trim() ? body.region.trim().slice(0, 60) : null;
  const saveToDb = body.save !== false;
  const mlSignalScoreClient = Math.max(0, Math.min(100, Number(body.mlSignalScore ?? 50)));
  const mlSignalLabelClient = typeof body.mlSignalLabel === "string" ? body.mlSignalLabel.slice(0, 80) : "Linguistic Heuristic Baseline";

  let textContent = typeof body.text === "string" ? body.text.trim() : "";
  let sourceUrl: string | null = null;
  let imageBase64: string | null = null;
  let imageMimeType: string | null = null;
  let fetchedTitle = "";

  if (inputType === "TEXT") {
    if (textContent.length < 15 || textContent.length > 6000) {
      return jsonResponse(req, { error: "News text must be between 15 and 6000 characters." }, 400);
    }
  } else if (inputType === "URL") {
    const rawUrl = typeof body.url === "string" ? body.url.trim() : "";
    const urlCheck = validatePublicHttpUrl(rawUrl);
    if (!urlCheck.ok) {
      return jsonResponse(req, { error: urlCheck.reason }, 400);
    }
    sourceUrl = urlCheck.url.toString();

    // Server-side SSRF-protected fetch with strict timeout
    try {
      const controller = new AbortController();
      const timeout = setTimeout(() => controller.abort(), 10_000);
      const pageResp = await fetch(sourceUrl, {
        signal: controller.signal,
        headers: {
          "User-Agent": "FakeNewsDetectorBot/1.0 (+verification-fetch)",
          Accept: "text/html,text/plain",
        },
        redirect: "follow",
      });
      clearTimeout(timeout);
      if (pageResp.ok) {
        const html = await pageResp.text();
        const extracted = stripHtmlToArticleText(html);
        fetchedTitle = extracted.title;
        if (extracted.text.length >= 40) {
          textContent = [
            extracted.title ? `Title: ${extracted.title}` : "",
            textContent ? `User excerpt: ${textContent}` : "",
            extracted.text,
          ]
            .filter(Boolean)
            .join("\n\n")
            .slice(0, 6000);
        }
      }
    } catch {
      // Fallback cleanly to user-supplied excerpt + URL if target site blocks automated fetch
    }

    if (textContent.length < 15) {
      textContent = `Article URL submitted for review: ${sourceUrl}`;
    }
  } else if (inputType === "IMAGE") {
    imageBase64 = typeof body.imageBase64 === "string" ? body.imageBase64.trim() : "";
    imageMimeType = typeof body.imageMimeType === "string" ? body.imageMimeType.trim().toLowerCase() : "";
    if (!imageBase64 || !ALLOWED_IMAGE_MIME.has(imageMimeType)) {
      return jsonResponse(req, { error: "Valid JPEG, PNG, or WEBP image data is required." }, 400);
    }
    if (imageBase64.length > MAX_IMAGE_BASE64_LEN) {
      return jsonResponse(req, { error: "Image payload exceeds 3.3 MB limit." }, 413);
    }
    if (!textContent) {
      textContent = "Inspect the attached news screenshot or graphic for claims and potential manipulation cues.";
    }
  }

  // Optional external Python ML classifier call (clearly separated from factual verification)
  let mlScore = mlSignalScoreClient;
  let mlLabel = mlSignalLabelClient;
  if (mlApiUrl && textContent.length >= 20) {
    try {
      const mlResp = await fetch(`${mlApiUrl.replace(/\/$/, "")}/predict`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ text: textContent.slice(0, 4000) }),
      });
      if (mlResp.ok) {
        const mlJson = await mlResp.json();
        if (mlJson?.trained === true && typeof mlJson?.credibility_probability === "number") {
          mlScore = Math.round(mlJson.credibility_probability * 100);
          mlLabel = `Python ML (${mlJson.model_version || "logreg"})`;
        }
      }
    } catch {
      // Continue safely with client linguistic baseline if ML server is unreachable
    }
  }

  const systemPrompt = [
    "You are an objective, evidence-based journalism verification analyst.",
    "STRICT SAFETY RULES:",
    "1. NEVER declare a claim false solely because a machine learning model predicts it is false.",
    "2. NEVER invent sources, URLs, quotations, publication dates, or statistics.",
    "3. If independent verification evidence is unavailable, return category 'UNVERIFIED' and explain what cannot be verified.",
    "4. Distinguish model confidence from factual certainty. Never present AI output as official fact-checking certification.",
    "Return ONLY valid JSON with exact keys:",
    "{",
    '  "title": "short headline (max 160 chars)",',
    '  "category": "VERIFIED | LIKELY_TRUE | MISLEADING | LIKELY_FALSE | UNVERIFIED",',
    '  "credibilityScore": 0-100,',
    '  "confidenceLevel": "HIGH | MEDIUM | LOW",',
    '  "evidenceSummary": "concise evidence overview",',
    '  "reasoning": "transparent step-by-step explanation",',
    '  "uncertaintyExplanation": "explicit limitations and uncertainty",',
    '  "extractedClaims": ["..."],',
    '  "suspiciousPhrases": ["..."],',
    '  "missingContext": ["..."],',
    '  "sources": [{ "name": "...", "url": "https://... or null", "stance": "SUPPORTING|CONTRADICTING|NEUTRAL", "publishedAt": "YYYY-MM-DD or null" }]',
    "}",
  ].join("\n");

  const parts: Array<Record<string, unknown>> = [
    {
      text: `${systemPrompt}\n\nInput Type: ${inputType}\n${sourceUrl ? `Source URL: ${sourceUrl}\n` : ""}Linguistic ML Signal (stylistic only, NOT proof): ${mlScore}/100 (${mlLabel})\n\nContent:\n${textContent}`,
    },
  ];
  if (imageBase64 && imageMimeType) {
    parts.push({
      inline_data: {
        mime_type: imageMimeType,
        data: imageBase64,
      },
    });
  }

  const geminiEndpoint =
    `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${geminiApiKey}`;

  const aiResp = await fetch(geminiEndpoint, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      contents: [{ parts }],
      generationConfig: { responseMimeType: "application/json", temperature: 0.2 },
    }),
  });

  if (aiResp.status === 429) {
    return jsonResponse(req, { error: "AI rate limit reached; please retry shortly." }, 429);
  }
  if (!aiResp.ok) {
    return jsonResponse(req, { error: "Upstream Gemini verification request failed." }, 502);
  }

  const aiJson = await aiResp.json();
  const rawText = String(aiJson?.candidates?.[0]?.content?.parts?.[0]?.text || "");
  let parsed: Record<string, unknown>;
  try {
    parsed = JSON.parse(rawText);
  } catch {
    return jsonResponse(req, { error: "Gemini returned malformed JSON." }, 502);
  }

  const category = VALID_CATEGORIES.has(String(parsed.category || "").toUpperCase())
    ? String(parsed.category).toUpperCase()
    : "UNVERIFIED";
  const score = Math.max(0, Math.min(100, Math.round(Number(parsed.credibilityScore ?? 50))));
  const confidenceLevel = ["HIGH", "MEDIUM", "LOW"].includes(String(parsed.confidenceLevel || "").toUpperCase())
    ? String(parsed.confidenceLevel).toUpperCase()
    : "LOW";

  const extractedClaims = Array.isArray(parsed.extractedClaims) ? parsed.extractedClaims.map(String).slice(0, 12) : [];
  const suspiciousPhrases = Array.isArray(parsed.suspiciousPhrases) ? parsed.suspiciousPhrases.map(String).slice(0, 12) : [];
  const missingContext = Array.isArray(parsed.missingContext) ? parsed.missingContext.map(String).slice(0, 12) : [];
  const rawSources = Array.isArray(parsed.sources) ? parsed.sources.slice(0, 10) : [];

  const title = String(parsed.title || fetchedTitle || "Analyzed News Item").slice(0, 180);
  const evidenceSummary = String(parsed.evidenceSummary || "Insufficient independent evidence to confirm.");
  const reasoning = String(parsed.reasoning || "Review extracted claims and consult primary sources.");
  const uncertaintyExplanation = String(
    parsed.uncertaintyExplanation ||
      "AI-assisted assessments are not official fact-checking certifications. Verify with primary reporting."
  );

  const generatedId = crypto.randomUUID();
  let persistedAnalysis: Record<string, unknown> = {
    id: generatedId,
    user_id: userId || rateKey,
    input_type: inputType,
    title,
    content_snippet: textContent.slice(0, 1200),
    source_url: sourceUrl,
    region,
    category,
    credibility_score: score,
    confidence_level: confidenceLevel,
    ml_signal_score: mlScore,
    ml_signal_label: mlLabel,
    evidence_summary: evidenceSummary,
    reasoning,
    uncertainty_explanation: uncertaintyExplanation,
    extracted_claims: extractedClaims,
    suspicious_phrases: suspiciousPhrases,
    missing_context: missingContext,
    shared_to_map: false,
    moderation_status: "ACTIVE",
    created_at: new Date().toISOString(),
  };

  if (saveToDb && supabase && userId) {
    const { data: savedRow, error: insertError } = await supabase
      .from("news_analyses")
      .insert({
        user_id: userId,
        input_type: inputType,
        title,
        content_snippet: textContent.slice(0, 1200),
        source_url: sourceUrl,
        region,
        category,
        credibility_score: score,
        confidence_level: confidenceLevel,
        ml_signal_score: mlScore,
        ml_signal_label: mlLabel,
        evidence_summary: evidenceSummary,
        reasoning,
        uncertainty_explanation: uncertaintyExplanation,
        extracted_claims: extractedClaims,
        suspicious_phrases: suspiciousPhrases,
        missing_context: missingContext,
      })
      .select()
      .single();

    if (insertError) {
      return jsonResponse(req, { error: insertError.message }, 500);
    }
    persistedAnalysis = savedRow;

    // Persist normalized sources & evidence records
    if (savedRow?.id && rawSources.length > 0) {
      const sourceRows = rawSources.map((s: Record<string, unknown>) => ({
        analysis_id: savedRow.id,
        user_id: userId,
        source_name: String(s?.name || "Referenced Source").slice(0, 160),
        source_url: typeof s?.url === "string" && /^https?:\/\//i.test(s.url) ? s.url.slice(0, 500) : null,
        stance: ["SUPPORTING", "CONTRADICTING", "NEUTRAL"].includes(String(s?.stance || "").toUpperCase())
          ? String(s.stance).toUpperCase()
          : "NEUTRAL",
        published_at: typeof s?.publishedAt === "string" ? s.publishedAt.slice(0, 40) : null,
      }));
      await supabase.from("news_sources").insert(sourceRows);

      const evidenceRows = sourceRows.map((sr) => ({
        analysis_id: savedRow.id,
        user_id: userId,
        evidence_type: sr.stance === "CONTRADICTING" ? "CONTRADICTING" : "SUPPORTING",
        summary: sr.source_name,
        source_name: sr.source_name,
        source_url: sr.source_url,
        published_at: sr.published_at,
      }));
      await supabase.from("evidence_records").insert(evidenceRows);
    }
  }

  return jsonResponse(req, {
    analysis: persistedAnalysis,
    sources: rawSources,
  });
});
