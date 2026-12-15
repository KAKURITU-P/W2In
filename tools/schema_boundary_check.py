#!/usr/bin/env python3
"""Schema boundary checks for W2IN 0.1.

This complements tools/validate_schemas.py. It checks positive, negative and
boundary cases, and records known gaps between JSON Schema and the runtime.

Usage:
    python tools/schema_boundary_check.py

Requires: pip install jsonschema
"""

from __future__ import annotations

import copy
import glob
import json
from pathlib import Path

from jsonschema import Draft202012Validator

ROOT = Path(__file__).resolve().parent.parent
SCHEMAS = ROOT / "schemas"


def load(name: str) -> dict:
    return json.loads((SCHEMAS / name).read_text(encoding="utf-8"))


MANIFEST = load("manifest.schema.json")
PROTOCOL = load("protocol.schema.json")
MANIFEST_VALIDATOR = Draft202012Validator(MANIFEST)
PROTOCOL_VALIDATOR = Draft202012Validator(PROTOCOL)

MANIFEST_BASE = {
    "specVersion": "0.1",
    "id": "com.example.test",
    "name": "Test Input",
    "version": "1.0.0",
    "entry": "content/index.html",
    "protocol": {"min": 1, "max": 1},
}

# (label, validator, instance, expected, note)
cases: list[tuple[str, Draft202012Validator, object, bool, str]] = []


def manifest_case(label: str, changes: dict, expected: bool, note: str = "") -> None:
    instance = copy.deepcopy(MANIFEST_BASE)
    instance.update(changes)
    cases.append((label, MANIFEST_VALIDATOR, instance, expected, note))


def protocol_case(label: str, instance: dict, expected: bool, note: str = "") -> None:
    cases.append((label, PROTOCOL_VALIDATOR, instance, expected, note))


# ---------- manifest ----------
manifest_case("minimal manifest without integrity", {}, True)
manifest_case(
    "empty integrity.files",
    {"integrity": {"algorithm": "sha256", "files": {}}},
    False,
    "The development templates used to contain this; tools build fills it.",
)
manifest_case(
    "integrity with one file",
    {"integrity": {"algorithm": "sha256", "files": {"content/index.html": "0" * 64}}},
    True,
    "The schema cannot check that entry and every real file are listed; the runtime does.",
)
manifest_case("icon at a safe nested path", {"icon": "assets/icon.png"}, True)
manifest_case("icon with a space", {"icon": "assets/my icon.png"}, True,
              "The runtime's safe-path check allows spaces; the schema must not newly reject them.")
manifest_case("icon with an absolute path", {"icon": "/abs/icon.png"}, False)
manifest_case("icon with a backslash", {"icon": "..\\icon.png"}, False)
manifest_case("icon with a colon", {"icon": "a:b.png"}, False)
manifest_case("icon with a dot-dot segment", {"icon": "../icon.png"}, False)
manifest_case("version release", {"version": "1.0.0"}, True)
manifest_case("version pre-release and build", {"version": "1.0.0-rc.1+build"}, True)
manifest_case("version leading zero", {"version": "01.0.0"}, False)
manifest_case(
    "17 permissions across required and optional",
    {
        "permissions": {
            "required": [
                "input.keyboard", "input.pointer", "input.scroll", "input.text",
                "storage.private", "display.info", "storage.document",
                "feedback.haptic",
            ],
            "optional": [
                "clipboard.write", "system.share", "input.display-touch",
                "session.disconnect", "input.keyboard", "input.pointer",
                "input.scroll", "input.text", "storage.private",
            ],
        }
    },
    True,
    "The schema accepts it (each array <= 16). The runtime rejects the 17-entry "
    "total and the duplicate across required/optional.",
)

