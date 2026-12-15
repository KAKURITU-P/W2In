# 26. Phase 3 Verification (2026-12-15)

> **2026-12-15 update**: the representative reported that final RDP input
> injection works. Input types, device and host were not recorded. Other items
> in this record are unchanged.

Status: verification record for the errata branch `docs/0.1-errata-spec-reorg`.
No device or RDP test was performed in this phase.

## 26.1 Scope

Verified:

- JVM tests of `runtime-core` and `transport-legacy`.
- Schema positive/negative/boundary cases and development templates.
- SDK event surface against `w2in-sdk.d.ts`.
- Relative Markdown links.
- Package acceptance for the repository's `dist/*.w2in` and W2In-Pads v1.0.0.
- A template build after removing the empty `integrity` placeholder.

Not verified in this phase:

- W2IN Box on a physical device.
- Final RDP input injection (2026-12-15 update: representative reported works; details not recorded).
- WebView storage deletion.
- Real preset updates across a trust change.
- Every third-party Input.
- Every WebView vendor.

## 26.2 Environment

| Item | Value |
| --- | --- |
| Base commit | `e985a50` |
| Branch | `docs/0.1-errata-spec-reorg` |
| OS | Windows host |
| JDK | Temurin 17.0.21.1 |
| Gradle wrapper | 8.7 |
| Python | 3.11.9 |
| jsonschema | 4.26.0 |
| Device | none |

## 26.3 JVM tests

Command:

```powershell
.\gradlew.bat :runtime-core:test :transport-legacy:test --console=plain --no-daemon
```

Result: **BUILD SUCCESSFUL**. From the test XML:

```text
suites=8 tests=73 failures=0 errors=0 skipped=0
```

Including: manifest parsing, package reader limits and reserved paths, icon
validation, update/trust classification, SemVer, session permissions and
ledger release, document binding, origin policy, and legacy TCP frames.

## 26.4 Schema checks

Command:

```powershell
python tools\validate_schemas.py
```

Result: **schemas OK** for `dist/fx.w2in`, `minimal.w2in`, `sample.w2in`,
`vn.w2in`, 21 representative protocol messages, and the preset export example.

Command:

```powershell
python tools\schema_boundary_check.py
```

Result: **schema boundary checks OK**. Positive, negative and boundary cases
for manifest and protocol passed, and all four development templates now pass
the manifest schema.

Notable boundary results:

| Case | Schema | Runtime at `e985a50` |
| --- | --- | --- |
| `storage.set` value 65,536 ASCII chars | valid | rejected: message over 16 KiB |
| `document.save` text 262,144 ASCII chars | valid | rejected: message over 16 KiB |
| `document.result` text 262,144 ASCII chars | valid | accepted (no outbound 16 KiB check) |
| `share.text` 16,384 ASCII chars | valid | rejected: 16,384 chars plus the envelope exceeds 16 KiB (max ASCII was about 16,330) |
| 17 permissions across required/optional | valid | rejected: total and duplicate |
| `display.touch` without `enabled` | invalid | accepted, defaults to true |
| `pointer.button` without `down` | invalid | accepted, defaults to false |
| icon `/abs/icon.png`, `..\icon.png`, `a:b.png` | invalid (after correction) | rejected |
| version `1.0.0-rc.1+build` | valid (after correction) | accepted |
| version `01.0.0` | invalid (after correction) | rejected |

The differences are documented in `docs/04` §4.9 and in Schema `$comment`
fields. No runtime behavior was changed to force agreement.

## 26.5 SDK and type definitions

Command:

```powershell
python tools\check_sdk_surface.py
```

Result: **SDK surface check OK**.

- SDK emitted events: `capabilities`, `config`, `document`, `error`,
  `permissions`, `ready`, `released`, `session`, `storage`, `transport`,
  `viewport`.
- `.d.ts` `W2inEvents` keys include `capabilities` (`w2in-sdk.d.ts:193`).
- Replayed events (`ready`, `config`, `transport`, `viewport`, `permissions`,
  `capabilities`) are all declared.
- `pong` is declared and forwarded by the generic `emit(type, message)` path.

This confirms W2IN-SPEC-005 is a Wiki documentation error, not an SDK gap.

## 26.6 Document links

Command:

```powershell
python tools\check_docs_links.py
```

Result: **document links OK**. 10 relative links checked in 39 Markdown files;
no broken file targets and no missing anchors. External HTTP(S) links were not
fetched.

## 26.7 Package acceptance

Command (representative):

```powershell
.\gradlew.bat -q :tools:run --args="inspect <package>" --console=plain
```

| Package | ID / version | Result |
| --- | --- | --- |
| `dist/sample.w2in` | `dev.w2in.sample` 0.1.1 | accepted, signature verified (`dev.w2in.sample`) |
| `dist/minimal.w2in` | `dev.w2in.minimal` 0.1.0 | accepted, signature verified (`dev.w2in.reference`) |
| `dist/vn.w2in` | `dev.w2in.vn` 0.1.0 | accepted, signature verified (`dev.w2in.reference`) |
| `dist/fx.w2in` | `dev.w2in.fx` 0.1.0 | accepted, signature verified (`dev.w2in.reference`) |
| W2In-Pads `dist/VN.w2in` | `dev.w2in.vn` 1.0.0 | accepted, signature verified (`dev.w2in.pads`) |
| W2In-Pads `dist/FX.w2in` | `dev.w2in.fx` 1.0.0 | accepted, signature verified (`dev.w2in.pads`) |

