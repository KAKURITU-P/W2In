# 29. WOSP Legal Review Checklist

Status: **Unconfirmed items list. Not legal advice.**
WOSP 1.0 was adopted on 2026-12-16. These legal items remain unconfirmed.
Nothing here is a legal conclusion or an added patent guarantee.

Purpose: separate what the W2IN project can state today under Apache-2.0 from
what needs a lawyer's confirmation. WOSP may be adopted as an operating policy
with these items recorded as unconfirmed; they are never represented as
settled.

## 29.1 What the project can state today

- The implementation and specification text are distributed under
  Apache-2.0 (`LICENSE`, `NOTICE`).
- Apache-2.0 §3 contains a patent license from contributors for their
  contributions, with defensive termination.
- WOSP adds no restrictions beyond Apache-2.0.
- There is no CLA and no copyright assignment; contributions are under
  Apache-2.0 §5.
- No additional patent covenant is made.
- No trademark license is granted.
- There is no certification program.

## 29.2 Unconfirmed items

| # | Question | Why it matters | Current safe statement | Who confirms |
| --- | --- | --- | --- | --- |
| L1 | Does Apache-2.0 §3 reach use/implementation of a specification document, or only the distributed Work? | Implementers need to know what the patent grant covers | "The only patent license is Apache-2.0 §3; scope is not represented as broader." | Lawyer |
| L2 | Can the project make an RF, non-assertion or defensive-termination declaration? Who has authority? | A stronger promise would help implementers | "No additional patent covenant is made." | Lawyer + rights holder |
| L3 | What is the trademark status of "W2IN"? What permission is needed for "implements W2IN 1.0"? | Compatibility claims and forks | "WOSP grants no trademark rights; nominative use as permitted by law. Registration and authority are unconfirmed." | Lawyer |
| L4 | Is a DCO or sign-off useful without a CLA? | Contribution provenance | "Sign-off is optional; no CLA." | Lawyer / maintainers |
| L5 | How should a fork or competing specification be named? | Avoid confusion while allowing forks | "Do not claim compatibility with a W2IN version the fork does not implement." | Lawyer + maintainers |
| L6 | Are the NOTICE and attribution requirements sufficient for the spec and SDK artifacts? | Apache-2.0 compliance | Keep `LICENSE` and `NOTICE`; no extra attribution required by WOSP. | Maintainers |
| L7 | Does WOSP itself need a license and version notice? | Policy document reuse | "Repository Apache-2.0 may apply; standalone reuse is unconfirmed." | Maintainers / lawyer |
| L8 | Is the "no additional restrictions" wording consistent with the naming rule? | Avoid an accidental license condition | "Naming is compatibility policy, not a copyright license condition." | Lawyer |

## 29.3 What must not be claimed until confirmed

- That W2IN implementations are free of third-party patents.
- That a separate patent policy exists or will contain specific terms.
- That "W2IN" is a registered trademark or that a trademark license is
  available.
- That a compatibility claim is legally certified.
- That WOSP is formally adopted.

## 29.4 Suggested review questions for counsel

1. Read Apache-2.0 §3 and the W2IN specification. What patent license does an
   implementer receive for implementing the specification?
2. Can the project grant an RF or non-assertion covenant? Who signs?
3. What is the trademark position on "W2IN"? What notice is advisable?
4. Is a DCO needed if there is no CLA?
5. How should modified specifications and forks be named?
6. Does WOSP need any separate license notice?

## 29.5 Relationship to other documents

- WOSP text: `WOSP.md` §11.
- WOSP improvement proposal: `docs/24-wosp-improvement-proposal.md`.
- Detailed review: local audit `02-wosp-review.md`.
- Contribution and compatibility: `spec/05-conformance.md`,
  `spec/06-compatibility.md`.

Unconfirmed items are not treated as settled in any W2IN document.
