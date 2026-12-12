import pytest
from fastapi.testclient import TestClient

from app.main import app


@pytest.fixture(scope="module")
def client():
    with TestClient(app) as test_client:
        yield test_client


def test_health(client):
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["status"] == "ok"


def test_classify_adverse_event(client):
    response = client.post(
        "/v1/classify-adverse-event",
        json={"text": "Patient developed severe jaundice with elevated ALT and AST after starting the drug."},
    )
    assert response.status_code == 200
    body = response.json()
    assert body["predicted_category"] == "hepatic"
    assert 0.0 <= body["confidence"] <= 1.0
    assert body["disclaimer"]
    assert body["model_version"]


def test_summarize_case(client):
    narrative = (
        "A 62 year old patient started the suspected medicine. Three days later the patient developed "
        "difficulty breathing and was hospitalized. The drug was stopped and symptoms improved. "
        "The reporter considered the event serious."
    )
    response = client.post("/v1/summarize-case", json={"narrative": narrative, "max_sentences": 2})
    assert response.status_code == 200
    body = response.json()
    assert body["summary"]
    assert body["compression_ratio"] > 0
    assert isinstance(body["key_phrases"], list)


def test_detect_signal(client):
    response = client.post(
        "/v1/detect-signals",
        json={
            "drug_name": "Demo Drug",
            "drug_total_cases": 100,
            "events": [{"term": "hepatotoxicity", "count": 10}],
            "background_events": [{"term": "hepatotoxicity", "count": 100}],
            "total_background_cases": 10000,
            "min_cases": 3,
        },
    )
    assert response.status_code == 200
    signal = response.json()["signals"][0]
    assert signal["statistical_signal"] is True
    assert signal["prr"] >= 2


def test_signal_missing_background_is_warned(client):
    response = client.post(
        "/v1/detect-signals",
        json={
            "drug_name": "Demo Drug",
            "drug_total_cases": 50,
            "events": [{"term": "rash", "count": 4}],
            "background_events": [],
            "total_background_cases": 1000,
        },
    )
    assert response.status_code == 200
    body = response.json()
    assert body["signals"] == []
    assert body["warnings"]


def test_detect_duplicates(client):
    cases = [
        {"id": "C-1", "narrative": "Patient developed severe rash and itching after the new drug.", "drug_name": "Demo Drug", "reaction_term": "rash"},
        {"id": "C-2", "narrative": "Patient developed severe rash and itching after the new drug.", "drug_name": "Demo Drug", "reaction_term": "rash"},
        {"id": "C-3", "narrative": "Patient had nausea and vomiting for two days.", "drug_name": "Other Drug", "reaction_term": "nausea"},
    ]
    response = client.post("/v1/detect-duplicates", json={"cases": cases, "threshold": 0.5})
    assert response.status_code == 200
    body = response.json()
    assert body["pairs"]
    assert {body["pairs"][0]["case_id_a"], body["pairs"][0]["case_id_b"]} == {"C-1", "C-2"}


def test_trend_analysis(client):
    response = client.post(
        "/v1/trend-analysis",
        json={
            "series": [
                {"period": "2026-01", "value": 10},
                {"period": "2026-02", "value": 14},
                {"period": "2026-03", "value": 18},
                {"period": "2026-04", "value": 24},
            ],
            "metric_name": "cases",
        },
    )
    assert response.status_code == 200
    body = response.json()
    assert body["direction"] == "increasing"
    assert body["percent_change_first_last"] > 0


def test_prioritize_report(client):
    response = client.post(
        "/v1/prioritize-report",
        json={
            "seriousness": "SERIOUS",
            "severity": "LIFE_THREATENING",
            "outcome": "FATAL",
            "age_group": "elderly",
            "hospitalization": True,
            "has_signal": True,
            "follow_up_count": 3,
            "narrative": "Patient with cardiac arrest and ventricular tachycardia.",
        },
    )
    assert response.status_code == 200
    body = response.json()
    assert body["priority_tier"] == "URGENT"
    assert body["priority_score"] >= 70
    assert body["reasons"]


def test_model_info_has_evaluation(client):
    response = client.get("/v1/model-info")
    assert response.status_code == 200
    body = response.json()
    assert body["evaluation"]["sklearn"]["macro_f1"] >= 0.75
    assert body["model_card"]["intended_use"]
    assert "decision" in body["disclaimer"].lower()
