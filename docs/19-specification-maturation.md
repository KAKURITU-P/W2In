# 19. Specification maturation and platform independence

Status: Phase 1 work in progress; Phase 2/3 are design proposals.
This document separates **implemented**, **designed**, **proposed**, **deferred**,
and **unverified**. It does not claim that a proposal is shipped.

Class: **Informative** (maturation ledger; proposals are not normative).
See `spec/CONVENTIONS.md`.

2026-12-15: W2IN 1.0 was adopted. This ledger keeps the pre-1.0 history and
the post-1.0 proposals; the adopted normative text is in `spec/01`–`07`.

## 19.1 Current-state audit

Implemented in this repository:

- `.w2in` ZIP reader with path, size, entry-count, integrity and optional
  Ed25519 checks.
- manifest parsing with required/optional permissions and developer reasons.
- permission intersection (declaration ∩ approval ∩ runtime support).
- active/foreground execution gate and held-input ledger.
- per-package WebView origin and `storage.private` keyed by signer key or
  unsigned install id.
- legacy TCP transport and unmodified WingRDP compatibility.
- HostServices for documents, haptics, clipboard and share.
- Input-first W2IN Box UI with Back-driven management.
- SDK, TypeScript definitions, JSON Schema, package tools and a minimal Input.

Missing or incomplete:

- multilingual/catalog metadata.
- standardized lifecycle events.
- namespaced extension negotiation.
- normative Web-execution-environment profile.
- language-independent conformance suite.
- selective WebView data deletion verification.
- full update/rollback/key-rotation model.
- Reproducible RDP end-to-end injection verification (representative confirmation recorded 2026-12-15; input types, device and host not recorded).

## 19.2 Import, trust and permission UI

**Implemented in the Box source (needs device screenshots):**

- runtime-owned confirmation screen, never package HTML.
- risk text adjusted to whether remote-control permissions are requested.
- claims (publisher/developer/description) separated from runtime-verified
  information.
- signature states: unsigned, first key, matching key, changed key, signature
  removed; invalid signatures are rejected before this screen.
- required permissions shown checked and locked; optional permissions are
  unchecked by default.
- runtime support and approval state per permission.
- update comparison: version, added/removed permissions, key change,
  signature removal, package fingerprint change, storage carry-over.
- technical details are collapsible and also available from Input management.
- Allow and Cancel are distinct. Cancel grants nothing and runs nothing.
- Required permissions that the runtime cannot support disable execution.

## 19.3 Package icon

**Runtime-core validation and Box display implemented (beta.8); device verification pending.**

```json
"icon": "assets/icon.png"
```

Rules:

- PNG recommended, JPEG allowed; SVG/GIF rejected for 0.1.
- square recommended, 256x256 recommended, maximum 1024x1024.
- maximum 512 KiB.
- safe package-relative path; no external URL.
- the file must be covered by integrity metadata when integrity is present.
- validate magic bytes, dimensions, decoded allocation and format; never
  execute HTML/JS for an icon.
- invalid icon declarations are manifest errors. A display failure may fall
  back to a runtime placeholder, but a declared invalid file is not silently
  treated as valid.
- icons are identity hints, not trust evidence.
- display in consent, permissions, Input list, Input management, details and
  update screens.

The exact limits should be re-evaluated with a decoder memory budget.

## 19.4 Manifest metadata

**Proposed optional fields:**

```json
{
  "localized": {
    "ja": { "name": "...", "description": "..." },
    "en": { "name": "...", "description": "..." }
  },
  "category": "input-pad",
  "tags": ["vn", "keyboard"],
  "homepage": "https://example.invalid/",
  "source": "https://example.invalid/source",
  "contact": "dev@example.invalid",
  "updateInfo": "https://example.invalid/updates.json",
  "license": { "id": "Apache-2.0", "url": "https://www.apache.org/licenses/LICENSE-2.0" },
  "viewport": {
    "preferred": { "widthCss": 412, "heightCss": 915 },
    "minimum": { "widthCss": 320, "heightCss": 480 },
    "preferredAspectRatio": 0.45,
    "preferredOrientation": "portrait"
  }
}
```

