"""Deterministic AI engines backing the PharmaGuard API.

All engines are transparent, locally trained / statistical components. No
external LLM or clinical knowledge base is queried, and no interaction data is
invented. Outputs are decision-support only.
"""
from __future__ import annotations

import json
import math
import re
from collections import Counter
from datetime import datetime, timezone
from pathlib import Path

import joblib
import numpy as np
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity

from .config import settings
from .disclaimers import (
    AI_ASSISTED_SIGNAL_NOTE,
    DATA_NOTE,
    DECISION_SUPPORT_DISCLAIMER,
)
from .models.train import train_all

STOPWORDS = {
    "the", "and", "with", "after", "was", "were", "reported", "patient", "medicine",
    "drug", "dose", "suspected", "a", "an", "of", "to", "in", "on", "for", "by", "at",
    "is", "are", "had", "has", "new", "during", "from", "as", "that", "this", "which",
    "required", "review", "case", "safety", "event", "therapy", "treatment",
}


def utc_now() -> str:
    return datetime.now(timezone.utc).isoformat()


class ModelRegistry:
    def __init__(self) -> None:
        self.artifact_dir: Path = settings.artifact_dir
        self.pipeline = None
        self.torch_classifier = None
        self.labels: list[str] = []
        self.metrics: dict = {}
        self.model_card: dict = {}
        self.classifier_backend = "unavailable"

    def ensure_artifacts(self) -> None:
        metrics_path = self.artifact_dir / "metrics.json"
        pipeline_path = self.artifact_dir / "adverse_event_classifier.joblib"
        if not metrics_path.exists() or not pipeline_path.exists():
            self.metrics = train_all(settings.dataset_dir, self.artifact_dir)
        else:
            self.metrics = json.loads(metrics_path.read_text(encoding="utf-8"))
        self.pipeline = joblib.load(pipeline_path)
        self.labels = json.loads((self.artifact_dir / "labels.json").read_text(encoding="utf-8"))
        card_path = self.artifact_dir / "model_card.json"
        if card_path.exists():
            self.model_card = json.loads(card_path.read_text(encoding="utf-8"))

        torch_path = self.artifact_dir / "torch_classifier.pt"
        if settings.use_torch and torch_path.exists():
            try:
                from .models.torch_classifier import TorchClassifier

                self.torch_classifier = TorchClassifier(torch_path)
                self.classifier_backend = "torch"
            except Exception:
                self.torch_classifier = None
                self.classifier_backend = "sklearn"
        else:
            self.classifier_backend = "sklearn"

    @property
    def classifier_version(self) -> str:
        if self.classifier_backend == "torch":
            return "torch-mlp-1.0.0"
        return self.metrics.get("sklearn", {}).get("model_version", "adverse-event-clf-1.0.0")

    def classify(self, text: str) -> dict:
        if self.classifier_backend == "torch" and self.torch_classifier is not None:
            label, confidence, probabilities = self.torch_classifier.predict(text)
            features = self._top_terms(text, label)
        else:
            probabilities_array = self.pipeline.predict_proba([text])[0]
            classes = list(self.pipeline.named_steps["clf"].classes_)
            best = int(np.argmax(probabilities_array))
            label = classes[best]
            confidence = float(probabilities_array[best])
            probabilities = {cls: float(p) for cls, p in zip(classes, probabilities_array)}
            features = self._top_terms(text, label)
        ordered = dict(sorted(probabilities.items(), key=lambda item: item[1], reverse=True))
        return {
            "predicted_category": label,
            "confidence": round(float(confidence), 4),
            "probabilities": {k: round(float(v), 4) for k, v in ordered.items()},
            "supporting_terms": features,
            "routing_suggestion": self._routing_suggestion(label, confidence),
        }

    def _top_terms(self, text: str, predicted_label: str, top_n: int = 8) -> list[str]:
        try:
            vectorizer: TfidfVectorizer = self.pipeline.named_steps["tfidf"]
            clf = self.pipeline.named_steps["clf"]
            classes = list(clf.classes_)
            class_idx = classes.index(predicted_label)
            vector = vectorizer.transform([text])
            coefficients = clf.coef_[class_idx]
            indices = vector.indices
            values = vector.data
            contributions = [(vectorizer.get_feature_names_out()[i], float(values[j] * coefficients[i])) for j, i in enumerate(indices)]
            contributions = [item for item in contributions if item[1] > 0]
            contributions.sort(key=lambda item: item[1], reverse=True)
            return [term for term, _ in contributions[:top_n]]
        except Exception:
            return []

    @staticmethod
    def _routing_suggestion(label: str, confidence: float) -> str:
        if confidence < 0.5:
            return "Low confidence: route to manual triage without category pre-fill."
        if label in {"hepatic", "cardiac", "hematologic"}:
            return "Suggested priority review: potentially serious organ-system category."
        return "Standard pharmacovigilance review queue."

    def summarize(self, narrative: str, max_sentences: int = 3) -> dict:
        sentences = [s.strip() for s in re.split(r"(?<=[.!?])\s+", narrative.strip()) if s.strip()]
        if not sentences:
            return {
                "summary": "",
                "key_phrases": [],
                "compression_ratio": 0.0,
                "warnings": ["Empty narrative provided."],
            }
        words = re.findall(r"[a-zA-Z][a-zA-Z\-]+", narrative.lower())
        frequencies = Counter(w for w in words if w not in STOPWORDS and len(w) > 2)
        if not frequencies:
            frequencies = Counter(words)
        max_freq = max(frequencies.values()) if frequencies else 1

        scored = []
        for position, sentence in enumerate(sentences):
            tokens = re.findall(r"[a-zA-Z][a-zA-Z\-]+", sentence.lower())
            score = sum(frequencies.get(t, 0) / max_freq for t in tokens if t not in STOPWORDS)
            score = score / (len(tokens) ** 0.5 + 1)
            if position == 0:
                score += 0.15
            if re.search(r"serious|hospital|fatal|life-threatening|severe", sentence, re.I):
                score += 0.2
            scored.append((score, position, sentence))

        chosen = sorted(sorted(scored, key=lambda item: item[0], reverse=True)[:max_sentences], key=lambda item: item[1])
        summary = " ".join(item[2] for item in chosen)
        key_phrases = [term for term, _ in frequencies.most_common(10)]
        warnings = []
        if len(narrative) < 80:
            warnings.append("Narrative is very short; summary may be incomplete.")
        return {
            "summary": summary,
            "key_phrases": key_phrases,
            "compression_ratio": round(len(summary) / max(1, len(narrative)), 3),
            "warnings": warnings,
        }

    def detect_signals(self, payload: dict) -> dict:
        drug_name = payload.get("drug_name", "unknown")
        drug_total = int(payload.get("drug_total_cases", 0))
        total_background = int(payload.get("total_background_cases", 0))
        min_cases = int(payload.get("min_cases", 3))
        background = {item["term"].lower(): int(item["count"]) for item in payload.get("background_events", [])}
        warnings: list[str] = []
        results = []

        if drug_total <= 0 or total_background <= 0:
            return {
                "drug_name": drug_name,
                "signals": [],
                "warnings": ["Drug case total and background case total are required for disproportionality analysis."],
                "thresholds": {"prr": 2.0, "chi_square": 4.0, "min_cases": min_cases},
                "note": AI_ASSISTED_SIGNAL_NOTE,
            }

        for event in payload.get("events", []):
            term = event["term"]
            term_key = term.lower()
            a = int(event["count"])
            if a > drug_total:
                warnings.append(f"Event '{term}' count exceeds drug total; pair skipped.")
                continue
            bg = background.get(term_key)
            if bg is None:
                warnings.append(f"No background count supplied for '{term}'; cannot compute disproportionality.")
                continue
            if bg > total_background:
                warnings.append(f"Background count for '{term}' exceeds background total; pair skipped.")
                continue
            b = drug_total - a
            c = bg
            d = total_background - c
            cells_valid = all(value > 0 for value in (a, b, c, d))
            if cells_valid:
                prr = (a / (a + b)) / (c / (c + d))
                chi_square = (
                    (a + b + c + d) * (a * d - b * c) ** 2
                ) / ((a + b) * (c + d) * (a + c) * (b + d))
                chi_square = max(chi_square, 0.0)
            else:
                prr = None
                chi_square = None
                warnings.append(f"Zero cell in 2x2 table for '{term}'; disproportionality not estimable.")

            qualifies = (
                prr is not None
                and prr >= 2.0
                and chi_square is not None
                and chi_square >= 4.0
                and a >= min_cases
            )
            reasons = [
                f"Case count {a} vs minimum {min_cases}",
                f"PRR {round(prr, 2) if prr is not None else 'n/a'} vs threshold 2.0",
                f"Chi-square {round(chi_square, 2) if chi_square is not None else 'n/a'} vs threshold 4.0",
            ]
            results.append(
                {
                    "term": term,
                    "case_count": a,
                    "background_count": c,
                    "prr": round(prr, 3) if prr is not None else None,
                    "chi_square": round(chi_square, 2) if chi_square is not None else None,
                    "statistical_signal": bool(qualifies),
                    "review_status": "AI-ASSISTED CANDIDATE - HUMAN REVIEW REQUIRED" if qualifies else "below threshold",
                    "explanation": reasons,
                }
            )

        results.sort(key=lambda item: (item["statistical_signal"], item["prr"] or 0), reverse=True)
        if not payload.get("events"):
            warnings.append("No event counts supplied.")
        return {
            "drug_name": drug_name,
            "signals": results,
            "warnings": warnings,
            "thresholds": {"prr": 2.0, "chi_square": 4.0, "min_cases": min_cases},
            "note": AI_ASSISTED_SIGNAL_NOTE,
        }

    def detect_duplicates(self, payload: dict) -> dict:
        cases = payload.get("cases", [])
        threshold = float(payload.get("threshold", settings.duplicate_threshold))
        warnings: list[str] = []
        if len(cases) < 2:
            return {"pairs": [], "threshold": threshold, "warnings": ["At least two cases are required."]}

        narratives = [case.get("narrative") or "" for case in cases]
        if all(len(n.strip()) < 10 for n in narratives):
            return {"pairs": [], "threshold": threshold, "warnings": ["Narratives are empty or too short for comparison."]}

        vectorizer = TfidfVectorizer(ngram_range=(1, 2), min_df=1, sublinear_tf=True)
        matrix = vectorizer.fit_transform(narratives)
        similarity = cosine_similarity(matrix)
        if matrix.shape[1] == 0:
            warnings.append("No comparable tokens found; metadata-only comparison is not sufficient.")
            return {"pairs": [], "threshold": threshold, "warnings": warnings}

        pairs = []
        for i in range(len(cases)):
            for j in range(i + 1, len(cases)):
                base = float(similarity[i, j])
                reasons = [f"narrative cosine similarity {round(base, 3)}"]
                if not narratives[i] or not narratives[j]:
                    base *= 0.7
                    reasons.append("one or both narratives missing (reduced weight)")
                bonus = 0.0
                for field, weight in (("drug_name", 0.10), ("reaction_term", 0.10), ("age_group", 0.04), ("sex", 0.04)):
                    left, right = cases[i].get(field), cases[j].get(field)
                    if left and right and str(left).lower() == str(right).lower():
                        bonus += weight
                        reasons.append(f"matching {field}")
                score = min(1.0, base + bonus)
                if score >= threshold:
                    pairs.append(
                        {
                            "case_id_a": str(cases[i].get("id")),
                            "case_id_b": str(cases[j].get("id")),
                            "similarity": round(score, 3),
                            "narrative_similarity": round(base, 3),
                            "reasons": reasons,
                            "recommendation": "Manual duplicate verification required before merging.",
                        }
                    )
        pairs.sort(key=lambda item: item["similarity"], reverse=True)
        if not pairs:
            warnings.append(f"No candidate pairs met the {threshold} similarity threshold.")
        return {"pairs": pairs[:50], "threshold": threshold, "warnings": warnings}

    def trend_analysis(self, payload: dict) -> dict:
        series = payload.get("series", [])
        metric_name = payload.get("metric_name", "cases")
        if len(series) < 2:
            return {
                "metric": metric_name,
                "direction": "insufficient_data",
                "warnings": ["At least two periods are required for trend analysis."],
                "points": series,
            }
        x = np.arange(len(series), dtype=float)
        y = np.array([float(point["value"]) for point in series], dtype=float)
        slope, intercept = np.polyfit(x, y, 1)
        first = y[0]
        last = y[-1]
        percent_change = ((last - first) / first * 100.0) if first else None
        residuals = y - (slope * x + intercept)
        total_variance = float(np.sum((y - np.mean(y)) ** 2))
        r_squared = 1 - float(np.sum(residuals**2)) / total_variance if total_variance > 0 else 0.0
        moving_average = []
        for idx in range(len(series)):
            window = y[max(0, idx - 2) : idx + 1]
            moving_average.append(round(float(np.mean(window)), 2))
        direction = "increasing" if slope > 0.01 else "decreasing" if slope < -0.01 else "stable"
        warnings = []
        if len(series) < 6:
            warnings.append("Short series: interpret trend cautiously.")
        if first < 5:
            warnings.append("Low baseline count: percent change can be unstable.")
        return {
            "metric": metric_name,
            "direction": direction,
            "slope_per_period": round(float(slope), 4),
            "intercept": round(float(intercept), 4),
            "r_squared": round(float(max(0.0, r_squared)), 3),
            "percent_change_first_last": round(percent_change, 2) if percent_change is not None else None,
            "moving_average_3": moving_average,
            "points": series,
            "warnings": warnings,
            "note": "Descriptive statistics only; not a causal or safety determination.",
        }

    def prioritize(self, payload: dict) -> dict:
        seriousness = (payload.get("seriousness") or "UNKNOWN").upper()
        severity = (payload.get("severity") or "UNKNOWN").upper()
        outcome = (payload.get("outcome") or "UNKNOWN").upper()
        age_group = (payload.get("age_group") or "").lower()
        follow_ups = int(payload.get("follow_up_count") or 0)
        reasons: list[str] = []
        score = 0.0

        seriousness_score = {"SERIOUS": 25, "NON_SERIOUS": 0}.get(seriousness, 8)
        score += seriousness_score
        if seriousness_score:
            reasons.append(f"seriousness={seriousness} (+{seriousness_score})")

        severity_score = {"LIFE_THREATENING": 40, "SEVERE": 26, "MODERATE": 12, "MILD": 4}.get(severity, 5)
        score += severity_score
        reasons.append(f"severity={severity} (+{severity_score})")

        outcome_score = {
            "FATAL": 20, "HOSPITALIZATION": 15, "DISABILITY": 15,
            "CONGENITAL_ANOMALY": 15, "RECOVERED": 0, "RECOVERING": 3, "UNKNOWN": 4,
        }.get(outcome, 4)
        score += outcome_score
        if outcome_score:
            reasons.append(f"outcome={outcome} (+{outcome_score})")

        if payload.get("hospitalization"):
            score += 12
            reasons.append("hospitalization reported (+12)")
        if payload.get("has_signal"):
            score += 15
            reasons.append("existing safety signal (+15)")
        if age_group in {"pediatric", "elderly", "neonate"}:
            score += 8
            reasons.append(f"vulnerable age group ({age_group}) (+8)")
        follow_score = min(10, follow_ups * 2)
        if follow_score:
            score += follow_score
            reasons.append(f"{follow_ups} follow-up(s) (+{follow_score})")

        warning = None
        text = payload.get("narrative") or ""
        if text and self.pipeline is not None:
            classification = self.classify(text)
            ml_component = round(classification["confidence"] * 10, 2)
            score += ml_component
            reasons.append(f"classifier {classification['predicted_category']} confidence bonus (+{ml_component})")
            if classification["confidence"] < 0.5:
                warning = "Classifier confidence below 0.5; category uncertain."

        score = round(min(100.0, score), 1)
        if score >= 70:
            tier = "URGENT"
        elif score >= 50:
            tier = "HIGH"
        elif score >= 30:
            tier = "MEDIUM"
        else:
            tier = "LOW"

        return {
            "priority_score": score,
            "priority_tier": tier,
            "reasons": reasons,
            "warnings": [warning] if warning else [],
            "note": "Rule-based triage support. Final prioritization requires qualified pharmacovigilance review.",
        }


registry = ModelRegistry()


def base_response() -> dict:
    return {
        "model_version": registry.classifier_version,
        "service_version": settings.model_version,
        "generated_at": utc_now(),
        "disclaimer": DECISION_SUPPORT_DISCLAIMER,
        "data_note": DATA_NOTE,
    }
