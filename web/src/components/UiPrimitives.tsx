import React, { useState } from "react";
import { AlertTriangle, Bookmark, BookmarkCheck, ShieldCheck, Trash2, X } from "lucide-react";
import {
  BROAD_REGIONS,
  VERDICT_META,
  type FeedbackCategory,
  type NewsAnalysis,
  type VerdictCategory,
} from "../types/models";

export function VerdictBadge({ category }: { category: VerdictCategory }) {
  const meta = VERDICT_META[category] ?? VERDICT_META.UNVERIFIED;
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-xs font-semibold uppercase tracking-wide ${meta.bgClass} ${meta.textClass} ${meta.borderClass}`}
    >
      <span className="h-1.5 w-1.5 rounded-full" style={{ backgroundColor: meta.color }} />
      {meta.label}
    </span>
  );
}

export function CredibilityGauge({
  score,
  category,
}: {
  score: number;
  category: VerdictCategory;
}) {
  const clamped = Math.max(0, Math.min(100, Math.round(score)));
  const meta = VERDICT_META[category] ?? VERDICT_META.UNVERIFIED;
  const radius = 56;
  const circumference = 2 * Math.PI * radius;
  const offset = circumference - (clamped / 100) * circumference;

  return (
    <div className="relative flex h-36 w-36 items-center justify-center">
      <svg
        className="h-36 w-36 -rotate-90"
        viewBox="0 0 140 140"
        aria-label={`Credibility score ${clamped} of 100`}
      >
        <circle
          cx="70"
          cy="70"
          r={radius}
          fill="none"
          stroke="currentColor"
          className="text-slate-200 dark:text-navy-700"
          strokeWidth="12"
        />
        <circle
          cx="70"
          cy="70"
          r={radius}
          fill="none"
          stroke={meta.color}
          strokeWidth="12"
          strokeLinecap="round"
          strokeDasharray={circumference}
          strokeDashoffset={offset}
          style={{ transition: "stroke-dashoffset 600ms ease-out" }}
        />
      </svg>
      <div className="absolute flex flex-col items-center">
        <span className="font-mono text-3xl font-bold">{clamped}</span>
        <span className="text-[10px] font-semibold tracking-widest text-slate-500 dark:text-slate-400">
          CREDIBILITY
        </span>
      </div>
    </div>
  );
}

export function CategoryDistributionChart({ analyses }: { analyses: NewsAnalysis[] }) {
  const categories: VerdictCategory[] = [
    "VERIFIED",
    "LIKELY_TRUE",
    "MISLEADING",
    "LIKELY_FALSE",
    "UNVERIFIED",
  ];
  const total = Math.max(1, analyses.length);

  return (
    <div className="space-y-2.5">
      {categories.map((cat) => {
        const count = analyses.filter((a) => a.category === cat).length;
        const pct = Math.round((count / total) * 100);
        const meta = VERDICT_META[cat];
        return (
          <div key={cat} className="space-y-1">
            <div className="flex items-center justify-between text-xs">
              <span className="font-medium text-slate-700 dark:text-slate-300">{meta.label}</span>
              <span className="font-mono text-slate-500 dark:text-slate-400">
                {count} ({analyses.length === 0 ? 0 : pct}%)
              </span>
            </div>
            <div className="h-2 w-full overflow-hidden rounded-full bg-slate-200 dark:bg-navy-800">
              <div
                className="h-full rounded-full transition-all duration-500"
                style={{
                  width: `${analyses.length === 0 ? 0 : pct}%`,
                  backgroundColor: meta.color,
                }}
              />
            </div>
          </div>
        );
      })}
    </div>
  );
}

export function ScannerLoader({ stage }: { stage: string }) {
  return (
    <div className="flex flex-col items-center justify-center rounded-2xl border border-cyan-500/30 bg-white/80 p-8 text-center shadow-lg dark:bg-navy-900/90">
      <div className="relative mb-5 flex h-16 w-16 items-center justify-center">
        <div className="animate-pulse-ring absolute inset-0 rounded-full border-2 border-cyan-400" />
        <ShieldCheck className="h-9 w-9 text-cyan-500 dark:text-cyanTech" />
      </div>
      <p className="font-display text-base font-semibold">Running Evidence Verification</p>
      <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">{stage}</p>
    </div>
  );
}

export function AnalysisCard({
  item,
  onSelect,
  onToggleSave,
}: {
  item: NewsAnalysis;
  onSelect: () => void;
  onToggleSave: () => void;
}) {
  return (
    <div className="group flex flex-col justify-between gap-3 rounded-2xl border border-slate-200 bg-white p-4 transition hover:border-cyan-500/50 dark:border-navy-700 dark:bg-navy-900/80">
      <div className="flex items-start justify-between gap-3">
        <button onClick={onSelect} className="flex-1 text-left">
          <div className="mb-1.5 flex flex-wrap items-center gap-2">
            <VerdictBadge category={item.category} />
            <span className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-[10px] font-semibold text-slate-600 dark:bg-navy-800 dark:text-slate-300">
              {item.inputType}
            </span>
            <span className="font-mono text-xs font-semibold text-cyan-600 dark:text-cyanTech">
              {item.credibilityScore}/100
            </span>
          </div>
          <h3 className="font-display text-sm font-semibold leading-snug group-hover:text-cyan-600 dark:group-hover:text-cyanTech">
            {item.title}
          </h3>
          <p className="mt-1 line-clamp-2 text-xs text-slate-600 dark:text-slate-400">
            {item.evidenceSummary || item.contentSnippet}
          </p>
        </button>
        <button
          onClick={onToggleSave}
          aria-label={item.saved ? "Remove bookmark" : "Save report"}
          className="rounded-lg p-2 text-slate-400 hover:bg-slate-100 hover:text-cyan-500 dark:hover:bg-navy-800"
        >
          {item.saved ? (
            <BookmarkCheck className="h-5 w-5 text-cyan-500 dark:text-cyanTech" />
          ) : (
            <Bookmark className="h-5 w-5" />
          )}
        </button>
      </div>
      <div className="flex items-center justify-between border-t border-slate-100 pt-2 text-[11px] text-slate-500 dark:border-navy-800 dark:text-slate-400">
        <span>{item.region || "Unspecified region"}</span>
        <span>{item.createdAt ? item.createdAt.toLocaleString() : "Just now"}</span>
      </div>
    </div>
  );
}

export function SupabaseSetupBanner() {
  return (
    <div className="rounded-2xl border border-amber-500/40 bg-amber-500/10 p-4 text-sm text-amber-800 dark:text-amber-200">
      <div className="flex items-start gap-3">
        <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0 text-amber-500" />
        <div className="space-y-1">
          <p className="font-semibold">Supabase Backend Configuration Required</p>
          <p className="text-xs opacity-90">
            Configure <code className="font-mono">VITE_SUPABASE_URL</code> and{" "}
            <code className="font-mono">VITE_SUPABASE_ANON_KEY</code> in{" "}
            <code className="font-mono">web/.env</code> (or GitHub Actions repository variables) to
            enable authentication, PostgreSQL Row Level Security sync, private image storage, and
            server-side Gemini Edge Function verification. Never expose{" "}
            <code className="font-mono">SUPABASE_SERVICE_ROLE_KEY</code> or{" "}
            <code className="font-mono">GEMINI_API_KEY</code> in client builds.
          </p>
        </div>
      </div>
    </div>
  );
}

export function ShareToMapModal({
  defaultRegion,
  onClose,
  onConfirm,
}: {
  defaultRegion: string;
  onClose: () => void;
  onConfirm: (region: string) => void;
}) {
  const [region, setRegion] = useState(defaultRegion || "North America");
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4 backdrop-blur-sm">
      <div className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl dark:border-navy-700 dark:bg-navy-900">
        <div className="flex items-center justify-between">
          <h3 className="font-display text-lg font-bold">Share to Regional Map</h3>
          <button
            onClick={onClose}
            aria-label="Close modal"
            className="rounded-lg p-1 hover:bg-slate-100 dark:hover:bg-navy-800"
          >
            <X className="h-5 w-5" />
          </button>
        </div>
        <p className="mt-2 text-xs text-slate-600 dark:text-slate-400">
          Privacy protection: Only the headline, verdict category, credibility score, and broad
          region below are published. No GPS location or personal email is collected.
        </p>
        <div className="mt-4 flex flex-wrap gap-2">
          {BROAD_REGIONS.map((r) => (
            <button
              key={r}
              onClick={() => setRegion(r)}
              className={`rounded-full border px-3 py-1.5 text-xs font-medium transition ${
                region === r
                  ? "border-cyan-500 bg-cyan-500/15 text-cyan-600 dark:text-cyanTech"
                  : "border-slate-300 text-slate-600 dark:border-navy-700 dark:text-slate-300"
              }`}
            >
              {r}
            </button>
          ))}
        </div>
        <div className="mt-6 flex justify-end gap-2">
          <button
            onClick={onClose}
            className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold dark:border-navy-700"
          >
            Cancel
          </button>
          <button
            onClick={() => onConfirm(region)}
            className="rounded-xl bg-cyan-500 px-4 py-2 text-xs font-semibold text-navy-950 hover:bg-cyan-400"
          >
            Publish Report
          </button>
        </div>
      </div>
    </div>
  );
}

export function FeedbackModal({
  onClose,
  onSubmit,
}: {
  onClose: () => void;
  onSubmit: (rating: number, category: FeedbackCategory, comment: string) => void;
}) {
  const [rating, setRating] = useState(5);
  const [category, setCategory] = useState<FeedbackCategory>("ACCURACY");
  const [comment, setComment] = useState("");

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4 backdrop-blur-sm">
      <div className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl dark:border-navy-700 dark:bg-navy-900">
        <div className="flex items-center justify-between">
          <h3 className="font-display text-lg font-bold">Submit Feedback</h3>
          <button
            onClick={onClose}
            aria-label="Close feedback modal"
            className="rounded-lg p-1 hover:bg-slate-100 dark:hover:bg-navy-800"
          >
            <X className="h-5 w-5" />
          </button>
        </div>
        <div className="mt-4 space-y-4">
          <div>
            <label className="text-xs font-semibold text-slate-500">Rating ({rating}/5)</label>
            <div className="mt-1.5 flex gap-2">
              {[1, 2, 3, 4, 5].map((n) => (
                <button
                  key={n}
                  onClick={() => setRating(n)}
                  className={`h-9 w-9 rounded-lg border font-mono text-sm font-bold ${
                    rating === n
                      ? "border-cyan-500 bg-cyan-500/20 text-cyan-500"
                      : "border-slate-300 dark:border-navy-700"
                  }`}
                >
                  {n}
                </button>
              ))}
            </div>
          </div>
          <div>
            <label className="text-xs font-semibold text-slate-500">Category</label>
            <div className="mt-1.5 flex flex-wrap gap-2">
              {(["ACCURACY", "BUG", "FEATURE", "OTHER"] as FeedbackCategory[]).map((c) => (
                <button
                  key={c}
                  onClick={() => setCategory(c)}
                  className={`rounded-full border px-3 py-1 text-xs font-medium ${
                    category === c
                      ? "border-cyan-500 bg-cyan-500/15 text-cyan-500"
                      : "border-slate-300 dark:border-navy-700"
                  }`}
                >
                  {c}
                </button>
              ))}
            </div>
          </div>
          <div>
            <label className="text-xs font-semibold text-slate-500">Comment</label>
            <textarea
              value={comment}
              onChange={(e) => setComment(e.target.value)}
              rows={3}
              placeholder="Share details on accuracy, missing sources, or usability..."
              className="mt-1.5 w-full rounded-xl border border-slate-300 bg-transparent p-3 text-sm focus:border-cyan-500 focus:outline-none dark:border-navy-700"
            />
          </div>
        </div>
        <div className="mt-6 flex justify-end gap-2">
          <button
            onClick={onClose}
            className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold dark:border-navy-700"
          >
            Cancel
          </button>
          <button
            disabled={!comment.trim()}
            onClick={() => onSubmit(rating, category, comment)}
            className="rounded-xl bg-cyan-500 px-4 py-2 text-xs font-semibold text-navy-950 disabled:opacity-40"
          >
            Submit
          </button>
        </div>
      </div>
    </div>
  );
}

export function PrivacyPolicyModal({ onClose }: { onClose: () => void }) {
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4 backdrop-blur-sm">
      <div className="max-h-[85vh] w-full max-w-lg overflow-y-auto rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl dark:border-navy-700 dark:bg-navy-900">
        <div className="flex items-center justify-between">
          <h3 className="font-display text-lg font-bold">Privacy Policy & Verification Terms</h3>
          <button
            onClick={onClose}
            aria-label="Close privacy policy"
            className="rounded-lg p-1 hover:bg-slate-100 dark:hover:bg-navy-800"
          >
            <X className="h-5 w-5" />
          </button>
        </div>
        <div className="mt-4 space-y-3 text-xs leading-relaxed text-slate-600 dark:text-slate-300">
          <p>
            <strong>1. Zero-GPS Regional Privacy:</strong> Fake News Detector never collects
            precise GPS coordinates, background location, contacts, or device advertising IDs.
            Regional reports use broad, user-selected geographic regions only.
          </p>
          <p>
            <strong>2. Row Level Security (RLS):</strong> All analyses, saved bookmarks, uploaded
            screenshots, settings, and feedback are isolated per authenticated user via PostgreSQL
            Row Level Security in Supabase.
          </p>
          <p>
            <strong>3. Server-Side AI Processing:</strong> Gemini API calls execute exclusively
            inside authenticated Supabase Edge Functions. API secrets are never stored in browser
            bundles or mobile APKs.
          </p>
          <p>
            <strong>4. Editorial Integrity & Limitations:</strong> Credibility scores, AI
            reasoning, and NLP linguistic signals are decision-support tools. Unverifiable claims
            are labeled UNVERIFIED rather than fabricated, and users should confirm high-stakes
            reporting with primary sources.
          </p>
          <p>
            <strong>5. Data Deletion Control:</strong> Signed-in users can permanently delete all
            analyses, bookmarks, feedback, and regional reports at any time from Profile &amp;
            Settings.
          </p>
        </div>
        <div className="mt-6 flex justify-end">
          <button
            onClick={onClose}
            className="rounded-xl bg-cyan-500 px-4 py-2 text-xs font-bold text-navy-950"
          >
            Close
          </button>
        </div>
      </div>
    </div>
  );
}

export function DeleteDataModal({
  busy,
  onClose,
  onConfirm,
}: {
  busy: boolean;
  onClose: () => void;
  onConfirm: () => void;
}) {
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4 backdrop-blur-sm">
      <div className="w-full max-w-md rounded-2xl border border-rose-500/40 bg-white p-6 shadow-2xl dark:bg-navy-900">
        <div className="flex items-center gap-2 text-rose-500">
          <Trash2 className="h-5 w-5" />
          <h3 className="font-display text-lg font-bold">Delete All Personal Data?</h3>
        </div>
        <p className="mt-2 text-xs leading-relaxed text-slate-600 dark:text-slate-300">
          This invokes the server-side <code className="font-mono">delete_my_account_data()</code>{" "}
          RPC to permanently erase your saved analyses, extracted evidence records, bookmarks,
          regional submissions, feedback, and preferences in Supabase. This action cannot be undone.
        </p>
        <div className="mt-6 flex justify-end gap-2">
          <button
            disabled={busy}
            onClick={onClose}
            className="rounded-xl border border-slate-300 px-4 py-2 text-xs font-semibold dark:border-navy-700"
          >
            Cancel
          </button>
          <button
            disabled={busy}
            onClick={onConfirm}
            className="rounded-xl bg-rose-500 px-4 py-2 text-xs font-bold text-white hover:bg-rose-400 disabled:opacity-50"
          >
            {busy ? "Deleting..." : "Permanently Delete"}
          </button>
        </div>
      </div>
    </div>
  );
}
