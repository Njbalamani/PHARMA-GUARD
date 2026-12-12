from __future__ import annotations

from typing import Any

from pydantic import BaseModel, Field


class ClassifyRequest(BaseModel):
    text: str = Field(min_length=3, max_length=20000)


class SummarizeRequest(BaseModel):
    narrative: str = Field(min_length=3, max_length=40000)
    max_sentences: int = Field(default=3, ge=1, le=8)


class SignalEvent(BaseModel):
    term: str = Field(min_length=1, max_length=200)
    count: int = Field(ge=0)


class SignalRequest(BaseModel):
    drug_name: str = Field(min_length=1, max_length=200)
    drug_total_cases: int = Field(ge=0)
    events: list[SignalEvent] = Field(default_factory=list)
    background_events: list[SignalEvent] = Field(default_factory=list)
    total_background_cases: int = Field(ge=0)
    min_cases: int = Field(default=3, ge=1)


class DuplicateCase(BaseModel):
    id: str | int
    narrative: str = ""
    age_group: str | None = None
    sex: str | None = None
    drug_name: str | None = None
    reaction_term: str | None = None


class DuplicateRequest(BaseModel):
    cases: list[DuplicateCase] = Field(min_length=2)
    threshold: float = Field(default=0.62, ge=0.0, le=1.0)


class TrendPoint(BaseModel):
    period: str
    value: float = Field(ge=0)


class TrendRequest(BaseModel):
    series: list[TrendPoint]
    metric_name: str = "cases"


class PrioritizeRequest(BaseModel):
    seriousness: str = "UNKNOWN"
    severity: str = "UNKNOWN"
    outcome: str = "UNKNOWN"
    age_group: str | None = None
    hospitalization: bool = False
    has_signal: bool = False
    follow_up_count: int = Field(default=0, ge=0)
    narrative: str | None = None


class EngineResponse(BaseModel):
    model_version: str
    service_version: str
    generated_at: str
    disclaimer: str
    data_note: str
    result: dict[str, Any]
