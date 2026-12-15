# Change Notice to SWingRDP (2026-12-15)

To: SWingRDP development
From: W2IN specification maintenance
Subject: W2IN 0.1 errata and 0.2 design proposals

## 1. Summary

No W2IN wire protocol change and no Runtime behavior change are included in
this revision. SWingRDP does not need to change code for the errata or for the
W2IN 1.0 RC1 candidate. The candidate is a stabilization release: package
format 0.1 and protocol 1 remain.

## 2. What changed

Documentation only (branch `docs/0.1-errata-spec-reorg`):

- Stale implementation-status statements were corrected (icons, updates,
  bundled sample).
- The SDK delivery URL comment was corrected to the relative
  `/__w2in/sdk.js`.
- Development manifest templates no longer contain an empty `integrity`
  object; the build tool writes integrity for distribution packages.
- JSON Schemas were aligned with the runtime's documented limits without
  newly rejecting packages or messages that the current runtime accepts.
- Effective message-size limits and the direction difference are documented in
  `docs/04-protocol.md` §4.9.
- The beta.9 tag/APK relationship is recorded in
  `docs/25-release-traceability.md`.

## 3. What is proposed, not adopted

- `docs/22-message-transfer-design.md`: a 0.2 bulk-transfer design. The
  recommendation is a protocol v1 capability extension (`transfer.chunked-v1`)
  rather than an immediate protocol v2.
- `docs/23-identity-trust-update-0.2.md`: 0.2 normative candidates for
  identity, trust, storage, update, rollback and migration. The 0.1 errata does
  not add these MUST requirements.

## 4. Impact on SWingRDP

- `runtime-core` source is unchanged.
- Existing `.w2in` inputs remain accepted. The current PackageReader accepted
  the W2IN dist packages and the W2In-Pads v1.0.0 VN/FX packages in this
  verification.
- The logical storage-isolation proposal is implementation-neutral: a runtime
  that does not use Android WebView can comply with an equivalent partition.
- If SWingRDP later embeds the W2IN runtime, it should call the public runtime
  interfaces and keep RDP credentials out of packages.

## 5. Requested action

- Review `docs/22` and `docs/23` if SWingRDP plans to embed or extend W2IN.
- No code change is requested now.
- Report any conflict with SWingRDP's own transport or display layers.

## 6. References

- `spec/README.md` (normative index)
- `docs/04-protocol.md` §4.9
- `docs/21-package-updates.md`
- `docs/25-release-traceability.md`
