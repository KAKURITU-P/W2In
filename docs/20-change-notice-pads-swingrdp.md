# 20. Change notice for W2In-Pads and SWingRDP

Date: 2026-12-14
Status: informational; no changes required in the recipient repositories.

## W2In-Pads

- Official W2IN VN/FX development and distribution are owned by W2In-Pads.
- W2In keeps historical VN/FX assets but does not modify them.
- The pointer unit is now clarified: `pointer.move` is in W2IN pointer units
  before host cursor sensitivity. Runtime Core and LegacyTcpTransport do not
  scale it. WingRDP Display applies its own `SENSITIVITY=2`.
- W2In-Pads 0.2.1's factor 1.0 matches the current Runtime.
- The Box import/consent UI is being improved; packages do not need to change.
- Future lifecycle, extension, metadata and chunked-transfer proposals are
  documented in `docs/19-specification-maturation.md`. They are not yet
  normative and require separate review.

## SWingRDP

- The W2IN direction treats W2IN as the standard Input layer; APK virtualization
  is no longer assumed to be the product line.
- Integrate through the public W2IN runtime interfaces, not W2IN Box internals.
- Keep the RDP credential-bearing host separate from untrusted `.w2in` content.
- Expose only the abstract `HostServices` surface; do not hand RDP credentials,
  raw sockets, filesystem paths, or Android input APIs to packages.
- The legacy TCP adapter remains for WingRDP compatibility. A new authenticated
  transport is a separate design and must not break existing WingRDP.
- Session target changes must use a new target generation and discard old
  pending input/results.
- No W2IN-specific Android Back requirement is imposed on the specification;
  Back-driven management is a W2IN Box product behaviour.

## Package update notice

- Runtime Core has SemVer comparison, update/trust classification, permission
  diffs and data-inheritance decisions (`PackageUpdate`,
  `docs/21-package-updates.md`).
- Package ID is logical identity; signer fingerprint or unsigned install ID is
  trust identity; package hash is content identity. The Box keeps a separate
  current-version reference per trust identity.
- Signer change, signature removal, unsigned-to-signed and downgrade are not
  normal updates. They require a new approval and do not inherit WebView origin
  or approvals. Saved-data migration is a separate approval and copies only
  W2IN private storage; WebView localStorage / IndexedDB must be exported and
  imported by the Input itself.
- Packages should keep `manifest.version` valid SemVer and use the same
  `installId`-independent storage API; normal same-identity updates keep their
  storage namespace.
- W2In-Pads and SWingRDP need no code change for the comparison logic. A
  runtime that embeds W2IN should call `PackageUpdate.assess` and keep its own
  current-version references rather than re-selecting the highest version on
  every list.

## Compatibility

No package IDs, signing keys, Application IDs, or published Releases are
changed by this notice.
