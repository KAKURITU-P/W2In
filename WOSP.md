# WOSP — W2IN Open Specification Policy

Version: **1.0-draft.1**
Status: **Draft for public review. Not adopted.**
This document is policy for the W2IN specification, not a license for the
reference implementation. The implementation remains licensed under
Apache-2.0 (see `LICENSE` and `NOTICE`).

Legal note: this is not legal advice. Items marked
**[LEGAL REVIEW REQUIRED]** are unconfirmed and must not be treated as settled.
WOSP is intended to be adoptable as an operating policy while those items are
explicitly listed as unconfirmed.

## 1. Purpose and nature

WOSP states, in plain terms, what anyone may do with the W2IN specification
and schemas. It is the specification maintainers' public policy. It is not a
license and does not add terms to the Apache-2.0 license.

WOSP is intended to keep W2IN implementable by anyone, on any OS, without
permission from, payment to, or runtime dependency on the original authors,
subject to Apache-2.0 and to patents held by third parties.

The specification is distributed under the Apache License 2.0 as a written
work. WOSP adds **no restrictions beyond Apache-2.0**. Where this document and
Apache-2.0 differ, Apache-2.0 governs.

## 2. Scope

WOSP applies to the normative specification artifacts:

- the normative specification text under `spec/`,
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

Technical requirements are defined in the specification (`spec/README.md`).
WOSP does not restate the protocol, package format or permission model; it
states the rights and the operating policy.

Apache-2.0 governs all copyright permissions. WOSP does not replace or modify
`LICENSE`.

## 3. Rights for implementers

Subject to Apache-2.0, any person or organisation may, without fee or
registration:

1. **Use** the specification to build input pads, runtimes, SDKs, tools,
   validators and documentation.
2. **Implement** W2IN in whole or in part, including partial or legacy
   adapters, as long as the implemented subset is described honestly.
3. **Distribute** implementations, modified specifications and derivative
   works, in source or binary form, including forks of the specification.
4. **Use commercially**, including paid products, paid support, paid packages
   and closed-source implementations.
5. **Choose any license** for their own packages, runtimes, SDKs and
   distributions, including proprietary licenses.
6. **Independently develop** alternative runtimes, package stores, signing
   authorities, SDKs, test suites and conformance tools, and manage their own
   distribution and signing.
7. **Run on any OS and platform**, including Android, other mobile OSes,
   desktop OSes, embedded systems and browsers, without a mandatory official
   runtime.

These rights apply to each implementer's own work. Material copied from this
repository remains subject to Apache-2.0, including its notice and attribution
requirements.

## 4. No mandatory official implementation or service

There is no requirement to use the reference runtime (`W2IN Box`), its
packaging tools, its keys, its store, its distribution channel or any service
operated by the W2IN authors. No official tool or service is required to
create, validate, distribute or run a package.

Compatibility is defined by the specification, not by a particular binary.

## 5. Packages and signatures

Authors of `.w2in` packages choose their own license and may distribute
packages free of charge or for payment, through any channel. The package
manifest carries self-asserted identity.

W2IN does not require packages to be signed. The technical rules for
signatures, approval and permissions are in
`spec/04-identity-permissions.md`. In policy terms:

- a signature is not proof of safety and is not a substitute for user
  approval,
- a runtime must not grant permissions based on signature status alone,
- a runtime may require additional explicit approval for unsigned or
  unverified packages, and must state that policy in its consent UI,
- a runtime may define its own trust policy within the permission model.

## 6. Compatibility claims and names

There is no W2IN certification program. An implementation may state that it
"implements W2IN \<spec version\> protocol \<protocol version\>" only for the
capabilities it actually implements, and should list unsupported capabilities.
"W2IN-compatible" without a version and scope is discouraged.

No trademark license is granted. Apache-2.0 does not grant trademark rights.
Nominative use of the name "W2IN" to describe interoperability is allowed to
the extent permitted by law. Do not use the name or any logo to imply
endorsement by the W2IN contributors.

This section is about accurate description and names. It is not an additional
condition of the Apache-2.0 copyright license.

**[LEGAL REVIEW REQUIRED]** The trademark status of "W2IN" and the exact
permission needed for compatibility statements.

## 7. Contributions and contributors

Contributions are accepted through the project's public repository. Unless
explicitly stated otherwise, a contribution is submitted under Apache-2.0
(Section 5). There is no CLA and no copyright assignment. Contributors must
have the right to submit the work. A sign-off is optional by default unless
the contribution process says otherwise. Contributions are public.

