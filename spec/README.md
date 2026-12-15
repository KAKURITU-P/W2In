# W2IN Specification Index

Status: **scaffold for the `spec/` reorganization**. The normative documents
have not been moved yet. This index points to the current single sources so no
normative text is duplicated.

W2IN is an independent, implementation-neutral specification. W2IN Box is one
Android reference implementation; it is not the definition of the specification.

## 1. Normative sources (current location)

| Artifact | Role | Status | Current path |
| --- | --- | --- | --- |
| Specification overview | Terminology, layers, security principles, permission model, conformance, versioning | Normative | [`docs/03-spec.md`](../docs/03-spec.md) |
| Session protocol v1 | Message envelope, acks, errors, client messages, runtime events, limits | Normative | [`docs/04-protocol.md`](../docs/04-protocol.md) |
| Package format `.w2in` | ZIP layout, manifest, limits, permissions, integrity, signature | Normative | [`docs/05-package-format.md`](../docs/05-package-format.md) |
| Identity, approval and permissions | What each identity/trust concept guarantees | Normative | [`docs/06-auth-permissions.md`](../docs/06-auth-permissions.md) |
| Manifest schema | Machine-readable manifest structure | Normative | [`schemas/manifest.schema.json`](../schemas/manifest.schema.json) |
| Protocol schema | Machine-readable protocol messages | Normative | [`schemas/protocol.schema.json`](../schemas/protocol.schema.json) |
| Preset export schema | Optional interchange format for presets | Normative for the optional format | [`schemas/preset-export.schema.json`](../schemas/preset-export.schema.json) |
| SDK type definitions | Public API surface of the optional official SDK | API surface | [`sdk/w2in-sdk.d.ts`](../sdk/w2in-sdk.d.ts) |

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
| `docs/22-message-transfer-design.md` | 0.2 design proposal (not normative) |
| `docs/23-identity-trust-update-0.2.md` | 0.2 normative candidates |
| `docs/24-wosp-improvement-proposal.md` | WOSP improvement proposal |
| `docs/25-release-traceability.md` | Release/tag/APK traceability |
| `docs/26-phase3-verification.md` | Verification results for this revision |
| `docs/27-v1.0-readiness.md` | Assessment of a direct 1.0 RC without 0.2 |
| `README.md`, `docs/CHANGELOG.md` | Project and change history |

## 3. Implementation-specific notes (not W2IN requirements)

The following are W2IN Box or Android-specific and MUST NOT be read as
specification requirements:

- The exact Web Origin hostname and hash formula (`WebOriginPolicy`).
- Use of Android `WebView`, `JavascriptInterface`, `WebStorage` or `SharedPreferences`.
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

## 5. Migration status

- [x] Index created.
- [x] Conventions defined.
- [x] Migration plan written ([`MIGRATION.md`](MIGRATION.md)).
- [ ] Normative documents moved to `spec/`.
- [ ] Redirect notes added in `docs/`.
- [ ] Links updated and checked.

Until the move, the paths in section 1 are authoritative and `spec/` contains no
duplicated normative text.

## 6. Open items

- The schema `$id` values use `https://w2in.dev/...`. On 2026-12-15 that host
  could not be fetched from the audit environment. `$id` is an identifier and
  does not have to be resolvable, but a project-controlled stable URI or URN is
  preferable before 1.0.
- `entry` and `icon` path rules in the schema are narrower than the runtime's
  `isSafeRelativePath` for some characters. The runtime remains authoritative;
  the difference is recorded in the 2026-12-15 audit.
- The normative documents still live in `docs/` until the migration in
  [`MIGRATION.md`](MIGRATION.md) is approved and executed.
