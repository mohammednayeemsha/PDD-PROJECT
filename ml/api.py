"""FastAPI Prediction Service for the Fake News Detector ML module."""

from __future__ import annotations

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

from pipeline import DEFAULT_METADATA_PATH, DEFAULT_MODEL_PATH
from predict import predict_text

app = FastAPI(title="Fake News Detector ML API", version="2.0.0")


class PredictRequest(BaseModel):
    text: str = Field(..., min_length=15, max_length=15000)


@app.get("/health")
def health() -> dict:
    return {
        "status": "ok",
        "model_trained": DEFAULT_MODEL_PATH.exists(),
        "metadata_available": DEFAULT_METADATA_PATH.exists(),
    }


@app.post("/predict")
def predict(payload: PredictRequest) -> dict:
    result = predict_text(payload.text)
    if not result.get("trained"):
        raise HTTPException(status_code=503, detail=result["message"])
    if result.get("status") != "OK":
        raise HTTPException(status_code=400, detail=result.get("message", "Invalid input"))
    return result
