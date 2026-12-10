import React, { useMemo, useState } from "react";
import {
  Bookmark,
  FileText,
  Globe,
  Image as ImageIcon,
  Link2,
  MessageSquareText,
  Sparkles,
  Upload,
} from "lucide-react";
import { BROAD_REGIONS, type NewsAnalysis, type UserProfile } from "../types/models";
import { analyzeLinguisticSignals } from "../utils/linguisticSignal";
import { validatePublicNewsUrl } from "../utils/validation";
import {
  AnalysisCard,
  CategoryDistributionChart,
  ScannerLoader,
  SupabaseSetupBanner,
} from "./UiPrimitives";

export function HomeDashboardView({
  isConfigured,
  profile,
  analyses,
  onNavigate,
  onSelectAnalysis,
  onToggleSave,
}: {
  isConfigured: boolean;
  profile: UserProfile | null;
  analyses: NewsAnalysis[];
  onNavigate: (route: string) => void;
  onSelectAnalysis: (item: NewsAnalysis) => void;
  onToggleSave: (item: NewsAnalysis) => void;
}) {
  const avgScore = analyses.length
    ? Math.round(analyses.reduce((sum, a) => sum + a.credibilityScore, 0) / analyses.length)
    : 0;
  const savedCount = analyses.filter((a) => a.saved).length;

  const quickActions = [
    { id: "analyze-text", label: "Text Analyzer", desc: "Paste headlines or articles", icon: FileText },
    { id: "analyze-url", label: "URL Analyzer", desc: "Server-side SSRF-safe audit", icon: Link2 },
    { id: "analyze-image", label: "Image Analysis", desc: "Verify news screenshots", icon: ImageIcon },
    { id: "map", label: "Detection Map", desc: "Regional trend telemetry", icon: Globe },
    { id: "saved", label: "Saved Reports", desc: `${savedCount} bookmarked`, icon: Bookmark },
    { id: "assistant", label: "AI Assistant", desc: "Fact-checking guidance", icon: MessageSquareText },
  ];

  return (
    <div className="space-y-6">
      {!isConfigured && <SupabaseSetupBanner />}

      <div className="relative overflow-hidden rounded-3xl border border-cyan-500/30 bg-gradient-to-br from-navy-900 via-navy-800 to-slate-900 p-6 text-white shadow-xl">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <p className="font-mono text-xs uppercase tracking-widest text-cyanTech">
              AI Verification Console • Direct Access
            </p>
            <h2 className="mt-1 font-display text-2xl font-bold">
              Welcome, {profile?.displayName || "Analyst"}
            </h2>
            <p className="mt-1 max-w-xl text-sm text-slate-300">
              Combine server-side Gemini evidence evaluation with transparent linguistic ML signals.
              Uncertain claims are always flagged as UNVERIFIED rather than fabricated.
            </p>
          </div>
        </div>
        <div className="mt-6 grid grid-cols-3 gap-3">
          <div className="rounded-2xl bg-white/5 p-3.5 backdrop-blur">
            <p className="text-[11px] uppercase tracking-wider text-slate-400">Analyses</p>
            <p className="mt-1 font-mono text-2xl font-bold">{analyses.length}</p>
          </div>
          <div className="rounded-2xl bg-white/5 p-3.5 backdrop-blur">
            <p className="text-[11px] uppercase tracking-wider text-slate-400">Avg Credibility</p>
            <p className="mt-1 font-mono text-2xl font-bold text-cyanTech">{avgScore}/100</p>
          </div>
          <div className="rounded-2xl bg-white/5 p-3.5 backdrop-blur">
            <p className="text-[11px] uppercase tracking-wider text-slate-400">Saved</p>
            <p className="mt-1 font-mono text-2xl font-bold">{savedCount}</p>
          </div>
        </div>
      </div>

      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
        {quickActions.map((act) => {
          const Icon = act.icon;
          return (
            <button
              key={act.id}
              onClick={() => onNavigate(act.id)}
              className="flex items-center gap-3.5 rounded-2xl border border-slate-200 bg-white p-4 text-left transition hover:border-cyan-500/60 hover:shadow-md dark:border-navy-700 dark:bg-navy-900/80"
            >
              <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-cyan-500/15 text-cyan-600 dark:text-cyanTech">
                <Icon className="h-5 w-5" />
              </div>
              <div>
                <p className="font-display text-sm font-bold">{act.label}</p>
                <p className="text-xs text-slate-500 dark:text-slate-400">{act.desc}</p>
              </div>
            </button>
          );
        })}
      </div>

      <div className="grid gap-6 lg:grid-cols-5">
        <div className="rounded-2xl border border-slate-200 bg-white p-5 dark:border-navy-700 dark:bg-navy-900/80 lg:col-span-2">
          <h3 className="font-display text-base font-bold">Verdict Distribution</h3>
          <p className="mb-4 text-xs text-slate-500 dark:text-slate-400">
            Breakdown of your verified and flagged reports
          </p>
          <CategoryDistributionChart analyses={analyses} />
        </div>

        <div className="space-y-3 lg:col-span-3">
          <div className="flex items-center justify-between">
            <h3 className="font-display text-base font-bold">Recent Analyses</h3>
            <button
              onClick={() => onNavigate("history")}
              className="text-xs font-semibold text-cyan-600 hover:underline dark:text-cyanTech"
            >
              View All
            </button>
          </div>
          {analyses.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-slate-300 p-8 text-center dark:border-navy-700">
              <Sparkles className="mx-auto mb-2 h-6 w-6 text-cyan-500" />
              <p className="text-sm font-semibold">No analyses yet</p>
              <p className="mt-1 text-xs text-slate-500">
                Start with the Text, URL, or Image analyzer above.
              </p>
            </div>
          ) : (
            <div className="space-y-3">
              {analyses.slice(0, 4).map((item) => (
                <AnalysisCard
                  key={item.id}
                  item={item}
                  onSelect={() => onSelectAnalysis(item)}
                  onToggleSave={() => onToggleSave(item)}
                />
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

export function TextAnalyzerView({
  defaultRegion,
  loadingStage,
  error,
  onAnalyze,
}: {
  defaultRegion: string;
  loadingStage: string | null;
  error: string | null;
  onAnalyze: (text: string, region: string) => void;
}) {
  const [text, setText] = useState("");
  const [region, setRegion] = useState(defaultRegion);
  const mlPreview = useMemo(
    () => (text.trim().length >= 15 ? analyzeLinguisticSignals(text) : null),
    [text]
  );

  return (
    <div className="mx-auto max-w-3xl space-y-5">
      <div>
        <h2 className="font-display text-2xl font-bold">News Text Analyzer</h2>
        <p className="text-sm text-slate-500 dark:text-slate-400">
          Paste an article, headline, or social media claim for server-side Gemini verification.
        </p>
      </div>

      {error && (
        <div className="rounded-xl border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-500">
          {error}
        </div>
      )}

      {loadingStage ? (
        <ScannerLoader stage={loadingStage} />
      ) : (
        <div className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 dark:border-navy-700 dark:bg-navy-900/80">
          <textarea
            value={text}
            onChange={(e) => setText(e.target.value)}
            rows={7}
            placeholder="Paste news text or headline here (minimum 15 characters)..."
            className="w-full rounded-xl border border-slate-300 bg-transparent p-3.5 text-sm focus:border-cyan-500 focus:outline-none dark:border-navy-700"
          />

          {mlPreview && (
            <div className="rounded-xl border border-cyan-500/30 bg-cyan-500/5 p-3.5 text-xs">
              <div className="flex items-center justify-between font-semibold">
                <span>Live Linguistic ML Signal Preview: {mlPreview.label}</span>
                <span className="font-mono text-cyan-600 dark:text-cyanTech">
                  {mlPreview.score}/100
                </span>
              </div>
              <p className="mt-1 text-[11px] text-slate-500 dark:text-slate-400">
                {mlPreview.disclaimer}
              </p>
            </div>
          )}

          <div>
            <label className="text-xs font-semibold text-slate-500">
              Broad Region Tag (Optional)
            </label>
            <div className="mt-2 flex flex-wrap gap-2">
              {BROAD_REGIONS.map((r) => (
                <button
                  key={r}
                  onClick={() => setRegion(r)}
                  className={`rounded-full border px-3 py-1 text-xs ${
                    region === r
                      ? "border-cyan-500 bg-cyan-500/15 text-cyan-600 dark:text-cyanTech"
                      : "border-slate-300 dark:border-navy-700"
                  }`}
                >
                  {r}
                </button>
              ))}
            </div>
          </div>

          <button
            disabled={text.trim().length < 15}
            onClick={() => onAnalyze(text, region)}
            className="w-full rounded-xl bg-cyan-500 py-3 text-sm font-bold text-navy-950 hover:bg-cyan-400 disabled:opacity-40"
          >
            Analyze News Text
          </button>
        </div>
      )}
    </div>
  );
}

export function UrlAnalyzerView({
  defaultRegion,
  loadingStage,
  error,
  onAnalyze,
}: {
  defaultRegion: string;
  loadingStage: string | null;
  error: string | null;
  onAnalyze: (url: string, excerpt: string, region: string) => void;
}) {
  const [url, setUrl] = useState("");
  const [excerpt, setExcerpt] = useState("");
  const [region, setRegion] = useState(defaultRegion);
  const urlValidation = useMemo(() => validatePublicNewsUrl(url), [url]);

  return (
    <div className="mx-auto max-w-3xl space-y-5">
      <div>
        <h2 className="font-display text-2xl font-bold">News URL Analyzer</h2>
        <p className="text-sm text-slate-500 dark:text-slate-400">
          Enter a public HTTPS news article URL. The Supabase Edge Function performs SSRF-protected
          article extraction; you may also include an excerpt for paywalled articles.
        </p>
      </div>
      {error && (
        <div className="rounded-xl border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-500">
          {error}
        </div>
      )}
      {loadingStage ? (
        <ScannerLoader stage={loadingStage} />
      ) : (
        <div className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 dark:border-navy-700 dark:bg-navy-900/80">
          <div>
            <label className="text-xs font-semibold text-slate-500">Article URL</label>
            <input
              type="url"
              value={url}
              onChange={(e) => setUrl(e.target.value)}
              placeholder="https://example.org/news/article"
              className="mt-1.5 w-full rounded-xl border border-slate-300 bg-transparent px-3.5 py-2.5 text-sm focus:border-cyan-500 focus:outline-none dark:border-navy-700"
            />
            {url.trim() && !urlValidation.valid && (
              <p className="mt-1 text-xs text-rose-500">{urlValidation.reason}</p>
            )}
          </div>
          <div>
            <label className="text-xs font-semibold text-slate-500">
              Optional Article Excerpt (Recommended for paywalled sites)
            </label>
            <textarea
              value={excerpt}
              onChange={(e) => setExcerpt(e.target.value)}
              rows={4}
              placeholder="Paste headline or key claims from the page..."
              className="mt-1.5 w-full rounded-xl border border-slate-300 bg-transparent p-3 text-sm focus:border-cyan-500 focus:outline-none dark:border-navy-700"
            />
          </div>
          <div className="flex flex-wrap gap-2">
            {BROAD_REGIONS.map((r) => (
              <button
                key={r}
                onClick={() => setRegion(r)}
                className={`rounded-full border px-3 py-1 text-xs ${
                  region === r
                    ? "border-cyan-500 bg-cyan-500/15 text-cyan-600 dark:text-cyanTech"
                    : "border-slate-300 dark:border-navy-700"
                }`}
              >
                {r}
              </button>
            ))}
          </div>
          <button
            disabled={!urlValidation.valid}
            onClick={() => onAnalyze(url.trim(), excerpt.trim(), region)}
            className="w-full rounded-xl bg-cyan-500 py-3 text-sm font-bold text-navy-950 hover:bg-cyan-400 disabled:opacity-40"
          >
            Analyze Article URL
          </button>
        </div>
      )}
    </div>
  );
}

export function ImageAnalyzerView({
  defaultRegion,
  loadingStage,
  error,
  onAnalyze,
}: {
  defaultRegion: string;
  loadingStage: string | null;
  error: string | null;
  onAnalyze: (base64: string, mimeType: string, caption: string, region: string) => void;
}) {
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [base64, setBase64] = useState<string | null>(null);
  const [mimeType, setMimeType] = useState<string>("image/jpeg");
  const [caption, setCaption] = useState("");
  const [region, setRegion] = useState(defaultRegion);

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setMimeType(file.type || "image/jpeg");
    const reader = new FileReader();
    reader.onload = () => {
      const dataUrl = String(reader.result || "");
      setPreviewUrl(dataUrl);
      const commaIdx = dataUrl.indexOf(",");
      setBase64(commaIdx >= 0 ? dataUrl.slice(commaIdx + 1) : dataUrl);
    };
    reader.readAsDataURL(file);
  };

  return (
    <div className="mx-auto max-w-3xl space-y-5">
      <div>
        <h2 className="font-display text-2xl font-bold">Image-Based News Analysis</h2>
        <p className="text-sm text-slate-500 dark:text-slate-400">
          Select a news screenshot or viral graphic for multimodal Gemini claim and manipulation
          inspection.
        </p>
      </div>
      {error && (
        <div className="rounded-xl border border-rose-500/40 bg-rose-500/10 p-3 text-xs text-rose-500">
          {error}
        </div>
      )}
      {loadingStage ? (
        <ScannerLoader stage={loadingStage} />
      ) : (
        <div className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 dark:border-navy-700 dark:bg-navy-900/80">
          <label className="flex cursor-pointer flex-col items-center justify-center rounded-2xl border-2 border-dashed border-slate-300 p-6 text-center hover:border-cyan-500 dark:border-navy-700">
            {previewUrl ? (
              <img
                src={previewUrl}
                alt="Selected news screenshot"
                className="max-h-64 rounded-xl object-contain"
              />
            ) : (
              <>
                <Upload className="mb-2 h-8 w-8 text-cyan-500" />
                <p className="text-sm font-semibold">Select a News Image or Screenshot</p>
                <p className="text-xs text-slate-500">PNG, JPG, or WEBP (max 3.3 MB)</p>
              </>
            )}
            <input type="file" accept="image/*" onChange={handleFileChange} className="hidden" />
          </label>
          <textarea
            value={caption}
            onChange={(e) => setCaption(e.target.value)}
            rows={3}
            placeholder="Optional context or caption accompanying the image..."
            className="w-full rounded-xl border border-slate-300 bg-transparent p-3 text-sm focus:border-cyan-500 focus:outline-none dark:border-navy-700"
          />
          <div className="flex flex-wrap gap-2">
            {BROAD_REGIONS.map((r) => (
              <button
                key={r}
                onClick={() => setRegion(r)}
                className={`rounded-full border px-3 py-1 text-xs ${
                  region === r
                    ? "border-cyan-500 bg-cyan-500/15 text-cyan-600 dark:text-cyanTech"
                    : "border-slate-300 dark:border-navy-700"
                }`}
              >
                {r}
              </button>
            ))}
          </div>
          <button
            disabled={!base64}
            onClick={() => base64 && onAnalyze(base64, mimeType, caption, region)}
            className="w-full rounded-xl bg-cyan-500 py-3 text-sm font-bold text-navy-950 hover:bg-cyan-400 disabled:opacity-40"
          >
            Analyze News Image
          </button>
        </div>
      )}
    </div>
  );
}
