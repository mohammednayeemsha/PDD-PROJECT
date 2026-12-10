-- Fake News Detector — Clearly Labeled Demonstration Seed Data
-- Run ONLY in development/staging environments after creating at least one user in auth.users.
-- Never inserts fabricated verification claims as official fact-checks.

DO $$
DECLARE
  demo_uid UUID;
  demo_analysis_id UUID;
BEGIN
  SELECT id INTO demo_uid FROM public.profiles ORDER BY created_at ASC LIMIT 1;
  IF demo_uid IS NULL THEN
    RAISE NOTICE 'No user profiles found yet. Sign up once via Supabase Auth before running seed.sql.';
    RETURN;
  END IF;

  INSERT INTO public.news_analyses (
    user_id, input_type, title, content_snippet, region, category,
    credibility_score, confidence_level, ml_signal_score, ml_signal_label,
    evidence_summary, reasoning, uncertainty_explanation,
    extracted_claims, suspicious_phrases, missing_context, shared_to_map
  )
  VALUES (
    demo_uid,
    'TEXT',
    '[DEMO] Regional Transit Ridership Report Overview',
    '[DEMONSTRATION RECORD] Local transit authorities published quarterly commuter ridership figures showing a gradual return to pre-2020 weekday levels.',
    'North America',
    'UNVERIFIED',
    62,
    'LOW',
    74,
    'Measured Reporting Pattern (Demo)',
    'Demonstration seed record for testing dashboard charts, history search, and evidence rendering.',
    'Tone uses neutral institutional phrasing; however, no primary transit agency URL is attached to this demo record.',
    'This is a clearly labeled demonstration seed record and not a certified fact-check.',
    '["[DEMO] Quarterly commuter ridership approached pre-2020 levels"]'::jsonb,
    '[]'::jsonb,
    '["[DEMO] Primary agency report URL and exact dates not attached"]'::jsonb,
    TRUE
  )
  RETURNING id INTO demo_analysis_id;

  INSERT INTO public.regional_reports (
    user_id, analysis_id, region, category, credibility_score, headline, published
  )
  VALUES (
    demo_uid,
    demo_analysis_id,
    'North America',
    'UNVERIFIED',
    62,
    '[DEMO] Regional Transit Ridership Claim (Demonstration Record)',
    TRUE
  );
END;
$$;
