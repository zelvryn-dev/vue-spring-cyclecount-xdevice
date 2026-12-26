"""PostgreSQL and Spring Boot REST API verification helpers."""

from __future__ import annotations

import base64
import hashlib
import os
import re
from typing import Any

import pg8000.native
import requests

API_BASE_URL = os.environ.get("API_BASE_URL", "http://backend:8080").rstrip("/")
PG_HOST = os.environ.get("PG_HOST", "postgres")
PG_PORT = int(os.environ.get("PG_PORT", "5432"))
PG_DB = os.environ.get("PG_DB", "cyclecount")
PG_USER = os.environ.get("PG_USER", "cyclecount")
PG_PASSWORD = os.environ.get("PG_PASSWORD", "cyclecount")

# Minimal valid 1x1 PNG binary fixture (synthetic, 68 bytes)
TINY_PNG_BYTES = base64.b64decode(
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+a8m0AAAAASUVORK5CYII="
)


def pg_connect() -> pg8000.native.Connection:
    return pg8000.native.Connection(
        user=PG_USER,
        password=PG_PASSWORD,
        host=PG_HOST,
        port=PG_PORT,
        database=PG_DB,
    )


def fetch_item_db_state(item_id: int) -> dict[str, Any]:
    conn = pg_connect()
    try:
        rows = conn.run(
            """
            SELECT c.id, b.bin_code, s.sku_code, c.expected_qty, c.counted_qty,
                   c.status, c.notes, c.version, c.updated_by
            FROM cycle_count_items c
            JOIN warehouse_bins b ON b.id = c.bin_id
            JOIN skus s ON s.id = c.sku_id
            WHERE c.id = :item_id
            """,
            item_id=item_id,
        )
        assert rows, f"No cycle_count_items row found for id={item_id}"
        row = rows[0]
        return {
            "id": row[0],
            "bin_code": row[1],
            "sku_code": row[2],
            "expected_qty": row[3],
            "counted_qty": row[4],
            "status": row[5],
            "notes": row[6],
            "version": row[7],
            "updated_by": row[8],
        }
    finally:
        conn.close()


def count_sync_rows_for_op(client_op_id: str) -> list[tuple[str, int]]:
    """Discover any public table with a client_op_id column and count matching rows."""
    conn = pg_connect()
    try:
        tables = conn.run(
            """
            SELECT table_name
            FROM information_schema.columns
            WHERE table_schema = 'public' AND column_name = 'client_op_id'
            ORDER BY table_name
            """
        )
        results: list[tuple[str, int]] = []
        for (table_name,) in tables:
            assert re.fullmatch(r"[A-Za-z_][A-Za-z0-9_]*", table_name)
            cnt = conn.run(
                f"SELECT COUNT(*) FROM {table_name} WHERE client_op_id = :op_id",
                op_id=client_op_id,
            )[0][0]
            results.append((table_name, int(cnt)))
        return results
    finally:
        conn.close()


def compute_seed_sha256() -> str:
    """Compute a deterministic SHA-256 digest of seeded warehouse tables."""
    conn = pg_connect()
    try:
        hasher = hashlib.sha256()
        queries = [
            "SELECT id, sku_code, sku_name, category, uom, unit_cost_cents, created_at::text FROM skus ORDER BY id",
            "SELECT id, bin_code, zone, aisle, rack, level, bin_status, created_at::text FROM warehouse_bins ORDER BY id",
            (
                "SELECT id, bin_id, sku_id, expected_qty, counted_qty, status, notes, version, "
                "updated_by, updated_at::text FROM cycle_count_items ORDER BY id"
            ),
        ]
        for query in queries:
            for row in conn.run(query):
                hasher.update(("|".join("" if v is None else str(v) for v in row) + "\n").encode("utf-8"))
        return hasher.hexdigest()
    finally:
        conn.close()


def api_get(path: str, **kwargs: Any) -> requests.Response:
    return requests.get(f"{API_BASE_URL}{path}", timeout=15, **kwargs)


def api_put(path: str, **kwargs: Any) -> requests.Response:
    return requests.put(f"{API_BASE_URL}{path}", timeout=15, **kwargs)


def api_post(path: str, **kwargs: Any) -> requests.Response:
    return requests.post(f"{API_BASE_URL}{path}", timeout=15, **kwargs)
