# Change Notice to W2In-Pads (2026-12-15)

To: W2In-Pads development
From: W2IN specification maintenance
Subject: W2IN 0.1 errata and 0.2 design proposals

## 1. Summary

No `.w2in` package-format change and no wire-protocol change are included in
this revision. W2In-Pads v1.0.0 packages remain valid; the current W2IN
`PackageReader` accepted `VN.w2in` and `FX.w2in` (version 1.0.0, signer
`dev.w2in.pads`) during this verification. The W2IN 1.0 RC1 candidate keeps
package format 0.1 and protocol 1.

## 2. What changed

Documentation only (branch `docs/0.1-errata-spec-reorg`):

- Stale W2IN implementation-status statements were corrected.
- The SDK delivery URL comment was corrected to the relative
  `/__w2in/sdk.js`.
- Development manifest templates in the W2IN repository no longer contain an
  empty `integrity` object. This does not change W2In-Pads' own
  `packages/*/manifest.json` or its `tools/build_w2in.py`, which already writes
  integrity at build time (line 416).
- Effective message-size limits are now documented: a 64 KiB storage value or
  a 256 KiB document cannot be sent in one 16 KiB message.
- The beta.9 tag/APK relationship is recorded.

## 3. What is proposed, not adopted

- `docs/22-message-transfer-design.md`: bulk-transfer design with chunking. It
  recommends a protocol v1 capability extension (`transfer.chunked-v1`) rather
  than an immediate protocol v2.
- `docs/23-identity-trust-update-0.2.md`: 0.2 candidates for trust identity,
  storage continuity, update, rollback and migration.
- No payload limit is lowered. No outbound hard cap is added.

## 4. Impact on W2In-Pads

- No required code change.
- The pinned reference copy `spec/w2in-0.1/` can be updated after a new W2IN
  specification revision is published. The current copy is pinned to
  `v0.1.0-beta.9` / `2b0fed6`.
- Before any future decision to lower payload limits, W2In-Pads preset sizes
  should be measured on a device. Current data saved through W2IN Box is
  logically bounded by the 16 KiB message limit, but imported or restored data
  may be larger.
- If W2In-Pads adopts chunking later, it is optional and capability-gated.

## 5. Requested action

- Review `docs/22` and `docs/23`.
- Report any preset or workflow that would be affected by a future transfer or
  trust-storage change.
- No code change is requested now.

## 6. References

- `spec/README.md`
- `docs/04-protocol.md` §4.9
- `docs/21-package-updates.md`
- W2In-Pads `docs/change-request-w2in.md` and `docs/spec-questions.md`
