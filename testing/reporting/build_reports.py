from __future__ import annotations

import csv
import html
import json
import os
from collections import Counter
from pathlib import Path

from openpyxl import Workbook
from openpyxl.styles import Alignment, Border, Font, PatternFill, Side
from openpyxl.utils import get_column_letter

ROOT = Path(__file__).resolve().parents[2]
RESULTS = ROOT / "Test Results"
EVIDENCE = RESULTS / "Evidence"
EXCEL = RESULTS / "Excel"
HTML_DIR = RESULTS / "HTML"
EXCEL.mkdir(parents=True, exist_ok=True)
HTML_DIR.mkdir(parents=True, exist_ok=True)

CATALOGUE = list(
    csv.DictReader((ROOT / "testing" / "test-catalogue.csv").open(encoding="utf-8-sig"))
)
actual: dict[str, dict[str, str]] = {}


def relative(path: Path) -> str:
    try:
        return str(path.relative_to(RESULTS)).replace("\\", "/")
    except ValueError:
        return str(path)


def add_json_results(filename: str) -> None:
    for path in RESULTS.rglob(filename):
        try:
            items = json.loads(path.read_text(encoding="utf-8"))
            if not isinstance(items, list):
                continue
            for item in items:
                test_id = item.get("id")
                if not test_id:
                    continue
                details = item.get("details", "")
                if not details and item.get("ms") is not None:
                    details = f"Execution time: {item['ms']} ms"
                actual[test_id] = {
                    "status": str(item.get("status", "NOT RUN")).upper(),
                    "evidence": relative(path),
                    "details": str(details),
                }
        except Exception as exc:
            print(f"Warning: cannot parse {path}: {exc}")


def load_k6_results() -> None:
    paths = list(EVIDENCE.rglob("summary.json"))
    if not paths:
        return
    path = paths[0]
    try:
        summary = json.loads(path.read_text(encoding="utf-8"))
        metrics = summary.get("metrics", {})
        root_checks = (
            summary.get("root_group", {}).get("checks", {}).get("health endpoint responds", {})
        )
        check_passes = int(root_checks.get("passes", metrics.get("checks", {}).get("passes", 0)) or 0)
        check_fails = int(root_checks.get("fails", metrics.get("checks", {}).get("fails", 0)) or 0)

        http_error_rate = float(metrics.get("http_req_failed", {}).get("value", 1.0))
        health_error_rate = float(metrics.get("health_errors", {}).get("value", 1.0))
        p95_ms = float(metrics.get("http_req_duration", {}).get("p(95)", 1e12))
        request_rate = float(metrics.get("http_reqs", {}).get("rate", 0.0))
        evidence = relative(path)

        rows = [
            {
                "id": "LOAD-001",
                "name": "Health endpoint availability checks",
                "status": "PASS" if check_passes > 0 and check_fails == 0 else "FAIL",
                "details": f"{check_passes} checks passed; {check_fails} failed",
            },
            {
                "id": "LOAD-002",
                "name": "HTTP request error rate",
                "status": "PASS" if http_error_rate <= 0.02 else "FAIL",
                "details": f"HTTP request error rate: {http_error_rate:.2%} (limit: 2.00%)",
            },
            {
                "id": "LOAD-003",
                "name": "Application health error rate",
                "status": "PASS" if health_error_rate <= 0.02 else "FAIL",
                "details": f"Health error rate: {health_error_rate:.2%} (limit: 2.00%)",
            },
            {
                "id": "LOAD-004",
                "name": "P95 response latency",
                "status": "PASS" if p95_ms < 1500 else "FAIL",
                "details": f"P95 latency: {p95_ms:.2f} ms (limit: 1500 ms)",
            },
            {
                "id": "LOAD-005",
                "name": "Measured request throughput",
                "status": "PASS" if request_rate > 0 else "FAIL",
                "details": f"Observed throughput: {request_rate:.3f} requests/second",
            },
        ]
        for item in rows:
            actual[item["id"]] = {
                "status": item["status"],
                "evidence": evidence,
                "details": item["details"],
            }
        (RESULTS / "load-results.json").write_text(
            json.dumps(rows, indent=2), encoding="utf-8"
        )
    except Exception as exc:
        print(f"Warning: cannot derive load results from {path}: {exc}")


