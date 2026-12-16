# 24. WOSP Improvement Proposal

Status: **Proposal. WOSP remains a Draft.** This document does not formally
adopt WOSP, does not change its legal effect, and does not add patent
guarantees. Apache-2.0 remains the license. Legal review is required for the
patent and trademark questions.

Update 2026-12-16: `WOSP.md` now contains the WOSP `1.0-draft.1` text, still
marked Draft and prepared for public review. This document is the detailed
rationale; `WOSP.md` is the single policy text.

Full review: `W2IN-AUDIT-2026-12-15/02-wosp-review.md` (local audit material).

## 24.1 Position

- Keep WOSP as **Draft** while `1.0-draft.1` is under public review.
- Keep the core principle: no restrictions beyond Apache-2.0.
- Improve scope, change process, versioning and compatibility claims.
- For patents, state only what Apache-2.0 §3 already provides. Do not promise a
  separate patent policy or a non-assertion covenant without legal review.

## 24.2 Proposed changes

### 24.2.1 Scope (§2)

Problem: "docs/" includes normative text and implementation records; "sample
package format definitions" is ambiguous.

Proposed text:

```text
WOSP applies to the normative specification artifacts:
- the normative specification text listed in spec/README.md,
- the JSON Schemas under schemas/,
- the protocol definitions and the public API surface described by
  sdk/w2in-sdk.d.ts,
- conformance test vectors published as part of the specification.

WOSP does not apply to:
- the reference implementation source code (Apache-2.0),
- the official SDK implementation (Apache-2.0),
- sample or reference .w2in packages (their own licenses),
- the Wiki, release notes, diagrams and other explanatory material,
- third-party packages, runtimes or SDKs (their own licenses).

Apache-2.0 governs all copyright permissions. WOSP states policy; it does not
replace or modify LICENSE.
```

### 24.2.2 Unsigned packages (§5)

Problem: "must not treat unsigned as trusted or untrusted by itself" is
ambiguous and can be read as forbidding a runtime's explicit-approval policy.

Proposed text:

```text
Package authors choose their own license and distribution channel.
W2IN does not require signatures. A runtime MUST NOT treat a signature as
proof of safety or as a substitute for user approval, and MUST NOT grant
permissions based on signature status alone. A runtime MAY require additional
explicit approval for unsigned or unverified packages, and MUST state that
policy in its consent UI.
```

### 24.2.3 Compatibility claims (§6)

Problem: no conformance definition; "W2IN-compatible" is vague.

Proposed text:

```text
There is no W2IN certification program. An implementation may state that it
"implements W2IN <spec version> protocol <protocol version>" only for the
capabilities it actually implements, and should list unsupported
capabilities. "W2IN-compatible" without a version and scope is discouraged.

No trademark license is granted. Apache-2.0 does not grant trademark rights.
Nominative use of the name "W2IN" to describe interoperability is allowed to
the extent permitted by law. Do not use the name or any logo to imply
endorsement by the W2IN contributors.
```

### 24.2.4 Contributions (§7)

Keep: Apache-2.0 §5, no CLA, no copyright assignment.

Add:

```text
Contributions are accepted through the project's public repository.
Contributors must have the right to submit the work. A sign-off is optional
unless the contribution process says otherwise. Contributions are public.
```

### 24.2.5 Change process and versioning (§8)

Proposed:

```text
Change classes:
- Errata: fix a mistake; no intended behaviour change.
- Clarification: make the existing meaning explicit.
- Backward-compatible addition: new optional messages or capabilities.
- Breaking change: change an existing requirement or message meaning.
- Policy change: WOSP or project governance.

Process:
1. Propose publicly with problem, evidence, compatibility impact and text.
2. Editorial errata may be applied by maintainers.
3. Substantive changes get a public review period (at least 14 days unless an
   emergency security fix).
4. Maintainers decide and record the decision.
5. Breaking changes need a migration note and a protocol or specification
   version bump.
6. Published releases and specification revisions are immutable; corrections
   are published as a new revision.

Versions are independent: specification revision, package specVersion,
protocolVersion, SDK, runtime, product and WOSP.
```

### 24.2.6 Patent policy (§9)

What Apache-2.0 provides:

- a patent license from contributors for claims necessarily infringed by their
  contributions (Section 3),
- defensive termination.

What it does not provide:

- a license to third-party patents,
- a guarantee that an implementation is patent-free,
- a covenant from non-contributors,
- future patent terms.

Proposed text (conservative):

```text
The only patent license granted by the W2IN project is the one in
Apache-2.0, Section 3, for contributions to the specification and the
reference implementation. The project makes no additional patent covenant or
non-assertion promise at this time. Implementers are responsible for their own
patent analysis. A separate patent policy may be considered before 1.0, but
none is promised here.

W2IN does not guarantee that an implementation is free of third-party patent
claims.
```

This replaces the current promise that a separate patent policy "will be
published before 1.0" with an honest statement. If the representative wants to
keep a promise, it must be tied to an owner and legal authority.

## 24.3 What not to do

- Do not call WOSP "1.0" while the specification is 0.1 Beta.
- Do not claim a patent non-assertion covenant that the project cannot grant.
- Do not add a CLA or copyright assignment.
- Do not add field-of-use restrictions.
- Do not make W2IN Family membership a condition.
- Do not make the official runtime or SDK mandatory.
- Do not treat the name rules as an additional copyright license condition:
  they are separate compatibility/naming policy.

## 24.4 Legal questions

1. How far does Apache-2.0 §3 reach for a specification document as opposed to
   an implementation?
2. Can the project make an RF or non-assertion declaration, and who has the
   authority?
3. What is the trademark status of "W2IN", and what permission is needed for
   compatibility statements?
4. Is a DCO useful if there is no CLA?
5. How should forks be named?

## 24.5 Recommendation

Keep WOSP Draft during the public review of `1.0-draft.1`. The non-legal
improvements (scope, unsigned wording, claims, contribution process, change
process, versioning) are now in `WOSP.md`. The patent text remains
"Apache-2.0 only". Legal items may remain unconfirmed if they are recorded and
not represented as settled. Adoption is a separate maintainer decision after
review.

For the first adoption, `WOSP.md` §12.1 allows a transitional path (draft,
audit, explicit maintainer approval, published reasons and decision record)
without requiring a completed 14-day review. It does not shorten any review
already announced. Later revisions return to the 14-day rule. The transition
is not reusable.
