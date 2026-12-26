# License and Provenance Statement

## Task Identification

| Field | Value |
| --- | --- |
| Task ID | `vue_spring_cyclecount_xdevice` |
| Track / Category | `B5 / fullstack-cross-device (hard)` |
| Repository | `vue_spring_cyclecount_xdevice` |
| Delivery Date (UTC) | `2026-12-26` |
| Contributor | `ZelvrynSolver` |

## Originality and Provenance

All task specifications, starting workspace scaffolds (Spring Boot 3.3.5 backend, Flyway `seed=202607884` synthetic dataset generating 80 warehouse bins, 120 SKUs, and 120 cycle-count items, Vue 3.5.13 + Pinia 2.2.8 frontend), reference solutions (`solution/reference.patch` and `solution/solve.sh`), alternative valid implementation (`solution/alt_impl/`), behavior-only Playwright and API verifiers, and Docker infrastructure in this repository were authored clean-room by the contributor specifically for this task delivery.

This delivery was not created by stripping implementations from an existing third-party repository or re-packaging confidential employer, client, or proprietary source code. All warehouse bin codes, SKU names, cycle-count quantities, synthetic PNG photo bytes, operator identifiers, and audit logs are synthetic and generated deterministically from `seed=202607884`.

## License Grant and AI Training / Evaluation Rights

All original materials in this repository are licensed under the MIT License (full text below).

In addition to the permissions in the MIT License, the contributor grants the commissioning party, the platform, and their designated licensees a perpetual, irrevocable, worldwide, non-exclusive, royalty-free, transferable, and sublicensable license to use, copy, store, distribute, publicly display, modify, adapt, translate, reformat, and create derivative works from all original materials in this repository for:

- Training, pre-training, post-training, fine-tuning, reinforcement learning, and distillation of artificial intelligence and machine learning models.
- Automated and human benchmark evaluation, scoring, calibration, and safety or anti-cheat auditing.
- Redaction, re-packaging, synthetic augmentation, and incorporation into internal or commercial benchmark datasets.

## Data Hygiene and Compliance Attestation

Before delivery, the repository was scanned with automated license, secret, and PII checks (`audit/compliance_scan.txt` and `audit/spdx_inventory.json`). The contributor attests that this repository contains:

- No real production data, customer or warehouse inventory records, or internal corporate logs.
- No live credentials, API tokens, cloud access keys, GitHub personal access tokens, or private cryptographic keys.
- No real personal identifying information (including real phone numbers, national ID numbers, physical addresses, or private emails).
- No unauthorized third-party proprietary code, paid assets without redistribution rights, or copyleft dependencies (zero GPL, AGPL, SSPL, LGPL, or unknown copyleft runtime dependencies).

## Third-Party Dependencies and Assets

All external packages and container base images used in this repository are permissive and documented below. See `audit/spdx_inventory.json` for the machine-readable inventory.

| Component | Version | Ecosystem | SPDX License | Source URL | Usage Scope |
| --- | --- | --- | --- | --- | --- |
| `spring-boot-starter-parent` / `web` / `jdbc` / `validation` / `actuator` / `log4j2` | `3.3.5` | `maven` | `Apache-2.0` | `https://spring.io/projects/spring-boot` | Backend runtime |
| `flyway-core` / `flyway-database-postgresql` | `10.10.0` (Boot 3.3.5 managed) | `maven` | `Apache-2.0` | `https://github.com/flyway/flyway` | Database migrations |
| `org.postgresql:postgresql` | `42.7.4` (Boot 3.3.5 managed) | `maven` | `BSD-2-Clause` | `https://jdbc.postgresql.org/` | JDBC PostgreSQL driver |
| `vue` | `3.5.13` | `npm` | `MIT` | `https://github.com/vuejs/core` | Frontend SPA framework |
| `pinia` | `2.2.8` | `npm` | `MIT` | `https://github.com/vuejs/pinia` | Frontend state management |
| `vite` | `6.0.3` | `npm` | `MIT` | `https://github.com/vitejs/vite` | Frontend build tooling |
| `@vitejs/plugin-vue` | `5.2.1` | `npm` | `MIT` | `https://github.com/vitejs/vite-plugin-vue` | Vue SFC Vite plugin |
| `playwright` | `1.49.1` | `pypi` | `Apache-2.0` | `https://github.com/microsoft/playwright-python` | Verifier browser automation |
| `pytest` | `8.3.4` | `pypi` | `MIT` | `https://github.com/pytest-dev/pytest` | Verifier test runner |
| `requests` | `2.32.3` | `pypi` | `Apache-2.0` | `https://github.com/psf/requests` | Verifier HTTP client |
| `pg8000` | `1.31.2` | `pypi` | `BSD-3-Clause` | `https://github.com/tlocke/pg8000` | Verifier PostgreSQL client |
| `postgres` | `16-alpine` | `docker` | `PostgreSQL` | `https://hub.docker.com/_/postgres` | Database container |
| `nginx` | `1.27-alpine` | `docker` | `BSD-2-Clause` | `https://hub.docker.com/_/nginx` | Frontend static & reverse proxy |
| `node` | `22-alpine` | `docker` | `MIT` | `https://hub.docker.com/_/node` | Frontend build container |
| `eclipse-temurin` | `21-jdk-alpine` | `docker` | `GPL-2.0-with-classpath-exception` (JDK runtime image) | `https://hub.docker.com/_/eclipse-temurin` | JVM build & runtime container |
| `python` | `3.12-slim` | `docker` | `PSF-2.0` | `https://hub.docker.com/_/python` | Verifier runtime container |

## Verification Artifacts

- `audit/nop_result.txt`: Unpatched baseline verification log (desktop regressions pass; mobile/tablet/offline/409 fail, exit non-zero).
- `audit/oracle_result.txt`: Reference solution (`solution/solve.sh`, CSS media queries + `localStorage`) full verification log (exit 0).
- `audit/alt_impl_result.txt`: Second valid implementation (`solution/alt_impl/apply_alt.sh`, CSS container queries + `IndexedDB`) full verification log (exit 0).
- `audit/partial_fail_result.txt`: Anti-cheat and incomplete-solution matrix (`overflow: hidden` cheat, CSS-only patch, and dup-replay bug all fail, exit non-zero).
- `audit/cold_build_repro.txt`: 2x clean `docker compose -p ch20884 build --no-cache` logs confirming identical Flyway `seed=202607884` SHA-256 across both builds.
- `audit/compliance_scan.txt` and `audit/spdx_inventory.json`: Automated license policy, secret regex, and PII scan summary (zero findings).
- `audit/SHA256SUMS`: Deterministic SHA-256 integrity manifest verified by `sha256_manifest.py verify`.

## MIT License

Copyright (c) 2026 ZelvrynSolver

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
