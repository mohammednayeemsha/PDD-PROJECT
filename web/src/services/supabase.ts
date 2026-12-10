import type {
  BackendHealthStatus,
  ConfidenceLevel,
  EvidenceItem,
  FeedbackCategory,
  InputType,
  ModerationStatus,
  NewsAnalysis,
  NewsSourceItem,
  RegionalReport,
  UserFeedback,
  UserProfile,
} from "../types/models";
import { analyzeLinguisticSignals } from "../utils/linguisticSignal";
import { normalizeVerdictCategory, validatePublicNewsUrl } from "../utils/validation";

export const SUPABASE_URL = (import.meta.env.VITE_SUPABASE_URL || "").trim().replace(/\/$/, "");
export const SUPABASE_ANON_KEY = (import.meta.env.VITE_SUPABASE_ANON_KEY || "").trim();

export const isSupabaseConfigured = Boolean(
  SUPABASE_URL &&
    SUPABASE_ANON_KEY &&
    SUPABASE_URL.startsWith("https://") &&
    !SUPABASE_URL.includes("YOUR_PROJECT") &&
    !SUPABASE_URL.includes("your-project-ref")
);

const WORKSPACE_STORAGE_KEY = "fnd_workspace_v2";

interface StoredWorkspace {
  deviceId: string;
  profile: {
    id: string;
    userId: string;
    displayName: string;
    email: string;
    role: string;
    region: string | null;
    totalAnalyses: number;
    createdAt: string | null;
    updatedAt: string | null;
  };
  analyses: Array<Record<string, unknown>>;
  regionalReports: Array<Record<string, unknown>>;
  feedback: Array<Record<string, unknown>>;
}

function makeUuid(): string {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    return crypto.randomUUID();
  }
  return `id_${Date.now()}_${Math.random().toString(36).slice(2, 10)}`;
}

function toDate(val: unknown): Date | null {
  if (!val) return null;
  if (val instanceof Date) return Number.isNaN(val.getTime()) ? null : val;
  if (typeof val !== "string" && typeof val !== "number") return null;
  const parsed = new Date(val);
  return Number.isNaN(parsed.getTime()) ? null : parsed;
}

function defaultWorkspace(): StoredWorkspace {
  const id = makeUuid();
  const now = new Date().toISOString();
  return {
    deviceId: id,
    profile: {
      id,
      userId: id,
      displayName: "Analyst",
      email: "Direct Workspace • No Login Required",
      role: "user",
      region: "North America",
      totalAnalyses: 0,
      createdAt: now,
      updatedAt: now,
    },
    analyses: [],
    regionalReports: [],
    feedback: [],
  };
}

function loadWorkspace(): StoredWorkspace {
  try {
    const raw = localStorage.getItem(WORKSPACE_STORAGE_KEY);
    if (!raw) {
      const fresh = defaultWorkspace();
      saveWorkspace(fresh);
      return fresh;
    }
    const parsed = JSON.parse(raw) as Partial<StoredWorkspace>;
    const base = defaultWorkspace();
    return {
      deviceId: parsed.deviceId || base.deviceId,
      profile: { ...base.profile, ...(parsed.profile || {}) },
      analyses: Array.isArray(parsed.analyses) ? parsed.analyses : [],
      regionalReports: Array.isArray(parsed.regionalReports) ? parsed.regionalReports : [],
      feedback: Array.isArray(parsed.feedback) ? parsed.feedback : [],
    };
  } catch {
    return defaultWorkspace();
  }
}

function saveWorkspace(ws: StoredWorkspace): void {
  try {
    localStorage.setItem(WORKSPACE_STORAGE_KEY, JSON.stringify(ws));
  } catch {
    // Ignore storage quota issues
  }
}

