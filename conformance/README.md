# W2IN Conformance Vectors

Status: minimal suite for W2IN 1.0 RC1 candidate.

## Layout

```text
conformance/
  README.md
  manifest/cases.json   manifest Schema + ManifestParser cases
  protocol/cases.json   protocol Schema + W2inSession cases
```

## Case format

### Manifest

```json
{
  "id": "manifest-minimal",
  "valid": true,
  "runtimeValid": true,
  "manifest": { "specVersion": "0.1", "...": "..." }
}
```

- `valid`: expected JSON Schema result.
- `runtimeValid`: expected `ManifestParser` result. Defaults to `valid`.
- A difference records a known limitation of JSON Schema, not a suite failure.

### Protocol

```json
{
  "id": "key-down-valid",
  "direction": "client",
  "valid": true,
  "declared": ["input.keyboard"],
  "granted": ["input.keyboard"],
  "message": { "v": 1, "type": "key.down", "code": 42 },
  "expect": { "ok": true }
}
```

- `valid`: expected JSON Schema result.
- `direction`: `client` for Web → Runtime. Runtime → Web vectors are Schema-only.
- `declared` / `granted`: permission wire names. Default: all permissions.
- `expect`: the synchronous ack. For errors: `code`, optional `detail`.

## Run

```powershell
python tools\run_conformance.py
.\gradlew.bat :runtime-core:test --console=plain
```

The Python runner checks the JSON Schemas and the development templates. The
Kotlin `ConformanceVectorsTest` checks `ManifestParser` and `W2inSession`.

## What this suite does not cover

- Device, WebView or OS behavior.
- RDP injection.
- Signature trust or user consent UI.
- Every optional host API.
- Fuzzing.

Passing is not a safety certification. See `spec/05-conformance.md`.

## Adding a case

1. Add the vector with an `id`.
2. Run both commands.
3. If Schema and runtime intentionally differ, set `runtimeValid` and add a
   `note`.
4. Do not weaken a case to make an implementation pass. Record the difference
   and decide which side is correct.
