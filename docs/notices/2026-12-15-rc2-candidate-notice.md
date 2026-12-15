# RC2 Candidate Notice (2026-12-15)

To: W2IN Wiki, portal, runtime and Input developers
From: W2IN specification maintenance
Subject: RC2 candidate after the RC1 public-review comments

## 1. RC1 is preserved

RC1 is the published commit `de66a36` on `main`. It is not amended.

The RC2 candidate is on the local branch `spec/1.0-rc2-prep`. It is not merged
to main, not tagged and not released. A new APK is not built.

## 2. Why RC2 is needed

The review items changed normative text and, for one item, runtime source:

- normative priority and conflict rules,
- synchronous ack vs asynchronous event contract,
- outbound control-message bounds (runtime source),
- reference-implementation classification without "out of profile" escapes,
- Schema identifier stability (`$id` URNs),
- minimum web environment probe,
- WOSP adoption conditions.

## 3. Compatibility

- `specVersion` remains 0.1; `protocolVersion` remains 1.
- No payload limit is lowered.
- Existing 0.1 packages are accepted.
- The runtime bounds affect only:
  - the informational `client.requestedCapabilities` echo (now capped),
  - string `requestId` values over 256 characters (now rejected),
  - oversized display/transport strings (now bounded).
- The official SDK uses numeric request IDs and about ten capabilities.
- No known package is affected. A package using an extreme value would be
  outside the practical v1 contract.

## 4. Specification vs reference implementation

W2IN 1.0 may be adopted as a specification while W2IN Box still has GAP /
PARTIAL / UNVERIFIED items. The reverse is also separate. No profile wording
turns an unmet MUST into a full conformance claim.

W2IN Box is **not fully conformant** at this point. See
`spec/08-reference-implementation-status.md`.

## 5. Requested action

- Review the RC2 corrections.
- Report any conflict with existing Inputs.
- Do not announce 1.0 final, a tag or a release until the representative
  approves.

## 6. References

- `spec/README.md`
- `spec/02-protocol.md` §4.13
- `spec/CONVENTIONS.md` §11
- `spec/08-reference-implementation-status.md`
- `docs/28-1.0-compatibility-evaluation.md` §28.16
- `docs/29-wosp-legal-review-checklist.md`
