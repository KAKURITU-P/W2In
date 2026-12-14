#!/usr/bin/env python3
"""Check that every t()/fmt() i18n key used by the VN/FX apps is defined."""

from __future__ import annotations

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def check(path: Path, call_names: str) -> list[str]:
    source = path.read_text(encoding="utf-8")
    used = set(re.findall(r"(?<![A-Za-z0-9_$])(?:" + call_names + r")\('([^']+)'", source))
    # t('action' + suffix) is expanded at runtime; the concrete keys are defined.
    used.discard("action")
    english = source.split("en: {", 1)[1]
    defined = set(re.findall(r"([A-Za-z0-9_]+):", english))
    return sorted(used - defined)


def main() -> None:
    failures = 0
    for label, path, calls in (
        ("VN", ROOT / "packages/vn/content/app.js", "t|fmt"),
        ("FX", ROOT / "packages/fx/content/app.js", "t|fmt1|fmt2"),
    ):
        missing = check(path, calls)
        if missing:
            failures += 1
            print(f"{label}: missing keys: {missing}")
        else:
            print(f"{label}: all i18n keys defined")
    raise SystemExit(1 if failures else 0)


if __name__ == "__main__":
    main()
