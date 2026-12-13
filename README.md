# W2IN — WingRDP Input Package format (0.1 Beta)

W2IN is a package format and restricted runtime for **input pads** used
with [WingRDP](https://github.com/) (LG WING swivel-mode RDP client).
A `.w2in` package contains HTML/CSS/JS and a manifest; the runtime exposes
a small, permissioned input API instead of raw RDP or native APIs.

This repository is the reference implementation and the working draft of
the specification. It is **Beta**: the spec is provisional and is expected
to change based on implementation findings.

```
.w2in (ZIP) ──► Runtime Core ──► InputTransport ──► WingRDP Display
   content/       validation        legacy TCP        (unmodified)
   manifest.json  permissions       127.0.0.1:3390
                  input ledger
```

## Status / evidence

| Item | State |
| --- | --- |
| Package format + manifest + integrity | Implemented, deterministic build, Ed25519 detached signature |
| Runtime Core | Implemented (session, permissions, ledger, limits, storage) |
| WebView sandbox | Implemented (`https://w2in.local`, CSP, no network) |
| Legacy TCP adapter | Implemented against unmodified WingRDP 1.4.2 |
| Sample package `dev.w2in.sample` | Built and signed (`dist/sample.w2in`) |
| APK `WingRDPad-W2IN` | Built, installed, tested on LG WING (A142) |
| Actual input delivery | Verified in unmodified WingRDP Display log (see `docs/11-verification.md`) |
| RDP session injection | **Not** end-to-end tested (no RDP session was established) |

## Repository layout

| Path | Purpose |
| --- | --- |
| `docs/` | Analysis, specification, protocol, package format, security, roadmap |
| `schemas/` | JSON Schema for manifest, protocol messages, preset export |
| `sdk/` | Official JS SDK + TypeScript definitions |
| `packages/sample/` | Reference package source (authored manifest, content) |
| `runtime-core/` | Transport-independent runtime (Kotlin, JVM-testable) |
| `transport-legacy/` | Adapter for WingRDP's existing TCP input protocol |
| `app/` | Android reference runtime `WingRDPad-W2IN` |
| `tools/` | Key generation, package build/inspect, hash recomputation |
| `dist/` | Built `.w2in` packages |
| `captures/` | Device evidence captured during verification |

## Requirements

- JDK 17
- Android SDK platform 34 + build-tools 34.0.0
- Gradle wrapper 8.7 (included)
- For device tests: `adb` and an LG WING (or any API 28+ device) running
  unmodified WingRDP Display

Set `ANDROID_HOME` or the legacy `sdk.dir` in `local.properties`.

## Build

```powershell
# tests (JVM only; no device needed)
.\gradlew.bat :runtime-core:test :transport-legacy:test

# sample package (recomputes integrity hashes, signs with the dev key)
.\gradlew.bat :tools:run --args="build packages/sample dist/sample.w2in --key tools/keys/dev.w2in.sample.private --key-id dev.w2in.sample"

# APK
.\gradlew.bat :app:assembleDebug

# JSON Schema examples (requires: pip install jsonschema)
python tools/validate_schemas.py
```

Outputs:

- `app/build/outputs/apk/debug/app-debug.apk` — installable `WingRDPad-W2IN`
- `dist/sample.w2in` — signed sample package

## Run on a device

1. Launch **WingRDP Display** (the display-side app). Its TCP input
   listener starts automatically on `127.0.0.1:3390`.
2. Install and open `WingRDPad-W2IN`. The bundled `dev.w2in.sample` package
   is available from **Import .w2in** / **Packages**.
3. Grant the requested permissions, then use the pad. Keyboard, pointer,
   wheel, text, display-touch and explicit disconnect are sent to Display.

Test-only intent extras (debug builds):

```powershell
adb shell am start -n dev.w2in.reference/.MainActivity --ez grant_all true --ez selftest true
adb shell am start -n dev.w2in.reference/.MainActivity --ez grant_all true --ez disconnect_test true
```

`grant_all` grants every requested permission without dialogs. It exists to
make automated verification reproducible; a production runtime must not
ship it as a silent path suitable for third-party packages.

## Security posture (summary)

- Packages are untrusted. Absolute/`..` paths, duplicate ZIP entries,
  over-size entries and hash mismatches are rejected.
- WebView content is served from `https://w2in.local` with CSP and network
  access denied. `file://`, `content://` and `javascript:` navigation are
  blocked.
- No raw RDP, filesystem, network or Android input APIs are exposed.
  RDP credentials never enter a package.
- A single ledger owns pressed keys/buttons; releases are emitted on blur,
  disconnect, app stop and explicit disconnect, and are flushed before the
  socket closes.
- Legacy TCP has **no authentication and no acknowledgements**, binds only
  to IPv4 loopback, and permits one client. It is an interoperability
  adapter, not the W2IN standard transport; see `docs/10-limitations.md`.

## Licensing

- Implementation: Apache License 2.0 (`LICENSE`).
- Specification policy: `WOSP.md` (no restrictions beyond Apache-2.0).
- WingRDP and the VN/FX pads are independent projects and are **not**
  modified or vendored here.

## Documentation

- `docs/01-analysis.md` — source analysis of WingRDP / VN / FX / SWingRDP
- `docs/02-vn-fx-compatibility.md` — interaction compatibility matrix
- `docs/03-spec.md` — W2IN 0.1 specification overview
- `docs/04-protocol.md` — web ↔ runtime message protocol
- `docs/05-package-format.md` — `.w2in` layout, manifest, integrity, signatures
- `docs/06-auth-permissions.md` — identity, approval and permission model
- `docs/07-threat-model.md` — assets, threats, mitigations, residual risk
- `docs/08-architecture.md` — reference architecture and reusable core
- `docs/09-roadmap.md` — next phases (VN/FX ports, trust anchors, transports)
- `docs/10-limitations.md` — legacy TCP limits and unresolved decisions
- `docs/11-verification.md` — what was actually tested and observed
