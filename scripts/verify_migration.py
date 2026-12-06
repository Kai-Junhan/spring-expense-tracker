"""Cross-check old and new executable JARs on the same disposable H2 database."""

import hashlib
import json
from pathlib import Path
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parents[1]


def main(old_jar, new_jar):
    old_jar, new_jar = Path(old_jar).resolve(), Path(new_jar).resolve()
    records = []
    with tempfile.TemporaryDirectory(prefix="expense-migration-") as directory:
        def run(jar, *args, code=0):
            command = ["java", "-Dfile.encoding=UTF-8", "-Dexpense.data-dir=" + directory,
                       "-jar", str(jar), *args]
            result = subprocess.run(command, capture_output=True, text=True, encoding="utf-8", timeout=40)
            record = {"command": command, "stdout": result.stdout, "stderr": result.stderr,
                      "exit": result.returncode, "expected_exit": code}
            records.append(record)
            assert result.returncode == code, record
            return result.stdout, result.stderr

        assert "#1" in run(old_jar, "add", "--date", "2026-11-02", "--category", "餐饮",
                           "--amount", "0.10", "--note", "原版记录")[0]
        assert "#2" in run(old_jar, "add", "--date", "2026-11-01", "--category", "Food",
                           "--amount", "0.20", "--note", 'say "hi"')[0]

        queries = [
            ("list", "--from", "2026-11-01", "--to", "2026-11-02"),
            ("summary", "--month", "2026-11"),
            ("categories", "--month", "2026-11"),
            ("export", "--month", "2026-11"),
            ("budget", "--month", "2026-11", "--limit", "0.30"),
        ]
        for query in queries:
            expected = run(old_jar, *query)
            assert run(new_jar, *query) == expected, query

        assert run(new_jar, "update", "1", "--date", "2026-11-02", "--category", "餐饮",
                   "--amount", "0.001", code=2) == run(
                       old_jar, "update", "1", "--date", "2026-11-02", "--category", "餐饮",
                       "--amount", "0.001", code=2)
        assert "TOTAL 0.30" in run(new_jar, "summary", "--month", "2026-11")[0]
        assert "#3" in run(new_jar, "add", "--date", "2026-11-03", "--category", "Food",
                           "--amount", "5", "--note", "Kotlin 记录")[0]
        assert "Kotlin 记录" in run(old_jar, "list")[0]
        assert "#1" in run(new_jar, "delete", "1")[0]
        assert "COUNT 2 | TOTAL 5.20" in run(old_jar, "summary", "--month", "2026-11")[0]
        assert run(old_jar, "export") == run(new_jar, "export")

    evidence = ROOT / "verification" / "migration-results.json"
    evidence.parent.mkdir(exist_ok=True)
    report = {
        "previous_jar_sha256": hashlib.sha256(old_jar.read_bytes()).hexdigest(),
        "kotlin_jar_sha256": hashlib.sha256(new_jar.read_bytes()).hexdigest(),
        "commands": len(records),
        "passed": True,
    }
    evidence.write_text(json.dumps({**report, "records": records}, ensure_ascii=False, indent=2), encoding="utf-8")
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    if len(sys.argv) != 3:
        raise SystemExit("Usage: python scripts/verify_migration.py previous.jar kotlin.jar")
    main(sys.argv[1], sys.argv[2])
