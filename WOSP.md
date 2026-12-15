# WOSP — W2IN Open Specification Policy (Draft)

Status: **Draft.** This is the WOSP text proposed alongside W2IN 1.0. It is not
adopted; W2IN 1.0 adoption does not adopt WOSP.
This document is policy for the W2IN specification, not a license for the
reference implementation. The implementation is licensed under Apache-2.0
(see `LICENSE`).

Legal note: this is not legal advice. Items marked
**[LEGAL REVIEW REQUIRED]** are unconfirmed and must not be treated as settled.

## 1. Purpose

WOSP states, in plain terms, what anyone may do with the W2IN specification
and schemas. It is intended to keep W2IN implementable by anyone, on any OS,
without permission from, payment to, or runtime dependency on the original
authors, subject to the Apache-2.0 terms and to patents held by third parties.

The specification is published under the terms of the Apache License 2.0 as a
written work, and this policy adds **no restrictions beyond Apache-2.0**.
Where this document and Apache-2.0 differ, Apache-2.0 governs.

## 2. Scope

WOSP applies to the normative specification artifacts:

- the normative specification text under `spec/` (overview, protocol,
  package format, identity/permissions, conformance, compatibility, web
  execution environment),
- the JSON Schemas under `schemas/`,
- the protocol definitions and the public API surface described by
  `sdk/w2in-sdk.d.ts`,
- conformance test vectors published as part of the specification.

WOSP does **not** apply to:

- the reference implementation source code (Apache-2.0),
- the official SDK implementation (Apache-2.0),
- sample or reference `.w2in` packages (their own licenses),
- the Wiki, release notes, diagrams and other explanatory material,
- third-party packages, runtimes or SDKs (their own licenses).

Apache-2.0 governs all copyright permissions. WOSP states policy; it does not
replace or modify `LICENSE`.

## 3. Rights granted to implementers

Subject to Apache-2.0, any person or organisation may, without fee or
registration:

1. **Use** the specification to build input pads, runtimes, SDKs, tools,
   validators and documentation.
2. **Implement** W2IN in whole or in part, including partial/legacy adapters,
   as long as the implemented subset is described honestly.
3. **Distribute** implementations, modified specifications and derivative
   works, in source or binary form.
4. **Use commercially**, including paid products, paid support, paid packages
   and closed-source implementations.
5. **Choose any license** for their own packages, runtimes, SDKs and
   distributions, including proprietary licenses.
6. **Independently develop** alternative runtimes, package stores, signing
   authorities, SDKs, test suites and conformance tools.
7. **Run on any OS and platform**, including Android, other mobile OSes,
   desktop OSes, embedded systems and browsers, without a mandatory official
   runtime.

These rights apply to each implementer's own work. Material copied from this
repository remains subject to Apache-2.0, including its notice and attribution
requirements.

## 4. No mandatory official implementation

There is no requirement to use the reference runtime (`W2IN Box`), its
packaging tools, its keys, its store or any service operated by the W2IN
authors. Compatibility is defined by the specification, not by a particular
binary.

## 5. Package authors' rights and unsigned packages

Authors of `.w2in` packages choose their own license and may distribute
packages free of charge or for payment, through any channel. The package
manifest carries self-asserted identity.

W2IN does not require packages to be signed. A runtime:

- MUST NOT treat a signature as proof of safety or as a substitute for user
  approval,
- MUST NOT grant permissions based on signature status alone,
- MAY require additional explicit approval for unsigned or unverified
  packages, and MUST state that policy in its consent UI.

A runtime may define its own trust policy within the permission model.

## 6. Compatibility claims and names

There is no W2IN certification program. An implementation may state that it
"implements W2IN \<spec version\> protocol \<protocol version\>" only for the
capabilities it actually implements, and should list unsupported capabilities.
"W2IN-compatible" without a version and scope is discouraged.

No trademark license is granted. Apache-2.0 does not grant trademark rights.
Nominative use of the name "W2IN" to describe interoperability is allowed to
the extent permitted by law. Do not use the name or any logo to imply
endorsement by the W2IN contributors.

**[LEGAL REVIEW REQUIRED]** The trademark status of "W2IN" and the exact
permission needed for compatibility statements.

