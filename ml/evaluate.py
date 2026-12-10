"""
Evaluate a trained Fake News Detector model on a held-out labeled CSV dataset.

Usage:
    python ml/evaluate.py --dataset path/to/eval.csv --model ml/models/news_classifier_latest.joblib
"""

from __future__ import annotations

import argparse
import json
from pathlib import Path
from typing import Any, Dict

from pipeline import DEFAULT_MODEL_PATH, load_dataset


def evaluate_model(dataset_path: Path, model_path: Path = DEFAULT_MODEL_PATH) -> Dict[str, Any]:
    if not model_path.exists():
        raise FileNotFoundError(
            f"No trained model artifact found at '{model_path}'. Run ml/train.py first."
        )

    import joblib
    from sklearn.metrics import (
        accuracy_score,
        confusion_matrix,
        f1_score,
        precision_score,
        recall_score,
    )

    texts, labels = load_dataset(dataset_path, min_rows=10)
    model = joblib.load(model_path)
    preds = model.predict(texts)

    return {
        "model_path": str(model_path),
        "dataset": dataset_path.name,
        "samples": len(texts),
        "accuracy": round(float(accuracy_score(labels, preds)), 4),
        "precision": round(float(precision_score(labels, preds, zero_division=0)), 4),
        "recall": round(float(recall_score(labels, preds, zero_division=0)), 4),
        "f1_score": round(float(f1_score(labels, preds, zero_division=0)), 4),
        "confusion_matrix": confusion_matrix(labels, preds).tolist(),
    }


def main() -> None:
    parser = argparse.ArgumentParser(description="Evaluate a trained Fake News Detector ML model.")
    parser.add_argument("--dataset", type=Path, required=True, help="Path to evaluation CSV (text,label)")
    parser.add_argument("--model", type=Path, default=DEFAULT_MODEL_PATH)
    args = parser.parse_args()

    metrics = evaluate_model(args.dataset, args.model)
    print(json.dumps(metrics, indent=2))


if __name__ == "__main__":
    main()
