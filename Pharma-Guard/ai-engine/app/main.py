from __future__ import annotations

import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI

from .config import settings
from .engines import registry
from .routes import router

logging.basicConfig(level=settings.log_level, format="%(asctime)s %(levelname)s %(name)s %(message)s")
logger = logging.getLogger("pharmaguard.ai")


@asynccontextmanager
async def lifespan(app: FastAPI):
    registry.ensure_artifacts()
    logger.info(
        "AI models ready backend=%s version=%s accuracy=%s",
        registry.classifier_backend,
        registry.classifier_version,
        registry.metrics.get("sklearn", {}).get("accuracy"),
    )
    yield
    logger.info("AI service shutting down")


app = FastAPI(
    title="PharmaGuard AI",
    version=settings.model_version,
    description=(
        "Decision-support microservice for pharmacovigilance text classification, summarization, "
        "signal screening, duplicate detection, trend analysis and report prioritization. "
        "Not a medical device and not a regulatory authority."
    ),
    lifespan=lifespan,
)
app.include_router(router)


@app.get("/health")
def health():
    return {
        "status": "ok" if registry.pipeline is not None else "starting",
        "service": "pharmaguard-ai",
        "version": settings.model_version,
        "classifier_backend": registry.classifier_backend,
        "classifier_version": registry.classifier_version,
    }


@app.get("/")
def root():
    return {
        "service": "PharmaGuard AI",
        "docs": "/docs",
        "health": "/health",
        "disclaimer": "AI decision-support only; not a confirmed medical conclusion.",
    }
