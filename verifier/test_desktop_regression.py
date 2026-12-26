"""Desktop 1280x800 regression tests and baseline Spring Boot API contracts."""

from __future__ import annotations

import hashlib
import re

from helpers import (
    TINY_PNG_BYTES,
    api_get,
    api_post,
    assert_no_horizontal_overflow,
    fetch_item_db_state,
    open_app_page,
    pg_connect,
)


def test_seeded_inventory_counts_and_api_summary() -> None:
    conn = pg_connect()
    try:
        bins_count = conn.run("SELECT COUNT(*) FROM warehouse_bins")[0][0]
        skus_count = conn.run("SELECT COUNT(*) FROM skus")[0][0]
        items_count = conn.run("SELECT COUNT(*) FROM cycle_count_items")[0][0]
    finally:
        conn.close()

    assert bins_count == 80, f"Expected 80 bins, got {bins_count}"
    assert skus_count == 120, f"Expected 120 SKUs, got {skus_count}"
    assert items_count == 120, f"Expected 120 cycle-count items, got {items_count}"

    resp = api_get("/api/counts?page=0&size=50")
    assert resp.status_code == 200, resp.text
    payload = resp.json()
    assert payload["summary"]["totalBins"] == 80
    assert payload["summary"]["totalSkus"] == 120
    assert payload["summary"]["totalItems"] == 120
    assert len(payload["items"]) == 50


def test_desktop_table_keyboard_shortcuts_j_k_enter() -> None:
    initial_row2 = fetch_item_db_state(2)

    with open_app_page(1280, 800, has_touch=False) as (_ctx, page):
        assert_no_horizontal_overflow(page, 1280)

        table = page.locator("table.count-table")
        assert table.is_visible(), "Desktop 1280x800 must render the multi-column count table"

        rows = table.locator("tbody tr")
        assert rows.count() >= 10
        assert rows.nth(0).get_attribute("data-active") == "true"

        page.keyboard.press("j")
        assert rows.nth(1).get_attribute("data-active") == "true"

        page.keyboard.press("j")
        assert rows.nth(2).get_attribute("data-active") == "true"

        page.keyboard.press("k")
        assert rows.nth(1).get_attribute("data-active") == "true"

        page.keyboard.press("Enter")
        dialog = page.get_by_role("dialog")
        dialog.wait_for(state="visible")
        assert initial_row2["bin_code"] in dialog.inner_text()

        new_qty = (initial_row2["expected_qty"] or 25) + 4
        qty_input = dialog.get_by_label(re.compile(r"counted quantity", re.I))
        qty_input.fill(str(new_qty))
        notes_input = dialog.get_by_label(re.compile(r"notes", re.I))
        notes_input.fill("Desktop shortcut verified")

        dialog.get_by_role("button", name=re.compile(r"save", re.I)).click()
        dialog.wait_for(state="hidden")

    updated = fetch_item_db_state(2)
    assert updated["counted_qty"] == new_qty
    assert updated["status"] == "COUNTED"
    assert updated["version"] == initial_row2["version"] + 1


def test_desktop_batch_approve_workflow() -> None:
    item_a = fetch_item_db_state(3)
    item_b = fetch_item_db_state(6)
    assert item_a["status"] == "COUNTED"
    assert item_b["status"] == "COUNTED"

    with open_app_page(1280, 800, has_touch=False) as (_ctx, page):
        cb_a = page.get_by_label(f"Select {item_a['bin_code']} {item_a['sku_code']}")
        cb_b = page.get_by_label(f"Select {item_b['bin_code']} {item_b['sku_code']}")
        cb_a.check()
        cb_b.check()

        approve_btn = page.get_by_role("button", name=re.compile(r"approve selected", re.I))
        assert approve_btn.is_enabled()
        approve_btn.click()

        page.wait_for_selector("text=Approved 2 item(s)")

    after_a = fetch_item_db_state(3)
    after_b = fetch_item_db_state(6)
    assert after_a["status"] == "APPROVED"
    assert after_b["status"] == "APPROVED"


def test_desktop_damage_photo_api_metadata_roundtrip() -> None:
    resp = api_post(
        "/api/counts/10/photos",
        files={"file": ("pallet-dent.png", TINY_PNG_BYTES, "image/png")},
        data={"damageNote": "Crushed corner on pallet", "uploadedBy": "desktop-clerk"},
    )
    assert resp.status_code == 201, resp.text
    body = resp.json()
    expected_sha = hashlib.sha256(TINY_PNG_BYTES).hexdigest()
    assert body["fileName"] == "pallet-dent.png"
    assert body["sizeBytes"] == len(TINY_PNG_BYTES)
    assert body["sha256Hex"] == expected_sha

    list_resp = api_get("/api/counts/10/photos")
    assert list_resp.status_code == 200
    photos = list_resp.json()
    assert any(p["sha256Hex"] == expected_sha for p in photos)
