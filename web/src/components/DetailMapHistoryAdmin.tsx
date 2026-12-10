import React, { useMemo, useState } from "react";
import {
  Activity,
  ArrowLeft,
  Bookmark,
  BookmarkCheck,
  CheckCircle2,
  ClipboardCheck,
  ExternalLink,
  FileSearch,
  Info,
  Lock,
  MessageSquarePlus,
  Moon,
  Search,
  Send,
  Share2,
  ShieldAlert,
  ShieldCheck,
  Sun,
  Trash2,
} from "lucide-react";
import {
  BROAD_REGIONS,
  VERDICT_META,
  type AdminAuditLog,
  type BackendHealthStatus,
  type ChatMessage,
  type FeedbackCategory,
  type FeedbackStatus,
  type ModerationStatus,
  type NewsAnalysis,
  type RegionalReport,
  type UserFeedback,
  type UserProfile,
  type VerdictCategory,
  type WebPreferences,
} from "../types/models";
import {
  AnalysisCard,
  CredibilityGauge,
  DeleteDataModal,
  FeedbackModal,
  PrivacyPolicyModal,
  ShareToMapModal,
  VerdictBadge,
} from "./UiPrimitives";

export function AnalysisResultsView({
  analysis,
  showMlBreakdown,
  defaultRegion,
  onBack,
  onOpenExplanation,
  onOpenEvidence,
  onToggleSave,
  onShareToMap,
  onSubmitFeedback,
}: {
  analysis: NewsAnalysis | null;
  showMlBreakdown: boolean;
  defaultRegion: string;
  onBack: () => void;
  onOpenExplanation: () => void;
  onOpenEvidence: () => void;
  onToggleSave: (item: NewsAnalysis) => void;
  onShareToMap: (item: NewsAnalysis, region: string) => void;
  onSubmitFeedback: (
    analysisId: string | null,
    rating: number,
    cat: FeedbackCategory,
    comment: string
  ) => void;
}) {
  const [shareOpen, setShareOpen] = useState(false);
  const [feedbackOpen, setFeedbackOpen] = useState(false);
  const [copied, setCopied] = useState(false);

  if (!analysis) {
    return (
      <div className="rounded-2xl border border-dashed border-slate-300 p-8 text-center dark:border-navy-700">
        <p className="font-semibold">No analysis selected</p>
        <button
          onClick={onBack}
          className="mt-3 rounded-xl bg-cyan-500 px-4 py-2 text-xs font-bold text-navy-950"
        >
          Return to Dashboard
        </button>
      </div>
    );
  }

  const handleCopyShare = async () => {
    const summary = `Fake News Detector Report\nTitle: ${analysis.title}\nVerdict: ${analysis.category} (${analysis.credibilityScore}/100, ${analysis.confidenceLevel} confidence)\nSummary: ${analysis.evidenceSummary}`;
    try {
      if (navigator.share) {
        await navigator.share({ title: analysis.title, text: summary });
      } else {
        await navigator.clipboard.writeText(summary);
        setCopied(true);
        setTimeout(() => setCopied(false), 2000);
      }
    } catch {
      // Ignore canceled share sheets
    }
  };

  return (
    <div className="mx-auto max-w-4xl space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <button
          onClick={onBack}
          className="inline-flex items-center gap-1.5 text-sm font-semibold hover:text-cyan-500"
        >
          <ArrowLeft className="h-4 w-4" /> Back
        </button>
        <div className="flex flex-wrap gap-2">
          <button
            onClick={() => onToggleSave(analysis)}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-300 px-3 py-2 text-xs font-semibold hover:border-cyan-500 dark:border-navy-700"
          >
            {analysis.saved ? (
              <BookmarkCheck className="h-4 w-4 text-cyan-500" />
            ) : (
              <Bookmark className="h-4 w-4" />
            )}
            {analysis.saved ? "Saved" : "Save Report"}
          </button>
          <button
            onClick={handleCopyShare}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-300 px-3 py-2 text-xs font-semibold hover:border-cyan-500 dark:border-navy-700"
          >
            {copied ? <ClipboardCheck className="h-4 w-4 text-emerald-500" /> : <Share2 className="h-4 w-4" />}
            {copied ? "Copied" : "Share Summary"}
          </button>
          <button
            onClick={() => setShareOpen(true)}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-300 px-3 py-2 text-xs font-semibold hover:border-cyan-500 dark:border-navy-700"
          >
            Publish to Map
          </button>
          <button
            onClick={() => setFeedbackOpen(true)}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-300 px-3 py-2 text-xs font-semibold hover:border-cyan-500 dark:border-navy-700"
          >
            <MessageSquarePlus className="h-4 w-4" /> Feedback
          </button>
        </div>
      </div>

      <div className="flex flex-col items-center gap-6 rounded-3xl border border-slate-200 bg-white p-6 dark:border-navy-700 dark:bg-navy-900/80 md:flex-row">
        <CredibilityGauge score={analysis.credibilityScore} category={analysis.category} />
        <div className="flex-1 space-y-2 text-center md:text-left">
          <div className="flex flex-wrap items-center justify-center gap-2 md:justify-start">
            <VerdictBadge category={analysis.category} />
            <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-semibold dark:bg-navy-800">
              {analysis.confidenceLevel} Confidence
            </span>
            <span className="font-mono text-xs text-slate-500">
              {analysis.createdAt ? analysis.createdAt.toLocaleString() : "Live result"}
            </span>
          </div>
          <h2 className="font-display text-xl font-bold">{analysis.title}</h2>
          <p className="text-sm text-slate-600 dark:text-slate-300">{analysis.evidenceSummary}</p>
          <div className="flex flex-wrap justify-center gap-2 pt-2 md:justify-start">
            <button
              onClick={onOpenExplanation}
              className="inline-flex items-center gap-1.5 rounded-xl bg-cyan-500/15 px-3.5 py-2 text-xs font-bold text-cyan-600 hover:bg-cyan-500/25 dark:text-cyanTech"
            >
              <Info className="h-4 w-4" /> Credibility Explanation
            </button>
            <button
              onClick={onOpenEvidence}
              className="inline-flex items-center gap-1.5 rounded-xl border border-cyan-500/40 px-3.5 py-2 text-xs font-bold text-cyan-600 hover:bg-cyan-500/10 dark:text-cyanTech"
            >
              <FileSearch className="h-4 w-4" /> Evidence &amp; Sources (
              {analysis.sources.length + analysis.evidenceRecords.length})
            </button>
          </div>
        </div>
      </div>

      {showMlBreakdown && (
        <div className="rounded-2xl border border-cyan-500/30 bg-cyan-500/5 p-4 text-xs">
          <div className="flex items-center justify-between font-semibold">
            <span>ML Linguistic Signal: {analysis.mlSignalLabel}</span>
            <span className="font-mono text-cyan-600 dark:text-cyanTech">
              {analysis.mlSignalScore}/100
            </span>
          </div>
          <p className="mt-1 text-slate-500 dark:text-slate-400">
            Model predictions reflect linguistic patterns only and are strictly separated from
            verified factual evidence.
          </p>
        </div>
      )}

      <div className="grid gap-4 md:grid-cols-2">
        <DetailListCard
          title="Extracted Claims"
          items={analysis.extractedClaims}
          empty="No discrete claims extracted."
        />
        <DetailListCard
          title="Suspicious / Misleading Language"
          items={analysis.suspiciousPhrases}
          empty="No sensationalist phrases flagged."
        />
        <DetailListCard
          title="Missing Context"
          items={analysis.missingContext}
          empty="No major missing context noted."
        />
        <DetailListCard
          title="Supporting Sources"
          items={analysis.supportingSources}
          empty="No verified supporting links available."
        />
        <DetailListCard
          title="Contradicting Sources"
          items={analysis.contradictingSources}
          empty="No contradicting sources cited."
        />
        <div className="rounded-2xl border border-slate-200 bg-white p-4 dark:border-navy-700 dark:bg-navy-900/80">
          <h3 className="font-display text-sm font-bold">Uncertainty &amp; Limits</h3>
          <p className="mt-2 text-xs leading-relaxed text-slate-600 dark:text-slate-300">
            {analysis.uncertaintyExplanation}
          </p>
        </div>
      </div>

      {shareOpen && (
        <ShareToMapModal
          defaultRegion={analysis.region || defaultRegion}
          onClose={() => setShareOpen(false)}
          onConfirm={(r) => {
            onShareToMap(analysis, r);
            setShareOpen(false);
          }}
        />
      )}
      {feedbackOpen && (
        <FeedbackModal
          onClose={() => setFeedbackOpen(false)}
          onSubmit={(rating, cat, comment) => {
            onSubmitFeedback(analysis.id || null, rating, cat, comment);
            setFeedbackOpen(false);
          }}
        />
      )}
    </div>
  );
}

