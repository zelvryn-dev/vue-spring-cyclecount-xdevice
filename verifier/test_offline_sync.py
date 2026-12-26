"""Behavior-only offline draft sync, DB idempotency, and 409 conflict merge UI tests."""

from __future__ import annotations

import json
import re
import uuid

from helpers import (
    api_post,
    api_put,
    assert_touch_control_valid,
    count_sync_rows_for_op,
    fetch_item_db_state,
    inspect_element_geometry,
    open_app_page,
)


def _flush_on_reconnect(page, *, restore_ctx=None, expected_status: int) -> None:
    """Reconnect and verify POST /api/counts/sync for both auto-flush and manual-flush UIs."""
    seen: list[int] = []

    def _on_response(resp) -> None:
        if "/api/counts/sync" in resp.url and resp.request.method == "POST":
            seen.append(resp.status)

    page.on("response", _on_response)
    try:
        if restore_ctx is not None:
            restore_ctx.set_offline(False)
        page.evaluate("window.dispatchEvent(new Event('online'))")
        page.wait_for_timeout(450)
        if not seen:
            sync_btn = page.get_by_role("button", name=re.compile(r"sync now|flush|retry sync", re.I))
            if sync_btn.count() > 0 and sync_btn.first.is_visible() and sync_btn.first.is_enabled():
                sync_btn.first.click()
        elapsed = 0
        while not seen and elapsed < 10000:
            page.wait_for_timeout(100)
            elapsed += 100
        assert seen, "Expected POST /api/counts/sync response after reconnect"
        assert seen[0] == expected_status, f"Expected HTTP {expected_status} from /api/counts/sync, got {seen}"
    finally:
        page.remove_listener("response", _on_response)


def test_sync_api_idempotent_replay_prevents_duplicates() -> None:
    initial = fetch_item_db_state(4)
    op_id = f"op-idemp-{uuid.uuid4().hex[:12]}"
    new_qty = (initial["expected_qty"] or 30) + 7

    payload = {
        "client_op_id": op_id,
        "count_item_id": 4,
        "counted_qty": new_qty,
        "notes": "Idempotent replay check",
        "expected_version": initial["version"],
        "operator_id": "mobile-counter-01",
    }

    r1 = api_post("/api/counts/sync", json=payload)
    assert r1.status_code == 200, f"First sync failed: {r1.status_code} {r1.text}"
    after_first = fetch_item_db_state(4)
    assert after_first["counted_qty"] == new_qty
    assert after_first["version"] == initial["version"] + 1

    # Replay the exact same client_op_id twice: must succeed idempotently without bumping version or dup rows
    for attempt in (2, 3):
        replay = api_post("/api/counts/sync", json=payload)
        assert replay.status_code == 200, (
            f"Replay #{attempt} must return 200 idempotently, got {replay.status_code}: {replay.text}"
        )
        after_replay = fetch_item_db_state(4)
        assert after_replay["version"] == initial["version"] + 1, (
            f"Duplicate replay mutated version from {initial['version'] + 1} to {after_replay['version']}"
        )
        assert after_replay["counted_qty"] == new_qty

    op_tables = count_sync_rows_for_op(op_id)
    assert op_tables, "Expected a PostgreSQL table storing client_op_id for idempotent dedup"
    for table_name, row_count in op_tables:
        assert row_count == 1, f"Expected exactly 1 row in {table_name} for {op_id}, found {row_count}"


def test_sync_api_version_conflict_returns_409_with_server_state() -> None:
    initial = fetch_item_db_state(9)
    server_qty = (initial["expected_qty"] or 40) + 11

    put_resp = api_put(
        "/api/counts/9",
        json={"countedQty": server_qty, "notes": "Concurrent supervisor edit", "operatorId": "supervisor-01"},
    )
    assert put_resp.status_code == 200, put_resp.text
    bumped = fetch_item_db_state(9)
    assert bumped["version"] == initial["version"] + 1

    stale_resp = api_post(
        "/api/counts/sync",
        json={
            "client_op_id": f"op-stale-{uuid.uuid4().hex[:12]}",
            "count_item_id": 9,
            "counted_qty": server_qty - 5,
            "notes": "Stale mobile draft",
            "expected_version": initial["version"],
            "operator_id": "mobile-counter-02",
        },
    )
    assert stale_resp.status_code == 409, f"Expected 409 Conflict, got {stale_resp.status_code}: {stale_resp.text}"
    body = stale_resp.json()
    body_text = json.dumps(body)
    assert str(bumped["version"]) in body_text, f"409 payload must include server version: {body}"
    assert str(server_qty) in body_text, f"409 payload must include server counted quantity: {body}"

    unchanged = fetch_item_db_state(9)
    assert unchanged["counted_qty"] == server_qty
    assert unchanged["version"] == bumped["version"]


