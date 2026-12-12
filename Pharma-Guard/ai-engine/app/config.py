import os
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent


class Settings:
    def __init__(self) -> None:
        self.artifact_dir = Path(os.getenv("ARTIFACT_DIR", str(BASE_DIR / "artifacts")))
        self.dataset_dir = Path(os.getenv("DATASET_DIR", str(BASE_DIR / "datasets")))
        self.model_version = os.getenv("MODEL_VERSION", "pharmaguard-ai-1.0.0")
        self.internal_key = os.getenv("AI_INTERNAL_KEY", "")
        self.use_torch = os.getenv("USE_TORCH", "0") == "1"
        self.duplicate_threshold = float(os.getenv("DUPLICATE_THRESHOLD", "0.62"))
        self.log_level = os.getenv("LOG_LEVEL", "INFO")


settings = Settings()
