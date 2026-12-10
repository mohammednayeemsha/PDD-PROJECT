"""
Predict textual risk signals using a trained Fake News Detector ML model.

Honestly reports `trained: False` when no trained model artifact exists.
"""

from __future__ import annotations

import argparse
import json
from pathlib import Path
from typing import Any, Dict

from pipeline import DEFAULT_MODEL_PATH, preprocess_text


def predict_text(text: str, model_path: Path = DEFAULT_MODEL_PATH) -> Dict[str, Any]:
    cleaned = preprocess_text(text)
    if not cleaned:
        return {
            "trained": model_path.exists(),
            "status": "INVALID_INPUT",
            "message": "Input text did not contain analyzable tokens after preprocessing.",
            "prediction": None,
            "probability_misinformation": None,
        }

    if not model_path.exists():
        return {
            "trained": False,
            "status": "MODEL_NOT_TRAINED",
            "message": (
                "No trained model artifact found in ml/models/. "
                "Run `python ml/train.py --dataset <licensed_dataset.csv>` to train the baseline model."
            ),
            "prediction": None,
            "probability_misinformation": None,
            "disclaimer": "Model is currently untrained; no fabricated score was generated.",
        }

    import joblib

    pipeline = joblib.load(model_path)
    probs = pipeline.predict_proba([cleaned])[0]
    misinfo_prob = float(probs[1])
    pred_label = "HIGH_RISK_PATTERN" if misinfo_prob >= 0.5 else "LOW_RISK_PATTERN"
    return {
        "trained": True,
        "status": "OK",
        "prediction": pred_label,
        "probability_misinformation": round(misinfo_prob, 4),
        "credibility_signal_score": round((1.0 - misinfo_prob) * 100),
        "disclaimer": "Model signal reflects statistical text patterns only and is not factual proof.",
    }


def main() -> None:
    parser = argparse.ArgumentParser(description="Run inference with a trained Fake News Detector model.")
    parser.add_argument("--text", type=str, required=True, help="News headline or article text")
    parser.add_argument("--model", type=Path, default=DEFAULT_MODEL_PATH)
    args = parser.parse_args()

    print(json.dumps(predict_text(args.text, args.model), indent=2))


if __name__ == "__main__":
    main()
