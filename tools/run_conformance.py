#!/usr/bin/env python3
"""Run the W2IN schema-level conformance vectors.

Runtime-level vectors are run by
runtime-core/src/test/kotlin/dev/w2in/core/ConformanceVectorsTest.kt.

Usage:
    python tools/run_conformance.py

Requires: pip install jsonschema
"""

from __future__ import annotations

import glob
import json
from pathlib import Path

from jsonschema import Draft202012Validator

ROOT = Path(__file__).resolve().parent.parent
CONFORMANCE = ROOT / "conformance"
SCHEMAS = ROOT / "schemas"


def load(path: Path) -> dict:
    return json.loads(path.read_text(encoding="utf-8"))


def main() -> None:
    manifest_schema = load(SCHEMAS / "manifest.schema.json")
    protocol_schema = load(SCHEMAS / "protocol.schema.json")
    manifest_validator = Draft202012Validator(manifest_schema)
    protocol_validator = Draft202012Validator(protocol_schema)

    failures = 0
    total = 0

    manifest_cases = load(CONFORMANCE / "manifest" / "cases.json")["cases"]
    for case in manifest_cases:
        total += 1
        actual = not list(manifest_validator.iter_errors(case["manifest"]))
        expected = bool(case["valid"])
        if actual != expected:
            failures += 1
            print(f"FAIL manifest {case['id']}: schema={'valid' if actual else 'invalid'} expected={'valid' if expected else 'invalid'}")
        else:
            print(f"PASS manifest {case['id']}")

    protocol_cases = load(CONFORMANCE / "protocol" / "cases.json")["cases"]
    for case in protocol_cases:
        total += 1
        actual = not list(protocol_validator.iter_errors(case["message"]))
        expected = bool(case["valid"])
        if actual != expected:
            failures += 1
            print(f"FAIL protocol {case['id']}: schema={'valid' if actual else 'invalid'} expected={'valid' if expected else 'invalid'}")
        else:
            print(f"PASS protocol {case['id']}")

    # Development templates are source manifests, not distribution packages.
    for path in sorted(glob.glob(str(ROOT / "packages" / "*" / "manifest.json"))):
        total += 1
        instance = load(Path(path))
        errors = list(manifest_validator.iter_errors(instance))
        if errors:
            failures += 1
            print(f"FAIL template {Path(path).relative_to(ROOT)}: {errors[0].message}")
        else:
            print(f"PASS template {Path(path).relative_to(ROOT)}")

    if failures:
        raise SystemExit(f"{failures} of {total} conformance case(s) failed")
    print(f"conformance OK ({total} cases)")


if __name__ == "__main__":
    main()