This is package-format and signature acceptance, not a device execution test.

## 26.8 Template build

Command:

```powershell
.\gradlew.bat -q :tools:run --args="build packages/minimal <audit-dir>\build-test\minimal.w2in" --console=plain
```

Result: built unsigned, 6,662 bytes, manifest
`e603480479a7aa34cb860ab82ee15c8178cbe4241adc64b9ea7c46c5ab0d0d43`,
self-validated by `PackageReader`. This confirms the build tool still writes
integrity after the placeholder was removed from the source template.

## 26.9 Changes in this branch

Documentation and schema only:

- Stale statements corrected in `README.md`, `docs/07`, `08`, `09`, `10`, `11`,
  `13`, `14`, `17`, `19`, `CHANGELOG`.
- SDK URL comments corrected in `sdk/w2in-sdk.js` and `sdk/w2in-sdk.d.ts`.
- Empty `integrity` removed from the four `packages/*/manifest.json`.
- `schemas/manifest.schema.json`: SemVer pattern, safe icon path, permission
  cross-field comment.
- `schemas/protocol.schema.json`: missing error values, document/storage text
  bounds, `limits` properties, byte-limit comments.
- New `spec/` index, conventions and migration plan.
- New proposals: `docs/22`, `23`, `24`; traceability `docs/25`; notices.

No change to `runtime-core`, `transport-legacy`, `app`, `protocolVersion`,
`specVersion`, WOSP status, tags or Releases.

## 26.10 Additional findings: classification and status

The 24 findings from Phase 1 are classified as requested. "Deferred" means the
change would alter runtime or SDK behavior and needs a separate decision.

| ID | Finding | Class | Status in this branch |
| --- | --- | --- | --- |
| W2IN-AUD-001 | `error.code` mixes codes and details | Schema correction + new design | Added missing values and a `$comment`; code/detail separation is a v2 proposal |
| W2IN-AUD-002 | Schema lengths vs UTF-8 byte limits | Schema correction | Document limits and byte-limit comments |
| W2IN-AUD-003 | Manifest version pattern | Schema correction | SemVer pattern fixed |
| W2IN-AUD-004 | Icon path pattern weaker than runtime | Schema correction | Runtime-compatible pattern |
| W2IN-AUD-005 | Combined 16-permission limit | Documented limitation | `$comment`; no schema expression possible |
| W2IN-AUD-006 | Required fields that the runtime defaults | Documented limitation | `$comment`; strictness deferred to v2 |
| W2IN-AUD-007 | `docs/07` stale counts and unsigned statement | Documentation correction | Fixed |
| W2IN-AUD-008 | `docs/09` update item | Documentation correction | Fixed |
| W2IN-AUD-009 | `docs/11` historical report | Documentation correction | Marked historical; sample step corrected |
| W2IN-AUD-010 | `docs/14` WebView storage deletion | Documentation correction | Fixed to "requested, not verified" |
| W2IN-AUD-011 | Release traceability | Documentation + process | `docs/13`, `docs/25`, CHANGELOG; no tag/asset changed |
| W2IN-AUD-012 | SDK document Promise rejects on cancel | Documentation correction (type comment) | JSDoc added; behavior change deferred to SDK 0.2 |
| W2IN-AUD-013 | `heldModifiers` tracks all keys | Documentation correction (type comment) | JSDoc added; behavior change deferred |
| W2IN-AUD-014 | Permissions replay loses `revoked` | Documentation correction (type comment) | JSDoc added; behavior change deferred |
| W2IN-AUD-015 | SDK event names vs wire types | Documentation correction | Mapping comment added to `W2inEvents` |
| W2IN-AUD-016 | Capability vocabulary undefined | New design | Noted in `docs/19` §19.9; 0.2 proposal |
| W2IN-AUD-017 | No normative index; mixed document classes | Documentation + structure | `spec/` index, conventions, class labels |
| W2IN-AUD-018 | Schema `$id` host does not resolve | New design / open item | Recorded in `spec/README.md`; not changed |
| W2IN-AUD-019 | WebRuntime path hardening | Implementation correction | Deferred; needs runtime tests and a separate decision |
| W2IN-AUD-020 | `docs/13` release history | Documentation correction | beta.8/beta.9 entries added |
| W2IN-AUD-021 | Debug `TestHooks` sample fallback | Implementation cleanup (debug only) | Deferred; recorded |
| W2IN-AUD-022 | Wiki SDK-Reference mojibake | Documentation correction (Wiki) | Change notice; Wiki not edited |
| W2IN-AUD-023 | `limits` not constrained in Schema | Schema correction | Properties added |
| W2IN-AUD-024 | WOSP has no version/change log | Policy proposal | `docs/24`; WOSP remains Draft |

Deferred items do not block the errata. They are listed for the next
specification or SDK decision.
