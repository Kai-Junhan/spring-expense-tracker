"""Verify the packaged JAR in fresh JVMs; preserve commands, outputs and exit codes."""
import hashlib
import json
from pathlib import Path
import subprocess
import tempfile
ROOT = Path(__file__).resolve().parents[1]
JAR = ROOT / "build/libs/expense-tracker-1.0.0.jar"
EVIDENCE = ROOT / "verification"
EVIDENCE.mkdir(exist_ok=True)
DATA = Path(tempfile.mkdtemp(prefix="cli-", dir=EVIDENCE)).resolve()
BASE = ["java", "-Dfile.encoding=UTF-8", "-Dexpense.data-dir=" + str(DATA), "-jar", str(JAR)]
records = []
def run(args, expected, contains=None):
    result = subprocess.run(BASE + args, capture_output=True, encoding="utf-8", errors="replace", timeout=40)
    entry = {"command": BASE + args, "stdin": None, "stdout": result.stdout,
             "stderr": result.stderr, "exit_code": result.returncode, "expected_exit": expected}
    records.append(entry)
    assert result.returncode == expected, entry
    if contains is not None:
        assert contains in result.stdout + result.stderr, entry

run(["--help"], 0, "summary")
run(["--version"], 0, "1.0.0")
run(["add", "--date", "2026-11-29", "--category", "Food", "--amount", "0.10", "--note", "lunch"], 0, "#1")
run(["add", "--date", "2026-11-01", "--category", "food", "--amount", "0.20"], 0, "#2")
run(["add", "--date", "2026-11-29", "--category", "travel", "--amount", "3.00"], 0, "#3")
run(["add", "--date", "2026-12-01", "--category", "food", "--amount", "99.00"], 0, "#4")
run(["list", "--month", "2026-11", "--category", " FOOD "], 0, "lunch")
run(["summary", "--month", "2026-11"], 0, "COUNT 3 | TOTAL 3.30 CNY")
run(["update", "1", "--date", "2026-11-29", "--category", "food", "--amount", "1.10"], 0, "Updated")
run(["summary", "--month", "2026-11"], 0, "TOTAL 4.30 CNY")
run(["add", "--date", "2026-02-30", "--category", "food", "--amount", "1"], 2)
run(["add", "--date", "2026-11-29", "--category", "food", "--amount", "-1"], 2)
run(["add", "--date", "2026-11-29", "--category", "food", "--amount", "1.001"], 2)
run(["add"], 2)
run(["delete", "99999"], 2, "Expense not found")
run(["summary", "--month", "2026-11"], 0, "TOTAL 4.30 CNY")
run(["delete", "1"], 0, "Deleted")
run(["summary", "--month", "2026-11"], 0, "COUNT 2 | TOTAL 3.20 CNY")
run(["summary", "--month", "2026-10"], 0, "COUNT 0 | TOTAL 0.00 CNY")
report = {"jar_sha256": hashlib.sha256(JAR.read_bytes()).hexdigest(), "cases": len(records),
          "database": str(DATA), "passed": True, "records": records}
(EVIDENCE / "cli-results.json").write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
print(json.dumps({k: v for k, v in report.items() if k != "records"}, ensure_ascii=False, indent=2))
