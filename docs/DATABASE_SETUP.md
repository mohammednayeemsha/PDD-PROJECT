# Supabase Database & Edge Function Setup Guide

## Prerequisites
- A Supabase project (`https://supabase.com/dashboard`)
- Supabase CLI installed locally (`npm install -g supabase` or Homebrew)
- A Google Gemini API key (stored **server-side only** in Supabase secrets)

## 1. Apply Database Migrations

Run the SQL migrations in order using the Supabase CLI or the Supabase SQL Editor:

1. `supabase/migrations/001_initial_schema.sql`
2. `supabase/migrations/002_complete_platform_schema.sql`

Or via CLI:
```bash
supabase link --project-ref <YOUR_PROJECT_REF>
supabase db push
```

### Tables Created
| Table | Purpose | RLS Policy |
| :--- | :--- | :--- |
| `profiles` | User profile metadata (`display_name`, `default_region`, `total_analyses`) | Owner read/update; Admin read |
| `user_roles` | Server-verified roles (`admin`, `moderator`) | Self read; Admin manage |
| `news_analyses` | Full verification results, claims, phrases, reasoning, ML score | Owner CRUD; Admin moderation |
| `news_sources` | Normalized supporting/contradicting/context source links | Follows parent `news_analyses` |
| `evidence_records` | Structured evidence items linked to an analysis | Follows parent `news_analyses` |
| `saved_reports` | User bookmarks referencing `news_analyses` | Owner CRUD |
| `analysis_feedback` | User accuracy/bug/feature feedback ratings & queue | Owner create/read; Admin triage |
| `regional_reports` | Broad-region anonymized map telemetry (zero GPS) | Authenticated read published; Owner/Admin manage |
| `user_settings` | Synced theme, region, ML breakdown, auto-save preferences | Owner CRUD |
| `admin_audit_logs` | Immutable admin moderation audit trail | Admin read/insert |

### Private Storage Bucket
`002_complete_platform_schema.sql` creates private bucket `news-uploads` with path-scoped policies enforcing `${auth.uid()}/...` ownership.

## 2. Configure Server-Side Secrets & Deploy Edge Functions

Never put `GEMINI_API_KEY` or `SUPABASE_SERVICE_ROLE_KEY` into Android or Web `.env` files. Set them in Supabase only:

```bash
supabase secrets set GEMINI_API_KEY="your-gemini-api-key"
# Optional: if hosting ml/api.py externally
supabase secrets set ML_API_URL="https://your-ml-service.example.com"

supabase functions deploy analyze-news
supabase functions deploy ai-assistant
supabase functions deploy health-check
```

You can also run the automated helper script:
```bash
chmod +x supabase/scripts/setup.sh
./supabase/scripts/setup.sh
```

## 3. Configure Authentication Providers (Required for Android & Web Sign-In)

In Supabase Dashboard → **Authentication → URL Configuration**:
1. Add these exact URLs under **Redirect URLs**:
   - `fakenewsdetector://auth-callback` *(required for Android Google OAuth & email confirmation deep links)*
   - `http://localhost:5173` *(local web development)*
   - Your GitHub Pages URL (e.g., `https://<username>.github.io/<repo>/`)

In Supabase Dashboard → **Authentication → Providers → Email**:
- **For instant sign-up without email confirmation:** Toggle **Confirm email** OFF and save. Users will sign in immediately after creating an account.
- **If keeping Confirm email ON:** Confirmation emails redirect straight back into the Android app via `fakenewsdetector://auth-callback`, or users can enter the 6-digit OTP code (`{{ .Token }}`) on the in-app **Confirm Your Email** screen.
- **If creating users manually** in **Authentication → Users → Add User**: Always check **"Auto Confirm User"**, otherwise Supabase blocks password sign-in with `"Email not confirmed"`.

In Supabase Dashboard → **Authentication → Providers → Google**:
1. Enable **Google** provider and paste your Google Cloud Web OAuth Client ID and Client Secret.
2. Add `https://<YOUR_PROJECT_REF>.supabase.co/auth/v1/callback` as an Authorized Redirect URI in Google Cloud Console.
3. Android automatically uses **Supabase PKCE Browser OAuth** if native Credential Manager reports `[28444] Developer console is not set up correctly` or when `GOOGLE_WEB_CLIENT_ID` is omitted — no Android SHA-1 setup required.

## 4. Grant Initial Admin Access (Server-Side Only)

After your admin user signs in once, grant admin privileges via SQL Editor:
```sql
INSERT INTO public.user_roles (user_id, role)
SELECT id, 'admin' FROM auth.users WHERE email = 'your-admin@example.com'
ON CONFLICT (user_id, role) DO NOTHING;
```

## 5. Verify RLS Policies

Run `supabase/tests/rls_verification.sql` against your linked PostgreSQL instance via `psql` or the SQL Editor to confirm cross-user isolation, non-admin write blocks, and `delete_my_account_data()`.
