# W2IN 1.0 Adoption Record

Status: **Adoption record. 2026-12-15.**
This records the decision; it does not add a new technical requirement.

## 1. Decision

The representative adopted **W2IN 1.0** on 2026-12-15.

The adopted specification is the normative set indexed in
[`README.md`](README.md):

- `01-overview.md`
- `02-protocol.md`
- `03-package-format.md`
- `04-identity-permissions.md`
- `05-conformance.md`
- `06-compatibility.md`
- `07-web-environment.md`
- the JSON Schemas under `schemas/`
- the public API surface described by `sdk/w2in-sdk.d.ts`

`08-reference-implementation-status.md` is informative.

## 2. Version axes

| Axis | Value at adoption |
| --- | --- |
| W2IN specification | **1.0** |
| Package format `specVersion` | **0.1** (`0.1.x` accepted) |
| Session protocol `protocolVersion` | **1** |
| SDK | 0.1, independent |
| W2IN Box | v1.0.0, product version |
| W2In-Pads / SWingRDP / WingRDP | independent product versions |
| WOSP | **1.0** (adopted 2026-12-16) |

W2IN 1.0 uses package format 0.1 and protocol 1. A product version is not a
specification version.

## 3. Normative delta from RC2

RC2 is the public candidate (`spec-v1.0-rc2`, `59d2e15`).

The only post-RC2 change to a requirement-keyword line is the approved
synchronous-ack alignment:

- `02-protocol.md` §4.13: an asynchronous underlying channel needs an adapter
  that provides the ack and `requestId` correlation at the W2IN API boundary.
- `07-web-environment.md` §4: the same rule.

No new message, permission, input API, storage feature or protocol version was
added. Status labels (RC/Beta) were changed to 1.0.

## 4. What 1.0 guarantees

- A 1.x runtime accepts 0.1 packages at the format/compatibility level.
- The meaning of protocol v1 messages defined at 1.0 is kept in 1.x.
- Permission identifiers are not removed in 1.x; they are deprecated first.
- Additive messages are capability-gated.
- The security boundary is kept: no raw RDP, network, filesystem or Android
  input APIs to packages.

See [`06-compatibility.md`](06-compatibility.md).

## 5. What 1.0 does not guarantee

- Every device, WebView vendor or OS.
- Every optional capability or host API.
- Signature trust beyond TOFU and explicit approval.
- RDP session security.
- Freedom from third-party patents.
- That the reference implementation is fully conformant.

The reference implementation is **not fully conformant**:
[`08-reference-implementation-status.md`](08-reference-implementation-status.md).
Specification adoption and implementation conformance are separate.

## 6. WOSP

WOSP 1.0 was adopted on 2026-12-16 as a separate decision. Legal items remain
unconfirmed in WOSP §11.

- Apache-2.0 remains the license.
- WOSP adds no restrictions beyond Apache-2.0.
- The only patent license is Apache-2.0 §3 (plus whatever Apache-2.0 itself
  provides). No additional covenant is made.
- Legal review items are in `docs/29-wosp-legal-review-checklist.md`.

## 7. Revision history and tags

| Tag | Commit | Meaning |
| --- | --- | --- |
| `spec-v1.0-rc1` | `de66a36` | RC1 public review |
| `spec-v1.0-rc2` | `59d2e15` | RC2 public review |
| `spec-v1.0` | adoption commit | Final 1.0 |

Product tags (`v1.0.0-rc.1`, `v1.0.0`) are separate.

## 8. Citation

Use:

> W2IN 1.0 (2026-12-15), package format 0.1, protocol 1.

Do not write "W2IN 1.0 certified" or imply that a runtime is certified.

## 9. Changes after adoption

Errata and clarifications follow [`06-compatibility.md`](06-compatibility.md)
and WOSP §8. A breaking change requires a new major version.