## 7. Contributions

Contributions are accepted through the project's public repository. Unless
explicitly stated otherwise, a contribution is submitted under Apache-2.0
(Section 5). There is no CLA and no copyright assignment. Contributors must
have the right to submit the work. A sign-off is optional unless the
contribution process says otherwise. Contributions are public.

## 8. Change process and versioning

### 8.1 Change classes

| Class | Example | Version effect |
| --- | --- | --- |
| Errata | Typo, broken link, wrong implementation status | Specification revision; `specVersion` unchanged |
| Clarification | Explicit wording without changing meaning | Specification revision |
| Backward-compatible addition | New optional message or capability | Specification minor; protocol rules as defined |
| Breaking change | Change an existing meaning or requirement | Specification major and/or protocol major |
| Policy change | WOSP, governance | WOSP version |

### 8.2 Process

1. Propose publicly with the problem, evidence, compatibility impact and
   proposed text.
2. Editorial errata may be applied by maintainers.
3. Substantive changes get a public review period (at least 14 days unless an
   emergency security fix).
4. Maintainers decide and record the decision in `docs/CHANGELOG.md` or the
   specification revision history.
5. Breaking changes need a migration note and a protocol or specification
   version bump.
6. Published releases and specification revisions are immutable; corrections
   are published as a new revision.

### 8.3 Versioning

Versions are independent: W2IN specification, package `specVersion`,
`protocolVersion`, extension, SDK, runtime, product and WOSP.

- `specVersion` identifies the package format, not the W2IN specification.
- W2IN 1.0 may use package format 0.1 and protocol 1.
- WOSP has its own version. This document is Draft until adopted.

## 9. Patent policy

The only patent license granted by the W2IN project is the one in
Apache-2.0, Section 3, for contributions to the specification and the reference
implementation. The project makes no additional patent covenant or
non-assertion promise at this time. Implementers are responsible for their own
patent analysis. A separate patent policy may be considered before 1.0, but
none is promised here.

W2IN does not guarantee that an implementation is free of third-party patent
claims.

**[LEGAL REVIEW REQUIRED]** Whether the project can make an RF or
non-assertion declaration, and who has authority to do so.

## 10. No additional restrictions

WOSP imposes no field-of-use restriction, no acceptance of additional terms,
no mandatory attribution beyond Apache-2.0, no reporting obligation and no
restriction on forking the specification. Anyone may publish a competing
specification or a modified W2IN; they may not call it "W2IN 0.1" if it is not
compatible.

This section states policy, not an additional license condition. Apache-2.0
governs the copyright license. Compatibility and naming statements are
separate from the copyright license.

## 11. Legal review status

| Topic | Status | Note |
| --- | --- | --- |
| Apache-2.0 patent grant scope | Unconfirmed | How far §3 reaches a specification document |
| Additional patent covenant | Not made | Only Apache-2.0 §3 |
| Trademark / name use | Unconfirmed | W2IN name and compatibility statements |
| Contribution sign-off (DCO) | Optional | No CLA is intended |
| Forks and competing specifications | Policy stated | Legal details unconfirmed |

These items are not settled by this Draft. They require separate review.
See `docs/29-wosp-legal-review-checklist.md` for the question list and what
must not be claimed until confirmed.

## 12. Adoption conditions (Draft)

WOSP may be adopted only when all of the following are recorded:

1. The scope in §2 lists the specification artifacts.
2. The unsigned-package wording in §5 is approved.
3. The compatibility-claim and no-certification text in §6 is approved.
4. The contribution process in §7 is approved; no CLA is introduced.
5. Change classes, review period, decision authority and versioning in §8
   are approved.
6. The patent statement is limited to Apache-2.0 §3, or an alternative has a
   completed legal review and the authority to grant it is recorded.
7. Trademark/name statements have a recorded legal-review status.
8. WOSP has a version identifier.
9. A public review period has completed.
10. The representative approves the policy.

Not required for adoption: a separate patent policy, a CLA, a certification
program, or an official runtime. Unconfirmed legal items remain unconfirmed;
they are not approved by deleting the word "Draft".
