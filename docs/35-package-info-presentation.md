# 35. Package Information Presentation

Status: **Implementation record (W2IN Box, Android host side).**
Reference commit for the port notes: `463cf5f789f6fcef5eb07afc791a5caad275e915`.

No W2IN specification, SDK, package format, signature verification, permission
model or trust decision is changed.

## 35.1 Problem

The import consent screen showed developer claims, but after installation the
information screen was a single English text block with raw internal values
(permission IDs, transport kind/state). A user could not re-check description,
publisher or developer later, and could not see the approval state clearly.

## 35.2 What changed

- A structured, scrollable information dialog for an installed Input:
  - package name, ID, version and current/retained status,
  - developer claims,
  - runtime-verified facts,
  - permissions and approval state,
  - running-session information when active.
- Developer claims and runtime-verified facts are separate sections with
  different titles and colours.
- Signature state and key trust use the same logic as the consent dialog.
- Risk warning uses the same permission test as the consent dialog.
- Missing optional values get explicit fallback text.
- Permission labels and explanations are shared (`PermissionText`).
- The permission dialog uses localized required/optional labels and buttons.

## 35.3 Trust separation

| Section | Source | Meaning |
| --- | --- | --- |
| Developer claims | `manifest.description`, `publisher`, `developer` | Self-asserted. A signature does not authenticate them |
| Runtime verified | Package reader, signature check, key pin, integrity | Checked by the runtime |
| Permissions | Manifest + user approval + runtime support | Effective state |
| Session | Active session only | Status, not a trust claim |

The package ID is shown because it is the package's public identity. The
signing key is shown as a SHA-256 fingerprint. Raw permission IDs, key IDs and
transport IDs are not shown in this screen.

## 35.4 Retained versions

`showInfo(pkg)` uses the selected `PackageStore.Installed` object for every
package field (version, hashes, manifest, signature, trust). It does not read
the currently active package.

- Current and active: `version_current_active`.
- Current but not active: `version_current`.
- Active but not current: `version_active`.
- Retained: `version_retained`.

Session details are shown only when the selected version is the active one.
Otherwise the screen says that the version is not running.

The actual version-manager switch is a device UI item and is not verified in
this environment.

## 35.5 Fallbacks

- Missing description: `description_missing`.
- Missing publisher: `publisher_missing`.
- Missing developer: `developer_missing`.
- Missing source: `source_missing`.
- Missing integrity: `integrity_missing`.
- Unsigned / invalid / removed signatures: `sig_unsigned`, `sig_invalid`,
  `sig_removed`.
- No permissions: `no_permissions`.
- Missing permission reason: `reason_missing`.
- No display config: `display_config_missing`.

## 35.6 Validation matrix

| Case | Method | Result |
| --- | --- | --- |
| Signed package facts | `PackagePresentationTest.signatureStates` | pass |
| Unsigned package facts | same | pass |
| Signature removed | same | pass |
| New / matching / changed key | same | pass |
| Optional description/publisher/developer present | `claimsUseFallbacksWithoutLosingPresentValues` | pass |
| Optional fields absent | same | pass |
| Missing source/integrity | `verifiedRowsFallBackForMissingSourceAndIntegrity` | pass |
| Current/retained/active status keys | `versionStatuses` | pass |
| JA/EN permission labels and descriptions | `permissionTextIsLocalizedAndNeverFallsBackToTheWireId` | pass |
| Every row key exists in JA and EN | `everyRowKeyExistsInBothLanguages` | pass |
| Actual screen layout, scroll, retained-version switch on a device | Device test | **unverified** |
| Signed and unsigned package through the real UI | Device test | **unverified** |

## 35.7 SWingRDP port targets

| File | Role | Notes |
| --- | --- | --- |
| `app/src/main/java/dev/w2in/reference/PackagePresentation.kt` | Pure presentation model, signature/trust state, risk warning, permission text | No Android imports. Port directly |
| `app/src/main/java/dev/w2in/reference/PackagePresentationStrings.kt` | JA/EN strings for the model | Replace with the host's resource system if desired |
| `app/src/main/java/dev/w2in/reference/MainActivity.kt` | Reference use: `showInfo`, `showConsentDialog`, permission labels | Port the sections, not the Android UI |

Reference commit: `463cf5f789f6fcef5eb07afc791a5caad275e915`.

Suggested port order:

1. `PackagePresentation.kt` and its test.
2. `PackagePresentationStrings.kt`.
3. The information-screen section composition.
4. The consent-dialog reuse of the risk and signature state.

Do not port Android-specific session rows unchanged; SWingRDP should supply its
own transport and viewport values.

## 35.8 Residual issues

- The device UI (layout, scrolling, retained-version switch, signed/unsigned
  import) is not verified in this environment.
- Some older dialogs (package list, version list, package actions) still use
  English action labels. They are outside this change.
- The display configuration values are host-provided identifiers with labels;
  they are not translated.
- A full W2IN Box conformance claim is not made.