function mapAnalysisRecord(row: Record<string, unknown>): NewsAnalysis {
  const rawSources = Array.isArray(row.sources)
    ? (row.sources as Record<string, unknown>[])
    : Array.isArray(row.news_sources)
      ? (row.news_sources as Record<string, unknown>[])
      : [];

  const sources: NewsSourceItem[] = rawSources.map((s, idx) => {
    const rawStance = String(s.stance || "CONTEXT").toUpperCase();
    const stance: NewsSourceItem["stance"] =
      rawStance === "SUPPORTING"
        ? "SUPPORTING"
        : rawStance === "CONTRADICTING"
          ? "CONTRADICTING"
          : "CONTEXT";
    return {
      id: String(s.id || `src_${idx}`),
      name: String(s.source_name || s.name || "Reference Source"),
      url: s.source_url ? String(s.source_url) : s.url ? String(s.url) : null,
      stance,
      publishedAt: s.published_at
        ? String(s.published_at)
        : s.publishedAt
          ? String(s.publishedAt)
          : null,
    };
  });

  const rawEvidence = Array.isArray(row.evidenceRecords)
    ? (row.evidenceRecords as Record<string, unknown>[])
    : Array.isArray(row.evidence_records)
      ? (row.evidence_records as Record<string, unknown>[])
      : [];

  const evidenceRecords: EvidenceItem[] =
    rawEvidence.length > 0
      ? rawEvidence.map((e, idx) => {
          const rawType = String(e.evidenceType || e.evidence_type || "CONTEXT").toUpperCase();
          return {
            id: String(e.id || `ev_${idx}`),
            evidenceType:
              rawType === "SUPPORTING"
                ? "SUPPORTING"
                : rawType === "CONTRADICTING"
                  ? "CONTRADICTING"
                  : "CONTEXT",
            summary: String(e.summary || ""),
            sourceName: e.sourceName
              ? String(e.sourceName)
              : e.source_name
                ? String(e.source_name)
                : null,
            sourceUrl: e.sourceUrl
              ? String(e.sourceUrl)
              : e.source_url
                ? String(e.source_url)
                : null,
            publishedAt: e.publishedAt
              ? String(e.publishedAt)
              : e.published_at
                ? String(e.published_at)
                : null,
          };
        })
      : sources.map((s, idx) => ({
          id: `ev_${idx}`,
          evidenceType: s.stance === "CONTRADICTING" ? "CONTRADICTING" : "SUPPORTING",
          summary: s.name,
          sourceName: s.name,
          sourceUrl: s.url,
          publishedAt: s.publishedAt,
        }));

  const rawConf = String(row.confidenceLevel || row.confidence_level || "LOW").toUpperCase();
  const confidenceLevel: ConfidenceLevel =
    rawConf === "HIGH" || rawConf === "MEDIUM" || rawConf === "LOW" ? rawConf : "LOW";

  const rawInput = String(row.inputType || row.input_type || "TEXT").toUpperCase();
  const inputType: InputType = rawInput === "URL" || rawInput === "IMAGE" ? rawInput : "TEXT";

  const rawMod = String(row.moderationStatus || row.moderation_status || "ACTIVE").toUpperCase();
  const moderationStatus: ModerationStatus =
    rawMod === "FLAGGED" || rawMod === "REVIEWED" ? rawMod : "ACTIVE";

  const supportingFromSources = sources.filter((s) => s.stance !== "CONTRADICTING").map((s) => s.name);
  const contradictingFromSources = sources
    .filter((s) => s.stance === "CONTRADICTING")
    .map((s) => s.name);

  return {
    id: String(row.id || makeUuid()),
    userId: String(row.userId || row.user_id || ""),
    inputType,
    title: String(row.title || "News Verification Report"),
    sourceUrl: row.sourceUrl
      ? String(row.sourceUrl)
      : row.source_url
        ? String(row.source_url)
        : null,
    storagePath: null,
    contentSnippet: String(row.contentSnippet || row.content_snippet || ""),
    category: normalizeVerdictCategory(
      String(row.category || row.verdict_category || "UNVERIFIED")
    ),
    credibilityScore: Number(row.credibilityScore ?? row.credibility_score ?? 50),
    confidenceLevel,
    mlSignalScore: Number(row.mlSignalScore ?? row.ml_signal_score ?? 50),
    mlSignalLabel: String(row.mlSignalLabel || row.ml_signal_label || "Neutral Baseline"),
    evidenceSummary: String(row.evidenceSummary || row.evidence_summary || ""),
    reasoning: String(row.reasoning || ""),
    uncertaintyExplanation: String(
      row.uncertaintyExplanation ||
        row.uncertainty_explanation ||
        "Independent primary source verification is recommended."
    ),
    extractedClaims: Array.isArray(row.extractedClaims)
      ? row.extractedClaims.map(String)
      : Array.isArray(row.extracted_claims)
        ? row.extracted_claims.map(String)
        : [],
    suspiciousPhrases: Array.isArray(row.suspiciousPhrases)
      ? row.suspiciousPhrases.map(String)
      : Array.isArray(row.suspicious_phrases)
        ? row.suspicious_phrases.map(String)
        : [],
    missingContext: Array.isArray(row.missingContext)
      ? row.missingContext.map(String)
      : Array.isArray(row.missing_context)
        ? row.missing_context.map(String)
        : [],
    supportingSources: Array.isArray(row.supportingSources)
      ? row.supportingSources.map(String)
      : supportingFromSources,
    contradictingSources: Array.isArray(row.contradictingSources)
      ? row.contradictingSources.map(String)
      : contradictingFromSources,
    sources,
    evidenceRecords,
    region: row.region ? String(row.region) : null,
    saved: Boolean(row.saved ?? row.is_saved),
    sharedToMap: Boolean(row.sharedToMap ?? row.shared_to_map),
    moderationStatus,
    createdAt: toDate(row.createdAt || row.created_at),
    updatedAt: toDate(row.updatedAt || row.updated_at),
  };
}

