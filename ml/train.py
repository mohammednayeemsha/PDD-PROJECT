"""
Train and version the Fake News Detector TF-IDF + Logistic Regression baseline model.

Usage:
    python ml/train.py --dataset path/to/labeled_news.csv --version v1.0.0
"""

from __future__ import annotations

import argparse
import json
from pathlib import Path
from typing import Any, Dict

from pipeline import (
    DEFAULT_METADATA_PATH,
    DEFAULT_MODEL_PATH,
    MODELS_DIR,
    build_sklearn_pipeline,
    load_dataset,
    utc_timestamp_iso,
)


def train_model(
    dataset_path: Path,
    version: str = "v1.0.0",
    models_dir: Path = MODELS_DIR,
    test_size: float = 0.2,
) -> Dict[str, Any]:
    import joblib
    from sklearn.metrics import (
        accuracy_score,
        confusion_matrix,
        f1_score,
        precision_score,
        recall_score,
    )
    from sklearn.model_selection import train_test_split

    texts, labels = load_dataset(dataset_path)
    x_train, x_test, y_train, y_test = train_test_split(
        texts,
        labels,
        test_size=test_size,
        random_state=42,
        stratify=labels,
    )

    model = build_sklearn_pipeline()
    model.fit(x_train, y_train)
    y_pred = model.predict(x_test)

    models_dir.mkdir(parents=True, exist_ok=True)
    versioned_model = models_dir / f"news_classifier_{version}.joblib"
    latest_model = models_dir / DEFAULT_MODEL_PATH.name

    joblib.dump(model, versioned_model)
    joblib.dump(model, latest_model)

    metadata: Dict[str, Any] = {
        "trained": True,
        "version": version,
        "trained_at": utc_timestamp_iso(),
        "dataset_name": dataset_path.name,
        "train_samples": len(x_train),
        "test_samples": len(x_test),
        "metrics": {
            "accuracy": round(float(accuracy_score(y_test, y_pred)), 4),
            "precision": round(float(precision_score(y_test, y_pred, zero_division=0)), 4),
            "recall": round(float(recall_score(y_test, y_pred, zero_division=0)), 4),
            "f1_score": round(float(f1_score(y_test, y_pred, zero_division=0)), 4),
            "confusion_matrix": confusion_matrix(y_test, y_pred).tolist(),
        },
        "model_path": str(versioned_model.name),
        "disclaimer": "Statistical NLP signal only; combine with evidence-based verification.",
    }

    (models_dir / f"metadata_{version}.json").write_text(
        json.dumps(metadata, indent=2), encoding="utf-8"
    )
    (models_dir / DEFAULT_METADATA_PATH.name).write_text(
        json.dumps(metadata, indent=2), encoding="utf-8"
    )
    return metadata


def main() -> None:
    parser = argparse.ArgumentParser(description="Train Fake News Detector NLP baseline model.")
    parser.add_argument("--dataset", type=Path, required=True, help="Path to licensed CSV (text,label)")
    parser.add_argument("--version", type=str, default="v1.0.0", help="Semantic model version tag")
    parser.add_argument("--models-dir", type=Path, default=MODELS_DIR)
    parser.add_argument("--test-size", type=float, default=0.2)
    args = parser.parse_args()

    result = train_model(args.dataset, args.version, args.models_dir, args.test_size)
    print(json.dumps(result, indent=2))


if __name__ == "__main__":
    main()
