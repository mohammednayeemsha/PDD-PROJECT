-- Fake News Detector - Complete Production Supabase Schema Migration (002)
-- Non-destructive & idempotent: uses IF NOT EXISTS, never drops existing data.
-- Tables: profiles, user_roles, news_analyses, news_sources, evidence_records,
--         saved_reports, analysis_feedback, regional_reports, user_settings, admin_audit_logs
-- Apply via: supabase db push  (or run in Supabase SQL Editor)

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- Shared updated_at trigger function
CREATE OR REPLACE FUNCTION public.set_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
  NEW.updated_at = now();
  RETURN NEW;
END;
$$;

-- 1. Profiles
CREATE TABLE IF NOT EXISTS public.profiles (
  id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
  display_name TEXT NOT NULL DEFAULT 'Analyst' CHECK (char_length(display_name) BETWEEN 1 AND 80),
  email TEXT NOT NULL,
  region TEXT DEFAULT 'North America' CHECK (region IS NULL OR char_length(region) <= 60),
  avatar_url TEXT,
  total_analyses INTEGER NOT NULL DEFAULT 0 CHECK (total_analyses >= 0),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Ensure columns exist if 001_initial_schema.sql ran previously
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS avatar_url TEXT;
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS total_analyses INTEGER NOT NULL DEFAULT 0;

-- 2. User Roles (Server-controlled RBAC; users can NEVER self-modify)
CREATE TABLE IF NOT EXISTS public.user_roles (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
  role TEXT NOT NULL DEFAULT 'user' CHECK (role IN ('user', 'moderator', 'admin')),
  assigned_by UUID REFERENCES auth.users(id) ON DELETE SET NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (user_id, role)
);

-- 3. News Analyses
CREATE TABLE IF NOT EXISTS public.news_analyses (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  input_type TEXT NOT NULL CHECK (input_type IN ('TEXT', 'URL', 'IMAGE')),
  title TEXT NOT NULL CHECK (char_length(title) BETWEEN 1 AND 200),
  content_snippet TEXT NOT NULL CHECK (char_length(content_snippet) BETWEEN 1 AND 4000),
  source_url TEXT,
  image_storage_path TEXT,
  region TEXT CHECK (region IS NULL OR char_length(region) <= 60),
  category TEXT NOT NULL CHECK (category IN ('VERIFIED', 'LIKELY_TRUE', 'MISLEADING', 'LIKELY_FALSE', 'UNVERIFIED')),
  credibility_score INTEGER NOT NULL CHECK (credibility_score BETWEEN 0 AND 100),
  confidence_level TEXT NOT NULL CHECK (confidence_level IN ('HIGH', 'MEDIUM', 'LOW')),
  ml_signal_score INTEGER NOT NULL DEFAULT 50 CHECK (ml_signal_score BETWEEN 0 AND 100),
  ml_signal_label TEXT NOT NULL DEFAULT 'Linguistic Heuristic Baseline',
  evidence_summary TEXT NOT NULL,
  reasoning TEXT NOT NULL,
  uncertainty_explanation TEXT NOT NULL,
  extracted_claims JSONB NOT NULL DEFAULT '[]'::jsonb,
  suspicious_phrases JSONB NOT NULL DEFAULT '[]'::jsonb,
  missing_context JSONB NOT NULL DEFAULT '[]'::jsonb,
  shared_to_map BOOLEAN NOT NULL DEFAULT FALSE,
  moderation_status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (moderation_status IN ('ACTIVE', 'FLAGGED', 'REVIEWED')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 4. News Sources (Normalized reputable / referenced sources)
CREATE TABLE IF NOT EXISTS public.news_sources (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  analysis_id UUID NOT NULL REFERENCES public.news_analyses(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  source_name TEXT NOT NULL CHECK (char_length(source_name) BETWEEN 1 AND 160),
  source_url TEXT,
  stance TEXT NOT NULL DEFAULT 'NEUTRAL' CHECK (stance IN ('SUPPORTING', 'CONTRADICTING', 'NEUTRAL')),
  published_at TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 5. Evidence Records
CREATE TABLE IF NOT EXISTS public.evidence_records (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  analysis_id UUID NOT NULL REFERENCES public.news_analyses(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  source_id UUID REFERENCES public.news_sources(id) ON DELETE SET NULL,
  evidence_type TEXT NOT NULL CHECK (evidence_type IN ('CLAIM', 'SUPPORTING', 'CONTRADICTING', 'MISSING_CONTEXT', 'SUSPICIOUS_PHRASE')),
  summary TEXT NOT NULL CHECK (char_length(summary) BETWEEN 1 AND 1000),
  source_name TEXT,
  source_url TEXT,
  published_at TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 6. Saved Reports (Bookmarks)
CREATE TABLE IF NOT EXISTS public.saved_reports (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  analysis_id UUID NOT NULL REFERENCES public.news_analyses(id) ON DELETE CASCADE,
  notes TEXT CHECK (notes IS NULL OR char_length(notes) <= 1000),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (user_id, analysis_id)
);

-- 7. Analysis Feedback
CREATE TABLE IF NOT EXISTS public.analysis_feedback (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  analysis_id UUID REFERENCES public.news_analyses(id) ON DELETE SET NULL,
  rating INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
  category TEXT NOT NULL CHECK (category IN ('ACCURACY', 'BUG', 'FEATURE', 'OTHER')),
  comment TEXT NOT NULL CHECK (char_length(comment) BETWEEN 3 AND 1000),
  status TEXT NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'REVIEWED', 'RESOLVED')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 8. Regional Reports (Privacy-preserving broad-region aggregation only — NO GPS coordinates)
CREATE TABLE IF NOT EXISTS public.regional_reports (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  analysis_id UUID REFERENCES public.news_analyses(id) ON DELETE SET NULL,
  region TEXT NOT NULL CHECK (region IN (
    'North America', 'South America', 'Europe',
    'Middle East & Africa', 'South Asia', 'East Asia', 'Oceania'
  )),
  category TEXT NOT NULL CHECK (category IN ('VERIFIED', 'LIKELY_TRUE', 'MISLEADING', 'LIKELY_FALSE', 'UNVERIFIED')),
  credibility_score INTEGER NOT NULL CHECK (credibility_score BETWEEN 0 AND 100),
  headline TEXT NOT NULL CHECK (char_length(headline) BETWEEN 3 AND 180),
  published BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 9. User Settings
CREATE TABLE IF NOT EXISTS public.user_settings (
  user_id UUID PRIMARY KEY REFERENCES public.profiles(id) ON DELETE CASCADE,
  theme_mode TEXT NOT NULL DEFAULT 'DARK' CHECK (theme_mode IN ('DARK', 'LIGHT', 'SYSTEM')),
  default_region TEXT NOT NULL DEFAULT 'North America',
  show_ml_breakdown BOOLEAN NOT NULL DEFAULT TRUE,
  auto_save_analyses BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 10. Admin Audit Logs (Append-only server-verified moderation trail)
CREATE TABLE IF NOT EXISTS public.admin_audit_logs (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  admin_user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  action TEXT NOT NULL CHECK (char_length(action) BETWEEN 2 AND 80),
  target_table TEXT NOT NULL CHECK (char_length(target_table) BETWEEN 2 AND 80),
  target_id UUID,
  details JSONB NOT NULL DEFAULT '{}'::jsonb,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Indexes
CREATE INDEX IF NOT EXISTS idx_user_roles_user ON public.user_roles(user_id);
CREATE INDEX IF NOT EXISTS idx_news_analyses_user_created ON public.news_analyses(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_news_analyses_category ON public.news_analyses(category);
CREATE INDEX IF NOT EXISTS idx_news_analyses_moderation ON public.news_analyses(moderation_status);
CREATE INDEX IF NOT EXISTS idx_news_sources_analysis ON public.news_sources(analysis_id);
CREATE INDEX IF NOT EXISTS idx_evidence_records_analysis ON public.evidence_records(analysis_id);
CREATE INDEX IF NOT EXISTS idx_saved_reports_user_created ON public.saved_reports(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_analysis_feedback_user ON public.analysis_feedback(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_analysis_feedback_status ON public.analysis_feedback(status);
CREATE INDEX IF NOT EXISTS idx_regional_reports_published_region ON public.regional_reports(published, region, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_admin_audit_logs_created ON public.admin_audit_logs(created_at DESC);

-- Server-side Admin Check (NEVER trusts client-supplied JWT metadata)
CREATE OR REPLACE FUNCTION public.is_server_admin()
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT EXISTS (
    SELECT 1
    FROM public.user_roles
    WHERE user_id = auth.uid()
      AND role = 'admin'
  );
$$;

-- Automatic profile + settings + default role bootstrap on auth.users signup
CREATE OR REPLACE FUNCTION public.handle_new_auth_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
  INSERT INTO public.profiles (id, display_name, email)
  VALUES (
    NEW.id,
    COALESCE(NULLIF(NEW.raw_user_meta_data ->> 'full_name', ''), NULLIF(NEW.raw_user_meta_data ->> 'name', ''), split_part(COALESCE(NEW.email, 'analyst'), '@', 1)),
    COALESCE(NEW.email, '')
  )
  ON CONFLICT (id) DO NOTHING;

  INSERT INTO public.user_roles (user_id, role)
  VALUES (NEW.id, 'user')
  ON CONFLICT (user_id, role) DO NOTHING;

  INSERT INTO public.user_settings (user_id)
  VALUES (NEW.id)
  ON CONFLICT (user_id) DO NOTHING;

  RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created
  AFTER INSERT ON auth.users
  FOR EACH ROW EXECUTE FUNCTION public.handle_new_auth_user();

-- User-initiated personal data deletion workflow (GDPR / Play Store compliance)
CREATE OR REPLACE FUNCTION public.delete_my_account_data()
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  caller_id UUID := auth.uid();
BEGIN
  IF caller_id IS NULL THEN
    RAISE EXCEPTION 'Authentication required';
  END IF;
  DELETE FROM public.saved_reports WHERE user_id = caller_id;
  DELETE FROM public.evidence_records WHERE user_id = caller_id;
  DELETE FROM public.news_sources WHERE user_id = caller_id;
  DELETE FROM public.regional_reports WHERE user_id = caller_id;
  DELETE FROM public.analysis_feedback WHERE user_id = caller_id;
  DELETE FROM public.news_analyses WHERE user_id = caller_id;
  UPDATE public.profiles SET total_analyses = 0, updated_at = now() WHERE id = caller_id;
END;
$$;

-- Attach updated_at triggers
DO $$
DECLARE
  t TEXT;
BEGIN
  FOREACH t IN ARRAY ARRAY[
    'profiles', 'user_roles', 'news_analyses', 'news_sources',
    'evidence_records', 'saved_reports', 'analysis_feedback',
    'regional_reports', 'user_settings', 'admin_audit_logs'
  ]
  LOOP
    EXECUTE format('DROP TRIGGER IF EXISTS trg_%I_updated_at ON public.%I;', t, t);
    EXECUTE format('CREATE TRIGGER trg_%I_updated_at BEFORE UPDATE ON public.%I FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();', t, t);
  END LOOP;
END;
$$;

-- Enable Row Level Security on ALL 10 tables
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.news_analyses ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.news_sources ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.evidence_records ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.saved_reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.analysis_feedback ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.regional_reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.admin_audit_logs ENABLE ROW LEVEL SECURITY;

-- Policies: profiles
DROP POLICY IF EXISTS "profiles_select_own_or_admin" ON public.profiles;
CREATE POLICY "profiles_select_own_or_admin" ON public.profiles
  FOR SELECT TO authenticated
  USING (id = auth.uid() OR public.is_server_admin());

DROP POLICY IF EXISTS "profiles_insert_own" ON public.profiles;
CREATE POLICY "profiles_insert_own" ON public.profiles
  FOR INSERT TO authenticated
  WITH CHECK (id = auth.uid());

DROP POLICY IF EXISTS "profiles_update_own_or_admin" ON public.profiles;
CREATE POLICY "profiles_update_own_or_admin" ON public.profiles
  FOR UPDATE TO authenticated
  USING (id = auth.uid() OR public.is_server_admin())
  WITH CHECK (id = auth.uid() OR public.is_server_admin());

-- Policies: user_roles (Read own or admin; ONLY server admins can mutate roles)
DROP POLICY IF EXISTS "user_roles_select_own_or_admin" ON public.user_roles;
CREATE POLICY "user_roles_select_own_or_admin" ON public.user_roles
  FOR SELECT TO authenticated
  USING (user_id = auth.uid() OR public.is_server_admin());

DROP POLICY IF EXISTS "user_roles_admin_manage" ON public.user_roles;
CREATE POLICY "user_roles_admin_manage" ON public.user_roles
  FOR ALL TO authenticated
  USING (public.is_server_admin())
  WITH CHECK (public.is_server_admin());

-- Policies: news_analyses
DROP POLICY IF EXISTS "news_analyses_select_own_or_admin" ON public.news_analyses;
CREATE POLICY "news_analyses_select_own_or_admin" ON public.news_analyses
  FOR SELECT TO authenticated
  USING (user_id = auth.uid() OR public.is_server_admin());

DROP POLICY IF EXISTS "news_analyses_insert_own" ON public.news_analyses;
CREATE POLICY "news_analyses_insert_own" ON public.news_analyses
  FOR INSERT TO authenticated
  WITH CHECK (user_id = auth.uid() AND moderation_status = 'ACTIVE');

DROP POLICY IF EXISTS "news_analyses_update_own_or_admin" ON public.news_analyses;
CREATE POLICY "news_analyses_update_own_or_admin" ON public.news_analyses
  FOR UPDATE TO authenticated
  USING (user_id = auth.uid() OR public.is_server_admin())
  WITH CHECK (
    (user_id = auth.uid() AND moderation_status = (SELECT n.moderation_status FROM public.news_analyses n WHERE n.id = id))
    OR public.is_server_admin()
  );

DROP POLICY IF EXISTS "news_analyses_delete_own_or_admin" ON public.news_analyses;
CREATE POLICY "news_analyses_delete_own_or_admin" ON public.news_analyses
  FOR DELETE TO authenticated
  USING (user_id = auth.uid() OR public.is_server_admin());

-- Policies: news_sources
DROP POLICY IF EXISTS "news_sources_owner_or_admin" ON public.news_sources;
CREATE POLICY "news_sources_owner_or_admin" ON public.news_sources
  FOR ALL TO authenticated
  USING (user_id = auth.uid() OR public.is_server_admin())
  WITH CHECK (user_id = auth.uid() OR public.is_server_admin());

-- Policies: evidence_records
DROP POLICY IF EXISTS "evidence_records_owner_or_admin" ON public.evidence_records;
CREATE POLICY "evidence_records_owner_or_admin" ON public.evidence_records
  FOR ALL TO authenticated
  USING (user_id = auth.uid() OR public.is_server_admin())
  WITH CHECK (user_id = auth.uid() OR public.is_server_admin());

-- Policies: saved_reports
DROP POLICY IF EXISTS "saved_reports_owner_all" ON public.saved_reports;
CREATE POLICY "saved_reports_owner_all" ON public.saved_reports
  FOR ALL TO authenticated
  USING (user_id = auth.uid())
  WITH CHECK (user_id = auth.uid());

-- Policies: analysis_feedback
DROP POLICY IF EXISTS "analysis_feedback_select_own_or_admin" ON public.analysis_feedback;
CREATE POLICY "analysis_feedback_select_own_or_admin" ON public.analysis_feedback
  FOR SELECT TO authenticated
  USING (user_id = auth.uid() OR public.is_server_admin());

DROP POLICY IF EXISTS "analysis_feedback_insert_own" ON public.analysis_feedback;
CREATE POLICY "analysis_feedback_insert_own" ON public.analysis_feedback
  FOR INSERT TO authenticated
  WITH CHECK (user_id = auth.uid() AND status = 'OPEN');

DROP POLICY IF EXISTS "analysis_feedback_update_admin" ON public.analysis_feedback;
CREATE POLICY "analysis_feedback_update_admin" ON public.analysis_feedback
  FOR UPDATE TO authenticated
  USING (public.is_server_admin())
  WITH CHECK (public.is_server_admin());

-- Policies: regional_reports (Published reports readable by authenticated users for telemetry map)
DROP POLICY IF EXISTS "regional_reports_select_published_or_own" ON public.regional_reports;
CREATE POLICY "regional_reports_select_published_or_own" ON public.regional_reports
  FOR SELECT TO authenticated
  USING (published = TRUE OR user_id = auth.uid() OR public.is_server_admin());

DROP POLICY IF EXISTS "regional_reports_insert_own" ON public.regional_reports;
CREATE POLICY "regional_reports_insert_own" ON public.regional_reports
  FOR INSERT TO authenticated
  WITH CHECK (user_id = auth.uid());

DROP POLICY IF EXISTS "regional_reports_update_own_or_admin" ON public.regional_reports;
CREATE POLICY "regional_reports_update_own_or_admin" ON public.regional_reports
  FOR UPDATE TO authenticated
  USING (user_id = auth.uid() OR public.is_server_admin())
  WITH CHECK (user_id = auth.uid() OR public.is_server_admin());

DROP POLICY IF EXISTS "regional_reports_delete_own_or_admin" ON public.regional_reports;
CREATE POLICY "regional_reports_delete_own_or_admin" ON public.regional_reports
  FOR DELETE TO authenticated
  USING (user_id = auth.uid() OR public.is_server_admin());

-- Policies: user_settings
DROP POLICY IF EXISTS "user_settings_owner_all" ON public.user_settings;
CREATE POLICY "user_settings_owner_all" ON public.user_settings
  FOR ALL TO authenticated
  USING (user_id = auth.uid())
  WITH CHECK (user_id = auth.uid());

-- Policies: admin_audit_logs (Admins can read & append; immutable)
DROP POLICY IF EXISTS "admin_audit_logs_admin_select" ON public.admin_audit_logs;
CREATE POLICY "admin_audit_logs_admin_select" ON public.admin_audit_logs
  FOR SELECT TO authenticated
  USING (public.is_server_admin());

DROP POLICY IF EXISTS "admin_audit_logs_admin_insert" ON public.admin_audit_logs;
CREATE POLICY "admin_audit_logs_admin_insert" ON public.admin_audit_logs
  FOR INSERT TO authenticated
  WITH CHECK (public.is_server_admin() AND admin_user_id = auth.uid());

-- Storage Bucket for Secure News Image Uploads (private per-user folder: {uid}/*)
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES (
  'news-uploads',
  'news-uploads',
  FALSE,
  5242880,
  ARRAY['image/jpeg', 'image/png', 'image/webp']
)
ON CONFLICT (id) DO NOTHING;

DROP POLICY IF EXISTS "news_uploads_owner_insert" ON storage.objects;
CREATE POLICY "news_uploads_owner_insert" ON storage.objects
  FOR INSERT TO authenticated
  WITH CHECK (
    bucket_id = 'news-uploads'
    AND (storage.foldername(name))[1] = auth.uid()::text
  );

DROP POLICY IF EXISTS "news_uploads_owner_select" ON storage.objects;
CREATE POLICY "news_uploads_owner_select" ON storage.objects
  FOR SELECT TO authenticated
  USING (
    bucket_id = 'news-uploads'
    AND ((storage.foldername(name))[1] = auth.uid()::text OR public.is_server_admin())
  );

DROP POLICY IF EXISTS "news_uploads_owner_delete" ON storage.objects;
CREATE POLICY "news_uploads_owner_delete" ON storage.objects
  FOR DELETE TO authenticated
  USING (
    bucket_id = 'news-uploads'
    AND ((storage.foldername(name))[1] = auth.uid()::text OR public.is_server_admin())
  );

-- Explicit Data API Grants
GRANT USAGE ON SCHEMA public TO authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON
  public.profiles,
  public.user_roles,
  public.news_analyses,
  public.news_sources,
  public.evidence_records,
  public.saved_reports,
  public.analysis_feedback,
  public.regional_reports,
  public.user_settings,
  public.admin_audit_logs
TO authenticated;
GRANT EXECUTE ON FUNCTION public.is_server_admin() TO authenticated;
GRANT EXECUTE ON FUNCTION public.delete_my_account_data() TO authenticated;
