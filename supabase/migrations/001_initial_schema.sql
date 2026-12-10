-- Fake News Detector - Reference PostgreSQL / Supabase Migration
-- Non-destructive migration: uses IF NOT EXISTS and never drops existing tables.
-- Apply via: supabase db push  (or run in Supabase SQL Editor)

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. Profiles
CREATE TABLE IF NOT EXISTS public.profiles (
  id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
  display_name TEXT NOT NULL CHECK (char_length(display_name) BETWEEN 1 AND 80),
  email TEXT NOT NULL,
  role TEXT NOT NULL DEFAULT 'user' CHECK (role IN ('user', 'admin')),
  region TEXT CHECK (region IS NULL OR char_length(region) <= 60),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 2. News Analysis
CREATE TABLE IF NOT EXISTS public.news_analysis (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  input_type TEXT NOT NULL CHECK (input_type IN ('TEXT', 'URL', 'IMAGE')),
  title TEXT NOT NULL CHECK (char_length(title) BETWEEN 1 AND 200),
  content_snippet TEXT NOT NULL,
  source_url TEXT,
  region TEXT,
  category TEXT NOT NULL CHECK (category IN ('VERIFIED', 'LIKELY_TRUE', 'MISLEADING', 'LIKELY_FALSE', 'UNVERIFIED')),
  credibility_score INTEGER NOT NULL CHECK (credibility_score BETWEEN 0 AND 100),
  confidence_level TEXT NOT NULL CHECK (confidence_level IN ('HIGH', 'MEDIUM', 'LOW')),
  ml_signal_score INTEGER NOT NULL CHECK (ml_signal_score BETWEEN 0 AND 100),
  ml_signal_label TEXT NOT NULL,
  evidence_summary TEXT NOT NULL,
  reasoning TEXT NOT NULL,
  uncertainty_explanation TEXT NOT NULL,
  moderation_status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (moderation_status IN ('ACTIVE', 'FLAGGED', 'REVIEWED')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 3. Analysis Evidence
CREATE TABLE IF NOT EXISTS public.analysis_evidence (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  analysis_id UUID NOT NULL REFERENCES public.news_analysis(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  evidence_type TEXT NOT NULL CHECK (evidence_type IN ('CLAIM', 'SUSPICIOUS_PHRASE', 'MISSING_CONTEXT', 'SUPPORTING_SOURCE', 'CONTRADICTING_SOURCE')),
  content TEXT NOT NULL,
  source_url TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 4. Saved Reports
CREATE TABLE IF NOT EXISTS public.saved_reports (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  analysis_id UUID NOT NULL REFERENCES public.news_analysis(id) ON DELETE CASCADE,
  notes TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (user_id, analysis_id)
);

-- 5. User Feedback
CREATE TABLE IF NOT EXISTS public.user_feedback (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  analysis_id UUID REFERENCES public.news_analysis(id) ON DELETE SET NULL,
  rating INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
  category TEXT NOT NULL CHECK (category IN ('ACCURACY', 'BUG', 'FEATURE', 'OTHER')),
  comment TEXT NOT NULL CHECK (char_length(comment) BETWEEN 3 AND 1000),
  status TEXT NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'REVIEWED', 'RESOLVED')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Indexes
CREATE INDEX IF NOT EXISTS idx_news_analysis_user_created ON public.news_analysis(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_news_analysis_category ON public.news_analysis(category);
CREATE INDEX IF NOT EXISTS idx_analysis_evidence_analysis ON public.analysis_evidence(analysis_id);
CREATE INDEX IF NOT EXISTS idx_saved_reports_user ON public.saved_reports(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_user_feedback_user ON public.user_feedback(user_id, created_at DESC);

-- Server-controlled admin helper (reads profiles.role via SECURITY DEFINER, never client JWT claims)
CREATE OR REPLACE FUNCTION public.is_server_admin()
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT EXISTS (
    SELECT 1 FROM public.profiles
    WHERE id = auth.uid() AND role = 'admin'
  );
$$;

-- Enable Row Level Security on every exposed table
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.news_analysis ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.analysis_evidence ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.saved_reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_feedback ENABLE ROW LEVEL SECURITY;

-- Profiles RLS (users cannot self-escalate role)
CREATE POLICY "profiles_select_own_or_admin" ON public.profiles
  FOR SELECT TO authenticated
  USING (id = auth.uid() OR public.is_server_admin());

CREATE POLICY "profiles_insert_own_user_only" ON public.profiles
  FOR INSERT TO authenticated
  WITH CHECK (id = auth.uid() AND role = 'user');

CREATE POLICY "profiles_update_own_no_role_change" ON public.profiles
  FOR UPDATE TO authenticated
  USING (id = auth.uid() OR public.is_server_admin())
  WITH CHECK (
    (id = auth.uid() AND role = (SELECT p.role FROM public.profiles p WHERE p.id = auth.uid()))
    OR public.is_server_admin()
  );

-- News Analysis RLS
CREATE POLICY "analysis_owner_or_admin_select" ON public.news_analysis
  FOR SELECT TO authenticated
  USING (user_id = auth.uid() OR public.is_server_admin());

CREATE POLICY "analysis_owner_insert" ON public.news_analysis
  FOR INSERT TO authenticated
  WITH CHECK (user_id = auth.uid() AND moderation_status = 'ACTIVE');

CREATE POLICY "analysis_owner_or_admin_update" ON public.news_analysis
  FOR UPDATE TO authenticated
  USING (user_id = auth.uid() OR public.is_server_admin());

CREATE POLICY "analysis_owner_or_admin_delete" ON public.news_analysis
  FOR DELETE TO authenticated
  USING (user_id = auth.uid() OR public.is_server_admin());

-- Analysis Evidence RLS
CREATE POLICY "evidence_owner_or_admin_all" ON public.analysis_evidence
  FOR ALL TO authenticated
  USING (user_id = auth.uid() OR public.is_server_admin())
  WITH CHECK (user_id = auth.uid() OR public.is_server_admin());

-- Saved Reports RLS
CREATE POLICY "saved_reports_owner_all" ON public.saved_reports
  FOR ALL TO authenticated
  USING (user_id = auth.uid())
  WITH CHECK (user_id = auth.uid());

-- User Feedback RLS
CREATE POLICY "feedback_select_own_or_admin" ON public.user_feedback
  FOR SELECT TO authenticated
  USING (user_id = auth.uid() OR public.is_server_admin());

CREATE POLICY "feedback_insert_own" ON public.user_feedback
  FOR INSERT TO authenticated
  WITH CHECK (user_id = auth.uid() AND status = 'OPEN');

CREATE POLICY "feedback_update_admin" ON public.user_feedback
  FOR UPDATE TO authenticated
  USING (public.is_server_admin());

-- Explicit Data API Grants
GRANT USAGE ON SCHEMA public TO authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.profiles, public.news_analysis, public.analysis_evidence, public.saved_reports, public.user_feedback TO authenticated;
