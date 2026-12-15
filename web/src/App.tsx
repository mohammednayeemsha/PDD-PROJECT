import React, { useCallback, useEffect, useState } from "react";
import {
  Bookmark,
  FileText,
  Globe,
  History,
  LayoutDashboard,
  MessageSquareText,
  Settings,
  Shield,
} from "lucide-react";
import {
  deleteAllPersonalData,
  deleteNewsAnalysis,
  fetchRegionalReports,
  fetchUserAnalyses,
  fetchUserProfile,
  invokeAiAssistant,
  invokeAnalyzeNews,
  isSupabaseConfigured,
  publishRegionalReport,
  submitUserFeedback,
  toggleSavedAnalysis,
  updateUserProfile,
} from "./services/supabase";
import type {
  ChatMessage,
  NewsAnalysis,
  RegionalReport,
  UserProfile,
  WebPreferences,
} from "./types/models";
import {
  HomeDashboardView,
  ImageAnalyzerView,
  TextAnalyzerView,
  UrlAnalyzerView,
} from "./components/AuthAndDashboard";
import {
  AiAssistantView,
  AnalysisResultsView,
  CredibilityExplanationView,
  EvidenceAndSourcesView,
  HistoryAndSavedView,
  NewsDetectionMapView,
  ProfileAndSettingsView,
} from "./components/DetailMapHistoryAdmin";

const DEFAULT_PREFS: WebPreferences = {
  theme: "light",
  defaultRegion: "North America",
  showMlBreakdown: true,
  autoSaveAnalyses: true,
};