add_json_results("appium-results.json")
add_json_results("selenium-results.json")
add_json_results("security-results.json")
load_k6_results()

SUITES = [
    ("Appium Android", "Appium_Android_Test_Report.xlsx", "Android"),
    ("Selenium Web", "Selenium_Web_Test_Report.xlsx", "Web"),
    ("Security", "Security_Vulnerability_Report.xlsx", "Security"),
    ("Load", "Baseline_Load_Test_Report.xlsx", "Load"),
]

HEADER_FILL = PatternFill("solid", fgColor="17365D")
PASS_FILL = PatternFill("solid", fgColor="DCFCE7")
FAIL_FILL = PatternFill("solid", fgColor="FEE2E2")
NOT_RUN_FILL = PatternFill("solid", fgColor="E5E7EB")
WHITE_BOLD = Font(bold=True, color="FFFFFF")
THIN_GREY = Side(style="thin", color="D1D5DB")

overall = {}
for suite, filename, sheet_title in SUITES:
    suite_rows = [r for r in CATALOGUE if r["suite"] == suite]
    if not suite_rows:
        raise SystemExit(f"No executable catalogue entries found for suite: {suite}")

    output = []
    for row in suite_rows:
        result = actual.get(row["id"], {})
        output.append(
            {
                "id": row["id"],
                "title": row["title"],
                "category": row["type"],
                "expected": row["expected"],
                "status": result.get("status", "NOT RUN"),
                "evidence": result.get("evidence", "Not executed"),
                "details": result.get("details", "No matching executed evidence"),
            }
        )

    counts = Counter(r["status"] for r in output)
    total = len(output)
    passed = counts.get("PASS", 0)
    failed = counts.get("FAIL", 0)
    not_run = total - passed - failed
    overall[suite] = {
        "total": total,
        "passed": passed,
        "failed": failed,
        "not_run": not_run,
        "pass_rate": passed / total if total else 0,
    }

    wb = Workbook()
    overview = wb.active
    overview.title = "Overview"
    overview.append([f"{sheet_title} QA Test Summary", ""])
    overview.merge_cells("A1:B1")
    overview["A1"].font = Font(bold=True, size=16, color="FFFFFF")
    overview["A1"].fill = HEADER_FILL
    overview["A1"].alignment = Alignment(vertical="center")
    overview.row_dimensions[1].height = 30
    overview.append(["Metric", "Result"])
    for cell in overview[2]:
        cell.font = WHITE_BOLD
        cell.fill = HEADER_FILL
    overview_rows = [
        ["Total catalogue checks", total],
        ["PASS", passed],
        ["FAIL", failed],
        ["NOT RUN", not_run],
        ["Pass rate", passed / total if total else 0],
    ]
    for row in overview_rows:
        overview.append(row)
    overview["B7"].number_format = "0.0%"
    overview["A9"] = "Evidence policy"
    overview["A9"].font = Font(bold=True)
    overview["B9"] = "PASS is shown only when the matching automated test or measurable threshold passed."
    overview["B9"].alignment = Alignment(wrap_text=True, vertical="top")
    overview.row_dimensions[9].height = 34
    overview.column_dimensions["A"].width = 34
    overview.column_dimensions["B"].width = 92
    overview.freeze_panes = "A3"

    tests = wb.create_sheet("Tests")
    headers = ["Test ID", "Test Case", "Category", "Expected Result", "Status", "Evidence", "Result Details"]
    tests.append(headers)
    for cell in tests[1]:
        cell.font = WHITE_BOLD
        cell.fill = HEADER_FILL
        cell.alignment = Alignment(wrap_text=True, vertical="center")
    tests.row_dimensions[1].height = 32

    for row in output:
        tests.append([
            row["id"], row["title"], row["category"], row["expected"],
            row["status"], row["evidence"], row["details"],
        ])
        status_cell = tests.cell(tests.max_row, 5)
        status_cell.font = Font(bold=True)
        status_cell.fill = {
            "PASS": PASS_FILL,
            "FAIL": FAIL_FILL,
            "NOT RUN": NOT_RUN_FILL,
        }.get(row["status"], NOT_RUN_FILL)
        for cell in tests[tests.max_row]:
            cell.alignment = Alignment(vertical="top", wrap_text=True)
            cell.border = Border(bottom=THIN_GREY)

    widths = [15, 38, 22, 48, 14, 52, 48]
    for idx, width in enumerate(widths, start=1):
        tests.column_dimensions[get_column_letter(idx)].width = width
    tests.freeze_panes = "A2"
    tests.auto_filter.ref = tests.dimensions

    wb.save(EXCEL / filename)
    print(
        f"{suite}: {passed}/{total} PASS, {failed} FAIL, {not_run} NOT RUN -> {filename}"
    )