# ---------- protocol ----------
protocol_case("key.down", {"v": 1, "type": "key.down", "code": 42}, True)
protocol_case("key.down out of range", {"v": 1, "type": "key.down", "code": 128}, False)
protocol_case(
    "storage.set at schema maximum",
    {"v": 1, "type": "storage.set", "requestId": 1, "key": "k", "value": "a" * 65536},
    True,
    "RUNTIME: rejected with message_too_large because the message is over 16 KiB.",
)
protocol_case(
    "storage.set over schema maximum",
    {"v": 1, "type": "storage.set", "requestId": 1, "key": "k", "value": "a" * 65537},
    False,
)
protocol_case(
    "document.save at schema maximum",
    {"v": 1, "type": "document.save", "requestId": 1, "text": "a" * 262144},
    True,
    "RUNTIME: rejected with message_too_large because the message is over 16 KiB.",
)
protocol_case(
    "document.save over schema maximum",
    {"v": 1, "type": "document.save", "requestId": 1, "text": "a" * 262145},
    False,
)
protocol_case(
    "document.result at schema maximum",
    {"v": 1, "type": "document.result", "requestId": 1, "action": "open",
     "ok": True, "cancelled": False, "text": "a" * 262144},
    True,
    "RUNTIME: the outbound event has no 16 KiB check.",
)
protocol_case(
    "document.result over schema maximum",
    {"v": 1, "type": "document.result", "requestId": 1, "action": "open",
     "ok": True, "cancelled": False, "text": "a" * 262145},
    False,
)
protocol_case(
    "storage.value at schema maximum",
    {"v": 1, "type": "storage.value", "requestId": 1, "key": "k", "value": "a" * 65536},
    True,
)
protocol_case(
    "storage.value over schema maximum",
    {"v": 1, "type": "storage.value", "requestId": 1, "key": "k", "value": "a" * 65537},
    False,
)
protocol_case(
    "clipboard.write at limit",
    {"v": 1, "type": "clipboard.write", "text": "a" * 8192},
    True,
)
protocol_case(
    "clipboard.write over limit",
    {"v": 1, "type": "clipboard.write", "text": "a" * 8193},
    False,
)
protocol_case(
    "share.text at limit",
    {"v": 1, "type": "share.text", "text": "a" * 16384},
    True,
    "RUNTIME: the 16 KiB message limit leaves little room for the envelope.",
)
protocol_case(
    "share.text over limit",
    {"v": 1, "type": "share.text", "text": "a" * 16385},
    False,
)
for code in (
    "invalid_request_id",
    "document_too_large",
    "document_request_pending",
    "invalid_mime_types",
    "invalid_mime_type",
    "invalid_document_name",
    "invalid_haptic_effect",
    "invalid_subject",
    "text_too_large",
):
    protocol_case(f"error code {code}", {"v": 1, "type": "error", "code": code, "message": "x"}, True)
protocol_case(
    "unknown error code",
    {"v": 1, "type": "error", "code": "not_a_real_code", "message": "x"},
    False,
)
protocol_case(
    "display.touch without enabled",
    {"v": 1, "type": "display.touch"},
    False,
    "RUNTIME: defaults enabled to true. The schema is stricter.",
)
protocol_case(
    "pointer.button without down",
    {"v": 1, "type": "pointer.button", "button": "left"},
    False,
    "RUNTIME: defaults down to false. The schema is stricter.",
)

SESSION_READY_BASE = {
    "v": 1,
    "type": "session.ready",
    "sessionId": "s",
    "protocolVersion": 1,
    "specVersion": "0.1",
    "package": {"id": "dev.w2in.test", "name": "T", "version": "0.1.0"},
    "transport": {"kind": "legacy-tcp-v1", "state": "connected"},
    "capabilities": ["input.keyboard"],
    "permissions": ["input.keyboard"],
    "viewport": {"widthCss": 400, "heightCss": 800, "devicePixelRatio": 2.5,
                 "densityDpi": 420, "orientation": "portrait", "displayId": 0},
}
protocol_case("session.ready without limits", SESSION_READY_BASE, True)
protocol_case(
    "session.ready with limits",
    {**SESSION_READY_BASE, "limits": {
        "maxMessageBytes": 16384, "maxHeldKeys": 16, "maxTextCodePoints": 64,
        "maxDelta": 2048, "maxWheel": 1200, "maxStorageValue": 65536,
        "maxDocumentBytes": 262144, "maxClipboardBytes": 8192,
        "maxShareBytes": 16384, "maxHapticMs": 60}},
    True,
)
protocol_case(
    "session.ready with a negative limit",
    {**SESSION_READY_BASE, "limits": {"maxDelta": -1}},
    False,
)

# ---------- run ----------
failed = 0
for label, validator, instance, expected, note in cases:
    valid = not list(validator.iter_errors(instance))
    status = "PASS" if valid == expected else "FAIL"
    if status == "FAIL":
        failed += 1
    print(f"{status} {label}: schema={'valid' if valid else 'invalid'} expected={'valid' if expected else 'invalid'}")
    if note:
        print(f"     {note}")

# The development templates must validate without an integrity placeholder.
for path in sorted(glob.glob(str(ROOT / "packages" / "*" / "manifest.json"))):
    instance = json.loads(Path(path).read_text(encoding="utf-8"))
    errors = list(MANIFEST_VALIDATOR.iter_errors(instance))
    if errors:
        failed += 1
        print(f"FAIL template {Path(path).relative_to(ROOT)}: {errors[0].message}")
    else:
        print(f"PASS template {Path(path).relative_to(ROOT)}")

if failed:
    raise SystemExit(f"{failed} schema boundary case(s) failed")
print("schema boundary checks OK")
