# Migration Plan & Completion Record: Firebase → Supabase

## Summary
The Fake News Detector platform has been fully migrated from Firebase (Auth, Firestore, Firebase AI Logic) to a unified **Supabase** backend serving both the native Android app and the responsive React web application.

## Completed Migration Steps

1. **Supabase Schema & Security (`002_complete_platform_schema.sql`)**
   - Migrated all collections (`users`, `admins`, `news_analyses`, `regional_reports`, `user_feedback`) into a normalized 10-table PostgreSQL schema (`profiles`, `user_roles`, `news_analyses`, `news_sources`, `evidence_records`, `saved_reports`, `analysis_feedback`, `regional_reports`, `user_settings`, `admin_audit_logs`).
   - Enforced strict Row Level Security (RLS), private `news-uploads` storage bucket policies, server-side `is_server_admin()`, and user-initiated `delete_my_account_data()` RPC.

2. **Server-Side AI & Verification Edge Functions**
   - Moved all Gemini API calls out of client apps into authenticated Deno Edge Functions (`analyze-news`, `ai-assistant`, `health-check`) using server-side `GEMINI_API_KEY`, SSRF URL validation, HTML extraction, rate limiting, and optional ML API scoring.

3. **Android Native App Migration (`/app`)**
   - Replaced Firebase Auth, Firestore, App Check, and Firebase AI Logic with `SupabaseConfig`, `SupabaseSessionStore` (DataStore), `SupabaseAuthClient` (Email, Registration, Google ID Token via Credential Manager, Password Recovery), and `SupabaseRepository` (OkHttp PostgREST, Storage, Edge Functions, RPC).
   - Added Screen #13 (`EvidenceAndSourcesScreen`), Report Sharing (`ACTION_SEND`), Privacy Policy/Terms dialog, and Data Deletion confirmation flow.
   - Removed all Firebase Gradle plugins, dependencies, `google-services.json`, `firestore.rules`, and legacy Firebase Kotlin classes.

4. **Responsive Web App Migration (`/web`)**
   - Replaced `firebase` with `@supabase/supabase-js`.
   - Upgraded Auth Portal into a full landing page with Email Sign-In, Registration, Google OAuth, and Password Recovery.
   - Added Evidence & Sources viewer, Privacy Policy/Terms modal, Data Deletion control, Admin Audit Logs, Backend Health Check, SEO metadata, and automated Node tests.

5. **Verification & CI**
   - Verified zero active Firebase references remain in `app/src/` and `web/src/`.
   - Replaced legacy CI with dedicated `android.yml`, `web.yml`, and `backend-check.yml` GitHub Actions workflows.
