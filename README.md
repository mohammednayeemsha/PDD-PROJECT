# Fake News Detector — AI-Powered Misinformation Verification Platform

An evidence-based misinformation verification platform combining a **native Android app** (Kotlin + Jetpack Compose + Material 3), a **responsive web app** (React + TypeScript + Vite + Tailwind CSS), a **unified Supabase backend** (Auth, PostgreSQL + RLS, Storage, Edge Functions), **server-side Gemini AI**, and a **modular Python scikit-learn ML pipeline**.

## Repository Structure

```text
.
├── app/                     # Native Android app (Kotlin, Jetpack Compose, MVVM, Supabase client)
├── web/                     # Responsive React + Vite + Tailwind web app (@supabase/supabase-js)
├── supabase/
│   ├── migrations/          # 001_initial_schema.sql & 002_complete_platform_schema.sql (10 tables + RLS)
│   ├── functions/           # analyze-news, ai-assistant, health-check, _shared/security.ts
│   ├── scripts/setup.sh     # Repeatable Supabase CLI setup & deploy script
│   ├── tests/               # rls_verification.sql
│   ├── config.toml
│   └── seed.sql             # Clearly labeled [DEMO] seed record
├── ml/                      # Modular Python TF-IDF + Logistic Regression pipeline & FastAPI service
│   ├── pipeline.py
│   ├── train.py
│   ├── evaluate.py
│   ├── predict.py
│   ├── api.py
│   ├── models/
│   └── tests/test_pipeline.py
├── docs/
│   ├── ARCHITECTURE.md
│   ├── DATABASE_SETUP.md
│   ├── DEPLOYMENT_GUIDE.md
│   └── MIGRATION_PLAN.md
└── .github/workflows/       # android.yml, web.yml (GitHub Pages), backend-check.yml
```

## Core Capabilities

- **Multi-Modal Verification:** Analyze pasted news text, SSRF-protected public article URLs, and uploaded news screenshots/images.
- **Evidence-First Verdicts:** Categorizes reports into `VERIFIED`, `LIKELY_TRUE`, `MISLEADING`, `LIKELY_FALSE`, or `UNVERIFIED` with a 0–100 credibility gauge, confidence level, extracted claims, suspicious language highlights, missing context, uncertainty disclosures, and normalized source/evidence records.
- **Editorial Safeguards:** Never fabricates citations; strictly separates statistical linguistic ML signals from verified factual evidence.
- **Unified Auth & Security:** Email/Password sign-in, account registration, Google OAuth, password recovery, per-user PostgreSQL Row Level Security, private `news-uploads` storage, server-side admin role enforcement (`user_roles`), and one-click personal data deletion (`delete_my_account_data()`).
- **Privacy-First Detection Map:** Plots regional misinformation trends using broad, user-selected geographic regions only — zero GPS tracking.

## Documentation

- [System Architecture](./docs/ARCHITECTURE.md)
- [Supabase Database & Edge Functions Setup](./docs/DATABASE_SETUP.md)
- [Deployment Guide (Android, Web, CI/CD)](./docs/DEPLOYMENT_GUIDE.md)
- [Firebase to Supabase Migration Record](./docs/MIGRATION_PLAN.md)
- [Python ML Pipeline Guide](./ml/README.md)

## Quick Verification Commands

```bash
# Android unit + Robolectric UI tests and Debug APK build
./gradlew :app:testDebugUnitTest :app:assembleDebug

# Web typecheck, tests, and production bundle
npm --prefix web ci && npm --prefix web run typecheck && npm --prefix web test && npm --prefix web run build

# Python ML syntax check and unit tests
python3 -m py_compile ml/pipeline.py ml/train.py ml/evaluate.py ml/predict.py ml/api.py
python3 -m unittest discover -s ml/tests -v
```
