# Warehouse Cycle-Count Cross-Device Adaptation & Offline Sync

## Background

The starting workspace in `workspace/` contains a working **desktop-only** Warehouse CycleCount Console built with:

- **Frontend (`workspace/frontend/`)**: Vue 3.5.13, Pinia 2.2.8, Vite 6.0.3 (served behind Nginx 1.27).
- **Backend (`workspace/backend/`)**: Spring Boot 3.3.5 (Java 21), Spring JDBC, Flyway migrations, PostgreSQL 16.
- **Deterministic Seed (`seed=202607884`)**: Flyway `V1__init_and_seed.sql` seeds **80 warehouse bins**, **120 SKUs**, and **120 cycle-count items**.

Right now, the desktop workflow (`1280x800`) works end to end: wide multi-column inventory grid, row selection checkboxes with batch approval (`POST /api/counts/batch-approve`), keyboard navigation shortcuts (`J`/`K`/`Enter`), direct count updates (`PUT /api/counts/{id}`), and damage-photo uploads (`POST /api/counts/{id}/photos`).

Warehouse staff now need to carry phones (`390x844`) and tablets (`768x1024`) into warehouse aisles with intermittent Wi-Fi, without breaking any existing desktop supervisor workflows or APIs.

## Requirements

### 1. Responsive Cross-Device Layout (`390x844`, `768x1024`, `1280x800`)

- **Mobile (`390x844`) and Tablet (`768x1024`)**:
  - Replace the wide desktop table with responsive **bin cards** (single column on mobile, multi-column card grid on tablet).
  - Enforce zero horizontal page overflow (`document.documentElement.scrollWidth <= window.innerWidth` and `document.body.scrollWidth <= window.innerWidth`).
  - Do **not** fake zero overflow by clipping a wide table with `overflow: hidden`. Every visible bin card, code, SKU summary, action control, and open drawer must fit cleanly inside `[0, window.innerWidth]` without horizontal clipping.
- **Desktop (`1280x800`)**:
  - Preserve the full multi-column table (`table.count-table`), row checkboxes, `Approve Selected` batch approval, `J` / `K` / `Enter` keyboard shortcuts, and all existing Spring Boot REST endpoints (`GET /api/counts`, `GET /api/counts/{id}`, `PUT /api/counts/{id}`, `POST /api/counts/batch-approve`, `GET/POST /api/counts/{id}/photos`).

### 2. Touch-Safe Controls (`>= 44x44 CSS px`) & Safe-Area Photo Upload

- On mobile (`390x844`) and tablet (`768x1024`), convert hover-only compact row actions into always-visible touch controls with minimum hit targets of **44x44 CSS px** (`getBoundingClientRect().width >= 44` and `height >= 44`), visibly rendered (`opacity >= 0.9`) without hover and unclipped in the viewport.
- Count editing and action drawers/dialogs opened on mobile and tablet must fit inside the viewport without clipping, and their primary/cancel controls must meet the `>= 44x44 CSS px` touch floor.
- Damage-photo upload on mobile (`390x844`) must respect mobile safe-area insets (for example via `env(safe-area-inset-bottom)` / CSS custom property fallback padding such as `var(--safe-area-bottom, 0px)` and sufficient bottom clearance) so the file input, damage note field, and Upload Photo submit control remain completely reachable and tappable above the bottom home-indicator zone.

### 3. Offline Aisle Draft Sync & Optimistic 409 Conflict Merge

- **Offline Draft Persistence**:
  - When a user edits a bin count while offline (or when the API is unreachable), persist the draft mutation in durable browser storage (such as `localStorage` or `IndexedDB`) alongside a cached snapshot of loaded bin counts so queued drafts survive full page reloads while disconnected.
  - Display clear visual status showing queued offline draft counts and allow automatic flush on `online` reconnect (plus an accessible manual sync trigger such as `Sync Now`).
- **Backend Idempotent Sync Endpoint (`POST /api/counts/sync`)**:
  - Add a Flyway migration (for example `V2__offline_sync.sql`) creating a persistent deduplication table with a `UNIQUE` constraint on `client_op_id`.
  - Implement `POST /api/counts/sync` accepting JSON:
    ```json
    {
      "client_op_id": "op-unique-id",
      "count_item_id": 12,
      "counted_qty": 45,
      "notes": "aisle recount",
      "expected_version": 1,
      "operator_id": "mobile-counter-01"
    }
    ```
  - **Idempotency**: Replaying a previously applied `client_op_id` must return `200 OK` without mutating the item again, without incrementing `version` a second time, and without inserting duplicate rows into PostgreSQL.
  - **Optimistic Concurrency (`expected_version`)**: If `expected_version` does not match the item's current `version` in PostgreSQL, reject the write without modifying the item or recording a completed sync operation, and return **HTTP `409 Conflict`** with the current server version and server item state (`server_version`, `server_item`, `expected_version`, `submitted`).
- **409 Conflict Merge UI**:
  - When flushing an offline draft receives HTTP `409 Conflict`, do not silently discard or overwrite the draft.
  - Open an accessible conflict merge dialog (`role="dialog"`) displaying **both** the local draft count and the server's current count/version, with `>= 44x44 CSS px` touch resolution controls:
    - **Keep Server**: Discard the local draft and adopt the latest server item state.
    - **Use My Draft** (or apply merged count): Retry `POST /api/counts/sync` with a fresh `client_op_id` and `expected_version` set to the latest `server_version`, persisting the resolved count cleanly.

## Constraints

- Do not add external network dependencies; the grading environment runs offline with pre-baked Maven `.m2` and npm caches.
- Any clean technical approach that satisfies the behavioral contract is valid (for example, CSS media queries or container queries; `localStorage` or `IndexedDB`).
