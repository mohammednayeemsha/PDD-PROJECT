export interface MlLinguisticSignal {
  score: number;
  label: string;
  tokenCount: number;
  filteredTokenCount: number;
  detectedSignals: string[];
  disclaimer: string;
}

const STOPWORDS = new Set([
  "the", "and", "for", "that", "with", "this", "from", "are", "was", "were",
  "have", "has", "had", "not", "but", "you", "your", "they", "their", "about",
  "into", "over", "after", "more", "most", "very", "just", "than", "then", "also",
]);

const SENSATIONAL_CUES = [
  "shocking", "bombshell", "exposed", "coverup", "secret", "hoax",
  "guaranteed", "miracle", "urgent", "banned", "censored", "conspiracy",
  "unbelievable", "leaked", "wake up", "100% proof",
];

const ATTRIBUTION_CUES = [
  "according to", "officials", "confirmed", "report", "study", "data",
  "research", "university", "published", "statement", "peer-reviewed",
  "spokesperson", "agency", "survey",
];

export function analyzeLinguisticSignals(text: string): MlLinguisticSignal {
  const trimmed = text.trim();
  const disclaimer =
    "Model linguistic signal estimates stylistic patterns only and does NOT constitute verified factual truth.";

  if (!trimmed) {
    return {
      score: 50,
      label: "Neutral Baseline",
      tokenCount: 0,
      filteredTokenCount: 0,
      detectedSignals: [],
      disclaimer,
    };
  }

  const lower = trimmed.toLowerCase();
  const rawTokens = lower.split(/[^a-z0-9']+/).filter(Boolean);
  const filteredTokens = rawTokens.filter((t) => t.length > 2 && !STOPWORDS.has(t));

  let score = 62;
  const detectedSignals: string[] = [];

  const sensationalHits = SENSATIONAL_CUES.filter((cue) => lower.includes(cue));
  if (sensationalHits.length > 0) {
    score -= Math.min(35, sensationalHits.length * 9);
    detectedSignals.push(`Sensational cues: ${sensationalHits.slice(0, 4).join(", ")}`);
  }

  const exclamations = (trimmed.match(/!/g) || []).length;
  if (exclamations >= 3) {
    score -= Math.min(14, exclamations * 3);
    detectedSignals.push(`Heavy exclamation emphasis (${exclamations})`);
  }

  const words = trimmed.split(/\s+/).filter(Boolean);
  const allCapsWords = words.filter((w) => w.length >= 4 && w === w.toUpperCase() && /[A-Z]/.test(w));
  if (allCapsWords.length >= 2) {
    score -= Math.min(15, allCapsWords.length * 4);
    detectedSignals.push(`ALL-CAPS urgency terms (${allCapsWords.length})`);
  }

  const attributionHits = ATTRIBUTION_CUES.filter((cue) => lower.includes(cue));
  if (attributionHits.length > 0) {
    score += Math.min(26, attributionHits.length * 6);
    detectedSignals.push(`Attribution markers: ${attributionHits.slice(0, 4).join(", ")}`);
  }

  score = Math.max(5, Math.min(95, score));

  const label =
    score >= 72
      ? "Measured Reporting Pattern"
      : score >= 45
        ? "Mixed / Neutral Linguistic Signal"
        : "High Sensationalism Signal";

  return {
    score,
    label,
    tokenCount: rawTokens.length,
    filteredTokenCount: filteredTokens.length,
    detectedSignals,
    disclaimer,
  };
}
