# Enterprise QA automation

The Enterprise QA workflow runs four suites in parallel: Selenium Web, Appium Android, Load, and DAST Security. The Bundle Reports job collects available evidence and generates four Excel workbooks plus a one-click ZIP in the `fake-news-detector-qa-reports` workflow artifact.

Every push and pull request runs a low-impact k6 availability smoke check (1 virtual user for 10 seconds) against the configured Pages URL or the repository's GitHub Pages URL. To run the full 100-virtual-user, one-minute baseline, manually dispatch the workflow with `run_load_test=true` and configure `QA_STAGING_HEALTH_URL` as an approved HTTPS staging health endpoint first. The workflow will not send a 100-VU test to production by default.

Set repository variable `QA_PAGES_URL` to the exact live GitHub Pages URL when it differs from the default. Set `QA_STAGING_HEALTH_URL` only to an approved HTTPS staging health endpoint before requesting the full load test.

Current executable coverage is a smoke-test subset; the 261-case catalogue is planned coverage, not 261 executed automated tests. Excel statuses remain NOT RUN unless actual test results are captured. Add stable Compose test tags, web data-testid attributes, and test fixtures before expanding coverage.

Authentication review: README/docs describe Supabase Auth, RLS, and Google OAuth, but current web service code initializes a localStorage workspace labelled Direct Workspace - No Login Required; Android SupabaseRepository also documents direct access with anon key plus x-device-id and local profile/history. Therefore the checked-in client code is not evidence of authenticated per-user sessions. The anon key is public; never expose SUPABASE_SERVICE_ROLE_KEY or GEMINI_API_KEY in client builds. Gemini belongs in Edge Function secrets. A device ID is not authentication.
