#!/usr/bin/env bash
set -euo pipefail

# Repeatable Supabase Backend Setup Script
# Usage:
#   export SUPABASE_PROJECT_REF=<your-project-ref>
#   export GEMINI_API_KEY=<your-gemini-key>
#   ./supabase/scripts/setup.sh

if ! command -v supabase >/dev/null 2>&1; then
  echo "ERROR: Supabase CLI is not installed. Install via: npm install -g supabase"
  exit 1
fi

: "${SUPABASE_PROJECT_REF:?Set SUPABASE_PROJECT_REF before running setup.sh}"

echo "==> Linking Supabase project: ${SUPABASE_PROJECT_REF}"
supabase link --project-ref "${SUPABASE_PROJECT_REF}"

echo "==> Applying SQL migrations (non-destructive)"
supabase db push

if [ -n "${GEMINI_API_KEY:-}" ]; then
  echo "==> Setting GEMINI_API_KEY secret for Edge Functions"
  supabase secrets set "GEMINI_API_KEY=${GEMINI_API_KEY}"
else
  echo "WARN: GEMINI_API_KEY not set in shell. Set later with: supabase secrets set GEMINI_API_KEY=..."
fi

if [ -n "${ML_API_URL:-}" ]; then
  supabase secrets set "ML_API_URL=${ML_API_URL}"
fi

echo "==> Deploying Edge Functions (direct dashboard mode, --no-verify-jwt)"
supabase functions deploy analyze-news --no-verify-jwt
supabase functions deploy ai-assistant --no-verify-jwt
supabase functions deploy health-check --no-verify-jwt

echo "==> Verifying health-check endpoint"
curl -sf "https://${SUPABASE_PROJECT_REF}.supabase.co/functions/v1/health-check" && echo ""
echo "==> Supabase backend setup complete."
