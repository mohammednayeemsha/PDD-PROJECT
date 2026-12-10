import type { VerdictCategory } from "../types/models";

const BLOCKED_HOST_PATTERNS = [
  /^localhost$/i,
  /^127\./,
  /^10\./,
  /^192\.168\./,
  /^169\.254\./,
  /^0\.0\.0\.0$/,
  /^::1$/,
  /^fc/i,
  /^fd/i,
  /^172\.(1[6-9]|2\d|3[0-1])\./,
  /\.local$/i,
  /\.internal$/i,
];

export function validatePublicNewsUrl(raw: string): { valid: boolean; reason?: string } {
  const trimmed = raw.trim();
  if (!trimmed) return { valid: false, reason: "Please enter a news article URL." };
  try {
    const parsed = new URL(trimmed);
    if (parsed.protocol !== "https:" && parsed.protocol !== "http:") {
      return { valid: false, reason: "Only HTTP and HTTPS article URLs are supported." };
    }
    const host = parsed.hostname.toLowerCase();
    if (!host.includes(".") || BLOCKED_HOST_PATTERNS.some((re) => re.test(host))) {
      return { valid: false, reason: "Private, loopback, or local network addresses are not permitted." };
    }
    return { valid: true };
  } catch {
    return { valid: false, reason: "Please enter a valid URL starting with https://." };
  }
}

export function normalizeVerdictCategory(raw: string | null | undefined): VerdictCategory {
  const upper = (raw || "").trim().toUpperCase().replace(/\s+/g, "_");
  if (
    upper === "VERIFIED" ||
    upper === "LIKELY_TRUE" ||
    upper === "MISLEADING" ||
    upper === "LIKELY_FALSE" ||
    upper === "UNVERIFIED"
  ) {
    return upper;
  }
  return "UNVERIFIED";
}

export function isValidEmail(email: string): boolean {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim());
}
