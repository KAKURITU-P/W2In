# 13. Release signing and updates

Status: Beta. This document describes the signing setup for `W2IN Box`.
It intentionally contains no private key or password.

## 13.1 Key location

- Keystore: outside the repository, at `%USERPROFILE%\.w2in\w2in-release.jks`
  (current development machine).
- Alias: `w2in`.
- Algorithm: RSA 4096, valid for 10,000 days.
- Certificate SHA-256:
  `71:6C:CB:E6:54:41:A3:C7:2A:D1:A9:C0:57:71:4B:E2:CD:2E:98:0B:D8:B9:3B:C0:73:EE:BE:CF:A3:2A:D3:BA`

The keystore and its password file are **not** in this repository.
Back them up securely. If the key is lost, Android will not accept an
update over an installed W2IN Box.

## 13.2 Configuration

Gradle reads these names from environment variables or the git-ignored
`local.properties`:

```
W2IN_RELEASE_STORE_FILE
W2IN_RELEASE_STORE_PASSWORD
W2IN_RELEASE_KEY_ALIAS
W2IN_RELEASE_KEY_PASSWORD
```

`app/build.gradle.kts` creates the `release` signing config only when all
four are present. Otherwise `:app:assembleRelease` produces an unsigned APK
and prints a warning. Debug builds do not need these values.

## 13.3 Building and verifying

```powershell
.\gradlew.bat :app:assembleRelease
$apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk
```

Expected certificate SHA-256 is the fingerprint in §13.1.

## 13.4 Update rules

- Increment `versionCode` for every distributed build. Android rejects a
  lower or equal version code for an in-place update.
- Keep the same application id (`dev.w2in.reference`) and signing key.
- Never publish a build signed by the debug key as a release.
- Do not commit `local.properties`, the keystore, or the password file.
- Release notes must state the `versionName`, `versionCode`, and package
  fingerprints when they change.

## 13.4.1 Release assets

W2IN Box releases contain only the Box APK (and `SHA256SUMS.txt` when the
release notes list it). VN/FX packages are distributed by
[W2In-Pads](https://github.com/KAKURITU-P/W2In-Pads); do not bundle old copies
into new Box releases. Published release assets and release history are never
deleted or replaced without explicit approval.

Installing a new signature over an existing app may require uninstalling the
old one. Because that erases app data, get explicit user approval first.

## 13.5 First release

- Tag: `v0.1.0-beta`
- APK: `W2IN-Box.apk`
- `versionCode`: 3
- `versionName`: `0.1.0-beta`
- The internal Beta.2 development build is the content of this first
  public pre-release.

## 13.6 Second pre-release

- Tag: `v0.1.0-beta.2`
- APK: `W2IN-Box.apk`
- `versionCode`: 4
- `versionName`: `0.1.0-beta.2`
- Same application id and signing certificate as `v0.1.0-beta`, so it can
  update the earlier public install.

## 13.7 Third pre-release

- Tag: `v0.1.0-beta.3`
- APK: `W2IN-Box.apk`
- `versionCode`: 5
- `versionName`: `0.1.0-beta.3`
- Security hardening: generation-bound bridge, signer-bound storage/origin,
  native user-interaction gating for host APIs, async document binding,
  WebView worker/WebRTC restrictions, renderer recovery.
- Product UI: compact status + menu, developer mode hidden by default.

## 13.8 Fourth pre-release

- Tag: `v0.1.0-beta.4`
- APK: `W2IN-Box.apk`
- `versionCode`: 6
- `versionName`: `0.1.0-beta.4`
- Unsigned install IDs in storage/origin namespaces.
- One-shot native gesture consumption for document, clipboard, and share.
- Trusted management dialogs block package input.
- WebView regeneration across different origin subjects.
- VN/FX parity follow-up against the upstream 1.0.0/1.0.1 sources.

## 13.9 Fifth pre-release

- Tag: `v0.1.0-beta.5`
- APK: `W2IN-Box.apk`
- `versionCode`: 7
- `versionName`: `0.1.0-beta.5`
- Native-parity-focused VN/FX package updates.
- Consent dialogs no longer stack when another package is imported.
- Product UI retained; no new specification surface.

## 13.10 Sixth pre-release

- Tag: `v0.1.0-beta.6`
- APK: `W2IN-Box.apk`
- `versionCode`: 8
- `versionName`: `0.1.0-beta.6`
- VN palette/layout strings aligned with WingRDPad-VN 1.0.0.
- FX light Canvas palette and nearest-free live snap aligned with
  WingRDPad-FX 1.0.1.
- Side-by-side main-screen screenshots and dominant-colour comparisons added.

## 13.11 Seventh pre-release

- Tag: `v0.1.0-beta.7`
- APK: `W2IN-Box.apk`
- `versionCode`: 9
- `versionName`: `0.1.0-beta.7`
- Input-first product UI: no persistent Box toolbar, Back opens management.
- Management screens for Inputs, Input administration, Box settings, and
  developer details.
- Small-screen management checked at 1080x1240.
- VN/FX main-screen comparison repeated with the Input-first layout.

## 13.12 Eighth pre-release

- Tag: `v0.1.0-beta.8` (`9b921d2`)
- APK: `W2IN-Box.apk`
- `versionCode`: 10
- `versionName`: `0.1.0-beta.8`
- Import trust/consent UI, optional package icons, icon validation and icon
  display in the Box.

## 13.13 Ninth pre-release

- Tag: `v0.1.0-beta.9` (`2b0fed6`)
- APK: `W2IN-Box.apk`
- `versionCode`: 11
- `versionName`: `0.1.0-beta.9`
- Package update management, trust-change handling, rollback and retained
  versions, and explicit saved-data migration.
- No bundled sample `.w2in` and no bundled-sample install path.
- The published APK was rebuilt from `e985a50` (launcher icon) and replaced on
  2026-12-15. The tag was not moved. See `docs/25-release-traceability.md`.

## 13.14 Release traceability

Every public release records at least:

- the release tag and its commit,
- the source commit used to build the APK,
- APK `versionCode` / `versionName`,
- APK SHA-256 (from `SHA256SUMS.txt`),
- signing certificate SHA-256,
- release URL and publication date.

Policy: a published APK is not replaced in place. If its content must change,
publish a new version. The beta.9 replacement is a documented exception made
before this policy; it is recorded in `docs/25-release-traceability.md` and is
not repeated. Any future exception requires explicit representative approval
and a recorded reason, old hash and new hash.