export async function fetchUserProfile(): Promise<UserProfile> {
  const ws = loadWorkspace();
  return {
    id: ws.profile.id,
    userId: ws.profile.userId,
    displayName: ws.profile.displayName || "Analyst",
    email: ws.profile.email,
    role: "user",
    region: ws.profile.region,
    totalAnalyses: ws.analyses.length,
    createdAt: toDate(ws.profile.createdAt),
    updatedAt: toDate(ws.profile.updatedAt),
  };
}

export async function updateUserProfile(displayName: string, region: string): Promise<void> {
  const ws = loadWorkspace();
  ws.profile = {
    ...ws.profile,
    displayName: displayName.trim() || "Analyst",
    region,
    totalAnalyses: ws.analyses.length,
    updatedAt: new Date().toISOString(),
  };
  saveWorkspace(ws);
}

export async function fetchUserAnalyses(): Promise<NewsAnalysis[]> {
  const ws = loadWorkspace();
  return ws.analyses
    .map((r) => mapAnalysisRecord(r))
    .sort((a, b) => (b.createdAt?.getTime() || 0) - (a.createdAt?.getTime() || 0));
}

export async function invokeAnalyzeNews(params: {
  inputType: InputType;
  content: string;
  sourceUrl?: string;
  region: string;
  imageBase64?: string;
  imageMimeType?: string;
  autoSave: boolean;
}): Promise<NewsAnalysis> {
  if (!isSupabaseConfigured) {
    throw new Error(
      "Supabase backend is not configured. Set VITE_SUPABASE_URL and VITE_SUPABASE_ANON_KEY to run live Gemini verification."
    );
  }
  if (params.inputType === "URL" && params.sourceUrl) {
    const check = validatePublicNewsUrl(params.sourceUrl);
    if (!check.valid) throw new Error(check.reason || "Invalid URL.");
  }

  const ws = loadWorkspace();
  const mlSignal = analyzeLinguisticSignals(params.content || params.sourceUrl || "");

  const resp = await fetch(`${SUPABASE_URL}/functions/v1/analyze-news`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      apikey: SUPABASE_ANON_KEY,
      Authorization: `Bearer ${SUPABASE_ANON_KEY}`,
      "x-device-id": ws.deviceId,
    },
    body: JSON.stringify({
      inputType: params.inputType,
      text: params.content,
      url: params.sourceUrl || null,
      region: params.region,
      imageBase64: params.imageBase64 || null,
      imageMimeType: params.imageMimeType || null,
      save: false,
      mlSignalScore: mlSignal.score,
      mlSignalLabel: mlSignal.label,
    }),
  });

  const data = await resp.json().catch(() => ({}));
  if (!resp.ok) {
    if (resp.status === 401) {
      throw new Error(
        "Edge Function rejected direct access (401). Redeploy analyze-news with --no-verify-jwt."
      );
    }
    throw new Error(
      String(data?.error || data?.message || `Verification Edge Function failed (HTTP ${resp.status}).`)
    );
  }

  const analysisPayload = (data?.analysis || data) as Record<string, unknown>;
  if (!analysisPayload || typeof analysisPayload !== "object") {
    throw new Error("Unexpected response from analyze-news Edge Function.");
  }

  const mergedPayload: Record<string, unknown> = {
    ...analysisPayload,
    sources: Array.isArray(data?.sources) ? data.sources : analysisPayload.sources,
    created_at: analysisPayload.created_at || new Date().toISOString(),
  };

  const mapped = mapAnalysisRecord(mergedPayload);
  if (params.autoSave) {
    const nextWs = loadWorkspace();
    nextWs.analyses = [
      {
        ...mapped,
        createdAt: mapped.createdAt ? mapped.createdAt.toISOString() : new Date().toISOString(),
        updatedAt: new Date().toISOString(),
      },
      ...nextWs.analyses.filter((item) => String(item.id) !== mapped.id),
    ];
    nextWs.profile.totalAnalyses = nextWs.analyses.length;
    saveWorkspace(nextWs);
  }
  return mapped;
}

