FROM python:3.12-slim AS wheelbuilder

WORKDIR /build
COPY verifier/requirements.txt /build/requirements.txt

RUN pip wheel --no-cache-dir --wheel-dir /opt/wheelhouse -r /build/requirements.txt

FROM python:3.12-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PIP_DISABLE_PIP_VERSION_CHECK=1 \
    PLAYWRIGHT_BROWSERS_PATH=/ms-playwright

RUN apt-get update && \
    apt-get install -y --no-install-recommends \
      ca-certificates \
      libnss3 \
      libnspr4 \
      libatk1.0-0 \
      libatk-bridge2.0-0 \
      libcups2 \
      libdrm2 \
      libdbus-1-3 \
      libxkbcommon0 \
      libxcomposite1 \
      libxdamage1 \
      libxfixes3 \
      libxrandr2 \
      libgbm1 \
      libasound2t64 \
      libpango-1.0-0 \
      libcairo2 \
      libatspi2.0-0 \
      libxshmfence1 \
      libx11-6 \
      libx11-xcb1 \
      libxcb1 \
      libxext6 \
      libglib2.0-0 \
      fonts-liberation \
      fonts-dejavu-core && \
    rm -rf /var/lib/apt/lists/*

COPY --from=wheelbuilder /opt/wheelhouse /opt/wheelhouse
COPY verifier/requirements.txt /tmp/requirements.txt

RUN pip install --no-cache-dir --no-index --find-links=/opt/wheelhouse -r /tmp/requirements.txt \
    && rm -f /tmp/requirements.txt \
    && playwright install chromium

WORKDIR /verifier
COPY verifier/ /verifier/

ENTRYPOINT ["pytest"]
