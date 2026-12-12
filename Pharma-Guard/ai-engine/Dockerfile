FROM python:3.12-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PIP_NO_CACHE_DIR=1 \
    USE_TORCH=0 \
    ARTIFACT_DIR=/app/artifacts \
    DATASET_DIR=/app/datasets

WORKDIR /app

COPY requirements.txt requirements-train.txt ./
RUN pip install --no-cache-dir -r requirements.txt

# Optional PyTorch model. Enable by building with --build-arg INSTALL_TORCH=true.
ARG INSTALL_TORCH=false
RUN if [ "$INSTALL_TORCH" = "true" ]; then \
      pip install --no-cache-dir torch==2.5.1 --index-url https://download.pytorch.org/whl/cpu && \
      echo "torch installed"; \
    fi

COPY app ./app
COPY datasets ./datasets
RUN mkdir -p /app/artifacts && if [ "$INSTALL_TORCH" = "true" ]; then \
      USE_TORCH=1 python -c "from app.models.train import train_all; from pathlib import Path; train_all(Path('/app/datasets'), Path('/app/artifacts'))"; \
    else \
      python -c "from app.models.train import train_all; from pathlib import Path; train_all(Path('/app/datasets'), Path('/app/artifacts'))"; \
    fi

RUN useradd --create-home appuser && chown -R appuser:appuser /app
USER appuser

EXPOSE 8000
HEALTHCHECK --interval=20s --timeout=5s --start-period=25s --retries=5 \
  CMD python -c "import urllib.request; urllib.request.urlopen('http://127.0.0.1:8000/health', timeout=3)"

CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
