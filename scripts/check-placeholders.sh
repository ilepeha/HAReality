#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

TARGET_PATHS=(
  "app/src/main"
  "core"
  "data"
  "domain"
  "feature"
  "sync"
  ".github/workflows"
)

python3 - <<'PY'
import pathlib
import re
import sys

root = pathlib.Path(".")
target_paths = [
    root / "app/src/main",
    root / "core",
    root / "data",
    root / "domain",
    root / "feature",
    root / "sync",
    root / ".github/workflows",
]
allowed_suffixes = {".kt", ".kts", ".xml", ".yml", ".yaml"}
pattern = re.compile(r"TODO|FIXME|HACK|PLACEHOLDER_API_KEY|sample-guide|ar_test_model|modelviewer\.dev/shared-assets")

has_findings = False
for base in target_paths:
    if not base.exists():
        continue
    for path in base.rglob("*"):
        if not path.is_file() or path.suffix not in allowed_suffixes:
            continue
        normalized = path.as_posix()
        if "/src/test/" in normalized or "/src/androidTest/" in normalized:
            continue
        try:
            text = path.read_text(encoding="utf-8")
        except Exception:
            continue
        for match in pattern.finditer(text):
            has_findings = True
            print(f"{path}:{match.start()}:{match.group(0)}")

if has_findings:
    print("Placeholder or temporary markers detected in production paths.")
    sys.exit(1)
PY

echo "No placeholder markers detected in production paths."
