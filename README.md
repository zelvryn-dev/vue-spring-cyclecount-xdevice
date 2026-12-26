# Warehouse Cycle-Count Cross-Device Benchmark (`vue_spring_cyclecount_xdevice`)

Full-stack benchmark task adapting a desktop-only Vue 3 + Spring Boot 3 + PostgreSQL 16 warehouse cycle-count application to mobile (`390x844`), tablet (`768x1024`), and desktop (`1280x800`) viewports with `>=44x44 CSS px` touch targets, safe-area damage-photo upload, durable offline draft sync with idempotent `client_op_id` deduplication, and HTTP `409 Conflict` merge resolution.

## Layout

- `task.yaml`, `instruction.md`: Task metadata and engineering requirements.
- `docker-compose.yml`, `docker/`: Pinned offline stack (`eclipse-temurin:21-jdk-alpine`, `node:22-alpine`, `nginx:1.27-alpine`, `postgres:16-alpine`, `python:3.12-slim` + Playwright 1.49.1).
- `workspace/`: Desktop-only baseline (`workspace/backend/` Spring Boot 3.3.5 + Flyway `seed=202607884` with 80 bins and 120 SKUs; `workspace/frontend/` Vue 3.5.13 + Pinia 2.2.8 + Vite 6.0.3).
- `solution/`: Reference solution (`solve.sh`, `reference.patch`) using CSS media queries + `localStorage`, plus a second distinct valid implementation (`solution/alt_impl/`) using CSS container queries + `IndexedDB`.
- `verifier/`: Behavior-only Playwright + API + PostgreSQL verification suite (`run_verifier.sh`, `test_viewports_playwright.py`, `test_offline_sync.py`, `test_desktop_regression.py`).
- `audit/`: Reproducible logs (`nop_result.txt`, `oracle_result.txt`, `alt_impl_result.txt`, `partial_fail_result.txt`, `cold_build_repro.txt`, `compliance_scan.txt`, `spdx_inventory.json`, `SHA256SUMS`).

## Quick Start

```bash
# 1. Verify desktop-only baseline (expected non-zero exit: desktop passes, mobile/offline fail)
bash verifier/run_verifier.sh verify

# 2. Apply reference solution and verify (expected exit 0)
bash solution/solve.sh
bash verifier/run_verifier.sh verify

# 3. Verify 2x cold Docker build and deterministic Flyway seed SHA-256
bash verifier/run_verifier.sh cold-repro
```