export default function App() {
  const [showSplash, setShowSplash] = useState(true);
  const [route, setRoute] = useState("dashboard");
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [analyses, setAnalyses] = useState<NewsAnalysis[]>([]);
  const [reports, setReports] = useState<RegionalReport[]>([]);
  const [selectedAnalysis, setSelectedAnalysis] = useState<NewsAnalysis | null>(null);

  const [loadingStage, setLoadingStage] = useState<string | null>(null);
  const [analysisError, setAnalysisError] = useState<string | null>(null);

  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [chatSending, setChatSending] = useState(false);
  const [chatError, setChatError] = useState<string | null>(null);

  const [preferences, setPreferences] = useState<WebPreferences>(() => {
    try {
      const stored = localStorage.getItem("fnd_web_prefs");
      return stored ? { ...DEFAULT_PREFS, ...JSON.parse(stored) } : DEFAULT_PREFS;
    } catch {
      return DEFAULT_PREFS;
    }
  });

  useEffect(() => {
    const timer = setTimeout(() => setShowSplash(false), 650);
    return () => clearTimeout(timer);
  }, []);

  useEffect(() => {
    document.documentElement.classList.toggle("dark", preferences.theme === "dark");
    try {
      localStorage.setItem("fnd_web_prefs", JSON.stringify(preferences));
    } catch {
      // Ignore storage quota issues
    }
  }, [preferences]);

  const refreshWorkspace = useCallback(async () => {
    try {
      const [prof, items, regReports] = await Promise.all([
        fetchUserProfile(),
        fetchUserAnalyses(),
        fetchRegionalReports(),
      ]);
      setProfile(prof);
      setAnalyses(items);
      setReports(regReports);
    } catch {
      // Errors surfaced on user action
    }
  }, []);

  useEffect(() => {
    void refreshWorkspace();
  }, [refreshWorkspace]);

  const runAnalysis = async (params: {
    inputType: "TEXT" | "URL" | "IMAGE";
    content: string;
    sourceUrl?: string;
    region: string;
    imageBase64?: string;
    imageMimeType?: string;
  }) => {
    setAnalysisError(null);
    try {
      setLoadingStage("Running server-side Gemini evidence verification via Supabase Edge Function...");
      const completed = await invokeAnalyzeNews({
        inputType: params.inputType,
        content: params.content,
        sourceUrl: params.sourceUrl,
        region: params.region,
        imageBase64: params.imageBase64,
        imageMimeType: params.imageMimeType,
        autoSave: preferences.autoSaveAnalyses,
      });
      setSelectedAnalysis(completed);
      setRoute("results");
      await refreshWorkspace();
    } catch (e) {
      setAnalysisError(e instanceof Error ? e.message : "Analysis failed.");
    } finally {
      setLoadingStage(null);
    }
  };

  const handleToggleSave = async (item: NewsAnalysis) => {
    if (!item.id) return;
    const nextSaved = !item.saved;
    await toggleSavedAnalysis(item, nextSaved);
    setAnalyses((prev) => prev.map((a) => (a.id === item.id ? { ...a, saved: nextSaved } : a)));
    if (selectedAnalysis?.id === item.id) {
      setSelectedAnalysis({ ...item, saved: nextSaved });
    }
    await refreshWorkspace();
  };

  const handleDeleteAnalysis = async (analysisId: string) => {
    await deleteNewsAnalysis(analysisId);
    setAnalyses((prev) => prev.filter((a) => a.id !== analysisId));
  };

  const handleSendChat = async (text: string) => {
    setChatError(null);
    const userMsg: ChatMessage = {
      id: `${Date.now()}_u`,
      isUser: true,
      text,
      timestamp: new Date(),
    };
    const nextHistory = [...messages, userMsg];
    setMessages(nextHistory);
    setChatSending(true);
    try {
      const reply = await invokeAiAssistant(messages, text);
      setMessages([
        ...nextHistory,
        { id: `${Date.now()}_a`, isUser: false, text: reply, timestamp: new Date() },
      ]);
    } catch (e) {
      setChatError(e instanceof Error ? e.message : "Assistant request failed.");
    } finally {
      setChatSending(false);
    }
  };

  if (showSplash) {
    return (
      <div className="tech-grid-bg flex min-h-screen flex-col items-center justify-center bg-navy-950 text-white">
        <div className="relative flex h-20 w-20 items-center justify-center rounded-3xl bg-gradient-to-br from-cyan-400 to-blue-600 text-navy-950 shadow-2xl shadow-cyan-500/30">
          <Shield className="h-11 w-11" />
        </div>
        <h1 className="mt-5 font-display text-2xl font-bold tracking-tight">Fake News Detector</h1>
        <p className="mt-1 text-xs uppercase tracking-widest text-cyanTech">
          AI Verification Engine
        </p>
      </div>
    );
  }

  const navItems = [
    { id: "dashboard", label: "Dashboard", icon: LayoutDashboard },
    { id: "analyze-text", label: "Analyze", icon: FileText },
    { id: "map", label: "Map", icon: Globe },
    { id: "history", label: "History", icon: History },
    { id: "saved", label: "Saved", icon: Bookmark },
    { id: "assistant", label: "Assistant", icon: MessageSquareText },
    { id: "settings", label: "Profile", icon: Settings },
  ];

  return (
    <div className="flex min-h-screen bg-slate-50 text-slate-900 dark:bg-navy-950 dark:text-slate-100">
      <aside className="hidden w-64 shrink-0 border-r border-slate-200 bg-white p-4 dark:border-navy-800 dark:bg-navy-900 md:flex md:flex-col">
        <div className="mb-6 flex items-center gap-2.5 px-2">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-cyan-500 text-navy-950">
            <Shield className="h-5 w-5" />
          </div>
          <div>
            <p className="font-display text-sm font-bold leading-tight">Fake News Detector</p>
            <p className="text-[10px] text-cyan-600 dark:text-cyanTech">Direct AI Web Console</p>
          </div>
        </div>
        <nav className="flex-1 space-y-1">
          {navItems.map((item) => {
            const Icon = item.icon;
            const active =
              route === item.id ||
              (item.id === "analyze-text" && route.startsWith("analyze-"));
            return (
              <button
                key={item.id}
                onClick={() => setRoute(item.id)}
                className={`flex w-full items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition ${
                  active
                    ? "bg-cyan-500/15 text-cyan-600 dark:text-cyanTech"
                    : "text-slate-600 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-navy-800"
                }`}
              >
                <Icon className="h-4 w-4" />
                {item.label}
              </button>
            );
          })}
        </nav>
      </aside>

      <main className="flex-1 overflow-y-auto px-4 pb-24 pt-6 md:px-8 md:pb-8">
        <div className="mx-auto max-w-6xl">
          <header className="mb-7 flex flex-wrap items-center justify-between gap-4 border-b border-slate-200 pb-5 dark:border-navy-800">
            <div>
              <p className="text-[11px] font-semibold uppercase tracking-[0.18em] text-cyan-700 dark:text-cyanTech">
                Research workspace
              </p>
              <h1 className="mt-1 font-display text-xl font-bold tracking-tight text-slate-900 dark:text-white">
                {({
                  dashboard: "Overview",
                  "analyze-text": "Text analysis",
                  "analyze-url": "URL analysis",
                  "analyze-image": "Image analysis",
                  results: "Analysis report",
                  explanation: "Credibility explanation",
                  evidence: "Evidence & sources",
                  map: "Regional detection map",
                  history: "Analysis history",
                  saved: "Saved reports",
                  assistant: "AI fact-check assistant",
                  settings: "Profile & preferences",
                } as Record<string, string>)[route] || "Workspace"}
              </h1>
              <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">
                Evidence-led news verification and research tools
              </p>
            </div>
            <div className="flex items-center gap-2 rounded-full border border-emerald-200 bg-emerald-50 px-3 py-1.5 text-xs font-semibold text-emerald-700 dark:border-emerald-900 dark:bg-emerald-950/50 dark:text-emerald-300">
              <span className="h-2 w-2 rounded-full bg-emerald-500" />
              {isSupabaseConfigured ? "Backend configured" : "Local workspace"}
            </div>
          </header>
          {route === "dashboard" && (
            <HomeDashboardView
              isConfigured={isSupabaseConfigured}
              profile={profile}
              analyses={analyses}
              onNavigate={setRoute}
              onSelectAnalysis={(a) => {
                setSelectedAnalysis(a);
                setRoute("results");
              }}
              onToggleSave={handleToggleSave}
            />
          )}
          {route === "analyze-text" && (
            <TextAnalyzerView
              defaultRegion={preferences.defaultRegion}
              loadingStage={loadingStage}
              error={analysisError}
              onAnalyze={(text, region) => runAnalysis({ inputType: "TEXT", content: text, region })}
            />
          )}
          {route === "analyze-url" && (
            <UrlAnalyzerView
              defaultRegion={preferences.defaultRegion}
              loadingStage={loadingStage}
              error={analysisError}
              onAnalyze={(url, excerpt, region) =>
                runAnalysis({
                  inputType: "URL",
                  sourceUrl: url,
                  content: excerpt ? `Article URL: ${url}\n\n${excerpt}` : `Article URL: ${url}`,
                  region,
                })
              }
            />
          )}
          {route === "analyze-image" && (
            <ImageAnalyzerView
              defaultRegion={preferences.defaultRegion}
              loadingStage={loadingStage}
              error={analysisError}
              onAnalyze={(base64, mimeType, caption, region) =>
                runAnalysis({
                  inputType: "IMAGE",
                  content:
                    caption ||
                    "Evaluate the attached news screenshot or image for verifiable claims and manipulation cues.",
                  region,
                  imageBase64: base64,
                  imageMimeType: mimeType,
                })
              }
            />
          )}
          {route === "results" && (
            <AnalysisResultsView
              analysis={selectedAnalysis}
              showMlBreakdown={preferences.showMlBreakdown}
              defaultRegion={preferences.defaultRegion}
              onBack={() => setRoute("dashboard")}
              onOpenExplanation={() => setRoute("explanation")}
              onOpenEvidence={() => setRoute("evidence")}
              onToggleSave={handleToggleSave}
              onShareToMap={async (item, region) => {
                await publishRegionalReport(item, region);
                await refreshWorkspace();
              }}
              onSubmitFeedback={(analysisId, rating, cat, comment) =>
                submitUserFeedback(analysisId, rating, cat, comment)
              }
            />
          )}
          {route === "explanation" && (
            <CredibilityExplanationView
              analysis={selectedAnalysis}
              onBack={() => setRoute("results")}
            />
          )}
          {route === "evidence" && (
            <EvidenceAndSourcesView
              analysis={selectedAnalysis}
              onBack={() => setRoute("results")}
            />
          )}
          {route === "map" && <NewsDetectionMapView reports={reports} />}
          {route === "history" && (
            <HistoryAndSavedView
              title="Analysis History"
              analyses={analyses}
              onSelect={(a) => {
                setSelectedAnalysis(a);
                setRoute("results");
              }}
              onToggleSave={handleToggleSave}
              onDelete={handleDeleteAnalysis}
            />
          )}
          {route === "saved" && (
            <HistoryAndSavedView
              title="Saved Reports"
              analyses={analyses}
              savedOnly
              onSelect={(a) => {
                setSelectedAnalysis(a);
                setRoute("results");
              }}
              onToggleSave={handleToggleSave}
            />
          )}
          {route === "assistant" && (
            <AiAssistantView
              messages={messages}
              sending={chatSending}
              error={chatError}
              onSend={handleSendChat}
            />
          )}
          {route === "settings" && (
            <ProfileAndSettingsView
              profile={profile}
              preferences={preferences}
              onUpdateProfile={async (name, region) => {
                await updateUserProfile(name, region);
                await refreshWorkspace();
              }}
              onUpdatePrefs={setPreferences}
              onDeleteAllData={async () => {
                await deleteAllPersonalData();
                await refreshWorkspace();
              }}
            />
          )}
        </div>
      </main>

      <nav className="fixed bottom-0 left-0 right-0 z-40 flex items-center justify-around border-t border-slate-200 bg-white/95 py-2 backdrop-blur dark:border-navy-800 dark:bg-navy-900/95 md:hidden">
        {navItems.slice(0, 5).map((item) => {
          const Icon = item.icon;
          const active = route === item.id;
          return (
            <button
              key={item.id}
              onClick={() => setRoute(item.id)}
              className={`flex flex-col items-center gap-0.5 px-2 py-1 text-[10px] font-semibold ${
                active ? "text-cyan-500" : "text-slate-500"
              }`}
            >
              <Icon className="h-5 w-5" />
              {item.label}
            </button>
          );
        })}
      </nav>
    </div>
  );
}
