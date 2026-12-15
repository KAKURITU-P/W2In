# Reference Implementation Status (informative)

Status: **Informative. Not a conformance claim.**
Reference: W2IN Box v0.1.0-beta.9 / Runtime Core at the RC1 branch base.
This records what the reference implementation meets, does not meet, or has
not verified. It does not make any behavior normative.

Legend: **MET** = implemented and tested; **PARTIAL** = implemented with a
known gap; **GAP** = known missing item; **UNVERIFIED** = no device or
end-to-end evidence; **N/A** = not a runtime requirement.

| Area | Status | Evidence | Gap / note |
| --- | --- | --- | --- |
| ZIP path/size/entry limits | MET | `PackageReaderTest` | Memory pressure inside the limits remains possible |
| Manifest parsing | MET | `ManifestParserTest` | Schema cannot express some runtime checks |
| Integrity and signature | MET | `PackageReaderTest` | No trust anchor beyond TOFU |
| Permission intersection | MET | `SessionTest` | Device revocation evidence is limited |
| Held-input ledger and release | MET | `InputLedgerTest`, `SessionTest` | Process kill can still lose the final frame |
| Inbound 16 KiB message limit | MET | `SessionTest.rejectsOversizedAndMalformedMessages` | None |
| Outbound control-message 16 KiB check | GAP | Code inspection | No byte check in `emit` / `sendToWeb` |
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
| Path hardening (NUL, `:`, case, exceptions) | GAP | `WebRuntime` inspection | W2IN-AUD-019; needs tests |
| Android Back / management UI | MET | beta.7 evidence | Box-specific, not a W2IN requirement |
| SDK auto-injection | MET | `WebRuntime` | Box-specific |
| Minimum web environment | PARTIAL | Android WebView | Not systematically tested against `spec/07` |
| Conformance suite | PARTIAL | `conformance/`, `ConformanceVectorsTest` | Minimal, not exhaustive |
| Final RDP injection | UNVERIFIED | `docs/11` §11.7 | Needs a dedicated host |
| Accessibility audit | UNVERIFIED | `docs/10` §10.2 | Not done |
| Performance measurement | UNVERIFIED | `docs/10` §10.2 | Not done |
| Third-party Input execution | PARTIAL | `tools inspect` of 6 packages | No execution test |
| Release traceability | PARTIAL | `docs/25` | Reproducible build not yet demonstrated |

## Known specification/implementation differences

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

## What this means for 1.0

The reference implementation is a useful, tested runtime, but it is not proof
that every 1.0 MUST is met. Before a final 1.0, the representative should
decide for each GAP / UNVERIFIED item whether to:

1. fix it,
2. declare it outside the claimed profile, or
3. defer it to 1.x with a documented limitation.

The specification does not become conformant because the reference
implementation does something. The implementation is evidence, not authority.