summary = {
    "suites": overall,
    "total": sum(x["total"] for x in overall.values()),
    "passed": sum(x["passed"] for x in overall.values()),
    "failed": sum(x["failed"] for x in overall.values()),
    "not_run": sum(x["not_run"] for x in overall.values()),
}
(RESULTS / "summary.json").write_text(json.dumps(summary, indent=2), encoding="utf-8")

links = [
    ("Appium Android", "Excel/Appium_Android_Test_Report.xlsx"),
    ("Selenium Web", "Excel/Selenium_Web_Test_Report.xlsx"),
    ("Security", "Excel/Security_Vulnerability_Report.xlsx"),
    ("Load", "Excel/Baseline_Load_Test_Report.xlsx"),
]
table_rows = "".join(
    f"<tr><td>{html.escape(suite)}</td><td>{overall[suite]['passed']}/{overall[suite]['total']}</td>"
    f"<td>{overall[suite]['failed']}</td><td>{overall[suite]['not_run']}</td>"
    f"<td><a href='../{path}'>Open Excel report</a></td></tr>"
    for suite, path in links
)
link_items = "".join(
    f"<li><a href='../{path}'>{html.escape(suite)} Excel report</a></li>"
    for suite, path in links
)
project_url = os.environ.get("QA_PAGES_URL") or "https://mohammednayeemsha.github.io/PDD-PROJECT/"
index_html = f"""<!doctype html>
<html lang="en">
<head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Fake News Detector QA Reports</title>
<style>
body{{font:15px/1.5 system-ui,sans-serif;max-width:980px;margin:32px auto;padding:0 18px;color:#172033}}
h1{{margin-bottom:4px}} table{{border-collapse:collapse;width:100%;margin:20px 0}}
th,td{{border:1px solid #d7dee8;padding:10px;text-align:left}} th{{background:#17365d;color:white}}
a{{color:#1d4ed8}}
</style></head>
<body>
<h1>Fake News Detector — QA report bundle</h1>
<p>Each workbook contains an Overview sheet and an individual Tests sheet. PASS/FAIL is derived from test evidence and measured thresholds; missing evidence is NOT RUN.</p>
<p><a href="{html.escape(project_url, quote=True)}">Open the deployed Fake News Detector project</a></p>
<table><thead><tr><th>Suite</th><th>Passed</th><th>Failed</th><th>Not run</th><th>Workbook</th></tr></thead>
<tbody>{table_rows}</tbody></table>
<h2>Open a workbook</h2><ul>{link_items}</ul>
<p><a href='../Test-Results-Full.zip'>Download all Excel reports and evidence (ZIP)</a></p>
</body></html>"""
(HTML_DIR / "index.html").write_text(index_html, encoding="utf-8")

print(
    f"Generated {len(SUITES)} Excel workbooks for {summary['total']} real automated checks: "
    f"{summary['passed']} PASS, {summary['failed']} FAIL, {summary['not_run']} NOT RUN."
)
