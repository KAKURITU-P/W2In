# Change Notice to Runtime and Input Developers (2026-12-15)

To: all W2IN runtime and Input developers, including independent implementations
From: W2IN specification maintenance
Subject: W2IN 1.0 RC1 public review

## 1. Summary

W2IN 1.0 RC1 is a **stabilization** revision of existing semantics, not a
feature release. Package format `specVersion` 0.1 and protocol 1 are unchanged.

No action is required to keep existing packages working. Review and
conformance testing are requested.

## 2. What changed

- Normative documents are indexed in `spec/README.md` and moved to
  `spec/01`–`04`; old `docs/03`–`06` paths are redirects.
- `spec/05-conformance.md`: profiles, honest claims, no certification.
- `spec/06-compatibility.md`: 1.x guarantees, deprecation, independent
  version axes.
- `spec/07-web-environment.md`: minimum execution environment for runtimes and
  authoring tools.
- `spec/02-protocol.md` §4.9: message-size contract:
  - 16 KiB whole-message limit for control messages,
  - payload limits are maxima, not simultaneous guarantees,
  - UTF-8 bytes, not characters,
  - readable-but-not-writable data is possible,
  - structured error precedence.
- `spec/02-protocol.md` §4.10–4.12: error/detail, capability and required-field
  contracts.
- `spec/04-identity-permissions.md` §6.12–6.16: trust identity, storage
  principal, update/rollback/migration, 0.1 acceptance.

## 3. What did not change

- `.w2in` package format.
- Protocol v1 message meanings.
- Permission identifiers.
- Payload limits (not lowered).
- Runtime production code.
- Existing tags, Releases or APKs.

## 4. Compatibility

- A 1.x runtime accepts 0.1 packages at the format/compatibility level.
- This does **not** bypass signature verification, permission checks, user
  approval or size limits.
- W2In-Pads v1.0.0 VN/FX were accepted by the current `PackageReader` with
  verified signatures.
- The repository's `dist` packages were accepted too.

## 5. Conformance

Run:

```powershell
python tools\run_conformance.py
.\gradlew.bat :runtime-core:test --tests "dev.w2in.core.ConformanceVectorsTest" --console=plain
```

See `conformance/README.md` for third-party execution. Report results per
profile. A pass is not a security certification.

## 6. Requested review

- Message-size contract (especially readable-but-not-writable data).
- 0.1 acceptance wording.
- Trust/storage/update requirements.
- Minimum web environment.
- Any requirement that is impossible for your runtime or Input.
- Any new requirement that would break an existing package.

## 7. Not in 1.0

Chunked transfer, lifecycle events, extension registry, metadata, new input
APIs and other 0.2 proposals are post-1.0 unless separately approved.

## 8. References

- `spec/README.md`
- `docs/28-1.0-compatibility-evaluation.md`
- `docs/29-wosp-legal-review-checklist.md`
- `docs/notices/` for the Wiki, portal, SWingRDP and W2In-Pads notices
