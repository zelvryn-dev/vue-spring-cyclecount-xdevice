"""Behavior-only multi-viewport, touch-target, anti-clipping, and safe-area photo tests."""

from __future__ import annotations

import re

import pytest

from helpers import (
    TINY_PNG_BYTES,
    api_get,
    assert_no_horizontal_overflow,
    assert_touch_control_valid,
    fetch_item_db_state,
    inspect_element_geometry,
    open_app_page,
)


def _assert_responsive_cards_not_overflow_cheated(page, viewport_width: int) -> None:
    assert_no_horizontal_overflow(page, viewport_width)

    # Wide desktop table must be replaced by cards (not merely clipped by overflow:hidden)
    desktop_table = page.locator("table.count-table")
    if desktop_table.count() > 0:
        assert not desktop_table.first.is_visible(), (
            f"Wide desktop table must be replaced by responsive cards at {viewport_width}px"
        )

    # Verify bin items visibly render as unclipped cards within [0, viewport_width]
    card_locator = page.locator(
        "[data-bin-card], article[data-bin-code], [role='article'][data-bin-code]"
    ).locator("visible=true")
    if card_locator.count() == 0:
        # Fallback behavior-only lookup: card elements visibly holding seeded bin codes
        card_locator = page.locator("article, li, [role='listitem']").filter(
            has_text=re.compile(r"A01-R0[12]-L[12]")
        ).locator("visible=true")
    assert card_locator.count() >= 4, "Expected visible responsive bin cards for seeded bins"

    checked = 0
    for code in ("A01-R01-L1", "A01-R01-L2", "A01-R02-L1", "A01-R02-L2"):
        marker = page.locator(f"text={code} >> visible=true").first
        geo = inspect_element_geometry(page, marker)
        assert geo["display"] != "none" and geo["visibility"] != "hidden"
        assert geo["left"] >= -1.0 and geo["right"] <= viewport_width + 1.0, (
            f"Bin code {code} overflows viewport {viewport_width}px: {geo}"
        )
        assert not geo["clippedHorizontally"], f"Bin code {code} is clipped by overflow:hidden: {geo}"
        checked += 1
    assert checked == 4


@pytest.mark.parametrize("viewport", [(390, 844), (768, 1024)])
def test_mobile_and_tablet_cards_zero_overflow(viewport: tuple[int, int]) -> None:
    width, height = viewport
    with open_app_page(width, height, has_touch=True) as (_ctx, page):
        _assert_responsive_cards_not_overflow_cheated(page, width)


@pytest.mark.parametrize("viewport", [(390, 844), (768, 1024)])
def test_touch_targets_ge_44px_and_unclipped_action_drawer(viewport: tuple[int, int]) -> None:
    width, height = viewport
    target_bin = fetch_item_db_state(1)["bin_code"]

    with open_app_page(width, height, has_touch=True) as (_ctx, page):
        _assert_responsive_cards_not_overflow_cheated(page, width)

        # Locate touch controls for first bin without relying on hover
        count_btn = page.get_by_role("button", name=re.compile(rf"(count|edit|actions).*{re.escape(target_bin)}|{re.escape(target_bin)}.*(count|edit|actions)", re.I)).first
        photo_btn = page.get_by_role("button", name=re.compile(rf"photo.*{re.escape(target_bin)}|{re.escape(target_bin)}.*photo", re.I)).first

        assert_touch_control_valid(page, count_btn, width, min_size=44.0, label=f"Count button ({width}px)")
        assert_touch_control_valid(page, photo_btn, width, min_size=44.0, label=f"Photo button ({width}px)")

        # Open mobile/tablet action drawer or count sheet and verify unclipped geometry
        count_btn.click()
        drawer = page.get_by_role("dialog").first
        drawer.wait_for(state="visible")

        drawer_geo = inspect_element_geometry(page, drawer)
        assert drawer_geo["left"] >= -1.0 and drawer_geo["right"] <= width + 1.0, (
            f"Action drawer overflows width {width}px: {drawer_geo}"
        )
        assert drawer_geo["bottom"] <= height + 1.0, (
            f"Action drawer clipped below viewport {height}px: {drawer_geo}"
        )
        assert not drawer_geo["clippedHorizontally"], f"Action drawer horizontally clipped: {drawer_geo}"

        save_btn = drawer.get_by_role("button", name=re.compile(r"save", re.I)).first
        cancel_btn = drawer.get_by_role("button", name=re.compile(r"cancel|close", re.I)).first
        assert_touch_control_valid(page, save_btn, width, min_size=44.0, label=f"Drawer Save ({width}px)")
        assert_touch_control_valid(page, cancel_btn, width, min_size=44.0, label=f"Drawer Cancel ({width}px)")

        cancel_btn.click()
        drawer.wait_for(state="hidden")


def test_mobile_390x844_safe_area_damage_photo_upload() -> None:
    target = fetch_item_db_state(8)
    target_bin = target["bin_code"]

    with open_app_page(390, 844, has_touch=True) as (_ctx, page):
        # Simulate mobile safe-area inset bottom variable so sheets with safe-area padding adapt cleanly
        page.add_style_tag(content=":root { --safe-area-bottom: 34px; --safe-area-top: 20px; }")

        photo_btn = page.get_by_role(
            "button",
            name=re.compile(rf"photo.*{re.escape(target_bin)}|{re.escape(target_bin)}.*photo", re.I),
        ).first
        assert_touch_control_valid(page, photo_btn, 390, min_size=44.0, label="Mobile photo trigger")
        photo_btn.click()

        dialog = page.get_by_role("dialog").first
        dialog.wait_for(state="visible")
        dialog_geo = inspect_element_geometry(page, dialog)
        assert dialog_geo["left"] >= -1.0 and dialog_geo["right"] <= 391.0, (
            f"Mobile photo dialog overflows 390px: {dialog_geo}"
        )
        assert dialog_geo["top"] >= 0 and dialog_geo["bottom"] <= 845.0, (
            f"Mobile photo dialog overflows 844px height: {dialog_geo}"
        )

        # Verify upload button is >=44x44 and respects mobile safe-area bottom inset (not flush at y=844)
        upload_btn = dialog.get_by_role("button", name=re.compile(r"upload", re.I)).first
        upload_geo = assert_touch_control_valid(page, upload_btn, 390, min_size=44.0, label="Mobile upload button")
        assert upload_geo["bottom"] <= 844 - 12, (
            f"Upload button sits inside bottom safe-area home-indicator zone: {upload_geo}"
        )

        file_input = dialog.locator("input[type='file']").first
        file_input.set_input_files(
            {
                "name": "mobile-carton-tear.png",
                "mimeType": "image/png",
                "buffer": TINY_PNG_BYTES,
            }
        )
        note_input = dialog.get_by_label(re.compile(r"damage note", re.I)).first
        note_input.fill("Mobile aisle torn carton")

        upload_btn.click()
        dialog.locator("text=mobile-carton-tear.png").wait_for(state="visible")

    photos = api_get("/api/counts/8/photos").json()
    assert any(p["fileName"] == "mobile-carton-tear.png" for p in photos)
