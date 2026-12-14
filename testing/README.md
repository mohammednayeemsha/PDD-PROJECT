# Enterprise QA automation

The Enterprise QA workflow runs four executable suites in parallel: Selenium Web, Appium Android, k6 Load, and Security. A fifth job, Bundle Reports, downloads the evidence, generates four Excel workbooks, creates a one-click ZIP, and publishes a direct artifact link in that job's own summary.

## Test coverage and report statuses

The catalogue contains only the automated checks actually executed by the workflow: 8 Android UI checks, 17 Selenium checks, 3 security checks, and 5 k6 smoke/performance checks. The Excel reports contain an Overview tab and a Tests tab. PASS/FAIL is derived from test evidence and measured thresholds; missing evidence is NOT RUN and is never silently marked PASS.

## Downloading the report bundle

Open the successful Enterprise QA CI/CD Pipeline run, select the Bundle Reports job, and use the Download Excel bundle link in that job's summary. The same artifact is also listed under the run's Artifacts section as fake-news-detector-qa-reports. It contains the four workbooks, HTML index, raw evidence, and Test-Results-Full.zip.

## Load profile

Every push and pull request runs a low-impact k6 availability smoke test (1 virtual user for 10 seconds) against QA_PAGES_URL or the repository's default GitHub Pages URL. A manually dispatched run can execute the 100-VU, one-minute baseline only when QA_STAGING_HEALTH_URL is configured as an approved HTTPS staging endpoint. The default workflow never sends the full load profile to production.

## Repository configuration and credential boundaries

Set QA_PAGES_URL to the exact live GitHub Pages URL when it differs from the default. Set QA_STAGING_HEALTH_URL only to an approved HTTPS staging endpoint before requesting the full load test.

The README/docs describe Supabase Auth, RLS, and Google OAuth, but the checked-in web service uses localStorage Direct Workspace (No Login Required); Android SupabaseRepository also documents direct access using the anon key plus a device ID and local profile/history. A device ID is not authentication. Never expose SUPABASE_SERVICE_ROLE_KEY or GEMINI_API_KEY in client builds; Gemini belongs in Edge Function secrets.
