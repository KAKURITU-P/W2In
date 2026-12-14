#!/usr/bin/env python3
"""Exercise the DOM-free FX model with a JavaScript interpreter.

Requires: pip install js2py
The assertions live in verification/tests/fx_model.test.js so the same test
also runs in a browser or in the W2IN runtime's JS engine.
"""

from __future__ import annotations

from pathlib import Path

import js2py

ROOT = Path(__file__).resolve().parent.parent
MODEL = ROOT / "packages" / "fx" / "content" / "fx-model.js"
TEST = ROOT / "verification" / "tests" / "fx_model.test.js"


def main() -> None:
    ctx = js2py.EvalJs()
    ctx.execute("var window = {};")
    ctx.execute(MODEL.read_text(encoding="utf-8"))
    ctx.execute(TEST.read_text(encoding="utf-8"))
    print("fx model OK")


if __name__ == "__main__":
    main()
