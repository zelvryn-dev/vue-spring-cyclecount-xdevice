"""Behavior-only Playwright browser session and geometry/anti-clipping assertions."""

from __future__ import annotations

import os
from contextlib import contextmanager
from typing import Any, Iterator

from playwright.sync_api import Browser, BrowserContext, Locator, Page, sync_playwright

APP_BASE_URL = os.environ.get("APP_BASE_URL", "http://nginx").rstrip("/")


@contextmanager
def open_app_page(
    width: int,
    height: int,
    *,
    has_touch: bool = False,
) -> Iterator[tuple[BrowserContext, Page]]:
    with sync_playwright() as p:
        browser: Browser = p.chromium.launch(headless=True)
        context = browser.new_context(
            viewport={"width": width, "height": height},
            has_touch=has_touch,
            is_mobile=has_touch and width <= 480,
        )
        page = context.new_page()
        page.set_default_timeout(15000)
        page.goto(APP_BASE_URL, wait_until="networkidle")
        page.locator("text=A01-R01-L1 >> visible=true").first.wait_for(state="visible")
        try:
            yield context, page
        finally:
            context.close()
            browser.close()


def assert_no_horizontal_overflow(page: Page, viewport_width: int) -> None:
    metrics = page.evaluate(
        """() => ({
            innerWidth: window.innerWidth,
            docScrollWidth: document.documentElement.scrollWidth,
            bodyScrollWidth: document.body.scrollWidth,
        })"""
    )
    assert metrics["innerWidth"] == viewport_width, f"Unexpected innerWidth: {metrics}"
    assert metrics["docScrollWidth"] <= viewport_width, f"Horizontal overflow on documentElement: {metrics}"
    assert metrics["bodyScrollWidth"] <= viewport_width, f"Horizontal overflow on body: {metrics}"


def inspect_element_geometry(page: Page, locator: Locator) -> dict[str, Any]:
    locator.scroll_into_view_if_needed()
    return locator.evaluate(
        """(el) => {
            const rect = el.getBoundingClientRect();
            const style = window.getComputedStyle(el);
            let clippedHorizontally = false;
            let clippingAncestor = null;
            let parent = el.parentElement;
            while (parent && parent !== document.documentElement) {
                const ps = window.getComputedStyle(parent);
                if (ps.overflowX === 'hidden' || ps.overflowX === 'clip') {
                    const pr = parent.getBoundingClientRect();
                    if (rect.right > pr.right + 1.5 || rect.left < pr.left - 1.5) {
                        clippedHorizontally = true;
                        clippingAncestor = parent.tagName + '.' + parent.className;
                        break;
                    }
                }
                parent = parent.parentElement;
            }
            const cx = Math.min(Math.max(rect.left + rect.width / 2, 0), window.innerWidth - 1);
            const cy = Math.min(Math.max(rect.top + rect.height / 2, 0), window.innerHeight - 1);
            const hit = document.elementFromPoint(cx, cy);
            const hitMatches = Boolean(hit && (hit === el || el.contains(hit) || hit.contains(el)));
            return {
                left: rect.left,
                right: rect.right,
                top: rect.top,
                bottom: rect.bottom,
                width: rect.width,
                height: rect.height,
                opacity: parseFloat(style.opacity || '1'),
                visibility: style.visibility,
                display: style.display,
                clippedHorizontally,
                clippingAncestor,
                hitMatches,
                viewportWidth: window.innerWidth,
                viewportHeight: window.innerHeight,
            };
        }"""
    )


def assert_touch_control_valid(
    page: Page,
    locator: Locator,
    viewport_width: int,
    *,
    min_size: float = 44.0,
    label: str = "control",
) -> dict[str, Any]:
    geo = inspect_element_geometry(page, locator)
    assert geo["display"] != "none" and geo["visibility"] != "hidden", f"{label} hidden: {geo}"
    assert geo["opacity"] >= 0.9, f"{label} not visibly shown without hover (opacity={geo['opacity']}): {geo}"
    assert geo["width"] >= min_size - 0.5 and geo["height"] >= min_size - 0.5, (
        f"{label} smaller than {min_size}x{min_size} CSS px: {geo}"
    )
    assert geo["left"] >= -1.0 and geo["right"] <= viewport_width + 1.0, (
        f"{label} outside viewport width {viewport_width}: {geo}"
    )
    assert not geo["clippedHorizontally"], f"{label} clipped by overflow:hidden ancestor: {geo}"
    assert geo["hitMatches"], f"{label} failed elementFromPoint hit-test (obscured or clipped): {geo}"
    return geo
