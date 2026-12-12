"""Training entry point for the PharmaGuard adverse-event classifier."""
from __future__ import annotations

import hashlib
import json
from datetime import datetime, timezone
from pathlib import Path

import joblib
import pandas as pd
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import accuracy_score, classification_report, confusion_matrix, f1_score
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline

from .dataset import REACTION_CLASSES, write_dataset

SEED = 42
MODEL_VERSION = "adverse-event-clf-1.0.0"


def _sha256(path: Path) -> str:
    digest = hashlib.sha256()
    digest.update(path.read_bytes())
    return digest.hexdigest()


def train_all(dataset_dir: Path, artifact_dir: Path) -> dict:
    dataset_dir.mkdir(parents=True, exist_ok=True)
    artifact_dir.mkdir(parents=True, exist_ok=True)

    dataset_path = dataset_dir / "adverse_event_synthetic.csv"
    df = write_dataset(dataset_path, n_per_class=90, seed=SEED)

    x_train, x_test, y_train, y_test = train_test_split(
        df["text"].tolist(),
        df["label"].tolist(),
        test_size=0.2,
        random_state=SEED,
        stratify=df["label"],
    )

    pipeline = Pipeline(
        steps=[
            (
                "tfidf",
                TfidfVectorizer(
                    ngram_range=(1, 2),
                    min_df=2,
                    max_features=12000,
                    sublinear_tf=True,
                ),
            ),
            (
                "clf",
                LogisticRegression(max_iter=2000, C=4.0, class_weight="balanced", random_state=SEED),
            ),
        ]
    )
    pipeline.fit(x_train, y_train)
    predictions = pipeline.predict(x_test)

    labels = sorted(REACTION_CLASSES)
    report = classification_report(
        y_test, predictions, labels=labels, output_dict=True, zero_division=0
    )
    matrix = confusion_matrix(y_test, predictions, labels=labels).tolist()

    sklearn_metrics = {
        "model": "tfidf-logistic-regression",
        "model_version": MODEL_VERSION,
        "accuracy": float(accuracy_score(y_test, predictions)),
        "macro_f1": float(f1_score(y_test, predictions, average="macro")),
        "weighted_f1": float(f1_score(y_test, predictions, average="weighted")),
        "n_train": int(len(x_train)),
        "n_test": int(len(x_test)),
        "labels": labels,
        "per_class": {
            label: {
                "precision": float(report[label]["precision"]),
                "recall": float(report[label]["recall"]),
                "f1": float(report[label]["f1-score"]),
                "support": int(report[label]["support"]),
            }
            for label in labels
        },
        "confusion_matrix": matrix,
    }

    joblib.dump(pipeline, artifact_dir / "adverse_event_classifier.joblib")
    (artifact_dir / "labels.json").write_text(json.dumps(labels, indent=2), encoding="utf-8")
    (artifact_dir / "sklearn_metrics.json").write_text(
        json.dumps(sklearn_metrics, indent=2), encoding="utf-8"
    )

    combined = {
        "generated_at": datetime.now(timezone.utc).isoformat(),
        "dataset": {
            "path": str(dataset_path),
            "sha256": _sha256(dataset_path),
            "rows": int(len(df)),
            "classes": labels,
            "description": "Synthetic templates for pipeline validation; not clinical evidence.",
        },
        "split": {"seed": SEED, "test_size": 0.2, "stratified": True},
        "sklearn": sklearn_metrics,
        "limitations": [
            "Synthetic template data; performance does not transfer to real clinical narratives.",
            "Ten broad reaction categories only; not a MedDRA coding system.",
            "Outputs are decision support, not confirmed medical conclusions.",
        ],
    }

    torch_metrics = None
    try:
        from .torch_classifier import train_torch_model

        torch_metrics = train_torch_model(
            df["text"].tolist(), df["label"].tolist(), labels, artifact_dir, epochs=8, seed=SEED
        )
        combined["torch"] = torch_metrics
    except Exception as exc:  # optional dependency / runtime
        combined["torch"] = {"available": False, "reason": str(exc)}

    (artifact_dir / "metrics.json").write_text(json.dumps(combined, indent=2), encoding="utf-8")
    (artifact_dir / "model_card.json").write_text(
        json.dumps(
            {
                "service": "pharmaguard-ai",
                "primary_model": MODEL_VERSION,
                "versions": {
                    "sklearn": MODEL_VERSION,
                    "torch": torch_metrics["model_version"] if torch_metrics else "not-installed",
                },
                "trained_at": combined["generated_at"],
                "dataset_sha256": combined["dataset"]["sha256"],
                "intended_use": "Adverse-event triage and categorization support for human review.",
                "out_of_scope": "Diagnosis, causality confirmation, regulatory submission decisions.",
                "owner": "PharmaGuard AI Engineering",
            },
            indent=2,
        ),
        encoding="utf-8",
    )
    return combined


if __name__ == "__main__":
    base = Path(__file__).resolve().parent.parent.parent
    result = train_all(base / "datasets", base / "artifacts")
    print(json.dumps({"sklearn": result["sklearn"], "torch": result.get("torch")}, indent=2))
