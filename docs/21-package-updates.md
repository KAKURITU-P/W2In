# 21. Package versions and in-place updates

Status: implemented in Runtime Core and W2IN Box. Automated tests cover the
JVM decision logic and the PackageStore update/delete/recovery paths. Device
verification is listed in 21.9.

Class: **Implementation record** (Runtime Core / W2IN Box). See
`spec/CONVENTIONS.md`.

## 21.1 Identity

- **Package ID**: logical package identity (`manifest.id`).
- **Signer public-key SHA-256**: trust identity for signed packages.
- **Unsigned install ID**: trust identity for an unsigned install.
- **Package SHA-256**: content identity and integrity, not authorship.
- **Version**: `manifest.version`, compared as SemVer.

`specVersion`, protocol version and package version are independent.

Package ID, trust identity, install ID, the current version of each install,
retained versions and the active Input are stored separately. The active Input
never decides which version is current.

## 21.2 SemVer

Accepted form: `MAJOR.MINOR.PATCH[-PRERELEASE][+BUILD]`.

- Core numbers and numeric pre-release identifiers must not have leading zeros.
- Core numbers are limited to `Int.MAX_VALUE` (`PackageVersion.MAX_CORE_NUMBER`).
- Pre-release numeric identifiers are unlimited and compare by length, then
  digits.
- A pre-release is lower than its release.
- Build metadata is ignored for ordering; it never turns an equal version into
  a downgrade.
- Empty identifiers (`1.0.0+a..b`) are rejected.
- An invalid version is `INVALID_VERSION`, never compared lexicographically.

`ManifestParser` uses the same parser, so manifest acceptance and update
ordering cannot disagree.

## 21.3 Update classification

| Situation | Classification |
| --- | --- |
| No existing install | `NEW_INSTALL` |
| Same version and hash | `SAME_VERSION_SAME_HASH` |
| Same version, different hash | `SAME_VERSION_DIFFERENT_HASH` |
| Higher version | `UPGRADE` |
| Lower version | `DOWNGRADE` |
| Invalid SemVer | `INVALID_VERSION` |

The UI distinguishes install, update, reinstall, downgrade and trust change.

Trust relations are separate: same signer, signer changed, signature removed,
signature added, unsigned-to-unsigned (same install ID), and unsigned install ID
changed. A signature that does not verify is rejected by `PackageReader` before
any classification happens.

## 21.4 Rules

- Same hash under the same trust identity: no duplicate install. Re-importing
  never switches the current version to a retained one; the version manager is
  the explicit path.
- Normal update: stage and validate first; keep the old package until the new
  one is approved; preserve private storage, presets, settings, selection and
  the install ID for the same trust identity.
- New permissions always require re-approval. Approvals for unchanged
  permissions are reused; approvals are keyed by trust identity, not by the
  whole package hash, so adding one permission does not discard the others.
- Signer change, signature removal, unsigned-to-signed, or a different unsigned
  install ID is **not** a normal update: trust, approvals and WebView origin are
  not inherited. The old Input stays installed.
- Saved data migration across a trust change is a separate explicit approval.
  Only W2IN private storage is copied, into an empty target namespace, and the
  source is kept. WebView localStorage / IndexedDB cannot be copied by the
  runtime; an Input must use its own export/import for those.
- Unsigned-to-unsigned updates require explicit approval; authorship cannot be
  verified.
- Downgrade requires explicit approval.
- A failed update keeps the old package, trust information, approvals and saved
  data.
- Recovering package files and recovering saved data are separate operations.
- Deleting an Input does not promote a retained version. Uninstall, retained
  version deletion, rollback and saved-data deletion are separate actions.
- Rollback is explicit and does not guarantee saved-data compatibility.

## 21.5 Staging, switching and recovery

1. `PackageReader` validates the archive; `PackageStore.prepare` extracts it
   into `.staging/<uuid>` and reads it back.
2. The update assessment compares the selected target with the new package.
3. The Box shows the comparison and asks for approval. Cancel discards staging
   and changes nothing.
4. After approval the old session is stopped, held input is released, and
   pending document requests are invalidated.
5. A journal is written to `.pending/`, the staging directory is renamed to its
   final path, and the extracted directory is re-hashed file by file against
   the content `PackageReader` validated (and against the manifest's declared
   integrity when present). Stored hash metadata alone is not trusted. The
   install ID is checked as well.
6. The current version and active Input references are switched in one atomic
   preference write.
7. The journal is removed. On the next start, an interrupted journal is either
   completed (if the reference was already switched and the extracted package
   still verifies) or rolled back (the new directory is removed and the old
   references remain).
8. Leftover staging directories are removed on start because approval cannot
   survive a restart.

There is no non-atomic copy fallback. A failed rename leaves the old version in
place.

If the process stops after the reference switch but before an approved
saved-data copy, the package update is recovered but the copy is not replayed.
The old identity keeps its data. The version manager's "Migrate saved data"
action performs the copy later as a separate approval; WebView storage still
requires the Input's own export/import.

## 21.6 Deleting and managing versions

- **Uninstall**: removes every version of one trust identity and its current
  reference. Other trust identities of the same Package ID are separate.
- **Delete retained version**: removes one non-current version only.
- **Rollback**: explicitly makes a retained version current.
- **Saved data**: deleted only when the user asks and no version of that
  identity remains.

The Box lists one current version per identity. Retained versions are shown in
a separate rollback-only section and in a per-package version manager.

## 21.7 Box update UI

The native consent dialog shows the package name and icon, current and new
versions, Package ID, update kind, signer/signature changes, permission
changes, saved-data inheritance and the update/cancel actions. The package
cannot render or replace this dialog.

For a trust change the dialog shows separate controls for approving the new
trust identity and for migrating saved data.

## 21.8 Specification vs Box UI

Specification-level (`runtime-core`): identity rules, SemVer ordering, update
and trust classification, permission diff, data-inheritance decision,
stale-session invalidation.

Box-specific: dialogs, list layout, wording, rollback button, version manager
and duplicate cleanup UX.

## 21.9 Implementation and verification

Implemented and covered by automated tests:

- SemVer parsing, ordering and invalid-version handling.
- Update/trust/permission/data-inheritance assessment (`PackageUpdate`).
- PackageStore: current reference per identity, one visible version, explicit
  rollback, uninstall vs retained deletion, no promotion after deletion.
- Duplicate hash handling for the same identity and install ID isolation for
  unsigned packages.
- Staged commit, failed-commit rollback, journal recovery in both directions,
  cancel, legacy multi-version migration.
- Signed same-key update, signer change, signature removal, unsigned-to-signed.
- Invalid signature and integrity mismatch rejection.
- Held-input release on session stop (`SessionTest.releasesHeldInputOnStop`).

Not yet verified on a device:

- VN/FX v0.2.1 to v0.2.2 with real presets.
- Restart after a real update.
- WebView storage behavior across a trust change.
- Signed-data migration with a real Input.
- UI screenshots for every trust state in Japanese, English and small screens.

`WebStorage.deleteOrigin()` is a deletion request; actual WebView storage
deletion is not verified. Display receipt is not proof of RDP injection.