export async function toggleSavedAnalysis(analysis: NewsAnalysis, saved: boolean): Promise<void> {
  const ws = loadWorkspace();
  const exists = ws.analyses.some((a) => String(a.id) === analysis.id);
  if (exists) {
    ws.analyses = ws.analyses.map((a) =>
      String(a.id) === analysis.id ? { ...a, saved, updatedAt: new Date().toISOString() } : a
    );
  } else {
    ws.analyses = [
      {
        ...analysis,
        saved,
        createdAt: analysis.createdAt ? analysis.createdAt.toISOString() : new Date().toISOString(),
        updatedAt: new Date().toISOString(),
      },
      ...ws.analyses,
    ];
  }
  ws.profile.totalAnalyses = ws.analyses.length;
  saveWorkspace(ws);
}

export async function deleteNewsAnalysis(analysisId: string): Promise<void> {
  const ws = loadWorkspace();
  ws.analyses = ws.analyses.filter((a) => String(a.id) !== analysisId);
  ws.regionalReports = ws.regionalReports.filter((r) => String(r.analysisId) !== analysisId);
  ws.profile.totalAnalyses = ws.analyses.length;
  saveWorkspace(ws);
}

export async function fetchRegionalReports(): Promise<RegionalReport[]> {
  const ws = loadWorkspace();
  const localReports: RegionalReport[] = ws.regionalReports.map((row) => ({
    id: String(row.id || makeUuid()),
    userId: String(row.userId || ws.deviceId),
    analysisId: String(row.analysisId || ""),
    region: String(row.region || "North America"),
    category: normalizeVerdictCategory(String(row.category || "UNVERIFIED")),
    credibilityScore: Number(row.credibilityScore ?? 50),
    headline: String(row.headline || ""),
    published: true,
    createdAt: toDate(row.createdAt),
    updatedAt: toDate(row.updatedAt),
  }));

  if (!isSupabaseConfigured) {
    return localReports;
  }

  let remoteReports: RegionalReport[] = [];
  try {
    const resp = await fetch(
      `${SUPABASE_URL}/rest/v1/regional_reports?published=eq.true&select=*&order=created_at.desc&limit=100`,
      {
        headers: {
          apikey: SUPABASE_ANON_KEY,
          Authorization: `Bearer ${SUPABASE_ANON_KEY}`,
        },
      }
    );
    if (resp.ok) {
      const rows = (await resp.json()) as Record<string, unknown>[];
      if (Array.isArray(rows)) {
        remoteReports = rows.map((row) => ({
          id: String(row.id),
          userId: String(row.user_id || ""),
          analysisId: String(row.analysis_id || ""),
          region: String(row.region || "North America"),
          category: normalizeVerdictCategory(String(row.category || "UNVERIFIED")),
          credibilityScore: Number(row.credibility_score ?? 50),
          headline: String(row.headline || ""),
          published: Boolean(row.published),
          createdAt: toDate(row.created_at),
          updatedAt: toDate(row.updated_at),
        }));
      }
    }
  } catch {
    // Fallback cleanly to local regional reports
  }

  const seen = new Set<string>();
  return [...localReports, ...remoteReports]
    .filter((r) => {
      if (seen.has(r.id)) return false;
      seen.add(r.id);
      return true;
    })
    .sort((a, b) => (b.createdAt?.getTime() || 0) - (a.createdAt?.getTime() || 0));
}

