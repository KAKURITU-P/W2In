# W2IN Conformance

Status: **1.0 RC1 candidate. Normative for conformance claims; not yet adopted.**
See `spec/CONVENTIONS.md` for MUST/SHOULD/MAY.

## 1. No certification

There is no W2IN certification program. No body is authorized to declare an
implementation "W2IN certified". A test result is evidence, not a safety
certificate.

## 2. Profiles

A conformance claim names one or more profiles:

| Profile | Subject | Minimum claim |
| --- | --- | --- |
| **Package** | A `.w2in` package | Package format and the protocol messages it uses |
| **Runtime** | A host that runs packages | Package validation, permission enforcement, session and limits |
| **Adapter** | A bridge from W2IN input to a host transport | The W2IN semantics it preserves and the host limits it cannot |
| **SDK (optional)** | The official SDK or another client library | The API surface it implements |

A runtime may claim a subset of capabilities, for example:

> "W2IN 1.0 runtime, protocol 1, keyboard and pointer input, legacy TCP adapter,
> no `input.display-touch`."

A package may claim:

> "W2IN 1.0 package, protocol 1, keyboard and storage only."

### 2.1 What a subset claim may and may not exclude

A claim MAY exclude:

- an optional capability,
- a host service the runtime does not implement,
- a platform feature that is not part of the minimum profile.

A claim MUST NOT exclude a mandatory requirement of the profile it claims. If
a MUST is unmet, the claim is **"partial, not fully conformant"** and MUST list
the unmet requirement. It is not a full conformance claim.

### 2.2 Specification adoption is not implementation certification

Adopting W2IN 1.0 as a specification does not certify any runtime. A runtime
conformance claim is separate from the specification's adoption:

- the specification may be adopted while a reference implementation has known
  gaps,
- an implementation may pass a test suite while the specification is still a
  draft,
- neither event implies the other.

There is no W2IN certification body. A statement that "W2IN 1.0 is adopted"
does not mean "W2IN Box is fully conformant".

## 3. Claim requirements

A claim MUST state:

- the W2IN specification version,
- the protocol version,
- the profiles and capabilities implemented,
- the capabilities known to be unsupported,
- the host/platform if relevant (for example "Android reference implementation").

A claim MUST NOT:

- imply that a signature means safe,
- imply that a runtime is official or required,
- claim a capability it does not implement,
- use a product version as a substitute for a specification version.

## 4. What is checked

### 4.1 Package conformance

- `manifest.json` is at the ZIP root and parses.
- The entry exists and is an HTML file inside the package.
- Paths, sizes, entry count and reserved paths are valid.
- Integrity, if present, lists every content file and matches.
- A signature, if present, verifies and integrity is present.
- Declared permissions are known and minimal (SHOULD).
- Messages used by the package are valid protocol messages.
- The package handles denied optional permissions and `message_too_large`.

### 4.2 Runtime conformance

- Rejects unknown permissions, unsafe paths, oversized packages and invalid
  signatures.
- Computes effective permissions as declaration ∩ approval ∩ implementation.
- Requires an active, foreground session for input.
- Keeps a held-input ledger and releases on blur, disconnect, stop, revocation
  and explicit disconnect.
- Enforces message and payload limits.
- Returns structured errors and does not terminate the session on a permission
  or size error.
- Separates packages by trust identity (or an equivalent storage principal).
- Does not expose raw RDP, network, filesystem or Android input APIs.
- Lists implemented capabilities honestly in `session.ready`.

### 4.3 Adapter conformance

- Maps W2IN events to the host protocol faithfully.
- Documents host limitations (no auth, no ack, one client, button set).
- Prefers losing an event over double input after disconnect.
- Does not apply undocumented scaling.

## 5. Test suite

The repository's minimal suite:

```text
conformance/
  README.md
  manifest/           JSON vectors for manifest.schema.json
  protocol/           JSON vectors for protocol.schema.json
tools/
  run_conformance.py  Schema-level runner
runtime-core/src/test/.../ConformanceVectorsTest.kt
                      Runtime-level vectors (manifest + client messages)
```

Run:

```powershell
python tools\run_conformance.py
.\gradlew.bat :runtime-core:test --console=plain
```

The suite is minimal for 1.0 RC. It SHOULD cover every core MUST that can be
tested without a device. The 1.0 RC1 suite covers manifest/protocol shape and
representative session behavior; the gaps are listed in §6 and
`docs/28-1.0-compatibility-evaluation.md`. Passing it is not a safety
certification.

The Schema is necessary but not sufficient. It cannot express UTF-8 byte
lengths, cross-field totals, integrity coverage, permissions, or session state.
Runtime tests cover those.

## 6. Known non-expressible conditions

Documented in the 2026-12-15 audit and `docs/26-phase3-verification.md`:

- UTF-8 byte limits vs JSON Schema code-point `maxLength`.
- Combined 16-permission limit and duplicates across required/optional.
- Integrity coverage of the entry and every file.
- `protocol.min <= max` and inclusion of the current protocol.
- Effective permission state.
- The 16 KiB whole-message limit.

## 7. Priority when sources disagree

1. Normative specification text
2. JSON Schema and protocol definitions
3. Conformance vectors
4. SDK and type definitions
5. Reference implementation
6. Implementation-specific notes

If the implementation and the specification disagree, do not change the
implementation merely to match a mistaken document. Investigate, record the
evidence, and correct the appropriate side.

## 8. Reference implementation results

Results are recorded in `docs/26-phase3-verification.md` and
`docs/28-1.0-compatibility-evaluation.md`. A reference implementation result
does not make a behavior normative.

## 9. Suite versioning

The conformance suite follows the specification version it tests. A suite
change that adds a test for an existing MUST is a patch. A test for a new MUST
belongs to the specification version that added it.
