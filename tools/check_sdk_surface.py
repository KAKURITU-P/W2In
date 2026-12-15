#!/usr/bin/env python3
"""Check that SDK-emitted event names are declared in w2in-sdk.d.ts.

This is a static check, not a TypeScript compiler. It catches the specific
class of drift reported for the `capabilities` event.

Usage:
    python tools/check_sdk_surface.py
"""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SDK_JS = ROOT / "sdk" / "w2in-sdk.js"
SDK_DTS = ROOT / "sdk" / "w2in-sdk.d.ts"


def interface_keys(text: str, name: str) -> list[str]:
    match = re.search(rf"export interface {name} \{{(.*?)\n\}}", text, re.S)
    if not match:
        raise SystemExit(f"interface {name} not found")
    keys: list[str] = []
    for line in match.group(1).splitlines():
        key = re.match(r"\s*(?:\"([^\"]+)\"|([A-Za-z_$][\w$]*))\s*[?:]?\s*:", line)
        if key:
            keys.append(key.group(1) or key.group(2))
    return keys


def main() -> None:
    js = SDK_JS.read_text(encoding="utf-8")
    dts = SDK_DTS.read_text(encoding="utf-8")

    emitted = set(re.findall(r"emit\('([^']+)'", js))
    on_body = re.search(r"function on\(type, callback\).*?\n  \}", js, re.S)
    replay = set(re.findall(r"if \(type === '([^']+)'", on_body.group(0))) if on_body else set()
    declared = set(interface_keys(dts, "W2inEvents"))
    # The SDK forwards unhandled wire events through emit(type, message).
    has_generic_forward = bool(re.search(r"emit\(type,\s*message\)", js))

    print(f"SDK emitted events:      {sorted(emitted)}")
    print(f"SDK replay events:       {sorted(replay)}")
    print(f".d.ts W2inEvents keys:  {sorted(declared)}")
    print(f"generic forward at end:  {has_generic_forward}")

    failed = 0
    for name in sorted(emitted - declared):
        print(f"FAIL emitted but not declared: {name}")
        failed += 1
    for name in sorted(replay - declared):
        print(f"FAIL replayed but not declared: {name}")
        failed += 1
    if not has_generic_forward:
        for name in sorted(declared - emitted):
            print(f"FAIL declared but not emitted: {name}")
            failed += 1

    # The specific case from W2IN-SPEC-005.
    if "capabilities" in declared:
        print("OK   capabilities is declared in W2inEvents")
    else:
        print("FAIL capabilities is not declared in W2inEvents")
        failed += 1

    if failed:
        sys.exit(f"{failed} SDK surface mismatch(es)")
    print("SDK surface check OK")


if __name__ == "__main__":
    main()
