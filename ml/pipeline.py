"""
Fake News Detector — Core NLP & Machine Learning Pipeline Module.

Provides deterministic text cleaning, stopword filtering, dataset schema validation,
TF-IDF + Logistic Regression model construction, and versioned model path helpers.

IMPORTANT:
- Training requires a properly licensed labeled CSV dataset with columns `text` and `label`
  (0 = reliable/verified reporting, 1 = misinformation/unreliable reporting).
- Statistical ML predictions indicate textual patterns only and NEVER constitute factual proof.
"""

from __future__ import annotations

import csv
import re
from datetime import datetime, timezone
from pathlib import Path
from typing import Any, List, Tuple

MODELS_DIR = Path(__file__).parent / "models"
DEFAULT_MODEL_PATH = MODELS_DIR / "news_classifier_latest.joblib"
DEFAULT_METADATA_PATH = MODELS_DIR / "latest_metadata.json"

BASIC_STOPWORDS = frozenset(
    {
        "a", "about", "above", "after", "again", "against", "all", "am", "an", "and",
        "any", "are", "as", "at", "be", "because", "been", "before", "being", "below",
        "between", "both", "but", "by", "can", "could", "did", "do", "does", "doing",
        "down", "during", "each", "few", "for", "from", "further", "had", "has", "have",
        "having", "he", "her", "here", "hers", "herself", "him", "himself", "his", "how",
        "i", "if", "in", "into", "is", "it", "its", "itself", "just", "me", "more",
        "most", "my", "myself", "no", "nor", "not", "now", "of", "off", "on", "once",
        "only", "or", "other", "our", "ours", "ourselves", "out", "over", "own", "same",
        "she", "should", "so", "some", "such", "than", "that", "the", "their", "theirs",
        "them", "themselves", "then", "there", "these", "they", "this", "those", "through",
        "to", "too", "under", "until", "up", "very", "was", "we", "were", "what", "when",
        "where", "which", "while", "who", "whom", "why", "will", "with", "would", "you",
        "your", "yours", "yourself", "yourselves",
    }
)


def tokenize(text: str) -> List[str]:
    """Lowercase, strip URLs and punctuation, and remove stopwords."""
    cleaned = re.sub(r"https?://\S+|www\.\S+", " ", (text or "").lower())
    cleaned = re.sub(r"[^a-z0-9\s]", " ", cleaned)
    return [tok for tok in cleaned.split() if len(tok) > 1 and tok not in BASIC_STOPWORDS]


def preprocess_text(text: str) -> str:
    """Return normalized space-delimited tokens for TF-IDF vectorization."""
    return " ".join(tokenize(text))


def load_dataset(csv_path: Path, min_rows: int = 20) -> Tuple[List[str], List[int]]:
    """Load and validate a licensed labeled CSV dataset (`text`, `label` in {0, 1})."""
    if not csv_path.exists():
        raise FileNotFoundError(
            f"Dataset file not found at '{csv_path}'. Supply a licensed CSV dataset with 'text' and 'label' columns."
        )
    texts: List[str] = []
    labels: List[int] = []
    with csv_path.open("r", encoding="utf-8", newline="") as handle:
        reader = csv.DictReader(handle)
        if not reader.fieldnames or "text" not in reader.fieldnames or "label" not in reader.fieldnames:
            raise ValueError("CSV dataset must include 'text' and 'label' header columns.")
        for row in reader:
            raw_text = (row.get("text") or "").strip()
            raw_label = (row.get("label") or "").strip()
            if not raw_text or raw_label not in {"0", "1"}:
                continue
            processed = preprocess_text(raw_text)
            if not processed:
                continue
            texts.append(processed)
            labels.append(int(raw_label))

    if len(texts) < min_rows or len(set(labels)) < 2:
        raise ValueError(
            f"Dataset must contain at least {min_rows} valid labeled rows spanning both classes (0 and 1)."
        )
    return texts, labels


def build_sklearn_pipeline() -> Any:
    """Construct the baseline TF-IDF + Logistic Regression scikit-learn pipeline."""
    from sklearn.feature_extraction.text import TfidfVectorizer
    from sklearn.linear_model import LogisticRegression
    from sklearn.pipeline import Pipeline

    return Pipeline(
        steps=[
            (
                "tfidf",
                TfidfVectorizer(
                    ngram_range=(1, 2),
                    max_features=25000,
                    sublinear_tf=True,
                ),
            ),
            (
                "classifier",
                LogisticRegression(
                    max_iter=1000,
                    class_weight="balanced",
                    random_state=42,
                ),
            ),
        ]
    )


def utc_timestamp_iso() -> str:
    return datetime.now(timezone.utc).isoformat()
