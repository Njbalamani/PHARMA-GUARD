"""Optional PyTorch text classifier.

The service uses a scikit-learn pipeline by default. When PyTorch is installed
(see requirements-train.txt / the Docker image) a hashed n-gram embedding-bag
network is trained and can be selected with USE_TORCH=1. Both paths are real
trained models; neither is a clinical device.
"""
from __future__ import annotations

import hashlib
from pathlib import Path

import numpy as np

BUCKETS = 32768
EMBED_DIM = 64


def _import_torch():
    try:
        import torch
        import torch.nn as nn

        return torch, nn
    except Exception:  # pragma: no cover - optional dependency
        return None, None


torch, nn = _import_torch()

if torch is not None:

    class HashingTextClassifier(nn.Module):
        def __init__(self, num_classes: int, buckets: int = BUCKETS, dim: int = EMBED_DIM):
            super().__init__()
            self.embedding = nn.EmbeddingBag(buckets, dim, mode="mean")
            self.classifier = nn.Sequential(
                nn.Linear(dim, dim),
                nn.ReLU(),
                nn.Dropout(0.2),
                nn.Linear(dim, num_classes),
            )

        def forward(self, flat_ids, offsets):
            pooled = self.embedding(flat_ids, offsets)
            return self.classifier(pooled)


def tokenize(text: str) -> list[str]:
    words = [w for w in text.lower().replace("\n", " ").split() if w]
    grams = []
    joined = " ".join(words)
    for i in range(max(0, len(joined) - 2)):
        grams.append(joined[i : i + 3])
    return words + grams


def token_ids(text: str) -> list[int]:
    ids = []
    for token in tokenize(text):
        digest = hashlib.md5(token.encode("utf-8")).hexdigest()
        ids.append(int(digest[:8], 16) % BUCKETS)
    return ids or [0]


def _encode_batch(texts: list[str]):
    flat: list[int] = []
    offsets: list[int] = []
    for text in texts:
        offsets.append(len(flat))
        flat.extend(token_ids(text))
    return (
        torch.tensor(flat, dtype=torch.long),
        torch.tensor(offsets, dtype=torch.long),
    )


def train_torch_model(texts, labels, label_names, artifact_dir: Path, epochs: int = 8, seed: int = 42) -> dict:
    if torch is None:
        raise RuntimeError("PyTorch is not installed")
    from sklearn.metrics import accuracy_score, f1_score
    from sklearn.model_selection import train_test_split

    torch.manual_seed(seed)
    np.random.seed(seed)

    label_to_idx = {name: i for i, name in enumerate(label_names)}
    y = np.array([label_to_idx[label] for label in labels])
    x_train, x_test, y_train, y_test = train_test_split(
        list(texts), y, test_size=0.2, random_state=seed, stratify=y
    )

    model = HashingTextClassifier(num_classes=len(label_names))
    optimizer = torch.optim.AdamW(model.parameters(), lr=1e-3)
    loss_fn = torch.nn.CrossEntropyLoss()
    batch_size = 64

    model.train()
    for _ in range(epochs):
        indices = np.random.permutation(len(x_train))
        for start in range(0, len(indices), batch_size):
            batch_idx = indices[start : start + batch_size]
            batch_texts = [x_train[i] for i in batch_idx]
            flat, offsets = _encode_batch(batch_texts)
            targets = torch.tensor(y_train[batch_idx], dtype=torch.long)
            optimizer.zero_grad()
            logits = model(flat, offsets)
            loss = loss_fn(logits, targets)
            loss.backward()
            optimizer.step()

    model.eval()
    preds = []
    with torch.no_grad():
        for start in range(0, len(x_test), batch_size):
            flat, offsets = _encode_batch(x_test[start : start + batch_size])
            logits = model(flat, offsets)
            preds.extend(torch.argmax(logits, dim=1).cpu().tolist())

    metrics = {
        "model": "torch-hashed-embedding-bag",
        "model_version": "torch-mlp-1.0.0",
        "accuracy": float(accuracy_score(y_test, preds)),
        "macro_f1": float(f1_score(y_test, preds, average="macro")),
        "n_train": int(len(x_train)),
        "n_test": int(len(x_test)),
        "epochs": epochs,
    }

    artifact_dir.mkdir(parents=True, exist_ok=True)
    torch.save(
        {
            "state_dict": model.state_dict(),
            "label_names": label_names,
            "buckets": BUCKETS,
            "dim": EMBED_DIM,
        },
        artifact_dir / "torch_classifier.pt",
    )
    return metrics


class TorchClassifier:
    def __init__(self, artifact_path: Path):
        if torch is None:
            raise RuntimeError("PyTorch is not installed")
        payload = torch.load(artifact_path, map_location="cpu", weights_only=False)
        self.label_names = payload["label_names"]
        self.model = HashingTextClassifier(
            num_classes=len(self.label_names),
            buckets=payload.get("buckets", BUCKETS),
            dim=payload.get("dim", EMBED_DIM),
        )
        self.model.load_state_dict(payload["state_dict"])
        self.model.eval()

    def predict(self, text: str) -> tuple[str, float, dict[str, float]]:
        flat, offsets = _encode_batch([text])
        with torch.no_grad():
            logits = self.model(flat, offsets)
            probabilities = torch.softmax(logits, dim=1)[0].cpu().tolist()
        best = int(np.argmax(probabilities))
        return (
            self.label_names[best],
            float(probabilities[best]),
            {name: float(p) for name, p in zip(self.label_names, probabilities)},
        )
