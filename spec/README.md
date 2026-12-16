# W2IN Specification Index

Status: **W2IN 1.0. Adopted 2026-12-15.**
The package format remains `0.1` and the session protocol remains `1`.

W2IN is an independent, implementation-neutral specification. W2IN Box is one
Android reference implementation; it is not the definition of the specification.

## 1. Normative sources

One source per artifact. Redirect notes in `docs/` contain no normative text.

| Artifact | Role | Path |
| --- | --- | --- |
| Overview | Terminology, layers, security principles, profiles, version model | [`01-overview.md`](01-overview.md) |
| Session protocol v1 | Envelope, acks, errors, messages, size contract, capabilities | [`02-protocol.md`](02-protocol.md) |
| Package format `.w2in` | ZIP layout, manifest, limits, permissions, integrity, signature | [`03-package-format.md`](03-package-format.md) |
| Identity, approval and permissions | Identity, trust, storage, update, migration | [`04-identity-permissions.md`](04-identity-permissions.md) |
| Conformance | Profiles, claims, test suite, no certification | [`05-conformance.md`](05-conformance.md) |
| Compatibility | 1.x guarantees, deprecation, version axes | [`06-compatibility.md`](06-compatibility.md) |
| Web execution environment | Minimum environment contract for runtimes and authoring tools | [`07-web-environment.md`](07-web-environment.md) |
| Manifest schema | Machine-readable manifest structure | [`schemas/manifest.schema.json`](../schemas/manifest.schema.json) |
| Protocol schema | Machine-readable protocol messages | [`schemas/protocol.schema.json`](../schemas/protocol.schema.json) |
| Preset export schema | Optional interchange format for presets | [`schemas/preset-export.schema.json`](../schemas/preset-export.schema.json) |
| SDK type definitions | Public API surface of the optional official SDK | [`sdk/w2in-sdk.d.ts`](../sdk/w2in-sdk.d.ts) |

`WOSP.md` is the operating policy for the specification. It is not a technical
requirement and it does not replace Apache-2.0.

## 2. Informative sources

These explain, verify or record. They do not create requirements by themselves.

| Artifact | Purpose |
| --- | --- |
| `docs/01-analysis.md` | Source analysis |
| `docs/02-vn-fx-compatibility.md` | VN/FX interaction comparison |
| `docs/07-threat-model.md` | Assets, adversaries, mitigations, residual risk |
| `docs/08-architecture.md` | Reference architecture (W2IN Box) |
| `docs/09-roadmap.md` | Planned work |
| `docs/10-limitations.md` | Known limits and open decisions |
| `docs/11-verification.md` | Historical device verification record (Beta.2) |
| `docs/12-vn-fx-ports.md` | Reference package ports |
| `docs/13-release-signing.md` | Release signing history |
| `docs/14-security-review.md` | Security review findings |
| `docs/15-parity-matrix.md` | VN/FX parity |
| `docs/16-source-provenance.md` | Upstream provenance |
| `docs/17-input-developer-guide.md` | Developer guide (cites normative rules) |
| `docs/18-pointer-scaling-response.md` | Pointer unit clarification |
| `docs/19-specification-maturation.md` | Maturation ledger and proposals |
| `docs/20-change-notice-pads-swingrdp.md` | Change notice to related projects |
| `docs/21-package-updates.md` | Update implementation record |
| `docs/22-message-transfer-design.md` | Post-1.0 bulk-transfer proposal |
| `docs/23-identity-trust-update-0.2.md` | Background for the 1.0 identity text |
| `docs/24-wosp-improvement-proposal.md` | WOSP improvement proposal |
| `docs/25-release-traceability.md` | Release/tag/APK traceability |
| `docs/26-phase3-verification.md` | Verification results for the errata revision |
| `docs/27-v1.0-readiness.md` | 1.0 readiness assessment |
| `docs/28-1.0-compatibility-evaluation.md` | 1.0 compatibility evaluation |
| `docs/29-wosp-legal-review-checklist.md` | WOSP legal items that remain unconfirmed |
| `docs/30-w2in-box-next-stable-plan.md` | W2IN Box next stable candidate work plan (product, not spec) |
| `docs/31-device-verification-checklist.md` | Representative-facing device checklist (not a result) |
| `docs/32-back-navigation-research-backlog.md` | Back/flick navigation research backlog |
| `docs/33-third-party-execution-reports.md` | Third-party execution instances, not conformance results |
| `docs/34-input-display-and-back-settings.md` | Input full-screen, Back mode and gesture-protection settings (product) |
| `docs/35-package-info-presentation.md` | Installed-package information and trust presentation (product) |
| `README.md`, `docs/CHANGELOG.md` | Project and change history |

## 3. Implementation-specific notes (not W2IN requirements)

The following are W2IN Box or Android-specific and MUST NOT be read as
specification requirements:

- The exact Web Origin hostname and hash formula (`WebOriginPolicy`).
- Use of Android `WebView`, `JavascriptInterface`, `WebStorage` or
  `SharedPreferences`.
- Android Back opening the management UI.
- Automatic SDK injection after page load.
- Native consent dialogs, list layout and wording.
- The legacy TCP transport details.
- The reference APK signing and release process.

A runtime on another platform is W2IN-conformant if it provides the logical
boundaries and behaviour in the normative sources, not if it copies these
details.

## 4. Document labels

Use the labels from [`CONVENTIONS.md`](CONVENTIONS.md):

- **Normative** — creates requirements.
- **Informative** — explains or records; no requirements.
- **Implementation note** — describes one implementation; not a requirement.
- **Verification record** — observed evidence, with date and environment.
- **Proposal** — future design; not implemented and not normative.

## 5. Conformance and version model

- Conformance profiles and claims: [`05-conformance.md`](05-conformance.md).
- Compatibility, deprecation and independent version axes:
  [`06-compatibility.md`](06-compatibility.md).
- Minimum web execution environment: [`07-web-environment.md`](07-web-environment.md).
- Reference implementation status (informative):
  [`08-reference-implementation-status.md`](08-reference-implementation-status.md).
- Adoption record: [`09-adoption.md`](09-adoption.md).

At W2IN 1.0:

| Axis | Value |
| --- | --- |
| W2IN specification | 1.0 |
| Package format `specVersion` | 0.1 (accepts `0.1.x`) |
| Session protocol `protocolVersion` | 1 |
| SDK | independent (0.x until its own 1.0) |
| Runtime / product versions | independent |

## 6. Migration status

- [x] Index created.
- [x] Conventions defined.
- [x] Migration plan written ([`MIGRATION.md`](MIGRATION.md)).
- [x] Normative documents moved to `spec/01`–`04`.
- [x] Redirect notes added in `docs/03`–`06`.
- [x] `spec/README.md` paths updated.
- [ ] Remaining references in historical documents updated (optional; redirects work).
- [x] Link check after the move.

## 7. Open items

- Schema `$id` values are now URNs (`urn:w2in:schema:0.1:*`). They are stable
  identifiers, not fetch URLs. The previous `https://w2in.dev/...` values were
  opaque labels; `w2in.dev` was not confirmed to be project-controlled.
- `entry` and `icon` path rules in the schema are narrower than the runtime's
  `isSafeRelativePath` for some characters. The runtime remains authoritative;
  the difference is recorded in the 2026-12-15 audit.
- WOSP 1.0 is adopted; legal items remain unconfirmed (WOSP §11, docs/29).
