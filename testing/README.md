# Enterprise QA automation

The Actions workflow mirrors the requested diagram: Selenium Web Tests, Appium Mobile Tests, optional Load Tests, and DAST Security Tests run in parallel; Bundle Reports collects evidence and generates four Excel workbooks. The production Pages deployment remains owned by the existing web workflow.

Set repository variable QA_PAGES_URL to the exact live GitHub Pages URL. Set QA_STAGING_HEALTH_URL to an approved HTTPS staging health endpoint before manually enabling load testing. Never use a production endpoint for the 100-VU load test without explicit approval.

Current executable coverage is a smoke-test subset; the 261-case catalogue is planned coverage, not 261 executed automated tests. Excel statuses remain NOT RUN unless actual test results are captured. Add stable Compose test tags, web data-testid attributes, and test fixtures before expanding coverage.

Authentication review: README/docs describe Supabase Auth, RLS, and Google OAuth, but current web service code initializes a localStorage workspace labelled Direct Workspace - No Login Required; Android SupabaseRepository also documents direct access with anon key plus x-device-id and local profile/history. Therefore the checked-in client code is not evidence of authenticated per-user sessions. The anon key is public; never expose SUPABASE_SERVICE_ROLE_KEY or GEMINI_API_KEY in client builds. Gemini belongs in Edge Function secrets. A device ID is not authentication.
