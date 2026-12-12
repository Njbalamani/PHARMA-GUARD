from __future__ import annotations

from fastapi import APIRouter, Header, HTTPException

from .config import settings
from .disclaimers import DECISION_SUPPORT_DISCLAIMER
from .engines import base_response, registry
from .schemas import (
    ClassifyRequest,
    DuplicateRequest,
    PrioritizeRequest,
    SignalRequest,
    SummarizeRequest,
    TrendRequest,
)


def verify_internal_key(x_internal_key: str | None = Header(default=None)) -> None:
    if settings.internal_key and x_internal_key != settings.internal_key:
        raise HTTPException(status_code=401, detail="Invalid AI service internal key")


router = APIRouter(prefix="/v1", dependencies=[])


@router.get("/model-info")
def model_info():
    return {
        **base_response(),
        "classifier_backend": registry.classifier_backend,
        "classifier_version": registry.classifier_version,
        "model_card": registry.model_card,
        "evaluation": registry.metrics,
        "available_endpoints": [
            "/v1/classify-adverse-event",
            "/v1/summarize-case",
            "/v1/detect-signals",
            "/v1/detect-duplicates",
            "/v1/trend-analysis",
            "/v1/prioritize-report",
        ],
    }


@router.get("/evaluation")
def evaluation(x_internal_key: str | None = Header(default=None)):
    verify_internal_key(x_internal_key)
    return registry.metrics


@router.post("/classify-adverse-event")
def classify_adverse_event(payload: ClassifyRequest, x_internal_key: str | None = Header(default=None)):
    verify_internal_key(x_internal_key)
    result = registry.classify(payload.text)
    return {**base_response(), **result}


@router.post("/summarize-case")
def summarize_case(payload: SummarizeRequest, x_internal_key: str | None = Header(default=None)):
    verify_internal_key(x_internal_key)
    result = registry.summarize(payload.narrative, payload.max_sentences)
    return {**base_response(), **result}


@router.post("/detect-signals")
def detect_signals(payload: SignalRequest, x_internal_key: str | None = Header(default=None)):
    verify_internal_key(x_internal_key)
    result = registry.detect_signals(payload.model_dump())
    return {**base_response(), **result}


@router.post("/detect-duplicates")
def detect_duplicates(payload: DuplicateRequest, x_internal_key: str | None = Header(default=None)):
    verify_internal_key(x_internal_key)
    result = registry.detect_duplicates(payload.model_dump())
    return {**base_response(), **result}


@router.post("/trend-analysis")
def trend_analysis(payload: TrendRequest, x_internal_key: str | None = Header(default=None)):
    verify_internal_key(x_internal_key)
    result = registry.trend_analysis(payload.model_dump())
    return {**base_response(), **result}


@router.post("/prioritize-report")
def prioritize_report(payload: PrioritizeRequest, x_internal_key: str | None = Header(default=None)):
    verify_internal_key(x_internal_key)
    result = registry.prioritize(payload.model_dump())
    return {**base_response(), **result}


@router.get("/disclaimer")
def disclaimer():
    return {"disclaimer": DECISION_SUPPORT_DISCLAIMER}
