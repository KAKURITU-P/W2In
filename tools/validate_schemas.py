#!/usr/bin/env python3
"""Validate W2IN schemas against the built sample and protocol examples.

Usage:
    python tools/validate_schemas.py [package.w2in ...]

With no arguments, validates every dist/*.w2in that exists.

Requires: pip install jsonschema
This is a development check; the reference runtime performs its own validation.
"""

from __future__ import annotations

import json
import sys
import zipfile
from pathlib import Path

from jsonschema import Draft202012Validator

ROOT = Path(__file__).resolve().parent.parent
SCHEMAS = ROOT / "schemas"


def load(name: str) -> dict:
    return json.loads((SCHEMAS / name).read_text(encoding="utf-8"))


def check(label: str, schema: dict, instance: object) -> None:
    validator = Draft202012Validator(schema)
    errors = sorted(validator.iter_errors(instance), key=lambda e: list(e.path))
    if errors:
        print(f"FAIL {label}")
        for error in errors:
            location = ".".join(str(p) for p in error.path) or "<root>"
            print(f"  {location}: {error.message}")
        raise SystemExit(1)
    print(f"OK   {label}")


def main() -> None:
    packages = [Path(arg) for arg in sys.argv[1:]]
    if not packages:
        packages = sorted((ROOT / "dist").glob("*.w2in"))
    if not packages:
        raise SystemExit("no .w2in packages found")
    manifest_schema = load("manifest.schema.json")
    protocol_schema = load("protocol.schema.json")
    preset_schema = load("preset-export.schema.json")

    for package in packages:
        with zipfile.ZipFile(package) as archive:
            manifest = json.loads(archive.read("manifest.json"))
        check(f"manifest {package.name}", manifest_schema, manifest)

    messages = [
        {"v": 1, "type": "client.hello", "protocolVersion": 1,
         "capabilities": ["text.unicode", "pointer.relative", "wheel.axis"]},
        {"v": 1, "type": "key.down", "code": 42, "extended": False},
        {"v": 1, "type": "key.tap", "code": 30},
        {"v": 1, "type": "text", "text": "W2IN"},
        {"v": 1, "type": "pointer.move", "dx": 12, "dy": -8},
        {"v": 1, "type": "pointer.button", "button": "left", "down": True},
        {"v": 1, "type": "wheel", "dx": 0, "dy": 120},
        {"v": 1, "type": "storage.set", "requestId": 1, "key": "preset.main", "value": "{}"},
        {"v": 1, "type": "document.open", "requestId": 2,
         "mimeTypes": ["application/json", "text/plain"]},
        {"v": 1, "type": "document.save", "requestId": 3, "text": "{}",
         "suggestedName": "preset.json", "mimeType": "application/json"},
        {"v": 1, "type": "haptic.pulse", "effect": "long-press"},
        {"v": 1, "type": "clipboard.write", "text": "copied"},
        {"v": 1, "type": "share.text", "text": "shared", "subject": "W2IN"},
        {"v": 1, "type": "document.result", "requestId": 2, "action": "open",
         "ok": True, "cancelled": False, "name": "preset.json",
         "mimeType": "application/json", "text": "{}", "size": 2},
        {"v": 1, "type": "session.disconnect"},
        {"v": 1, "type": "transport.state", "state": "connected", "detail": None},
        {"v": 1, "type": "input.released", "reason": "blur", "count": 2, "sent": 2},
        {"v": 1, "type": "permissions.changed",
         "permissions": ["input.keyboard"], "revoked": ["input.pointer"]},
        {"v": 1, "type": "error", "code": "PERMISSION_DENIED",
         "permission": "input.keyboard", "message": "denied"},
        {"v": 1, "type": "error", "code": "INVALID_ARGUMENT",
         "detail": "invalid_scancode", "message": "bad code"},
        {"v": 1, "type": "session.ready", "sessionId": "s", "protocolVersion": 1,
         "specVersion": "0.1",
         "package": {"id": "dev.w2in.sample", "name": "Sample", "version": "0.1.1",
                     "packageSha256": "0" * 64},
         "transport": {"kind": "legacy-tcp-v1", "state": "connected"},
         "capabilities": ["input.keyboard", "text.unicode"],
         "permissions": ["input.keyboard"],
         "requestedPermissions": ["input.keyboard"],
         "requiredPermissions": ["input.keyboard"],
         "optionalPermissions": [],
         "permissionDetails": [{
             "id": "input.keyboard", "required": True, "reason": "keys",
             "runtimeDescription": "Generate keyboard events.", "declared": True,
             "supported": True, "granted": True, "revoked": False,
         }],
         "viewport": {"widthCss": 400, "heightCss": 800, "devicePixelRatio": 2.5,
                      "densityDpi": 420, "orientation": "portrait", "displayId": 0}},
    ]
    for index, message in enumerate(messages):
        check(f"protocol message #{index} ({message['type']})", protocol_schema, message)

    preset = {
        "format": "w2in.presets",
        "version": 1,
        "activePreset": "main",
        "presets": [{
            "id": "main",
            "name": "Main",
            "buttons": [{
                "id": "esc",
                "label": "Esc",
                "action": {"type": "key", "code": 1},
            }],
        }],
    }
    check("preset export example", preset_schema, preset)

    print("schemas OK")


if __name__ == "__main__":
    main()
