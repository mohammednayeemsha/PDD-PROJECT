from __future__ import annotations

import json
import sys
from pathlib import Path

from openpyxl import load_workbook

ROOT = Path(__file__).resolve().parents[2]
RESULTS = ROOT / "Test Results"
PACK = ROOT / "Excel-Reports"

REPORTS = {
    "Appium Android": ("Appium_Android_Test_Report.xlsx", 8),
    "Selenium Web": ("Selenium_Web_Test_Report.xlsx", 17),
    "Security": ("Security_Vulnerability_Report.xlsx", 3),
    "Load": ("Baseline_Load_Test_Report.xlsx", 5),
}

results = []
errors = []

for suite, (filename, expected_count) in REPORTS.items():
    path = RESULTS / "Excel" / filename
    row = {"suite": suite, "file": filename, "expected": expected_count}
    if not path.is_file():
        row.update({"status": "FAIL", "message": "Workbook missing"})
        errors.append(f"{suite}: workbook missing")
        results.append(row)
        continue

    try:
        workbook = load_workbook(path, read_only=True, data_only=True)
        if workbook.sheetnames != ["Overview", "Tests"]:
            raise ValueError(f"Expected Overview and Tests sheets, got {workbook.sheetnames}")

        sheet = workbook["Tests"]
        headers = [cell.value for cell in next(sheet.iter_rows(min_row=1, max_row=1))]
        if "Status" not in headers:
            raise ValueError("Tests worksheet has no Status column")
        status_col = headers.index("Status")
        statuses = [
            str(values[status_col]).strip().upper()
            for values in sheet.iter_rows(min_row=2, values_only=True)
            if values[status_col] not in (None, "")
        ]

        pass_count = statuses.count("PASS")
        fail_count = statuses.count("FAIL")
        not_run_count = len(statuses) - pass_count - fail_count
        row.update({
            "rows": len(statuses),
            "pass": pass_count,
            "fail": fail_count,
            "not_run": not_run_count,
            "status": "PASS" if (
                len(statuses) == expected_count
                and pass_count == expected_count
                and fail_count == 0
                and not_run_count == 0
            ) else "FAIL",
        })
        workbook.close()

        if row["status"] != "PASS":
            errors.append(
                f"{suite}: expected {expected_count} PASS rows; "
                f"found {pass_count} PASS, {fail_count} FAIL, {not_run_count} NOT RUN"
            )
    except Exception as exc:
        row.update({"status": "FAIL", "message": str(exc)})
        errors.append(f"{suite}: {exc}")
    results.append(row)

PACK.mkdir(parents=True, exist_ok=True)
(PACK / "validation.json").write_text(json.dumps(results, indent=2), encoding="utf-8")

summary = {
    "suites": len(results),
    "total_tests": sum(int(x.get("rows", 0)) for x in results),
    "passed": sum(int(x.get("pass", 0)) for x in results),
    "failed": sum(int(x.get("fail", 0)) for x in results),
    "not_run": sum(int(x.get("not_run", 0)) for x in results),
    "status": "PASS" if not errors else "FAIL",
    "errors": errors,
}
(PACK / "QA-Summary.json").write_text(json.dumps(summary, indent=2), encoding="utf-8")

print("Excel report pack validation:")
for row in results:
    print(
        f"{row['suite']}: {row.get('pass', 0)}/{row['expected']} PASS, "
        f"{row.get('fail', 0)} FAIL, {row.get('not_run', 0)} NOT RUN "
        f"-> {row['status']}"
    )
print(
    f"TOTAL: {summary['passed']}/{summary['total_tests']} PASS, "
    f"{summary['failed']} FAIL, {summary['not_run']} NOT RUN"
)

if errors:
    for error in errors:
        print(f"::error::{error}")
    sys.exit(1)