The existing `description`, `publisher` and `developer` remain valid. New
fields are advisory. A runtime **must not** reject an Input only because its
viewport preference does not match. URLs are metadata only and do not grant
network access.

## 19.5 Session lifecycle

**Proposed protocol additions (names are provisional):**

```text
session.suspended   runtime -> client  (reason, targetGeneration)
session.resumed     runtime -> client  (targetGeneration)
session.terminating runtime -> client  (reason)
session.targetChanged runtime -> client (targetGeneration, display config)
```

Rules:

- Suspension rejects new input and releases held keys/buttons.
- The runtime enforces this even if the package ignores the event.
- No held input is replayed after resume.
- Old target-generation input and async results are discarded.
- RDP credentials and unnecessary target identifiers are never exposed.
- The existing `transport.state`, `input.released`, `permissions.changed` and
  `viewport.changed` stay authoritative for their own domains.

## 19.9 Extension namespaces

**Proposed:**

- `w2in.*` for normative/core extensions.
- `std.*` for standard optional extensions.
- vendor reverse-DNS prefix, e.g. `com.example.feature`.
- `experimental.*` for unstable work.

An extension declaration should carry an id, version, capabilities,
permissions, resource limits, and required/optional status. Unknown extension
messages are rejected. A missing optional extension degrades; a missing
required extension rejects only that Input feature, not unrelated core use.

No central runtime registry is required.

The same namespace discipline is needed for `capabilities`. In v1,
`session.ready.capabilities` mixes permission names (`input.keyboard`),
protocol features (`text.unicode`) and transport names
(`transport.legacy-tcp-v1`). A 0.2 proposal should either define a registry or
declare capabilities opaque and require exact-string feature detection. See the
2026-12-15 audit (W2IN-AUD-016).

## 19.10 Future input APIs

Candidates, not implemented:

| Candidate | Likely classification | Key questions |
| --- | --- | --- |
| middle click, back/forward buttons | core pointer extension | button enum and release |
| absolute pointer | extension | coordinate space, multi-display |
| remote multi-touch | extension | pointer ids, cancellation |
| non-BMP Unicode | core text extension | code point and encoding |
| wider key codes | extension | scan code model |
| gamepad / analog / pen / MIDI | optional extensions | capability, state, release |

The `pointer.move` scaling incident is the model for the rule: define the unit
and the responsible layer before implementation.

## 19.11 Bidirectional host communication

**Deferred design.** Possible state notifications include lock-key state,
target resolution, connection state, supported features, and target-specific
state. Each item must define capability, permission, update rate, and privacy
scope. No generic "read any host state" API is acceptable. RDP frame content,
files, target identity, and clipboard data are not included.

## 19.12 Update, rollback and signing keys

**Proposed long-term model (not all implemented):**

- Same signer + package id keeps the storage namespace.
- A different signer is a different trust identity and requires re-approval.
- A key rotation document signed by the old key may authorize a new key;
  explicit user re-approval remains possible if the old key is lost.
- No central private-key service.
- Stage and validate the new package before replacing the active one.
- Anti-rollback: warn on older versions and require approval; do not silently
  downgrade.
- Keep the old package until the new one is approved.
- Update failure restores the previous package.

Current state (see `docs/21-package-updates.md`): same-identity in-place
updates, per-identity current references, trust-change classification,
explicit rollback and retained-version management are implemented in W2IN Box
(beta.9). Key-rotation documents signed by the old key are still a proposal;
the current model requires explicit re-approval on a key change.

## 19.13 User data independence

Proposed:

- per-package `storage.private` schema owner and optional schema version.
- explicit export/import contract for settings and presets.
- backup format that excludes RDP credentials, cookies, tokens and WebView
  databases.
- migration between runtimes only with user approval and a fresh trust decision.
- deletion choice per package.
- no automatic migration to a different signer or an unsigned package.
- do not treat `WebStorage.deleteOrigin()` as proven complete deletion.

## 19.14 Web execution environment profile

**Proposed tiers:**

Mandatory core: HTML, CSS (Flexbox/Grid), ECMAScript, Pointer Events,
HTML dialog, text input/IME, timers, local package resources, runtime message
channel.

Recommended optional: Canvas 2D, Touch Events, Web Storage,
`requestAnimationFrame`.