W2IN recognises two equal forms of contribution:

- **Code Contributors**: code, packages, tools, tests, documentation changes
  committed to the repository.
- **Review Contributors**: specification design review, technical proposals,
  problem reports, interoperability verification with third-party
  implementations, device evaluation, and similar work.

A person may be in both. Commit count is not a measure of contribution.
The project maintains a contributor list separately; it is not a condition of
WOSP adoption.

Listing a contributor does not mean:

- copyright assignment,
- legal recognition as a "Contributor" under Apache-2.0 beyond what the
  license says,
- authority to decide specification content.

## 8. Change process and versioning

### 8.1 Change classes

| Class | Example | Version effect |
| --- | --- | --- |
| Errata | Typo, broken link, wrong implementation status | Specification revision; package `specVersion` unchanged |
| Clarification | Explicit wording without changing meaning | Specification revision |
| Backward-compatible addition | New optional message or capability | Specification minor; protocol rules as defined |
| Breaking change | Change an existing meaning or requirement | Specification major and/or protocol major |
| Policy change | WOSP, governance | WOSP version |

### 8.2 Review and decision

1. Propose publicly with the problem, evidence, compatibility impact and
   proposed text.
2. Editorial errata may be applied by maintainers.
3. Substantive changes have a public review period of **14 days** by default.
4. If the draft is substantively changed during review, a new **14-day**
   review period starts by default.
5. Maintainers make the final decision. The reasons and the decision are
   published and recorded in `docs/CHANGELOG.md` or the specification revision
   history.
6. Breaking changes need a migration note and a protocol or specification
   version change.
7. Published specifications and releases are not rewritten. Corrections are
   published as a new revision.

Emergency security changes may be applied immediately, followed by a
post-change review. A CVE number is not required.

### 8.3 Versioning

Versions are independent:

- W2IN specification,
- package `specVersion`,
- `protocolVersion`,
- extension version,
- SDK version,
- runtime version,
- product version,
- WOSP version.

`specVersion` identifies the package format, not the W2IN specification.
W2IN 1.0 uses package format 0.1 and protocol 1. A product version does not
imply a specification version. WOSP has its own version
(`1.0-draft.1` at the time of this draft).

## 9. Patent policy

The only patent license granted by the W2IN project is the one in
Apache-2.0, Section 3, for contributions to the specification and the reference
implementation. The project makes no additional patent license, covenant or
non-assertion promise.

W2IN does not guarantee that an implementation is free of third-party patent
claims. Implementers are responsible for their own patent analysis.

**[LEGAL REVIEW REQUIRED]** Whether the project can make an RF or
non-assertion declaration, and who has authority to do so.

## 10. No additional restrictions

WOSP imposes no field-of-use restriction, no acceptance of additional terms,
no mandatory attribution beyond Apache-2.0, no reporting obligation and no
restriction on forking the specification.

A modified specification or fork must not claim compatibility with a W2IN
version it does not implement. This is a compatibility statement, not a
condition of the Apache-2.0 copyright license.

## 11. Legal review status

| Topic | Status | Note |
| --- | --- | --- |
| Apache-2.0 patent grant scope | Unconfirmed | How far §3 reaches a specification document |
| Additional patent covenant | Not made | Only Apache-2.0 §3 |
| Trademark / name use | Unconfirmed | W2IN name and compatibility statements |
| Contribution sign-off (DCO) | Optional | No CLA |
| Forks and competing specifications | Policy stated | Legal details unconfirmed |

These items are not settled by this Draft. They are recorded so that WOSP can
be adopted as an operating policy **without** representing them as resolved.
See `docs/29-wosp-legal-review-checklist.md`.

## 12. Adoption conditions

WOSP may be adopted when:

1. The scope in §2 is approved.
2. The package/signature policy in §5 is approved.
3. The compatibility and naming text in §6 is approved.
4. The contribution policy in §7 is approved. The contributor list is
   maintained separately and is not a condition of adoption.
5. The review, decision, emergency and versioning rules in §8 are approved.
6. The patent statement in §9 is approved as "Apache-2.0 only" or replaced by a
   legally reviewed alternative with recorded authority.
7. The legal status table in §11 is recorded; items may remain unconfirmed if
   they are not represented as settled.
8. WOSP has a version identifier.
9. A public review period has completed.
10. The maintainers approve the policy.

A separate patent policy, a CLA, a certification program or an official
runtime is not required. Deleting the word "Draft" is not adoption.
