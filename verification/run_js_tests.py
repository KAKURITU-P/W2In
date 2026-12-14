#!/usr/bin/env python3
"""Run the DOM-free package tests with js2py (no Node.js required).

Usage:
    python verification/run_js_tests.py verification/tests/vn_model.test.js
    python verification/run_js_tests.py verification/tests/*.test.js
"""

from __future__ import annotations

import sys
from pathlib import Path

import js2py

ROOT = Path(__file__).resolve().parent.parent
MODELS = (
    ROOT / "packages" / "vn" / "content" / "vn-model.js",
    ROOT / "packages" / "fx" / "content" / "fx-model.js",
)


def run(path: Path) -> None:
    ctx = js2py.EvalJs()
    ctx.execute("var window = {};")
    ctx.execute("var console = { log: function () {}, warn: function () {}, error: function () {} };")
    for model in MODELS:
        if model.exists():
            ctx.execute(model.read_text(encoding="utf-8"))
    ctx.execute(path.read_text(encoding="utf-8"))


def main(argv: list[str]) -> int:
    if not argv:
        print(__doc__)
        return 2
    failed = 0
    for name in argv:
        path = Path(name)
        try:
            run(path)
            print(f"PASS {path}")
        except Exception as error:  # noqa: BLE001 - report the JS error verbatim
            failed += 1
            print(f"FAIL {path}: {error}")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