May be unavailable: IndexedDB, WebAssembly, Web Audio, Workers.

Security-prohibited by 0.1 runtime profile: external network,
cross-package storage, native APIs, arbitrary file access, clipboard reads,
camera/microphone/location.

A runtime must declare what it supports. A package must degrade gracefully.
Android System WebView is an implementation, not the specification.

## 19.15 Message size consistency

Investigation of the current code (`e985a50`):

- client-to-runtime message limit: **16 KiB** (UTF-8 JSON, every message).
- `storage.set` value limit: **64 KiB**.
- document open text limit: **256 KiB**.
- runtime-to-web events have no equivalent 16 KiB check.

Therefore a client cannot currently send a full 64 KiB storage value or a
256 KiB document body through the ordinary JSON bridge, while the runtime can
send a 256 KiB document result to the page. The limits are inconsistent.

**0.1 errata:** the effective limits and the direction difference are now
documented in `docs/04-protocol.md` §4.9. Payload limits are not lowered and no
outbound hard cap is added in this revision.

**0.2 design proposal:** `docs/22-message-transfer-design.md` compares a
protocol v1 capability extension with a protocol v2 chunked transfer. The
`data.begin` / `data.chunk` / `data.end` / `data.cancel` sketch remains a
proposal and is not implemented.

## 19.16 Conformance suite

Proposed: `conformance/` with JSON test vectors and expected outcomes:

- ZIP/manifest: valid, traversal, duplicate, oversize, missing entry.
- integrity/signature: valid, mismatch, incomplete signature.
- protocol: hello, permission denial, revocation, malformed JSON,
  rate limit, extended keys, pointer values.
- ledger: down/up ordering, release on stop, duplicate down.
- lifecycle: suspend/resume, target change, stale generation.
- storage: namespace separation, migration approval, deletion.
- host APIs: one-shot gesture, document stale result, clipboard/share.
- Web environment: network denial, origin isolation, reserved paths.

Each vector has input, expected output/error, state transition, side effects,
and required/optional capability. Passing it is not a safety certification.

## 19.17 Normative specification vs reference implementation

Document classes and requirement keywords are defined in
`spec/CONVENTIONS.md`; the normative index is `spec/README.md`.

Priority for resolving contradictions:

1. Normative specification text
2. JSON Schema and protocol definitions
3. Test vectors
4. SDK and type definitions
5. Reference implementation
6. Implementation-specific notes

If implementation and specification disagree, do not change the
implementation merely to match a mistaken document. Investigate, record the
evidence, correct the document or implementation as appropriate, and note
compatibility impact. `pointer.move` is the precedent.

## 19.18 Versioning

Keep these independent:

- package specification (`specVersion`)
- session protocol (`protocolVersion`)
- extension version
- SDK version
- W2IN Box version
- individual Input version

Optional fields are not automatically backward compatible; the reader's
unknown-field behaviour must be checked. Breaking semantic changes need a
protocol or package-spec version change and a migration note.

## 19.19 Distribution and tooling

No store, catalog, Creator or central CA is required. SDK, Schema and tools
must remain usable without the Android project. Official Inputs live in
W2In-Pads; W2IN remains Input-agnostic. Packages never receive network access
merely because a metadata URL or a distribution service exists.

## 19.20 Roadmap update

- Next Beta: consent/trust UI, icon, metadata, lifecycle, SWingRDP integration
  support, contradiction cleanup.
- Before 1.0: extension mechanism, normative spec, Web environment profile,
  conformance suite, data management, compatibility policy.
- After 1.0: third-party runtimes, Creator/catalog, new input APIs,
  bidirectional host state.

## 19.21 Open decisions

1. Icon decoder budget and whether JPEG is allowed in 0.1.
2. Exact localized metadata schema.
3. Lifecycle event names and whether they belong to protocol v1 or v2.
4. Extension registration without a central registry.
5. Chunked transfer vs per-message limits.
6. Key-rotation document format.
7. Cross-runtime backup format.
8. Which Web platform features are mandatory.
9. Conformance suite packaging and versioning.
10. How W2IN Box and W2In-Pads releases reference each other without coupling.
