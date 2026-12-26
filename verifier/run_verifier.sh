#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PROJECT_NAME="${COMPOSE_PROJECT_NAME:-ch20884}"
MODE="${1:-verify}"

compose() {
  docker compose -p "$PROJECT_NAME" -f "$ROOT_DIR/docker-compose.yml" "$@"
}

run_pytest_suite() {
  compose --profile verify run --rm verifier \
    -v --tb=short -o cache_dir=/tmp/pytest_cache \
    /verifier/test_desktop_regression.py \
    /verifier/test_viewports_playwright.py \
    /verifier/test_offline_sync.py
}

compute_seed_hash() {
  compose --profile verify run --rm --entrypoint python3 verifier \
    -c "from helpers import compute_seed_sha256; print(compute_seed_sha256())"
}

case "$MODE" in
  verify)
    echo "[verifier] Starting stack (project=$PROJECT_NAME)..."
    compose down -v --remove-orphans >/dev/null 2>&1 || true
    compose up -d --wait postgres frontend-builder backend nginx
    SEED_HASH="$(compute_seed_hash)"
    echo "[verifier] Flyway seed=202607884 SHA-256: $SEED_HASH"
    set +e
    run_pytest_suite
    RC=$?
    set -e
    compose down -v --remove-orphans >/dev/null 2>&1 || true
    exit "$RC"
    ;;
  cold-repro)
    echo "[verifier] Running 2x clean --no-cache Docker cold build & seed SHA-256 repro..."
    HASHES=()
    for run in 1 2; do
      echo "[verifier] Cold build #$run..."
      compose down -v --remove-orphans >/dev/null 2>&1 || true
      compose --profile verify build --no-cache
      compose up -d --wait postgres frontend-builder backend nginx
      H="$(compute_seed_hash)"
      echo "[verifier] Cold build #$run Flyway seed SHA-256: $H"
      HASHES+=("$H")
      compose down -v --remove-orphans >/dev/null 2>&1 || true
    done
    if [ "${HASHES[0]}" != "${HASHES[1]}" ]; then
      echo "[verifier] ERROR: Seed SHA-256 mismatch: ${HASHES[0]} vs ${HASHES[1]}" >&2
      exit 1
    fi
    echo "[verifier] PASS: Both cold builds produced identical seed SHA-256 (${HASHES[0]})"
    ;;
  seed-hash)
    compute_seed_hash
    ;;
  *)
    echo "Usage: $0 [verify|cold-repro|seed-hash]" >&2
    exit 2
    ;;
esac
