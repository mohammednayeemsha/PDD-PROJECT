"""Appium smoke tests for the Android Fake News Detector application."""

from __future__ import annotations

import json
import os
import time
import unittest
from pathlib import Path

from appium import webdriver
from appium.options.android import UiAutomator2Options
from appium.webdriver.common.appiumby import AppiumBy


class AndroidSmoke(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        options = UiAutomator2Options()
        options.platform_name = "Android"
        options.automation_name = "UiAutomator2"
        options.app_package = os.getenv(
            "APP_PACKAGE", "com.aistudio.fakenewsdetector.vtxqkr"
        )
        options.app_activity = os.getenv("APP_ACTIVITY", "com.example.MainActivity")

        cls.driver = webdriver.Remote(
            os.getenv("APPIUM_URL", "http://127.0.0.1:4723"),
            options=options,
        )
        cls.driver.implicitly_wait(3)

    @classmethod
    def tearDownClass(cls) -> None:
        driver = getattr(cls, "driver", None)
        if driver is not None:
            driver.quit()

    def wait_for_text(self, text: str, timeout: int = 40):
        deadline = time.time() + timeout
        while time.time() < deadline:
            elements = self.driver.find_elements(
                AppiumBy.ANDROID_UIAUTOMATOR,
                f'new UiSelector().textContains("{text}")',
            )
            if elements:
                return elements[0]
            time.sleep(0.5)
        self.fail(f"Text not visible within {timeout}s: {text}")

    def test_home(self) -> None:
        self.wait_for_text("Home")

    def test_map(self) -> None:
        self.wait_for_text("Map").click()
        self.assertTrue(self.driver.page_source)

    def test_history(self) -> None:
        self.wait_for_text("History").click()
        self.assertTrue(self.driver.page_source)

    def test_assistant(self) -> None:
        self.wait_for_text("Assistant").click()
        self.assertTrue(self.driver.page_source)

    def test_return_home(self) -> None:
        self.wait_for_text("Home").click()
        self.wait_for_text("Home")

    def test_navigation_stability(self) -> None:
        for label in ("Map", "History", "Assistant", "Home"):
            self.wait_for_text(label).click()
            self.assertTrue(self.driver.page_source)

    def test_no_crash_dialog(self) -> None:
        source = self.driver.page_source.lower()
        self.assertNotIn("keeps stopping", source)
        self.assertNotIn("isn't responding", source)

    def test_dashboard_content(self) -> None:
        self.wait_for_text("Home")
        self.assertTrue(
            self.driver.find_elements(AppiumBy.CLASS_NAME, "android.widget.TextView")
        )


if __name__ == "__main__":
    suite = unittest.defaultTestLoader.loadTestsFromTestCase(AndroidSmoke)
    # Keep stable references before TestSuite.run(), which may clean up its
    # internal case list as each test finishes.
    test_cases = list(suite)

    result = unittest.TextTestRunner(verbosity=2).run(suite)
    failed = {
        test.id()
        for test, _ in result.failures + result.errors
        if callable(getattr(test, "id", None))
    }
    skipped = {
        test.id()
        for test, _ in result.skipped
    }

    output_dir = Path("Test Results")
    output_dir.mkdir(parents=True, exist_ok=True)
    rows = []
    for index, test in enumerate(test_cases, start=1):
        if test.id() in failed:
            status = "FAIL"
        elif test.id() in skipped:
            status = "SKIPPED"
        elif result.testsRun == 0:
            # For example, setUpClass could not start Appium. Do not report
            # tests as passing when no individual test actually ran.
            status = "NOT RUN"
        else:
            status = "PASS"
        rows.append(
            {
                "id": f"AND-{index:03d}",
                "name": test.id().rsplit(".", 1)[-1],
                "status": status,
            }
        )

    (output_dir / "appium-results.json").write_text(
        json.dumps(rows, indent=2),
        encoding="utf-8",
    )
    if not result.wasSuccessful():
        raise SystemExit(1)
