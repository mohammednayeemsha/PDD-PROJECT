# Deployment Guide — Android, Web & Supabase

## 1. Backend Deployment (Supabase)
Follow [DATABASE_SETUP.md](./DATABASE_SETUP.md) first so your `SUPABASE_URL`, `SUPABASE_ANON_KEY`, database schema, storage bucket, and Edge Functions (`analyze-news`, `ai-assistant`, `health-check`) are live.

## 2. Android App Configuration & Build

### Local / AI Studio Build
1. In **AI Studio**, open the **Secrets** panel (or locally create `.env` from `.env.example`) and set:
   - `SUPABASE_URL=https://<your-ref>.supabase.co`
   - `SUPABASE_ANON_KEY=<your-public-anon-key>`
   - `GOOGLE_WEB_CLIENT_ID=<your-google-oauth-web-client-id>` (optional, for native Google Sign-In)
2. Run tests and assemble the debug APK:
   ```bash
   ./gradlew :app:testDebugUnitTest :app:assembleDebug
   ```
3. Output APK path:
   `app/build/outputs/apk/debug/app-debug.apk`
4. In AI Studio UI, use **Settings → Generate APK / AAB** to download an installable APK, or **Export as ZIP / Push to GitHub** to export the full repository.

## 3. Responsive Web App Configuration & Build

### Local Development & Production Build
```bash
cp web/.env.example web/.env
# Edit web/.env with VITE_SUPABASE_URL and VITE_SUPABASE_ANON_KEY
npm --prefix web ci
npm --prefix web run typecheck
npm --prefix web test
npm --prefix web run build
```
Production static files are generated in `web/dist/`.

## 4. GitHub Actions CI/CD & GitHub Pages

Three workflows are configured under `.github/workflows/`:
- `android.yml` — Runs Android unit + Robolectric UI tests and uploads `fake-news-detector-debug-apk`.
- `web.yml` — Runs TypeScript typecheck, Node tests, builds `web/dist/`, and deploys to **GitHub Pages** on push to `main`.
- `backend-check.yml` — Compiles & tests the Python ML pipeline, validates Supabase migrations/functions exist, and enforces secret hygiene.

### Required GitHub Repository Secrets
Add these under **Repository → Settings → Secrets and variables → Actions**:
- `SUPABASE_URL` & `VITE_SUPABASE_URL`
- `SUPABASE_ANON_KEY` & `VITE_SUPABASE_ANON_KEY`
- `GOOGLE_WEB_CLIENT_ID` (optional for Android Credential Manager Google Sign-In)

Enable GitHub Pages under **Repository → Settings → Pages → Source: GitHub Actions**.

## 5. Optional Python ML Microservice (`/ml`)
See [`ml/README.md`](../ml/README.md) to train the scikit-learn TF-IDF + Logistic Regression model on a licensed labeled CSV dataset and host `ml/api.py` via Uvicorn. Set `ML_API_URL` in Supabase Edge Function secrets to enrich `analyze-news` responses with trained model probabilities.
