# 25. Release Traceability

Status: record of existing releases and policy for future ones. No tag,
Release or asset is changed by this document.

## 25.1 Why this exists

A release tag, the source used to build the APK, the APK bytes, their SHA-256
and the signing certificate are different artifacts. They must be recorded
separately so a user can reproduce or verify what was published.

The `v0.1.0-beta.9` release is the reason for this policy: the tag stayed at
`2b0fed6`, while the published APK was rebuilt from `e985a50` to add a
launcher icon.

## 25.2 Recorded releases

Signing certificate SHA-256 for W2IN Box (from `docs/13-release-signing.md`
§13.1):

`71:6C:CB:E6:54:41:A3:C7:2A:D1:A9:C0:57:71:4B:E2:CD:2E:98:0B:D8:B9:3B:C0:73:EE:BE:CF:A3:2A:D3:BA`

| Release | Tag | Tag commit | APK source commit | versionCode / Name | APK SHA-256 | Published | Assets |
| --- | --- | --- | --- | --- | --- | --- | --- |
| W2IN Box v0.1.0-beta.8 | `v0.1.0-beta.8` | `9b921d2` | `9b921d2` (no revision recorded) | 10 / `0.1.0-beta.8` | `d993d2eabc429ee9444c34e78236aded0634eebbf44140c0c0fd9227e21a29f2` | 2026-12-14 | APK, VN, FX, checksums |
| W2IN Box v0.1.0-beta.9 | `v0.1.0-beta.9` | `2b0fed6` | `e985a50` (APK revised) | 11 / `0.1.0-beta.9` | `ebbc14465a27b6532d285f6f1dcbe03eadd5311d2ee8700ad9e74e21be7b3a0c` | 2026-12-14; APK revised 2026-12-15 | APK, checksums |
| W2IN Box v1.0.0-rc.1 | `v1.0.0-rc.1` | `13e7318` | `13e7318` | 12 / `1.0.0-rc.1` | `24cbb7578e7dbb51b37273163f71e5e768baa6221b82275ab1d6f0c8f86e6911` | 2026-12-15 | APK, checksums, device-check.w2in |
| W2IN Box v1.0.0 | `v1.0.0` | `c1931ef` | `c1931ef` | 13 / `1.0.0` | `97dd661a15ee75102ffdaf15dc2cd32fa8422c2910bf93e82c39a2ee7b81154c` | 2026-12-15 | APK, checksums, device-check.w2in |
| W2IN Box v1.1.0 | `v1.1.0` | `27ae44f` | `27ae44f` | 14 / `1.1.0` | `ab3556d5074c4e249986033b34efe0726e818d2c514b981c3cc967d197f38f75` | 2026-12-16 | APK, checksums |
| W2IN Box v1.1.1 | `v1.1.1` | `7bcc5e8` | `7bcc5e8` | 15 / `1.1.1` | `9d71bbf720f676e9240dd967be6b8ad08da5f3eb15a48dc1a5337cd6d633c960` | 2026-12-16 | APK, checksums |

`v1.1.1` is the current Latest Release. The `spec-v1.0*` and `wosp-v1.0`
specification tags are unchanged.

The `v1.0.0-rc.1` tag is a **product** tag (W2IN Box). The `spec-v1.0-rc1` and
`spec-v1.0-rc2` tags are **specification** tags. They are separate namespaces.

The v1.0.0-rc.1 build is not confirmed to be bit-for-bit reproducible. Use the
published SHA-256 as the artifact identifier. A device-check package is attached
for manual verification; it is not an official Input.

Notes:

- The beta.8 asset list also included `VN.w2in`
  (`a02552e44e360cb2827b6b50ea80f0fc6042dacfa3a6e90d5222c805a264c678`) and
  `FX.w2in` (`a35837cae97094c76f86f23dcf856ddfd799d5e65fb7bd7a939e10a3c3365bc1`).
  Those are historical sample assets, not the current official distribution.
- The beta.9 APK hash above is the hash of the current (revised) APK from
  `SHA256SUMS.txt`. The hash of the pre-revision APK is not recorded here and is
  not reconstructible from the repository.
- `versionCode` / `versionName` are in `app/build.gradle.kts` at the build
  commit. The tag commit and the APK source commit can differ, as beta.9 shows.

## 25.3 Policy

1. **Tags are immutable.** Do not move a published tag.
2. **Published APK content is immutable in principle.** If an APK must change,
   publish a new version (new tag, new Release, incremented `versionCode`).
3. **Exception process.** If an in-place replacement is unavoidable, the
   representative must approve it, and the Release notes must record:
   - the reason,
   - the old and new APK SHA-256 (if the old hash is known),
   - the source commit of the new APK,
   - the date.
4. **Record the source commit.** Every Release notes the commit used for the
   APK, even when it equals the tag commit.
5. **Publish checksums.** Attach `SHA256SUMS.txt` and keep it with the Release.
6. **Do not mix artifacts.** State whether VN/FX or other `.w2in` files are
   attached. Current policy: Box releases attach only the APK and checksums;
   official VN/FX are distributed by W2In-Pads.
7. **Reproducibility check.** Before publishing, build from the recorded commit
   and compare the APK hash. If it differs, investigate before publishing.
8. **No silent deletion.** Published assets and release history are not
   deleted or replaced without explicit approval.

## 25.4 Verification commands

```powershell
# current local commit
git describe --tags --always
git log -1 --format="%H %ci %s"

# APK hash
Get-FileHash .\W2IN-Box.apk -Algorithm SHA256

# certificate
$apksigner verify --print-certs .\W2IN-Box.apk
```

Compare with the Release's `SHA256SUMS.txt` and the certificate fingerprint in
`docs/13-release-signing.md`.

## 25.5 Open items

- Backfill hashes and source commits for releases before beta.8 if needed.
- Decide whether Release notes or this file is the primary record. This file is
  the index; Release notes remain the announcement.
- Record a reproducible-build procedure.
