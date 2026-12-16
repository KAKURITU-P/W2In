# W2IN 1.0 — WingRDP Input Package format

**W2IN** is pronounced **W-Twin**. The name stands for **Web WingRDP Input**,
**WingRDP 2nd Input**, and the **twin-screen** architecture it targets.

W2IN is an implementation-independent package format and restricted runtime
for **input pads** used with WingRDP-style remote desktops. A `.w2in` package
contains HTML/CSS/JS and a manifest; the runtime exposes a small, permissioned
input API instead of raw RDP or native APIs. HTML, CSS, and JavaScript are the
primary development technologies. The official SDK is optional.

This repository is the reference implementation and the specification home.
W2IN 1.0 was adopted on 2026-12-15 (`spec/09-adoption.md`). The package format
remains `0.1` and the session protocol remains `1`. WOSP 1.0 is adopted and is
tracked separately.

```
.w2in (ZIP) ──► Runtime Core ──► InputTransport ──► WingRDP Display
   content/       validation        legacy TCP        (unmodified)
   manifest.json  permissions       127.0.0.1:3390
                  input ledger
                  active-session gate
```

## Official Inputs

W2IN Box is the platform. Official W2IN VN/FX Input development and
distribution are maintained in
[W2In-Pads](https://github.com/KAKURITU-P/W2In-Pads). Check that repository for
the current published Input packages. This repository keeps the runtime,
specification, SDK, samples, and historical VN/FX artifacts.

## Status / evidence

| Item | State |
| --- | --- |
| Package format + manifest + optional integrity | Implemented; deterministic build; optional detached Ed25519 |
| Runtime Core | Implemented (session, permission intersection, ledger, limits, storage) |
| WebView sandbox | Implemented (per-package origin, CSP, network denied, native APIs denied) |
| Legacy TCP adapter | Implemented against unmodified WingRDP 1.4.2 |
| Reference packages | `sample`; VN and FX functional ports |
| APK `W2IN Box` | Built; `app/build/outputs/apk/release/app-release.apk` |
| Actual input delivery | Verified in unmodified WingRDP Display log on A142 and G8341; see `docs/11-verification.md` |
| RDP session injection | Representative device confirmation (2026-12-15): works. Input types and device were not recorded |
| Devices | A142 (Android 16 / API 36) and Sony G8341 (LineageOS 14 / API 34) |

The A142 test device is **not** an LG WING. It reports model `A142`, device
codename `Pacman`, and Android 16 (API 36). A Sony G8341 (`poplar_kddi`)
running LineageOS 14 / Android 14 (API 34) was used as a second device.

## Repository layout

| Path | Purpose |
| --- | --- |
| `docs/` | Analysis, specification, protocol, package format, security, roadmap, verification records |
| `spec/` | Normative index and conventions for the specification; `spec/` migration is in progress |
| `schemas/` | JSON Schema for manifest, protocol messages, preset export |
| `sdk/` | Official JS SDK + TypeScript definitions |
| `packages/sample/` | Reference package exercising every input primitive |
| `packages/minimal/` | Small third-party Input template using the public SDK |
| `packages/vn/` | Functional W2IN port of the VN interaction model |
| `packages/fx/` | Functional W2IN port of the FX grid; model modules reusable by Creator |
| `runtime-core/` | Transport-independent runtime (Kotlin, JVM-testable) |
| `transport-legacy/` | Adapter for WingRDP's existing TCP input protocol |
| `app/` | Android reference runtime `W2IN Box` |
| `tools/` | Key generation, package build/inspect, hash recomputation |
| `dist/` | Built `.w2in` packages |
| `captures/` | Device evidence captured during verification |

## Requirements

- JDK 17
- Android SDK platform 34 + build-tools 34.0.0
- Gradle wrapper 8.7 (included)
- For device tests: `adb` and any API 28+ device running unmodified WingRDP Display

Set `ANDROID_HOME` or the legacy `sdk.dir` in `local.properties`.

## Build

```powershell
# tests (JVM only; no device needed)
.\gradlew.bat :runtime-core:test :transport-legacy:test

# reference packages (recomputes integrity hashes, signs with dev keys)
.\gradlew.bat :tools:run --args="build packages/sample dist/sample.w2in --key tools/keys/dev.w2in.sample.private --key-id dev.w2in.sample"
.\gradlew.bat :tools:run --args="build packages/vn dist/vn.w2in --key tools/keys/dev.w2in.reference.private --key-id dev.w2in.reference"
.\gradlew.bat :tools:run --args="build packages/fx dist/fx.w2in --key tools/keys/dev.w2in.reference.private --key-id dev.w2in.reference"
.\gradlew.bat :tools:run --args="build packages/minimal dist/minimal.w2in --key tools/keys/dev.w2in.reference.private --key-id dev.w2in.reference"

# APK
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease   # needs the signing values in docs/13-release-signing.md

# JSON Schema examples (requires: pip install jsonschema)
python tools/validate_schemas.py

# VN/FX model logic (requires: pip install js2py)
python tools/vn_model_check.py
python tools/fx_model_check.py
```

Outputs:

- `app/build/outputs/apk/release/app-release.apk` — signed `W2IN Box`
  (debug APK: `app/build/outputs/apk/debug/app-debug.apk`)
- `dist/sample.w2in`, `dist/vn.w2in`, `dist/fx.w2in` — signed reference packages

Development private keys are under `tools/keys/` and are git-ignored. Only
public keys are committed.

## Run on a device

1. Launch **WingRDP Display**. Its TCP input listener starts automatically on
   `127.0.0.1:3390`.
2. Install and open `W2IN Box`. With no Input installed, the management screen
   opens with the import route.
3. Import a `.w2in` package (official VN/FX are distributed by W2In-Pads, or
   build `dist/vn.w2in` / `dist/fx.w2in` from this repository).
4. Review the runtime approval screen, grant permissions, then use the pad.
   Keyboard, pointer, scroll, text, display information and explicit
   disconnect are sent to Display.

The Box APK does not bundle a sample `.w2in` (removed in v0.1.0-beta.9).
Existing installed Inputs and saved data are not affected by that removal.

Debug-only intent extras (absent from release builds):

```powershell
adb shell am start -n dev.w2in.reference/.MainActivity --ez grant_all true --ez selftest true
adb shell am start -n dev.w2in.reference/.MainActivity --ez grant_all true --ez disconnect_test true
```

`grant_all` exists only in the debug source set to make automated verification
reproducible. Release builds have no test-hook path that can silently grant
third-party permissions.

## Security posture (summary)

- Packages are untrusted. Absolute/`..` paths, duplicate ZIP entries,
  over-size entries and hash mismatches are rejected.
- WebView content is served from a **distinct origin per package** with CSP and
  network access denied. `file://`, `content://`, `javascript:` navigation,
  file choosers, camera/microphone requests, geolocation and package-controlled
  native JS dialogs are blocked.
- No raw RDP, filesystem, network or Android input APIs are exposed.
  RDP credentials never enter a package.
- Effective permission = package declaration ∩ user approval ∩ runtime
  capability. Input also requires an active, foreground execution session.
- A single ledger owns pressed keys/buttons; releases are emitted on blur,
  disconnect, app stop, permission revocation and explicit disconnect, and are
  flushed before the socket closes.
- Legacy TCP has **no authentication and no acknowledgements**, binds only to
  IPv4 loopback, and permits one client. It is an interoperability adapter,
  not the W2IN standard transport; see `docs/10-limitations.md`.
- RDP final input injection was confirmed working by the representative on a
  device (2026-12-15). Input types, device and host were not recorded. Earlier
  evidence stopped at WingRDP Display's input handler.

## Licensing

- Implementation: Apache License 2.0 (`LICENSE`).
- Specification policy: `WOSP.md` (W2IN Open Specification Policy `1.0`,
  adopted 2026-12-16; no restrictions beyond Apache-2.0).
- WingRDP and the VN/FX pads are independent projects and are **not**
  modified or vendored here.

## Documentation

- `docs/01-analysis.md` — source analysis of WingRDP / VN / FX / SWingRDP
- `docs/02-vn-fx-compatibility.md` — interaction compatibility matrix
- `spec/01-overview.md` — W2IN 1.0 RC1 candidate specification overview (`docs/03-spec.md` is a redirect)
- `spec/02-protocol.md` — session protocol v1 (`docs/04-protocol.md` is a redirect)
- `spec/03-package-format.md` — `.w2in` layout, manifest, integrity, signatures (`docs/05-package-format.md` is a redirect)
- `spec/04-identity-permissions.md` — identity, trust, storage, approval and permission model (`docs/06-auth-permissions.md` is a redirect)
- `docs/07-threat-model.md` — assets, threats, mitigations, residual risk
- `docs/08-architecture.md` — reference architecture and reusable core
- `docs/09-roadmap.md` — next phases (Creator, trust anchors, transports)
- `docs/10-limitations.md` — legacy TCP limits and unresolved decisions
- `docs/11-verification.md` — what was actually tested and observed
- `docs/12-vn-fx-ports.md` — reference package ports and Creator reuse
- `docs/13-release-signing.md` — release key handling and update rules
- `docs/14-security-review.md` — review findings, fixes, residual risk
- `docs/15-parity-matrix.md` — VN/FX feature matrix against upstream
- `docs/16-source-provenance.md` — upstream tags, commits, archive hashes
- `docs/17-input-developer-guide.md` — public guide for third-party Input developers
- `docs/18-pointer-scaling-response.md` — pointer unit clarification for W2In-Pads
- `docs/19-specification-maturation.md` — Phase 1/2/3 design and status ledger
- `docs/20-change-notice-pads-swingrdp.md` — notice to Input and SWingRDP teams
- `docs/21-package-updates.md` — package versions, in-place updates, rollback
- `docs/22-message-transfer-design.md` — 0.2 proposal for bulk transfer (not implemented)
- `docs/23-identity-trust-update-0.2.md` — 0.2 normative candidates
- `docs/24-wosp-improvement-proposal.md` — WOSP improvement proposal (WOSP 1.0 adopted)
- `docs/25-release-traceability.md` — tag / source / APK / SHA-256 / signature record
- `docs/26-phase3-verification.md` — verification results for the errata branch
- `docs/27-v1.0-readiness.md` — assessment of a direct 1.0 RC without 0.2
- `docs/28-1.0-compatibility-evaluation.md` — RC1 compatibility evaluation
- `docs/29-wosp-legal-review-checklist.md` — WOSP legal items still unconfirmed
- `docs/30-w2in-box-next-stable-plan.md` — W2IN Box next stable candidate work plan
- `docs/31-device-verification-checklist.md` — representative-facing device checklist
- `docs/32-back-navigation-research-backlog.md` — Back/flick navigation research backlog
- `docs/33-third-party-execution-reports.md` — third-party execution instances vs conformance verification
- `docs/34-input-display-and-back-settings.md` — Input full-screen, Back mode and gesture-protection settings
- `docs/35-package-info-presentation.md` — installed-package information and trust presentation
- `docs/notices/` — change notices for the Wiki, SWingRDP and W2In-Pads
- [`CONTRIBUTORS.md`](CONTRIBUTORS.md) — code and review contributors, founder and maintainer
- `spec/README.md` — normative index and document classes
- `spec/CONVENTIONS.md` — MUST/SHOULD/MAY and normative/informative conventions
- `spec/MIGRATION.md` — migration record for the normative documents
- `spec/05-conformance.md` — profiles, claims and the no-certification rule
- `spec/06-compatibility.md` — 1.x guarantees, deprecation and version axes
- `spec/07-web-environment.md` — minimum web execution environment contract
- `spec/08-reference-implementation-status.md` — met / partial / gap / unverified record (informative)
- `conformance/` — manifest and protocol conformance vectors
