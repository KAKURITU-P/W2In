# 21. Package versions and in-place updates

Status: version-comparison logic implemented in Runtime Core. PackageStore
switching, Box update UI and full device verification are still pending.

## 21.1 Identity

- **Package ID**: logical package identity (`manifest.id`).
- **Signer public-key SHA-256**: trust identity for signed packages.
- **Unsigned install ID**: trust identity for an unsigned install.
- **Package SHA-256**: content identity and integrity, not authorship.
- **Version**: `manifest.version`, compared as SemVer.

`specVersion`, protocol version and package version are independent.

## 21.2 SemVer

Accepted form: `MAJOR.MINOR.PATCH[-PRERELEASE][+BUILD]`.
Numeric identifiers compare numerically. A pre-release is lower than its
release. Build metadata is ignored for ordering.

Runtime Core: `PackageVersion.parse` and `SemVer.compareTo`.

## 21.3 Update classification

| Situation | Classification |
| --- | --- |
| No existing install | `NEW_INSTALL` |
| Same version and hash | `SAME_VERSION_SAME_HASH` |
| Same version, different hash | `SAME_VERSION_DIFFERENT_HASH` |
| Higher version | `UPGRADE` |
| Lower version | `DOWNGRADE` |
| Invalid SemVer | `INVALID_VERSION` |

Trust relations are separate: same signer, signer changed, signature removed,
signature added, unsigned-to-unsigned.

## 21.4 Rules

- Same hash: no duplicate install.
- Normal upgrade: stage and validate first; keep the old package until the new
  one is approved; preserve private storage, presets, settings, selection and
  the install ID for the same trust identity.
- New permissions always require re-approval.
- Signer change or signature removal is **not** a normal update: do not inherit
  trust, approvals or saved data automatically. Require explicit approval.
- Unsigned-to-unsigned updates require explicit approval and a warning that
  authorship cannot be verified.
- Downgrade requires explicit approval and a warning.
- A failed update keeps the old package.
- Recovering package files and recovering saved data are separate operations.
- Multiple old versions of the same logical package are consolidated only
  with user approval.

## 21.5 Staging and switching

1. Extract the new package into a staging directory.
2. Validate structure, integrity, signature, manifest, icon and runtime
   compatibility.
3. Show the update comparison and ask for approval.
4. Stop the old session, release held input and invalidate pending async work.
5. Atomically switch the active reference.
6. Keep the old package until the switch succeeds.

## 21.6 Specification vs Box UI

Specification-level: identity rules, SemVer ordering, update classification,
trust inheritance, data-preservation rules, stale-session invalidation.

Box-specific: dialogs, list layout, "update/reinstall/downgrade" wording,
rollback button and duplicate-cleanup UX.

## 21.7 Implementation status

- Implemented: SemVer parse/compare, update classification, trust relation,
  JVM tests; PackageStore stores a current-version reference per trust
  identity, keeps one visible version, reuses identical hashes only for the
  same identity/install id, does not auto-promote retained versions on delete,
  and exposes an explicit rollback operation.
- Not implemented: full update approval UI, PackageStore Android unit tests,
  duplicate-version consolidation UI, device update tests.
