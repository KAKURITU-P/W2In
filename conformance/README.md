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

### Third-party execution

Requirements:

- Python 3.9+ and `jsonschema` (`pip install jsonschema`) for the Schema runner.
- JDK 17 and the Gradle wrapper for the runtime vectors.
- The Android SDK is not needed by `runtime-core` itself, but the Gradle build
  configures the Android `:app` module. Set `ANDROID_HOME` (or `sdk.dir` in
  `local.properties`) if your environment requires it to configure the build.

Steps:

```powershell
git clone <repository>
cd <repository>
git checkout <reviewed commit>
python tools\run_conformance.py
.\gradlew.bat :runtime-core:test --tests "dev.w2in.core.ConformanceVectorsTest" --console=plain
```

Expected:

```text
conformance OK (29 cases)
BUILD SUCCESSFUL
```

To run the vectors against another implementation:

1. Read `manifest/cases.json` and `protocol/cases.json`.
2. Implement the manifest validation and the client message handling.
3. Compare each result with `valid` / `runtimeValid` / `expect`.
4. Report per profile: pass, fail, unsupported (declared), or not applicable.
5. Do not claim a capability you marked unsupported.

A result table template:

| Case | Expected | Actual | Profile | Result |
| --- | --- | --- | --- | --- |
| manifest-minimal | valid | valid | Package | PASS |
| key-down-valid | ok | ok | Runtime | PASS |

The suite is development tooling, not a certification. A passing result does
not prove security or device behavior.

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
