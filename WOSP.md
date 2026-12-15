# WOSP — W2IN Open Specification Policy (Draft)

Status: **Draft for 0.1 Beta**. This document is policy for the W2IN
specification, not a license for the reference implementation. The
implementation is licensed under Apache-2.0 (see `LICENSE`).

Improvement proposals are tracked in `docs/24-wosp-improvement-proposal.md`.
They are not adopted until explicitly approved; this document remains a Draft.

## 1. Purpose

WOSP states, in plain terms, what anyone may do with the W2IN
specification and schemas. It is intended to guarantee that W2IN remains
implementable by anyone, on any OS, without permission from, payment to, or
runtime dependency on the original authors.

The specification is published under the terms of the Apache License 2.0
as a written work, and this policy adds **no restrictions beyond
Apache-2.0**. Where this document and Apache-2.0 differ, Apache-2.0 governs.

## 2. Scope

WOSP applies to:

- the W2IN specification documents under `docs/` (protocol, package format,
  permission model, conformance requirements),
- the JSON Schemas under `schemas/`,
- the public API surface described by `sdk/w2in-sdk.d.ts`,
- the sample package format definitions.

WOSP does **not** apply to the reference implementation's source code,
which is separately licensed under Apache-2.0, nor to third-party
packages, which are licensed by their own authors.

## 3. Rights granted to implementers

Subject to Apache-2.0, any person or organisation may, without fee or
registration:

1. **Use** the specification to build input pads, runtimes, SDKs, tools,
   validators and documentation.
2. **Implement** W2IN in whole or in part, including partial/legacy
   adapters, as long as the implemented subset is described honestly.
3. **Distribute** implementations, modified specifications, and
   derivative works, in source or binary form.
4. **Use commercially**, including paid products, paid support, paid
   packages, and closed-source implementations.
5. **Choose any license** for their own packages, runtimes, SDKs and
   distributions, including proprietary licenses.
6. **Independently develop** alternative runtimes, package stores,
   signing authorities, SDKs, test suites and conformance tools.
7. **Run on any OS and platform**, including Android, other mobile OSes,
   desktop OSes, embedded systems and browsers, without a mandatory
   official runtime.

## 4. No mandatory official implementation

There is no requirement to use the reference runtime (`W2IN Box`),
its packaging tools, its keys, its store, or any service operated by the
W2IN authors. Compatibility is defined by the specification, not by a
particular binary.

## 5. Package authors' rights

Authors of `.w2in` packages choose their own license and may distribute
packages free of charge or for payment, through any channel. The package
manifest carries self-asserted identity; W2IN does not require packages to
be signed, and a runtime must not treat "unsigned" as "trusted" or
"untrusted" by itself. Runtimes may define their own trust policies within
the permission model.

## 6. Compatibility claims

An implementation may state that it "implements W2IN 0.1" or is
"W2IN-compatible" only if its actual behaviour matches the normative
requirements of the specification for the subset it claims. Claims must
be scoped honestly, for example:

- "implements W2IN 0.1 protocol version 1, keyboard and pointer only"
- "supports W2IN packages but not `input.display-touch`"

No certification, trademark license, or royalty is required for accurate
compatibility statements. The names "WingRDP" and "W2IN" may be used
nominatively to describe interoperability; they may not be used to imply
endorsement by the WingRDP or W2IN authors.

## 7. Contributions

Contributions to the specification are accepted under Apache-2.0
(Section 5 of the License). Contributors must have the right to submit
their contribution. There is no CLA and no copyright assignment.

## 8. Change process (Beta)

During 0.1 Beta the specification may change in incompatible ways. Changes
are recorded in `docs/CHANGELOG.md` (or release notes) and the protocol
version is bumped for breaking wire changes. Stable compatibility begins
only when a 1.0 specification is published.

## 9. Patent policy

The Apache-2.0 patent grant applies to the specification text and to the
reference implementation as distributed. A separate, explicit patent
policy for the specification (for example defensive termination terms for
implementers) is **deferred** and will be published before 1.0. Until
then, no additional patent terms are imposed by WOSP.

## 10. No additional restrictions

WOSP imposes no field-of-use restriction, no acceptance of additional
terms, no mandatory attribution beyond Apache-2.0, no reporting
obligation, and no restriction on forking the specification. Anyone may
publish a competing specification or a modified W2IN; they may not call it
"W2IN 0.1" if it is not compatible.
