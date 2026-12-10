// Shared security helpers for Supabase Edge Functions:
// - Strict CORS origin handling (configurable ALLOWED_ORIGINS, never wildcard on auth mutations if configured)
// - SSRF protection blocking private/loopback/link-local/metadata IP ranges
// - Per-user sliding-window rate limiting
// - Safe JSON response helpers

const rateWindowMap = new Map<string, { count: number; resetAt: number }>();

export function buildCorsHeaders(req: Request): Record<string, string> {
  const origin = req.headers.get("Origin") || "";
  const allowedRaw = Deno.env.get("ALLOWED_ORIGINS") || "";
  const allowed = allowedRaw
    .split(",")
    .map((o) => o.trim())
    .filter(Boolean);

  let allowOrigin = origin || "null";
  if (allowed.length > 0) {
    allowOrigin = allowed.includes(origin) ? origin : allowed[0];
  } else if (!origin) {
    allowOrigin = "https://localhost";
  }

  return {
    "Access-Control-Allow-Origin": allowOrigin,
    "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type, x-device-id",
    "Access-Control-Allow-Methods": "POST, GET, OPTIONS",
    "Vary": "Origin",
  };
}

export function resolveClientKey(req: Request, userId?: string | null): string {
  if (userId) return `user:${userId}`;
  const deviceId = (req.headers.get("x-device-id") || "").trim().slice(0, 64);
  if (deviceId) return `device:${deviceId}`;
  const forwarded = (req.headers.get("x-forwarded-for") || req.headers.get("cf-connecting-ip") || "anonymous")
    .split(",")[0]
    .trim()
    .slice(0, 64);
  return `ip:${forwarded || "anonymous"}`;
}

export function jsonResponse(
  req: Request,
  body: Record<string, unknown>,
  status = 200
): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json",
      ...buildCorsHeaders(req),
    },
  });
}

export function checkRateLimit(clientKey: string, maxRequests = 20, windowMs = 60_000): boolean {
  const now = Date.now();
  const entry = rateWindowMap.get(clientKey);
  if (!entry || entry.resetAt <= now) {
    rateWindowMap.set(clientKey, { count: 1, resetAt: now + windowMs });
    return true;
  }
  if (entry.count >= maxRequests) {
    return false;
  }
  entry.count += 1;
  return true;
}

const PRIVATE_HOST_PATTERNS = [
  /^localhost$/i,
  /\.local$/i,
  /\.internal$/i,
  /^127\./,
  /^10\./,
  /^0\./,
  /^169\.254\./,
  /^192\.168\./,
  /^172\.(1[6-9]|2\d|3[01])\./,
  /^\[?::1\]?$/,
  /^\[?fe80:/i,
  /^\[?fc/i,
  /^\[?fd/i,
];

export function validatePublicHttpUrl(rawUrl: string): { ok: true; url: URL } | { ok: false; reason: string } {
  let parsed: URL;
  try {
    parsed = new URL(rawUrl.trim());
  } catch {
    return { ok: false, reason: "Invalid URL syntax." };
  }

  if (parsed.protocol !== "http:" && parsed.protocol !== "https:") {
    return { ok: false, reason: "Only http:// and https:// URLs are allowed." };
  }

  const host = parsed.hostname.toLowerCase();
  if (!host || !host.includes(".")) {
    return { ok: false, reason: "URL must contain a valid public domain name." };
  }

  for (const pattern of PRIVATE_HOST_PATTERNS) {
    if (pattern.test(host)) {
      return { ok: false, reason: "Private, loopback, or metadata network addresses are blocked." };
    }
  }

  return { ok: true, url: parsed };
}

export function stripHtmlToArticleText(html: string): { title: string; text: string } {
  const capped = html.slice(0, 250_000);
  const titleMatch = capped.match(/<title[^>]*>([\s\S]*?)<\/title>/i);
  const title = (titleMatch?.[1] || "").replace(/\s+/g, " ").trim().slice(0, 180);

  const text = capped
    .replace(/<script\b[^>]*>[\s\S]*?<\/script>/gi, " ")
    .replace(/<style\b[^>]*>[\s\S]*?<\/style>/gi, " ")
    .replace(/<noscript\b[^>]*>[\s\S]*?<\/noscript>/gi, " ")
    .replace(/<nav\b[^>]*>[\s\S]*?<\/nav>/gi, " ")
    .replace(/<footer\b[^>]*>[\s\S]*?<\/footer>/gi, " ")
    .replace(/<[^>]+>/g, " ")
    .replace(/&amp;/g, "&")
    .replace(/&quot;/g, '"')
    .replace(/&#39;|&apos;/g, "'")
    .replace(/&lt;/g, "<")
    .replace(/&gt;/g, ">")
    .replace(/&nbsp;/g, " ")
    .replace(/\s+/g, " ")
    .trim()
    .slice(0, 6000);

  return { title, text };
}