export async function publishRegionalReport(
  analysis: NewsAnalysis,
  region: string
): Promise<void> {
  const ws = loadWorkspace();
  const now = new Date().toISOString();
  ws.regionalReports = [
    {
      id: makeUuid(),
      userId: ws.deviceId,
      analysisId: analysis.id,
      region,
      category: analysis.category,
      credibilityScore: analysis.credibilityScore,
      headline: analysis.title.slice(0, 160),
      published: true,
      createdAt: now,
      updatedAt: now,
    },
    ...ws.regionalReports,
  ];
  ws.analyses = ws.analyses.map((a) =>
    String(a.id) === analysis.id ? { ...a, sharedToMap: true, region, updatedAt: now } : a
  );
  saveWorkspace(ws);
}

export async function submitUserFeedback(
  analysisId: string | null,
  rating: number,
  category: FeedbackCategory,
  comment: string
): Promise<UserFeedback> {
  const ws = loadWorkspace();
  const now = new Date().toISOString();
  const entry = {
    id: makeUuid(),
    userId: ws.deviceId,
    analysisId: analysisId || null,
    rating: Math.max(1, Math.min(5, Math.round(rating))),
    category,
    comment: comment.trim().slice(0, 1000),
    status: "OPEN" as const,
    createdAt: now,
    updatedAt: now,
  };
  ws.feedback = [entry, ...ws.feedback];
  saveWorkspace(ws);
  return {
    ...entry,
    createdAt: new Date(now),
    updatedAt: new Date(now),
  };
}

export async function deleteAllPersonalData(): Promise<void> {
  const ws = loadWorkspace();
  ws.analyses = [];
  ws.regionalReports = [];
  ws.feedback = [];
  ws.profile.totalAnalyses = 0;
  ws.profile.updatedAt = new Date().toISOString();
  saveWorkspace(ws);
}

export async function invokeAiAssistant(
  history: Array<{ isUser: boolean; text: string }>,
  userMessage: string
): Promise<string> {
  if (!isSupabaseConfigured) {
    throw new Error(
      "Supabase backend is not configured. Set VITE_SUPABASE_URL and VITE_SUPABASE_ANON_KEY to use the live AI Fact-Check Assistant."
    );
  }
  const ws = loadWorkspace();
  const resp = await fetch(`${SUPABASE_URL}/functions/v1/ai-assistant`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      apikey: SUPABASE_ANON_KEY,
      Authorization: `Bearer ${SUPABASE_ANON_KEY}`,
      "x-device-id": ws.deviceId,
    },
    body: JSON.stringify({
      message: userMessage,
      history: history.slice(-8).map((m) => ({
        isUser: m.isUser,
        text: m.text.slice(0, 600),
      })),
    }),
  });
  const data = await resp.json().catch(() => ({}));
  if (!resp.ok) {
    if (resp.status === 401) {
      throw new Error(
        "Edge Function rejected direct access (401). Redeploy ai-assistant with --no-verify-jwt."
      );
    }
    throw new Error(
      String(data?.error || data?.message || `AI Assistant request failed (HTTP ${resp.status}).`)
    );
  }
  return String(data?.reply || "No response received from assistant.");
}

export async function invokeHealthCheck(): Promise<BackendHealthStatus> {
  if (!isSupabaseConfigured) {
    return {
      status: "unconfigured",
      databaseReachable: false,
      geminiConfigured: false,
      mlApiConfigured: false,
      checkedAt: new Date().toISOString(),
    };
  }
  const resp = await fetch(`${SUPABASE_URL}/functions/v1/health-check`, {
    method: "GET",
    headers: { apikey: SUPABASE_ANON_KEY },
  });
  const data = await resp.json().catch(() => ({}));
  if (!resp.ok) {
    throw new Error(String(data?.error || `Health check failed (HTTP ${resp.status}).`));
  }
  return {
    status: String(data?.status || "unknown"),
    databaseReachable: Boolean(data?.databaseReachable ?? data?.checks?.database),
    geminiConfigured: Boolean(data?.geminiConfigured ?? data?.checks?.geminiKeyConfigured),
    mlApiConfigured: Boolean(data?.mlApiConfigured ?? data?.checks?.mlApiConfigured),
    checkedAt: data?.timestamp ? String(data.timestamp) : new Date().toISOString(),
  };
}