export function EvidenceAndSourcesView({
  analysis,
  onBack,
}: {
  analysis: NewsAnalysis | null;
  onBack: () => void;
}) {
  if (!analysis) return null;
  return (
    <div className="mx-auto max-w-4xl space-y-5">
      <button
        onClick={onBack}
        className="inline-flex items-center gap-1.5 text-sm font-semibold hover:text-cyan-500"
      >
        <ArrowLeft className="h-4 w-4" /> Back to Analysis Results
      </button>
      <div>
        <h2 className="font-display text-2xl font-bold">Evidence &amp; Sources</h2>
        <p className="text-xs text-slate-500 dark:text-slate-400">
          Structured source records and verification evidence persisted in Supabase PostgreSQL.
        </p>
      </div>

      <div className="rounded-2xl border border-slate-200 bg-white p-5 dark:border-navy-700 dark:bg-navy-900/80">
        <h3 className="font-display text-base font-bold">Referenced Sources</h3>
        {analysis.sources.length === 0 ? (
          <p className="mt-2 text-xs text-slate-500">
            No structured external source links were returned. Unverified claims should be checked
            directly with primary official publications.
          </p>
        ) : (
          <div className="mt-3 space-y-2.5">
            {analysis.sources.map((src) => (
              <div
                key={src.id}
                className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-slate-200 p-3 text-xs dark:border-navy-800"
              >
                <div>
                  <span className="font-semibold">{src.name}</span>
                  <span className="ml-2 rounded-full bg-cyan-500/15 px-2 py-0.5 font-mono text-[10px] text-cyan-600 dark:text-cyanTech">
                    {src.stance}
                  </span>
                  {src.publishedAt && (
                    <p className="mt-0.5 text-[11px] text-slate-500">Published: {src.publishedAt}</p>
                  )}
                </div>
                {src.url && /^https?:\/\//i.test(src.url) && (
                  <a
                    href={src.url}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-1 font-semibold text-cyan-600 hover:underline dark:text-cyanTech"
                  >
                    Open Source <ExternalLink className="h-3.5 w-3.5" />
                  </a>
                )}
              </div>
            ))}
          </div>
        )}
      </div>

      <div className="rounded-2xl border border-slate-200 bg-white p-5 dark:border-navy-700 dark:bg-navy-900/80">
        <h3 className="font-display text-base font-bold">Evidence Records</h3>
        {analysis.evidenceRecords.length === 0 ? (
          <p className="mt-2 text-xs text-slate-500">{analysis.evidenceSummary}</p>
        ) : (
          <div className="mt-3 space-y-2.5">
            {analysis.evidenceRecords.map((ev) => (
              <div
                key={ev.id}
                className="rounded-xl border border-slate-200 p-3 text-xs dark:border-navy-800"
              >
                <div className="flex items-center justify-between">
                  <span className="font-mono text-[10px] font-bold uppercase text-cyan-600 dark:text-cyanTech">
                    {ev.evidenceType}
                  </span>
                  {ev.sourceName && <span className="text-slate-500">{ev.sourceName}</span>}
                </div>
                <p className="mt-1.5 leading-relaxed text-slate-700 dark:text-slate-300">
                  {ev.summary}
                </p>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}

function DetailListCard({ title, items, empty }: { title: string; items: string[]; empty: string }) {
  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-4 dark:border-navy-700 dark:bg-navy-900/80">
      <h3 className="font-display text-sm font-bold">{title}</h3>
      {items.length === 0 ? (
        <p className="mt-2 text-xs text-slate-500">{empty}</p>
      ) : (
        <ul className="mt-2 list-disc space-y-1.5 pl-4 text-xs text-slate-600 dark:text-slate-300">
          {items.map((entry, idx) => (
            <li key={idx}>{entry}</li>
          ))}
        </ul>
      )}
    </div>
  );
}

export function CredibilityExplanationView({
  analysis,
  onBack,
}: {
  analysis: NewsAnalysis | null;
  onBack: () => void;
}) {
  if (!analysis) return null;
  return (
    <div className="mx-auto max-w-3xl space-y-5">
      <button
        onClick={onBack}
        className="inline-flex items-center gap-1.5 text-sm font-semibold hover:text-cyan-500"
      >
        <ArrowLeft className="h-4 w-4" /> Back to Results
      </button>
      <h2 className="font-display text-2xl font-bold">Credibility Explanation</h2>
      <div className="space-y-4 rounded-2xl border border-slate-200 bg-white p-6 dark:border-navy-700 dark:bg-navy-900/80">
        <div>
          <h3 className="font-display text-sm font-bold text-cyan-600 dark:text-cyanTech">
            Evidence-Based Reasoning
          </h3>
          <p className="mt-1.5 text-sm leading-relaxed text-slate-700 dark:text-slate-300">
            {analysis.reasoning}
          </p>
        </div>
        <div className="border-t border-slate-200 pt-4 dark:border-navy-800">
          <h3 className="font-display text-sm font-bold text-amber-500">
            Uncertainty &amp; Verification Boundaries
          </h3>
          <p className="mt-1.5 text-sm leading-relaxed text-slate-700 dark:text-slate-300">
            {analysis.uncertaintyExplanation}
          </p>
        </div>
        <div className="rounded-xl bg-slate-100 p-4 text-xs text-slate-600 dark:bg-navy-800 dark:text-slate-300">
          <strong>Editorial Safeguard:</strong> AI predictions and linguistic ML scores (
          {analysis.mlSignalScore}/100) are decision-support signals only. Never treat a model score
          alone as proof of falsehood without primary sources.
        </div>
      </div>
    </div>
  );
}

const REGION_COORDS: Record<string, { x: number; y: number }> = {
  "North America": { x: 22, y: 34 },
  "South America": { x: 31, y: 72 },
  Europe: { x: 51, y: 28 },
  "Middle East & Africa": { x: 56, y: 58 },
  "South Asia": { x: 69, y: 50 },
  "East Asia": { x: 80, y: 38 },
  Oceania: { x: 84, y: 76 },
};

export function NewsDetectionMapView({ reports }: { reports: RegionalReport[] }) {
  const [selectedRegion, setSelectedRegion] = useState<string | null>(null);
  const [selectedCategory, setSelectedCategory] = useState<VerdictCategory | null>(null);
  const [daysWindow, setDaysWindow] = useState<number | null>(null);

  const filtered = useMemo(() => {
    const cutoff = daysWindow ? Date.now() - daysWindow * 86400_000 : 0;
    return reports.filter((r) => {
      if (selectedCategory && r.category !== selectedCategory) return false;
      if (daysWindow && r.createdAt && r.createdAt.getTime() < cutoff) return false;
      return true;
    });
  }, [reports, selectedCategory, daysWindow]);

  const displayed = selectedRegion ? filtered.filter((r) => r.region === selectedRegion) : filtered;

  return (
    <div className="space-y-5">
      <div>
        <h2 className="font-display text-2xl font-bold">News Detection Map</h2>
        <p className="text-xs text-slate-500 dark:text-slate-400">
          Privacy-first regional telemetry. Only broad user-selected regions are plotted — no exact
          GPS coordinates.
        </p>
      </div>

      <div className="rounded-3xl border border-cyan-500/30 bg-navy-950 p-4 text-white">
        <svg
          viewBox="0 0 100 100"
          className="h-64 w-full"
          role="img"
          aria-label="Regional misinformation telemetry map"
        >
          {[20, 40, 60, 80].map((v) => (
            <g key={v} stroke="rgba(56,189,248,0.12)" strokeWidth="0.4">
              <line x1={v} y1="0" x2={v} y2="100" />
              <line x1="0" y1={v} x2="100" y2={v} />
            </g>
          ))}
          {BROAD_REGIONS.map((region) => {
            const pt = REGION_COORDS[region];
            const items = filtered.filter((r) => r.region === region);
            const active = selectedRegion === region;
            const radius = Math.min(8, 2.5 + items.length * 0.8);
            const topCat = items[0]?.category || "UNVERIFIED";
            const fill = items.length ? VERDICT_META[topCat].color : "#334155";
            return (
              <g
                key={region}
                onClick={() => setSelectedRegion(active ? null : region)}
                className="cursor-pointer"
              >
                <circle
                  cx={pt.x}
                  cy={pt.y}
                  r={radius + (active ? 2.5 : 1.5)}
                  fill={fill}
                  opacity={active ? 0.35 : 0.18}
                />
                <circle
                  cx={pt.x}
                  cy={pt.y}
                  r={radius}
                  fill={fill}
                  stroke={active ? "#FFFFFF" : "none"}
                  strokeWidth="0.7"
                />
                <text
                  x={pt.x}
                  y={pt.y + radius + 4}
                  textAnchor="middle"
                  fill="#CBD5E1"
                  fontSize="2.7"
                >
                  {region} ({items.length})
                </text>
              </g>
            );
          })}
        </svg>
      </div>

      <div className="flex flex-wrap gap-2">
        {[
          { label: "All Time", days: null },
          { label: "7 Days", days: 7 },
          { label: "30 Days", days: 30 },
        ].map((w) => (
          <button
            key={w.label}
            onClick={() => setDaysWindow(w.days)}
            className={`rounded-full border px-3 py-1 text-xs font-medium ${
              daysWindow === w.days
                ? "border-cyan-500 bg-cyan-500/15 text-cyan-500"
                : "border-slate-300 dark:border-navy-700"
            }`}
          >
            {w.label}
          </button>
        ))}
        {(
          ["VERIFIED", "LIKELY_TRUE", "MISLEADING", "LIKELY_FALSE", "UNVERIFIED"] as VerdictCategory[]
        ).map((cat) => (
          <button
            key={cat}
            onClick={() => setSelectedCategory(selectedCategory === cat ? null : cat)}
            className={`rounded-full border px-3 py-1 text-xs font-medium ${
              selectedCategory === cat
                ? "border-cyan-500 bg-cyan-500/15 text-cyan-500"
                : "border-slate-300 dark:border-navy-700"
            }`}
          >
            {VERDICT_META[cat].label}
          </button>
        ))}
      </div>

      <div className="grid gap-3 md:grid-cols-2">
        {displayed.length === 0 ? (
          <div className="col-span-full rounded-2xl border border-dashed border-slate-300 p-8 text-center text-sm text-slate-500 dark:border-navy-700">
            No regional reports match the current filters.
          </div>
        ) : (
          displayed.map((rep) => (
            <div
              key={rep.id}
              className="rounded-2xl border border-slate-200 bg-white p-4 dark:border-navy-700 dark:bg-navy-900/80"
            >
              <div className="flex items-center justify-between gap-2">
                <VerdictBadge category={rep.category} />
                <span className="font-mono text-xs text-cyan-500">{rep.credibilityScore}/100</span>
              </div>
              <p className="mt-2 font-display text-sm font-semibold">{rep.headline}</p>
              <p className="mt-1 text-xs text-slate-500">
                {rep.region} • {rep.createdAt ? rep.createdAt.toLocaleDateString() : "Recent"}
              </p>
            </div>
          ))
        )}
      </div>
    </div>
  );
}

export function HistoryAndSavedView({
  title,
  analyses,
  savedOnly,
  onSelect,
  onToggleSave,
  onDelete,
}: {
  title: string;
  analyses: NewsAnalysis[];
  savedOnly?: boolean;
  onSelect: (item: NewsAnalysis) => void;
  onToggleSave: (item: NewsAnalysis) => void;
  onDelete?: (id: string) => void;
}) {
  const [search, setSearch] = useState("");
  const [category, setCategory] = useState<VerdictCategory | null>(null);

  const items = useMemo(
    () =>
      analyses.filter((a) => {
        if (savedOnly && !a.saved) return false;
        if (category && a.category !== category) return false;
        if (search.trim()) {
          const q = search.toLowerCase();
          return (
            a.title.toLowerCase().includes(q) ||
            a.contentSnippet.toLowerCase().includes(q) ||
            a.evidenceSummary.toLowerCase().includes(q)
          );
        }
        return true;
      }),
    [analyses, savedOnly, category, search]
  );

  return (
    <div className="space-y-4">
      <h2 className="font-display text-2xl font-bold">{title}</h2>
      {!savedOnly && (
        <div className="flex flex-wrap items-center gap-3">
          <div className="relative min-w-[220px] flex-1">
            <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
            <input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search titles or claims..."
              className="w-full rounded-xl border border-slate-300 bg-white py-2 pl-9 pr-3 text-sm dark:border-navy-700 dark:bg-navy-900"
            />
          </div>
          <div className="flex flex-wrap gap-1.5">
            {(
              ["VERIFIED", "LIKELY_TRUE", "MISLEADING", "LIKELY_FALSE", "UNVERIFIED"] as VerdictCategory[]
            ).map((c) => (
              <button
                key={c}
                onClick={() => setCategory(category === c ? null : c)}
                className={`rounded-full border px-2.5 py-1 text-xs ${
                  category === c
                    ? "border-cyan-500 bg-cyan-500/15 text-cyan-500"
                    : "border-slate-300 dark:border-navy-700"
                }`}
              >
                {VERDICT_META[c].label}
              </button>
            ))}
          </div>
        </div>
      )}

      {items.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 p-8 text-center text-sm text-slate-500 dark:border-navy-700">
          No {savedOnly ? "saved reports" : "analyses"} found.
        </div>
      ) : (
        <div className="grid gap-3 md:grid-cols-2">
          {items.map((item) => (
            <div key={item.id} className="relative">
              <AnalysisCard
                item={item}
                onSelect={() => onSelect(item)}
                onToggleSave={() => onToggleSave(item)}
              />
              {onDelete && !savedOnly && (
                <button
                  onClick={() => onDelete(item.id)}
                  aria-label="Delete analysis"
                  className="absolute bottom-3 right-3 rounded-lg p-1.5 text-slate-400 hover:bg-rose-500/10 hover:text-rose-500"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

export function AiAssistantView({
  messages,
  sending,
  error,
  onSend,
}: {
  messages: ChatMessage[];
  sending: boolean;
  error: string | null;
  onSend: (msg: string) => void;
}) {
  const [input, setInput] = useState("");
  const quickPrompts = [
    "How do I verify a viral screenshot?",
    "What are warning signs of misleading headlines?",
    "Explain lateral reading steps",
  ];

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!input.trim() || sending) return;
    onSend(input.trim());
    setInput("");
  };

  return (
    <div className="mx-auto flex h-[75vh] max-w-3xl flex-col rounded-3xl border border-slate-200 bg-white dark:border-navy-700 dark:bg-navy-900/80">
      <div className="border-b border-slate-200 p-4 dark:border-navy-800">
        <h2 className="font-display text-lg font-bold">AI Fact-Checking Assistant</h2>
        <p className="text-xs text-slate-500">
          Powered by Supabase Edge Functions &amp; Gemini — ask about verification methods, source
          evaluation, or claim checks directly without signing in.
        </p>
      </div>
      <div className="flex-1 space-y-3 overflow-y-auto p-4">
        {messages.length === 0 && (
          <div className="space-y-2 pt-6 text-center">
            <p className="text-sm text-slate-500">Try a verification prompt:</p>
            <div className="flex flex-wrap justify-center gap-2">
              {quickPrompts.map((p) => (
                <button
                  key={p}
                  onClick={() => onSend(p)}
                  className="rounded-full border border-cyan-500/40 bg-cyan-500/10 px-3 py-1.5 text-xs text-cyan-600 dark:text-cyanTech"
                >
                  {p}
                </button>
              ))}
            </div>
          </div>
        )}
        {messages.map((m) => (
          <div key={m.id} className={`flex ${m.isUser ? "justify-end" : "justify-start"}`}>
            <div
              className={`max-w-[82%] whitespace-pre-wrap rounded-2xl px-4 py-2.5 text-sm ${
                m.isUser
                  ? "bg-cyan-500 font-medium text-navy-950"
                  : "bg-slate-100 text-slate-800 dark:bg-navy-800 dark:text-slate-100"
              }`}
            >
              {m.text}
            </div>
          </div>
        ))}
        {error && <p className="text-xs text-rose-500">{error}</p>}
      </div>
      <form
        onSubmit={handleSubmit}
        className="flex gap-2 border-t border-slate-200 p-3 dark:border-navy-800"
      >
        <input
          value={input}
          onChange={(e) => setInput(e.target.value)}
          placeholder="Ask how to verify a claim..."
          className="flex-1 rounded-xl border border-slate-300 bg-transparent px-3.5 py-2 text-sm focus:border-cyan-500 focus:outline-none dark:border-navy-700"
        />
        <button
          disabled={sending || !input.trim()}
          type="submit"
          className="inline-flex items-center gap-1.5 rounded-xl bg-cyan-500 px-4 py-2 text-sm font-bold text-navy-950 disabled:opacity-40"
        >
          <Send className="h-4 w-4" />
        </button>
      </form>
    </div>
  );
}

export function ProfileAndSettingsView({
  profile,
  preferences,
  onUpdateProfile,
  onUpdatePrefs,
  onDeleteAllData,
}: {
  profile: UserProfile | null;
  preferences: WebPreferences;
  onUpdateProfile: (name: string, region: string) => void;
  onUpdatePrefs: (prefs: WebPreferences) => void;
  onDeleteAllData: () => Promise<void>;
}) {
  const [name, setName] = useState(profile?.displayName || "Analyst");
  const [region, setRegion] = useState(profile?.region || preferences.defaultRegion);
  const [savedToast, setSavedToast] = useState(false);
  const [privacyOpen, setPrivacyOpen] = useState(false);
  const [deleteOpen, setDeleteOpen] = useState(false);
  const [deleting, setDeleting] = useState(false);

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div className="rounded-2xl border border-slate-200 bg-white p-6 dark:border-navy-700 dark:bg-navy-900/80">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="font-display text-xl font-bold">Analyst Workspace Profile</h2>
            <p className="text-xs text-slate-500">
              {profile?.email || "Direct Workspace • No Login Required"}
            </p>
          </div>
        </div>
        <div className="mt-4 grid gap-4 sm:grid-cols-2">
          <div>
            <label className="text-xs font-semibold text-slate-500">Display Name</label>
            <input
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="mt-1 w-full rounded-xl border border-slate-300 bg-transparent px-3 py-2 text-sm dark:border-navy-700"
            />
          </div>
          <div>
            <label className="text-xs font-semibold text-slate-500">Default Region</label>
            <select
              value={region}
              onChange={(e) => setRegion(e.target.value)}
              className="mt-1 w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm dark:border-navy-700 dark:bg-navy-900"
            >
              {BROAD_REGIONS.map((r) => (
                <option key={r} value={r}>
                  {r}
                </option>
              ))}
            </select>
          </div>
        </div>
        <div className="mt-4 flex items-center gap-3">
          <button
            onClick={() => {
              onUpdateProfile(name, region);
              setSavedToast(true);
              setTimeout(() => setSavedToast(false), 2000);
            }}
            className="rounded-xl bg-cyan-500 px-4 py-2 text-xs font-bold text-navy-950"
          >
            Save Profile
          </button>
          {savedToast && (
            <span className="inline-flex items-center gap-1 text-xs text-emerald-500">
              <CheckCircle2 className="h-4 w-4" /> Saved
            </span>
          )}
        </div>
      </div>

      <div className="space-y-4 rounded-2xl border border-slate-200 bg-white p-6 dark:border-navy-700 dark:bg-navy-900/80">
        <h3 className="font-display text-lg font-bold">Settings</h3>
        <div className="flex items-center justify-between">
          <div>
            <p className="text-sm font-semibold">Appearance Theme</p>
            <p className="text-xs text-slate-500">
              Switch between dark navy tech and light editorial themes
            </p>
          </div>
          <button
            onClick={() =>
              onUpdatePrefs({
                ...preferences,
                theme: preferences.theme === "dark" ? "light" : "dark",
              })
            }
            className="inline-flex items-center gap-2 rounded-xl border border-slate-300 px-3 py-2 text-xs font-semibold dark:border-navy-700"
          >
            {preferences.theme === "dark" ? (
              <Sun className="h-4 w-4" />
            ) : (
              <Moon className="h-4 w-4" />
            )}
            {preferences.theme === "dark" ? "Light Mode" : "Dark Mode"}
          </button>
        </div>
        <label className="flex items-center justify-between">
          <div>
            <p className="text-sm font-semibold">Show ML Linguistic Signal Breakdown</p>
            <p className="text-xs text-slate-500">
              Display transparent linguistic pattern indicators separately from facts
            </p>
          </div>
          <input
            type="checkbox"
            checked={preferences.showMlBreakdown}
            onChange={(e) => onUpdatePrefs({ ...preferences, showMlBreakdown: e.target.checked })}
            className="h-4 w-4 accent-cyan-500"
          />
        </label>
        <label className="flex items-center justify-between">
          <div>
            <p className="text-sm font-semibold">Auto-Save Analysis History</p>
            <p className="text-xs text-slate-500">
              Automatically persist each completed analysis in your local browser workspace
            </p>
          </div>
          <input
            type="checkbox"
            checked={preferences.autoSaveAnalyses}
            onChange={(e) => onUpdatePrefs({ ...preferences, autoSaveAnalyses: e.target.checked })}
            className="h-4 w-4 accent-cyan-500"
          />
        </label>
      </div>

      <div className="space-y-3 rounded-2xl border border-slate-200 bg-white p-6 dark:border-navy-700 dark:bg-navy-900/80">
        <div className="flex items-center gap-2">
          <ShieldCheck className="h-5 w-5 text-cyan-500" />
          <h3 className="font-display text-lg font-bold">Privacy &amp; Data Controls</h3>
        </div>
        <p className="text-xs text-slate-500 dark:text-slate-400">
          Your analyses and saved reports stay private in your browser workspace — no registration
          or login required. You can erase all stored data at any time.
        </p>
        <div className="flex flex-wrap gap-3 pt-1">
          <button
            onClick={() => setPrivacyOpen(true)}
            className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold hover:border-cyan-500 dark:border-navy-700"
          >
            View Privacy Policy &amp; Terms
          </button>
          <button
            onClick={() => setDeleteOpen(true)}
            className="inline-flex items-center gap-1.5 rounded-xl border border-rose-500/40 bg-rose-500/10 px-4 py-2 text-xs font-semibold text-rose-500 hover:bg-rose-500/20"
          >
            <Trash2 className="h-4 w-4" /> Delete All My Data
          </button>
        </div>
      </div>

      {privacyOpen && <PrivacyPolicyModal onClose={() => setPrivacyOpen(false)} />}
      {deleteOpen && (
        <DeleteDataModal
          busy={deleting}
          onClose={() => setDeleteOpen(false)}
          onConfirm={async () => {
            setDeleting(true);
            try {
              await onDeleteAllData();
              setDeleteOpen(false);
            } finally {
              setDeleting(false);
            }
          }}
        />
      )}
    </div>
  );
}

export function AdminDashboardView({
  isAdmin,
  users,
  analyses,
  feedback,
  auditLogs,
  health,
  onCheckHealth,
  onModerateAnalysis,
  onResolveFeedback,
}: {
  isAdmin: boolean;
  users: UserProfile[];
  analyses: NewsAnalysis[];
  feedback: UserFeedback[];
  auditLogs: AdminAuditLog[];
  health: BackendHealthStatus | null;
  onCheckHealth: () => void;
  onModerateAnalysis: (id: string, status: ModerationStatus) => void;
  onResolveFeedback: (id: string, status: FeedbackStatus) => void;
}) {
  if (!isAdmin) {
    return (
      <div className="mx-auto max-w-lg rounded-2xl border border-slate-200 bg-white p-8 text-center dark:border-navy-700 dark:bg-navy-900/80">
        <Lock className="mx-auto mb-3 h-8 w-8 text-amber-500" />
        <h2 className="font-display text-lg font-bold">Admin Access Enforced on Server</h2>
        <p className="mt-2 text-xs text-slate-500">
          Your account does not hold a verified server-side admin role in the Supabase{" "}
          <code className="font-mono">user_roles</code> table enforced by PostgreSQL Row Level
          Security.
        </p>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-2">
          <ShieldAlert className="h-6 w-6 text-cyan-500" />
          <h2 className="font-display text-2xl font-bold">Admin Moderation Console</h2>
        </div>
        <button
          onClick={onCheckHealth}
          className="inline-flex items-center gap-1.5 rounded-xl border border-cyan-500/40 bg-cyan-500/10 px-3.5 py-2 text-xs font-bold text-cyan-600 hover:bg-cyan-500/20 dark:text-cyanTech"
        >
          <Activity className="h-4 w-4" /> Run Backend Health Check
        </button>
      </div>

      {health && (
        <div className="rounded-2xl border border-cyan-500/30 bg-cyan-500/5 p-4 text-xs">
          <p className="font-bold">
            Backend Status: <span className="font-mono uppercase">{health.status}</span>
          </p>
          <p className="mt-1 text-slate-600 dark:text-slate-300">
            Database: {health.databaseReachable ? "Reachable" : "Unavailable"} • Server Gemini Key:{" "}
            {health.geminiConfigured ? "Configured" : "Not Set"} • Optional ML API:{" "}
            {health.mlApiConfigured ? "Connected" : "Not Configured"}
          </p>
        </div>
      )}

      <div className="grid grid-cols-3 gap-3">
        <div className="rounded-2xl border border-slate-200 bg-white p-4 dark:border-navy-700 dark:bg-navy-900">
          <p className="text-xs text-slate-500">Users</p>
          <p className="font-mono text-2xl font-bold">{users.length}</p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-4 dark:border-navy-700 dark:bg-navy-900">
          <p className="text-xs text-slate-500">Analyses</p>
          <p className="font-mono text-2xl font-bold">{analyses.length}</p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-4 dark:border-navy-700 dark:bg-navy-900">
          <p className="text-xs text-slate-500">Feedback Items</p>
          <p className="font-mono text-2xl font-bold">{feedback.length}</p>
        </div>
      </div>

      <div className="rounded-2xl border border-slate-200 bg-white p-5 dark:border-navy-700 dark:bg-navy-900/80">
        <h3 className="mb-3 font-display text-base font-bold">Recent Analyses Moderation</h3>
        <div className="space-y-2.5">
          {analyses.slice(0, 15).map((a) => (
            <div
              key={a.id}
              className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-slate-200 p-3 text-xs dark:border-navy-800"
            >
              <div>
                <p className="font-semibold">{a.title}</p>
                <p className="text-slate-500">
                  {a.category} • Status: <span className="font-mono">{a.moderationStatus}</span>
                </p>
              </div>
              <div className="flex gap-1.5">
                {(["ACTIVE", "REVIEWED", "FLAGGED"] as ModerationStatus[]).map((st) => (
                  <button
                    key={st}
                    onClick={() => onModerateAnalysis(a.id, st)}
                    className={`rounded-lg border px-2 py-1 text-[11px] font-semibold ${
                      a.moderationStatus === st
                        ? "border-cyan-500 bg-cyan-500/15 text-cyan-500"
                        : "border-slate-300 dark:border-navy-700"
                    }`}
                  >
                    {st}
                  </button>
                ))}
              </div>
            </div>
          ))}
        </div>
      </div>

      <div className="rounded-2xl border border-slate-200 bg-white p-5 dark:border-navy-700 dark:bg-navy-900/80">
        <h3 className="mb-3 font-display text-base font-bold">User Feedback Queue</h3>
        <div className="space-y-2.5">
          {feedback.slice(0, 15).map((f) => (
            <div
              key={f.id}
              className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-slate-200 p-3 text-xs dark:border-navy-800"
            >
              <div>
                <p className="font-semibold">
                  [{f.category}] {f.rating}/5 — {f.comment}
                </p>
                <p className="text-slate-500">Status: {f.status}</p>
              </div>
              <div className="flex gap-1.5">
                {(["OPEN", "REVIEWED", "RESOLVED"] as FeedbackStatus[]).map((st) => (
                  <button
                    key={st}
                    onClick={() => onResolveFeedback(f.id, st)}
                    className={`rounded-lg border px-2 py-1 text-[11px] font-semibold ${
                      f.status === st
                        ? "border-cyan-500 bg-cyan-500/15 text-cyan-500"
                        : "border-slate-300 dark:border-navy-700"
                    }`}
                  >
                    {st}
                  </button>
                ))}
              </div>
            </div>
          ))}
        </div>
      </div>

      <div className="rounded-2xl border border-slate-200 bg-white p-5 dark:border-navy-700 dark:bg-navy-900/80">
        <h3 className="mb-3 font-display text-base font-bold">Admin Audit Logs</h3>
        {auditLogs.length === 0 ? (
          <p className="text-xs text-slate-500">No moderation audit events recorded yet.</p>
        ) : (
          <div className="space-y-2">
            {auditLogs.slice(0, 20).map((log) => (
              <div
                key={log.id}
                className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-slate-200 p-2.5 text-xs dark:border-navy-800"
              >
                <div>
                  <span className="font-mono font-semibold text-cyan-600 dark:text-cyanTech">
                    {log.action}
                  </span>{" "}
                  on <code className="font-mono">{log.targetTable}</code>
                </div>
                <span className="text-[11px] text-slate-500">
                  {log.createdAt ? log.createdAt.toLocaleString() : ""}
                </span>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