def test_offline_draft_survives_reload_and_flushes_to_sync() -> None:
    target = fetch_item_db_state(5)
    target_bin = target["bin_code"]
    draft_qty = (target["expected_qty"] or 50) + 13
    sync_requests: list[dict] = []

    with open_app_page(390, 844, has_touch=True) as (ctx, page):
        def _capture_sync(request) -> None:
            if request.method == "POST" and "/api/counts/sync" in request.url:
                try:
                    sync_requests.append(request.post_data_json or {})
                except Exception:
                    sync_requests.append({})

        page.on("request", _capture_sync)

        ctx.set_offline(True)
        edit_btn = page.get_by_role(
            "button",
            name=re.compile(rf"(count|edit|actions).*{re.escape(target_bin)}|{re.escape(target_bin)}.*(count|edit|actions)", re.I),
        ).first
        edit_btn.click()

        drawer = page.get_by_role("dialog").first
        drawer.wait_for(state="visible")
        drawer.get_by_label(re.compile(r"counted quantity", re.I)).fill(str(draft_qty))
        drawer.get_by_label(re.compile(r"notes", re.I)).fill("Offline aisle scan")
        drawer.get_by_role("button", name=re.compile(r"save", re.I)).click()
        drawer.wait_for(state="hidden")

        assert fetch_item_db_state(5)["version"] == target["version"]

        # Reload app shell while /api/** stays disconnected: draft must survive full reload
        page.route("**/api/**", lambda route: route.abort("internetdisconnected"))
        ctx.set_offline(False)
        page.reload(wait_until="domcontentloaded")
        page.locator(f"text={target_bin} >> visible=true").first.wait_for(state="visible")
        page.locator(f"text={draft_qty} >> visible=true").first.wait_for(state="visible")
        assert re.search(r"offline|queued|pending sync|1\s+draft|1\s+pending", page.content(), re.I), (
            "Expected visible queued/offline draft indicator after reload"
        )

        # Reconnect backend network and verify POST /api/counts/sync flush
        page.unroute("**/api/**")
        _flush_on_reconnect(page, expected_status=200)

    assert sync_requests, "Expected frontend to flush offline draft via POST /api/counts/sync"
    first_req = sync_requests[0]
    assert first_req.get("client_op_id"), f"POST /api/counts/sync missing client_op_id: {first_req}"
    assert first_req.get("expected_version") == target["version"], (
        f"POST /api/counts/sync missing expected_version={target['version']}: {first_req}"
    )

    synced = fetch_item_db_state(5)
    assert synced["counted_qty"] == draft_qty
    assert synced["version"] == target["version"] + 1


def test_offline_409_conflict_merge_ui_end_to_end() -> None:
    target = fetch_item_db_state(7)
    target_bin = target["bin_code"]
    local_qty = (target["expected_qty"] or 60) + 9
    server_qty = (target["expected_qty"] or 60) + 21

    with open_app_page(390, 844, has_touch=True) as (ctx, page):
        ctx.set_offline(True)

        edit_btn = page.get_by_role(
            "button",
            name=re.compile(rf"(count|edit|actions).*{re.escape(target_bin)}|{re.escape(target_bin)}.*(count|edit|actions)", re.I),
        ).first
        edit_btn.click()

        drawer = page.get_by_role("dialog").first
        drawer.wait_for(state="visible")
        drawer.get_by_label(re.compile(r"counted quantity", re.I)).fill(str(local_qty))
        drawer.get_by_label(re.compile(r"notes", re.I)).fill("Mobile draft before conflict")
        drawer.get_by_role("button", name=re.compile(r"save", re.I)).click()
        drawer.wait_for(state="hidden")

        # Concurrent server update bumps version from V -> V+1
        put_resp = api_put(
            "/api/counts/7",
            json={"countedQty": server_qty, "notes": "Server concurrent edit", "operatorId": "supervisor-02"},
        )
        assert put_resp.status_code == 200, put_resp.text

        # Mobile reconnects -> POST /api/counts/sync returns 409 -> conflict merge UI opens
        _flush_on_reconnect(page, restore_ctx=ctx, expected_status=409)

        conflict_dialog = page.get_by_role("dialog", name=re.compile(r"conflict|merge|409", re.I)).first
        conflict_dialog.wait_for(state="visible", timeout=10000)

        geo = inspect_element_geometry(page, conflict_dialog)
        assert geo["left"] >= -1.0 and geo["right"] <= 391.0, f"Conflict dialog overflows 390px: {geo}"

        dialog_text = conflict_dialog.inner_text()
        assert str(local_qty) in dialog_text, f"Conflict UI must display local draft qty {local_qty}: {dialog_text}"
        assert str(server_qty) in dialog_text, f"Conflict UI must display server qty {server_qty}: {dialog_text}"

        keep_server_btn = conflict_dialog.get_by_role("button", name=re.compile(r"keep server", re.I)).first
        use_draft_btn = conflict_dialog.get_by_role(
            "button", name=re.compile(r"use (my )?draft|apply|keep local|overwrite", re.I)
        ).first
        assert_touch_control_valid(page, keep_server_btn, 390, min_size=44.0, label="Keep Server button")
        assert_touch_control_valid(page, use_draft_btn, 390, min_size=44.0, label="Use Draft button")

        # Resolve conflict by applying the local draft against server version V+1 -> V+2
        with page.expect_response(
            lambda r: "/api/counts/sync" in r.url and r.request.method == "POST",
            timeout=10000,
        ) as resolve_resp:
            use_draft_btn.click()
        assert resolve_resp.value.status == 200
        conflict_dialog.wait_for(state="hidden", timeout=10000)

    resolved = fetch_item_db_state(7)
    assert resolved["counted_qty"] == local_qty
    assert resolved["version"] == target["version"] + 2
