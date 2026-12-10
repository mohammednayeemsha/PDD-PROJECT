# Fake News Detector — Machine Learning Pipeline (`/ml`)

This module implements a transparent, reproducible **TF-IDF + Logistic Regression** NLP baseline to complement evidence-based AI claim verification.

## Design Safeguards
- **Never fabricates metrics or pre-trained scores:** If no trained `.joblib` artifact exists in `ml/models/`, `predict.py` and `/predict` explicitly report `MODEL_NOT_TRAINED` (HTTP 503).
- **Stylistic signal only:** Predictions quantify textual/stylistic risk patterns and must always be presented separately from verified factual evidence.

## Files
- `pipeline.py` — Text preprocessing, stopword filtering, CSV schema validation, and scikit-learn pipeline factory.
- `train.py` — Stratified train/test split, training, real metric computation, and versioned artifact serialization into `ml/models/`.
- `evaluate.py` — Held-out evaluation script reporting accuracy, precision, recall, F1-score, and confusion matrix.
- `predict.py` — CLI and library prediction wrapper.
- `api.py` — FastAPI server (`/health`, `/predict`) that can optionally be connected to the Supabase `analyze-news` Edge Function via `ML_API_URL`.
- `tests/test_pipeline.py` — Automated unit tests runnable with `python3 -m unittest discover -s ml/tests -v`.

## Quick Start
```bash
python3 -m venv ml/.venv
source ml/.venv/bin/activate
pip install -r ml/requirements.txt

# 1. Train using your licensed labeled CSV (columns: text,label where 0=reliable, 1=misinformation)
python3 ml/train.py --dataset path/to/licensed_news.csv --version v1.0.0

# 2. Evaluate on a held-out split
python3 ml/evaluate.py --dataset path/to/eval.csv

# 3. Run single prediction
python3 ml/predict.py --text "Regional transit authority published 2026 ridership statistics."

# 4. Serve FastAPI endpoint (optional)
uvicorn api:app --app-dir ml --host 0.0.0.0 --port 8000
```
