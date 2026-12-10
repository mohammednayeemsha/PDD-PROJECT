"""Unit tests for the Fake News Detector Python ML pipeline (standard library unittest)."""

from __future__ import annotations

import csv
import sys
import tempfile
import unittest
from pathlib import Path

ML_DIR = Path(__file__).resolve().parent.parent
if str(ML_DIR) not in sys.path:
    sys.path.insert(0, str(ML_DIR))

from pipeline import load_dataset, preprocess_text, tokenize  # noqa: E402
from predict import predict_text  # noqa: E402


class TestMlPipeline(unittest.TestCase):
    def test_preprocess_removes_urls_punctuation_and_stopwords(self) -> None:
        raw = "BREAKING!! Check https://example.com/news for the OFFICIAL transit report in 2026!"
        processed = preprocess_text(raw)
        self.assertNotIn("https", processed)
        self.assertNotIn("example", processed)
        self.assertNotIn("the", processed.split())
        self.assertIn("breaking", processed.split())
        self.assertIn("official", processed.split())
        self.assertIn("transit", processed.split())

    def test_tokenize_handles_empty_input(self) -> None:
        self.assertEqual(tokenize(""), [])
        self.assertEqual(tokenize("the and of"), [])

    def test_load_dataset_rejects_missing_file(self) -> None:
        with self.assertRaises(FileNotFoundError):
            load_dataset(Path("/nonexistent/fake_news_dataset.csv"))

    def test_load_dataset_rejects_invalid_headers(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            bad_csv = Path(tmp) / "bad.csv"
            bad_csv.write_text("headline,verdict\nTest,true\n", encoding="utf-8")
            with self.assertRaises(ValueError):
                load_dataset(bad_csv)

    def test_load_dataset_validates_two_classes_and_minimum_rows(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            good_csv = Path(tmp) / "valid.csv"
            with good_csv.open("w", encoding="utf-8", newline="") as handle:
                writer = csv.writer(handle)
                writer.writerow(["text", "label"])
                for idx in range(12):
                    writer.writerow([f"Official municipal budget report published {idx}", "0"])
                    writer.writerow([f"Shocking secret coverup exposed unbelievable hoax {idx}", "1"])
            texts, labels = load_dataset(good_csv, min_rows=20)
            self.assertEqual(len(texts), 24)
            self.assertEqual(set(labels), {0, 1})

    def test_predict_reports_untrained_honestly_when_model_missing(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            missing_model = Path(tmp) / "missing.joblib"
            res = predict_text("Officials released a verified annual climate report.", missing_model)
            self.assertFalse(res["trained"])
            self.assertEqual(res["status"], "MODEL_NOT_TRAINED")
            self.assertIsNone(res["prediction"])
            self.assertIsNone(res["probability_misinformation"])

    def test_predict_rejects_empty_tokens(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            res = predict_text("the and or", Path(tmp) / "missing.joblib")
            self.assertEqual(res["status"], "INVALID_INPUT")


if __name__ == "__main__":
    unittest.main()
