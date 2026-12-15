# Reference Implementation Status (informative)

Status: **Informative. Not a conformance claim.**
Reference: W2IN Box v0.1.0-beta.9 APK, plus the Runtime Core source on the
RC2 preparation branch where it differs. This records what the reference
implementation meets, does not meet, or has not verified. It does not make any
behavior normative.

## 1. Classification

| Label | Meaning | Counts as met? |
| --- | --- | --- |
| **MET** | Implemented and tested for the stated scope | Yes |
| **REPORTED** | Confirmed on a device by the representative; details may be incomplete | Yes, for what was reported |
| **PARTIAL** | Some paths work, some do not | No, only the working paths |
| **GAP** | A mandatory requirement is not met | No |
| **UNVERIFIED** | No device or end-to-end evidence | No |
| **N/A** | The requirement's subject does not apply | Only with a stated reason |

Rules:

- A claimed profile may exclude an **optional** capability or an unimplemented
  host service. It may not exclude a mandatory requirement.
- A GAP means **"not fully conformant"**, regardless of how the profile is
  worded.
- UNVERIFIED is not a pass. It is an absence of evidence.
- N/A requires a reason from the requirement itself, not convenience.
- Passing a test is not a safety certification.

## 2. Status

| Area | Status | Evidence | Gap / note |
| --- | --- | --- | --- |
| ZIP path/size/entry limits | MET | `PackageReaderTest` | Memory pressure inside the limits remains possible |
| Manifest parsing | MET | `ManifestParserTest` | Schema cannot express some runtime checks |
| Integrity and signature | MET | `PackageReaderTest` | No trust anchor beyond TOFU |
| Permission intersection | MET | `SessionTest` | Device revocation evidence is limited |
| Held-input ledger and release | MET | `InputLedgerTest`, `SessionTest` | Process kill can still lose the final frame |
| Inbound 16 KiB message limit | MET | `SessionTest.rejectsOversizedAndMalformedMessages` | None |
| Outbound control-message 16 KiB | MET in RC2 source; UNVERIFIED in beta.9 APK | `outboundControlMessagesStayWithin16KiB` (RC2) | The beta.9 APK does not contain the RC2 source fix |
| Outbound bulk event payload caps | PARTIAL | Code inspection | No explicit outbound size test |
| Storage 64 KiB value / 256 KiB total | MET | `SessionTest`, `PrefsPackageStorage` | Read-modify-write over 16 KiB is not possible in one message |
| Document 256 KiB | MET | `MainActivity` read limit | Save over 16 KiB is not possible in one message |
| Clipboard / haptic / share bounds | MET | `SessionTest` | Device paths partly unverified |
| Trust identity and storage isolation | MET | `WebOriginPolicyTest`, `PackageStoreTest`, G8341 evidence | Unsigned same install ID shares by explicit choice |
| Update / rollback / recovery | PARTIAL | `PackageStoreTest`, `PackageUpdateTest` | Device flows in `docs/21` §21.9 unverified |
| Icon validation and display | PARTIAL | `PackageReaderTest`, `MainActivity` | Device screenshots unverified |
| Network isolation | MET | G8341 probe | Every WebView vendor unverified |
| WebView origin isolation | MET | G8341 evidence | Hash collision risk is negligible but not detected |
| WebView storage deletion | UNVERIFIED | `WebStorage.deleteOrigin` called | Actual deletion not verified |
| Path hardening (NUL, `:`, case, exceptions) | PARTIAL | `WebOriginPolicyTest.resolvesOnlySafeContentPaths` | Pure policy fixed and tested; WebRuntime integration not built/run here |
| Android Back / management UI | MET | beta.7 evidence | Box-specific, not a W2IN requirement |
| SDK auto-injection | MET | `WebRuntime` | Box-specific |
| Minimum web environment | PARTIAL | Android WebView; `conformance/web-environment/` checklist not run | ES2017 baseline added in RC2 |
| Conformance suite | PARTIAL | `conformance/`, `ConformanceVectorsTest` | Minimal, not exhaustive |
| Final RDP injection | REPORTED | Representative report, 2026-12-15 | Input types, device and host were not recorded; no independent test in this repository |
| Accessibility audit | UNVERIFIED | `docs/10` §10.2 | Not done |
| Performance measurement | UNVERIFIED | `docs/10` §10.2 | Not done |
| Third-party Input execution | REPORTED (developer) | Godan developer reports device operation; 6 packages were inspected | No systematic conformance verification; details of the run were not recorded in this repository |
| Release traceability | PARTIAL | `docs/25` | Reproducible build not yet demonstrated |

## 3. Claim status

At RC1/RC2 preparation:

- **W2IN Box is not fully conformant.** It has PARTIAL and UNVERIFIED
  areas (path hardening integration, device update flows, WebView storage
  deletion, web environment probe, accessibility, performance, reproducible
  build). Final RDP input injection was reported
  working by the representative on 2026-12-15; the input types, device and host
  were not recorded.
- A third-party Input (Godan) has a developer report of device operation. This
  is an execution instance, not a systematic conformance verification. See
  `docs/33-third-party-execution-reports.md`.
- The beta.9 APK also predates the RC2 outbound control-message fix.
- A claim such as "W2IN Box implements W2IN 1.0 runtime, protocol 1, with known
  limitations" is acceptable only if the limitations are listed.
- A claim of full conformance is not acceptable.

The W2IN 1.0 **specification** may be adopted independently. Specification
adoption does not certify the reference implementation, and a runtime's
conformance does not adopt the specification.

## 4. Disposition proposals

| Item | Proposal | Owner |
| --- | --- | --- |
| Path hardening PARTIAL | Build the app and run the device path tests | W2IN Box |
| Outbound control-message check | Included in RC2 source; verify in the next APK | W2IN Box |
| Outbound bulk size test | Add to the runtime suite | W2IN Box |
| WebView storage deletion | Verify on a device or declare a limitation | W2IN Box |
| Update device flows | Run the `docs/21` §21.9 list or declare unverified | W2IN Box |
| Icon device screenshots | Capture or declare unverified | W2IN Box |
| Minimum web environment | Run `conformance/web-environment/` on the target engine | W2IN Box / runtimes |
| Final RDP injection | Recorded as representative-confirmed; add input types, device and host when available | W2IN Box / host |
| Accessibility / performance | Audit later; do not claim | W2IN Box |
| Third-party Input execution | Record the Godan report as an execution instance; run systematic tests separately | Community |
| Reproducible build | Document and test | W2IN Box release |

## 5. Known specification/implementation differences

These are intentional and documented, not hidden:

- JSON Schema `maxLength` counts code points; the runtime counts UTF-8 bytes.
- The schema requires `pointer.button.down` and `display.touch.enabled`; the
  v1 runtime defaults them.
- The schema cannot express the combined 16-permission limit, integrity
  coverage, or effective permission state.
- The runtime can send bulk events larger than 16 KiB; the control-message
  limit is separate.
- The runtime accepts messages up to 16 KiB but some payload maxima are larger
  than one message can carry.

## 6. Final rule

The specification does not become conformant because the reference
implementation does something. The implementation is evidence, not authority.
An unmet mandatory requirement is not moved out of the profile to make a claim
look complete.
