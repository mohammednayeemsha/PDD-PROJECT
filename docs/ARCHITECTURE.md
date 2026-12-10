# System Architecture — Fake News Detector

## Overview

**Fake News Detector** is a unified cross-platform misinformation verification platform consisting of:

1. **Native Android App (`/app`)** — Kotlin, Jetpack Compose, Material 3, MVVM (`StateFlow`), OkHttp Supabase REST/Storage/Edge Function client, Jetpack Credential Manager (Google Sign-In), and DataStore session persistence.
2. **Responsive Web App (`/web`)** — React 19, TypeScript, Vite, Tailwind CSS, and `@supabase/supabase-js`.
3. **Unified Supabase Backend (`/supabase`)** — Supabase Auth (Email/Password + Google OAuth + Recovery), PostgreSQL with strict Row Level Security (RLS), Private Storage (`news-uploads`), and Deno Edge Functions (`analyze-news`, `ai-assistant`, `health-check`).
4. **Modular Python ML Pipeline (`/ml`)** — Transparent TF-IDF + Logistic Regression baseline (`pipeline.py`, `train.py`, `evaluate.py`, `predict.py`, `api.py`) optionally callable by `analyze-news`.

## System Flow Diagram

```mermaid
flowchart LR
    A[Android App\nKotlin + Compose] -->|HTTPS + JWT| S[Supabase Auth\nEmail + Google OAuth]
    W[Web App\nReact + Vite] -->|HTTPS + JWT| S

    A -->|RLS Queries + RPC| DB[(Supabase PostgreSQL\n10 Tables + RLS)]
    W -->|RLS Queries + RPC| DB

    A -->|Private Uploads| ST[Supabase Storage\nnews-uploads]
    W -->|Private Uploads| ST

    A -->|Authenticated Invoke| EF[Supabase Edge Functions\nanalyze-news / ai-assistant / health-check]
    W -->|Authenticated Invoke| EF

    EF -->|Server-Side Secret\nGEMINI_API_KEY| G[Google Gemini API]
    EF -->|Optional ML_API_URL| ML[Python ML API\nFastAPI + scikit-learn]
    EF -->|Service Persist| DB
```

## Security & Privacy Architecture

- **Zero Client-Side AI Secrets:** `GEMINI_API_KEY` and `SUPABASE_SERVICE_ROLE_KEY` exist exclusively in Supabase Edge Function secrets. Neither Android `BuildConfig` nor Vite bundles contain private secrets.
- **Row Level Security (RLS):** Every table enables RLS (`auth.uid() = user_id` or `public.is_server_admin()`).
- **Server-Side Admin Verification:** Admin authorization is checked exclusively via `public.user_roles` and enforced inside PostgreSQL RLS policies.
- **SSRF Protection:** Both clients and the `analyze-news` Edge Function block loopback, private IPv4/IPv6 ranges, `.local`/`.internal` hosts, and non-HTTP(S) schemes before fetching URLs.
- **Zero-GPS Privacy:** Regional detection map telemetry collects broad, user-selected geographic regions only.
- **Data Deletion Control:** Authenticated users can invoke `public.delete_my_account_data()` from Android or Web to erase all stored records.
