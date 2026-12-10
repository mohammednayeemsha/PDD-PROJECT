-- Fake News Detector — PostgreSQL / Supabase RLS Verification Script
-- Run against a local or staging Supabase PostgreSQL instance via:
--   psql "$DATABASE_URL" -v ON_ERROR_STOP=1 -f supabase/tests/rls_verification.sql

BEGIN;

-- Verify all 10 required tables exist and have RLS enabled
DO $$
DECLARE
  expected_tables TEXT[] := ARRAY[
    'profiles', 'user_roles', 'news_analyses', 'news_sources',
    'evidence_records', 'saved_reports', 'analysis_feedback',
    'regional_reports', 'user_settings', 'admin_audit_logs'
  ];
  tbl TEXT;
  rls_enabled BOOLEAN;
BEGIN
  FOREACH tbl IN ARRAY expected_tables LOOP
    SELECT relrowsecurity INTO rls_enabled
    FROM pg_class c
    JOIN pg_namespace n ON n.oid = c.relnamespace
    WHERE n.nspname = 'public' AND c.relname = tbl;

    IF rls_enabled IS DISTINCT FROM TRUE THEN
      RAISE EXCEPTION 'RLS NOT ENABLED on public.%', tbl;
    END IF;
  END LOOP;
  RAISE NOTICE 'PASS: All 10 required tables exist with Row Level Security enabled.';
END;
$$;

-- Verify server-side admin function & data deletion RPC exist
DO $$
BEGIN
  IF to_regprocedure('public.is_server_admin()') IS NULL THEN
    RAISE EXCEPTION 'Missing function public.is_server_admin()';
  END IF;
  IF to_regprocedure('public.delete_my_account_data()') IS NULL THEN
    RAISE EXCEPTION 'Missing function public.delete_my_account_data()';
  END IF;
  RAISE NOTICE 'PASS: Server-side admin and user data deletion functions verified.';
END;
$$;

ROLLBACK;
