export type VerdictCategory =
  | "VERIFIED"
  | "LIKELY_TRUE"
  | "MISLEADING"
  | "LIKELY_FALSE"
  | "UNVERIFIED";

export type ConfidenceLevel = "HIGH" | "MEDIUM" | "LOW";
export type InputType = "TEXT" | "URL" | "IMAGE";
export type FeedbackCategory = "ACCURACY" | "BUG" | "FEATURE" | "OTHER";
export type FeedbackStatus = "OPEN" | "REVIEWED" | "RESOLVED";
export type ModerationStatus = "ACTIVE" | "FLAGGED" | "REVIEWED";

export const BROAD_REGIONS = [
  "North America",
  "South America",
  "Europe",
  "Middle East & Africa",
  "South Asia",
  "East Asia",
  "Oceania",
] as const;

export const VERDICT_META: Record<
  VerdictCategory,
  { label: string; color: string; bgClass: string; textClass: string; borderClass: string }
> = {
  VERIFIED: {
    label: "Verified",
    color: "#10B981",
    bgClass: "bg-emerald-500/15",
    textClass: "text-emerald-400",
    borderClass: "border-emerald-500/40",
  },
  LIKELY_TRUE: {
    label: "Likely True",
    color: "#38BDF8",
    bgClass: "bg-sky-500/15",
    textClass: "text-sky-400",
    borderClass: "border-sky-500/40",
  },
  MISLEADING: {
    label: "Misleading",
    color: "#F59E0B",
    bgClass: "bg-amber-500/15",
    textClass: "text-amber-400",
    borderClass: "border-amber-500/40",
  },
  LIKELY_FALSE: {
    label: "Likely False",
    color: "#EF4444",
    bgClass: "bg-rose-500/15",
    textClass: "text-rose-400",
    borderClass: "border-rose-500/40",
  },
  UNVERIFIED: {
    label: "Unverified",
    color: "#94A3B8",
    bgClass: "bg-slate-500/15",
    textClass: "text-slate-300",
    borderClass: "border-slate-500/40",
  },
};

export interface AuthSessionUser {
  id: string;
  email: string;
  displayName: string;
}

export interface UserProfile {
  id: string;
  userId: string;
  displayName: string;
  email: string;
  role: string;
  region?: string | null;
  totalAnalyses: number;
  createdAt?: Date | null;
  updatedAt?: Date | null;
}

export interface NewsSourceItem {
  id: string;
  name: string;
  url?: string | null;
  stance: "SUPPORTING" | "CONTRADICTING" | "CONTEXT";
  publishedAt?: string | null;
}

export interface EvidenceItem {
  id: string;
  evidenceType: "SUPPORTING" | "CONTRADICTING" | "CONTEXT";
  summary: string;
  sourceName?: string | null;
  sourceUrl?: string | null;
  publishedAt?: string | null;
}

export interface NewsAnalysis {
  id: string;
  userId: string;
  inputType: InputType;
  title: string;
  sourceUrl?: string | null;
  storagePath?: string | null;
  contentSnippet: string;
  category: VerdictCategory;
  credibilityScore: number;
  confidenceLevel: ConfidenceLevel;
  mlSignalScore: number;
  mlSignalLabel: string;
  evidenceSummary: string;
  reasoning: string;
  uncertaintyExplanation: string;
  extractedClaims: string[];
  suspiciousPhrases: string[];
  missingContext: string[];
  supportingSources: string[];
  contradictingSources: string[];
  sources: NewsSourceItem[];
  evidenceRecords: EvidenceItem[];
  region?: string | null;
  saved: boolean;
  sharedToMap: boolean;
  moderationStatus: ModerationStatus;
  createdAt?: Date | null;
  updatedAt?: Date | null;
}

export interface RegionalReport {
  id: string;
  userId: string;
  analysisId: string;
  region: string;
  category: VerdictCategory;
  credibilityScore: number;
  headline: string;
  published: boolean;
  createdAt?: Date | null;
  updatedAt?: Date | null;
}

export interface UserFeedback {
  id: string;
  userId: string;
  analysisId?: string | null;
  rating: number;
  category: FeedbackCategory;
  comment: string;
  status: FeedbackStatus;
  createdAt?: Date | null;
  updatedAt?: Date | null;
}

export interface AdminAuditLog {
  id: string;
  adminUserId: string;
  action: string;
  targetTable: string;
  targetId?: string | null;
  details: Record<string, unknown>;
  createdAt?: Date | null;
}

export interface BackendHealthStatus {
  status: string;
  databaseReachable: boolean;
  geminiConfigured: boolean;
  mlApiConfigured: boolean;
  checkedAt?: string;
}

export interface ChatMessage {
  id: string;
  isUser: boolean;
  text: string;
  timestamp: Date;
}

export interface WebPreferences {
  theme: "dark" | "light";
  defaultRegion: string;
  showMlBreakdown: boolean;
  autoSaveAnalyses: boolean;
}
