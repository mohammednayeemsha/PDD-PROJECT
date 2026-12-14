from __future__ import annotations

import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUTPUT = ROOT / "Test Results" / "security-results.json"
OUTPUT.parent.mkdir(parents=True, exist_ok=True)


def load_json(path: Path):
    if not path.exists():
        return None
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except Exception:
        return None


def semgrep_result():
    data = load_json(ROOT / "semgrep-results.json")
    if not isinstance(data, dict) or not isinstance(data.get("results"), list):
        return None
    findings = len(data["results"])
    return {
        "id": "SEC-001",
        "name": "Semgrep SAST blocking findings",
        "status": "PASS" if findings == 0 else "FAIL",
        "details": f"{findings} ERROR-severity findings (expected: 0)",
        "evidence": "semgrep-results.json",
    }


def gitleaks_result():
    data = load_json(ROOT / "results.sarif")
    if not isinstance(data, dict) or not isinstance(data.get("runs"), list):
        return None
    findings = sum(len(run.get("results", [])) for run in data["runs"])
    return {
        "id": "SEC-002",
        "name": "Gitleaks repository secret scan",
        "status": "PASS" if findings == 0 else "FAIL",
        "details": f"{findings} secret findings (expected: 0)",
        "evidence": "results.sarif",
    }


def trivy_result():
    data = load_json(ROOT / "trivy-results.json")
    if not isinstance(data, dict) or "Results" not in data:
        return None
    findings = []
    for result in data.get("Results") or []:
        for key in ("Vulnerabilities", "Misconfigurations", "Secrets", "Licenses"):
            for finding in result.get(key) or []:
                if str(finding.get("Severity", "")).upper() in {"HIGH", "CRITICAL"}:
                    findings.append(finding)
    return {
        "id": "SEC-003",
        "name": "Trivy high and critical filesystem scan",
        "status": "PASS" if not findings else "FAIL",
        "details": f"{len(findings)} HIGH/CRITICAL findings (expected: 0)",
        "evidence": "trivy-results.json",
    }


results = []
for fn, label, test_id in (
    (semgrep_result, "Semgrep", "SEC-001"),
    (gitleaks_result, "Gitleaks", "SEC-002"),
    (trivy_result, "Trivy", "SEC-003"),
):
    item = fn()
    if item is None:
        item = {
            "id": test_id,
            "name": f"{label} scan",
            "status": "NOT RUN",
            "details": "Scanner output is missing or invalid",
            "evidence": "Not available",
        }
    results.append(item)

OUTPUT.write_text(json.dumps(results, indent=2), encoding="utf-8")
for item in results:
    print(f"{item['id']} {item['status']}: {item['name']} — {item['details']}")

if any(item["status"] != "PASS" for item in results):
    sys.exit(1)
