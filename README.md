# W2In

[日本語](README.ja.md) | [Portal](https://kakuritu-p.github.io/W2IN-Family/)

W2In is the open specification and reference implementation for the W2IN Input system. It lets developers and tool makers build, distribute, and reuse Input panels through a common package format, session protocol, and trust/permission model.

- **Good for**: Developers creating Input packages, hosts/runtimes, or tools that need a shared Input interface.
- **What you get**: W2IN 1.0 spec docs, W2IN Box reference app, sample packages, and tools for manifest/sign/verify/build workflows.

## Get started

- **Download (W2IN Box)**: [Latest release](https://github.com/KAKURITU-P/W2In/releases/latest)
- **Direct download**: [W2IN-Box.apk](https://github.com/KAKURITU-P/W2In/releases/latest/download/W2IN-Box.apk)
- **Checksums**: [SHA256SUMS.txt](https://github.com/KAKURITU-P/W2In/releases/latest/download/SHA256SUMS.txt)
- **Specification (stable line)**: W2IN 1.0 (`spec-v1.0`, commit `e1abd50`)
- **Requirements (Box / local build)**: Android Studio / Android SDK for the Box app, Python 3 for tools
- **License**: Apache License 2.0

## Overview

W2IN is a WebView-based Input platform where Inputs are distributed as `.w2in` packages. This repository contains the normative docs/specification, W2IN Box (Android reference app), tools, and sample Input packages.

## W2IN Box (reference app)

W2IN Box is the Android reference app for installing, managing and running `.w2in` Inputs. It is a reference implementation of the W2IN runtime host, not the W2IN specification itself.

| Input selection | A VN Input running |
| --- | --- |
| <img src="docs/images/w2in-box/input-selection.webp" alt="W2IN Box Input selection" width="220"> | <img src="docs/images/w2in-box/vn-running.webp" alt="A VN Input running in W2IN Box" width="220"> |

## Version matrix (distinguish these)

| Item | Value / meaning |
| --- | --- |
| W2IN specification | **1.0** (stable line). Reference tag/commit: `spec-v1.0` / `e1abd50` |
| Package format | **specVersion 0.1** (`w2in/v0.1` manifest/ZIP layout) |
| Session protocol | **protocolVersion 1** (WebSocket session/control/data channel) |
| W2IN Box (reference app) | Product releases are published on GitHub Releases (use the latest release links above). Spec/package/protocol versions are managed separately from the app version. |

Do not treat the spec version, package specVersion, session protocolVersion, and Box app version as the same number.

## Key features

- **Package format**: `.w2in` ZIP package with `w2in/manifest.json`, assets, optional LICENSE/NOTICE/THIRD_PARTY_NOTICES, and signatures.
- **Session protocol**: WebSocket-based session with explicit control/data channel separation and `protocolVersion` negotiation.
- **Trust and permissions**: Package identity/signature/trust state and capability-based permission model (normative requirements in spec docs).
- **W2IN Box**: Android reference app for installing/running Inputs and acting as the runtime host.
- **Samples and tools**: Sample packages and Python tools for manifest/sign/verify/build workflows.

## Compatibility

| Item | Details |
| --- | --- |
| Spec baseline | W2IN 1.0 (`docs/03-spec.md`), `spec-v1.0` / `e1abd50` |
| Package specVersion | 0.1 |
| protocolVersion | 1 |
| Reference implementation | W2IN Box (Android), `apps/android/w2inbox` |

## Usage

- Read the spec index: [docs/03-spec.md](docs/03-spec.md)
- Build/check sample packages: `python tools/manifest.py --help`, `python tools/sign.py --help`, `python tools/verify.py --help`, `python tools/build.py --help`
- Build W2IN Box (debug): `cd apps/android/w2inbox` then `./gradlew :app:assembleDebug` (Windows: `gradlew.bat :app:assembleDebug`)

For release/signing/verification procedures, see [docs/13-release-signing.md](docs/13-release-signing.md) and [docs/11-verification.md](docs/11-verification.md).

## Security and limitations

- **Reference implementation status**: W2IN Box is a reference implementation; evaluate trust/signature/permission behavior before production use.
- **Signature/trust**: Package verification and trust decisions are security-sensitive. Use official signing procedures and do not commit private keys.
- **Compatibility boundaries**: Package `specVersion` and session `protocolVersion` are compatibility gates; do not assume forward/backward compatibility beyond what the spec states.
- **Known limitations**: See [docs/10-limitations.md](docs/10-limitations.md).

### Package management and trust

- **Declared vs verified**: Developer-declared metadata is shown as self-reported, separately from package identity, signature verification and trust state determined by the runtime.
- **Signature verification**: A valid signature shows the package was signed with the corresponding key. It does not prove the developer's real-world identity and does not guarantee that an Input is safe.
- **Approved key continuity**: Updates are expected to remain continuous with the signing key you approved. Review any key change before approving.
- **Permissions**: Requested capabilities are listed for review. Grant only what you understand and trust.

| Package details | Reinstall confirmation |
| --- | --- |
| <img src="docs/images/w2in-box/package-details.webp" alt="Package details with declared and verified information" width="220"> | <img src="docs/images/w2in-box/reinstall-confirmation.webp" alt="Reinstall confirmation with signature and permission information" width="220"> |

## Related projects

- [W2IN Family portal](https://kakuritu-p.github.io/W2IN-Family/)
- [W2In-Pads](https://github.com/KAKURITU-P/W2In-Pads)
- [SWingRDP](https://github.com/KAKURITU-P/SWingRDP)
- [EasyW2IN](https://github.com/KAKURITU-P/EasyW2IN)

## Documentation and development

- [docs/03-spec.md](docs/03-spec.md) (specification)
- [docs/04-protocol.md](docs/04-protocol.md) (session protocol)
- [docs/05-package-format.md](docs/05-package-format.md) (package format)
- [docs/06-auth-permissions.md](docs/06-auth-permissions.md) (trust/permissions)
- [GitHub Releases](https://github.com/KAKURITU-P/W2In/releases)

## License and notices

Apache License 2.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE).
