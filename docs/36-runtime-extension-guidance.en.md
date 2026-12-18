# 36. Runtime Extension Design Guidance

Status: **Non-normative supplementary document (informative). Not a W2IN 1.0 requirement.**
Date: 2026-12-18
Class: Informative / design guidance

- W2IN baseline: W2IN 1.0 (`spec-v1.0`, `e1abd50`), also checked against main `4d9b467`.
- Precedent: SWingRDP v1.3.0 (published 2026-12-18).
- Third-party Input: Split GODAN 0.1.9 (checked commit `97cdb53`).
- Japanese: [36-runtime-extension-guidance.md](36-runtime-extension-guidance.md)

## 36.1 Purpose and status

When a Runtime provides its own API while keeping the shared W2IN
specification, declaration placement, permission handling and API exposure can
diverge unnecessarily. This document collects recommended practices.

Background:

- AoneSenbongi, developer of Split GODAN, proposed controlling local Display
  zoom/pan from the Input (SWingRDP Discussion #3).
- SWingRDP Discussion #2 organized a runtime-extension approach that does not
  change the W2IN specification.
- SWingRDP implemented `content/extensions/SWingAPI.json` and
  `window.SWingAPI`.
- Split GODAN 0.1.9 integrated it, and the representative confirmed zoom
  operation on an Android device in an RDP connection (device and input type
  details were not recorded).

This guidance does **not** retroactively recognize any existing extension as a
W2IN standard API. It does not require a Runtime to implement extensions or an
Input to support them. Following it is not a W2IN conformance condition.

Existing W2IN 1.0 MUST/SHOULD/MAY requirements remain in force. This document
does not override the specification or relax a safety requirement.

## 36.2 Terms

| Term | Meaning |
| --- | --- |
| Runtime extension | Optional feature outside the W2IN standard protocol, provided by one Runtime |
| Extension declaration | An ordinary package content file describing the Runtime name, contract version and requested permissions |
| Extension permission | A Runtime-defined permission. Not a W2IN standard permission |
| Extension session | The lifetime of an extension permission and API calls. Subordinate to the standard session |
| Capability | An advertisement that a feature exists. Not a permission grant |
| Standard permission | A W2IN permission in `manifest.json` `permissions` |
| Trust identity | Signer key fingerprint, or unsigned install ID |

## 36.3 Principles

1. The Runtime defines and manages its extension. Do not add extension
   permissions or messages to the W2IN specification.
2. The declaration is ordinary package content. Do not add extension
   permissions to the standard `manifest.json`.
3. Expose the API through a restricted, Runtime-owned bridge. Do not let the
   Input define arbitrary native functions.
4. Deny by default. Grant only when declaration, Runtime capability, user
   approval, a valid session and API-specific conditions all hold.
5. An extension must not bypass standard permissions or approval.
6. An Input should keep working with standard features on a Runtime that does
   not support the extension.
7. A central registry, central approval or universal naming is not required.
8. Do not force one Runtime's API on another Runtime.

## 36.4 Declaration placement

Recommended:

```text
content/
  index.html
  style.css
  app.js
  extensions/
    SWingAPI.json
    ExampleRuntimeAPI.json
```

- Each Runtime defines and publishes its file name, schema and contract.
- W2IN does not define one common extension-permission schema for all
  Runtimes.
- Several Runtime declarations may coexist in one `.w2in`.
- Read the declaration from the verified installed package, never from JSON
  supplied by JavaScript as the basis for a permission.
- Do not place declarations under `__w2in/`, `.w2in/` or `META-INF/`.
- Declarations are ordinary content files and are covered by integrity and
  signature verification.

`content/extensions/` is a recommendation, not a placement required by W2IN
1.0. A Runtime may define another safe relative path, but should avoid reserved
areas and keep the declaration covered as ordinary content.

Illustrative examples (formats differ by Runtime):

```json
{
  "apiVersion": "1.0",
  "permissions": {
    "optional": [
      {
        "id": "swingrdp.display.zoom",
        "reason": "Zoom and pan the RDP image from the trackpad"
      }
    ]
  }
}
```

```json
{
  "contract": "example.runtime.display/2",
  "requests": [
    { "name": "display.scale", "required": false }
  ]
}
```

## 36.5 Behaviour on a non-supporting Runtime

- Process only declarations you recognize.
- Do not grant an extension permission merely because a declaration exists.
- If standard package validation succeeds, it is preferable not to reject the
  whole package solely because of an unsupported declaration.
- Do not exempt any file from normal path, size, integrity or signature
  checks.
- Keep rejecting unknown **standard** permissions and message types.
- Do not confuse a Runtime extension with the W2IN standard protocol.

For example, SWingRDP ignores declarations for other Runtimes and does not
change the W2IN standard validation result.

## 36.6 Extension permissions and user approval

Recommended effective permission:

```text
effective extension permission
  = declaration
  ∩ Runtime capability
  ∩ user approval
  ∩ current valid standard/extension session
  ∩ API-specific execution conditions
```

Recommendations:

- Least privilege: request only what is needed.
- Default deny: a declaration alone grants nothing.
- Approval is in a Runtime-owned UI and can be revoked.
- On update, compare permissions; require re-approval for a changed
  declaration, added permission or changed trust identity.
- Bind approval to package ID, trust identity, package SHA-256, declaration
  SHA-256, contract version, permission-semantics revision and the approved
  permission set.
- Do not auto-approve just because a package is signed.
- Standard operations still need their standard permissions.
- The approval screen should show the extension provider, permission meaning,
  impact and unsupported behaviour.

The SWingRDP approval store and contract management are examples, not a
requirement for every Runtime. Each Runtime may choose its own mechanism with
equivalent guarantees.

## 36.7 API exposure and namespaces

- Use an identifiable namespace per Runtime.
- Examples: `window.SWingAPI`, `swingrdp.display.zoom`.
- These are examples; other Runtimes are not required to copy them.
- Publish, where possible:
  - declaration file name and path,
  - declaration format and optional JSON Schema,
  - contract version,
  - API names, arguments and return values,
  - permission names and meaning,
  - how the user approves,
  - behaviour when unsupported or denied,
  - session lifetime,
  - update compatibility and deprecation policy.
- A capability advertisement says only that a feature exists. It does not say
  that the user approved it. Query approval separately.

## 36.8 Detection and fallback

Do not assume an extension API exists.

Recommended checks:

1. API object exists.
2. Contract version.
3. Current approval state.
4. Session is valid.
5. Arguments are in range.

If unavailable:

- Fall back to standard features.
- If there is no fallback, disable that feature only; do not stop the whole
  Input.

Split GODAN's checked implementation:

- Checks `window.SWingAPI?.isAvailable`.
- Calls `describe()`.
- Uses the API only when `permissions.approved` contains
  `swingrdp.display.zoom`.
- On error, logs `error.code` and keeps the standard pointer UI.

Do not require every Input to be fully compatible with every Runtime.

## 36.9 Multiple Runtimes

- Different Runtimes may provide similar features under different APIs.
- An Input may ship declarations for several Runtimes and choose at runtime.
- Approval in one Runtime is not approval in another.
- Runtime developers may voluntarily share a contract.
- W2IN does not create a central registry, approval body or naming authority
  for all extension APIs.
- Do not assume compatibility from a similar name or similar feature.

## 36.10 Security and lifecycle

| Concern | Recommendation |
| --- | --- |
| Declaration validation | Strict size, UTF-8, duplicate key, unknown field, duplicate permission, unknown permission and contract-version checks |
| Package integrity | Verify every content file, including declarations |
| Trust binding | Bind approval to the signer fingerprint or unsigned install ID |
| Revocation | Effective from the next API call |
| Input switch | Invalidate the old session's effective permissions and pending requests. Do not require deleting persistent approvals |
| Pause / resume | Re-check session and permission on resume |
| Target change | Drop pending requests |
| Arguments | Validate type, range and finiteness |
| Rate | Rate limit and cap pending requests |
| Bridge | Check package origin and session generation |
| Unsupported / unapproved | Reject safely with a structured error |

The Runtime decides the exact mechanism, limits and approval-store format.
Do not turn SWingRDP-specific numbers into requirements for every Runtime.

An Input switch invalidates the old session's effective permissions and
pending requests. It does not require deleting the user's persistent approvals
on every switch. On permission revocation or target change, check the validity
immediately before executing a request that was accepted but not yet executed.

### 36.10.1 Integrity and signature are different

Integrity metadata and signatures are optional in a standard W2IN package
(`spec/03` §5.5, §5.6). When present, verify them; do not skip verification.

A Runtime requiring complete integrity as an additional condition for its own
extension permission does not change the standard package acceptance
requirements. Standard package acceptance and extension activation are
different decisions.

## 36.11 Precedent: SWingRDP and Split GODAN

| Item | Finding | Class |
| --- | --- | --- |
| W2IN standard extension permission | Does not exist | W2IN standard |
| SWingRDP extension API | `content/extensions/SWingAPI.json`, `window.SWingAPI`, `swingrdp.display.zoom` | SWingRDP-specific |
| Split GODAN declaration | Ships `content/extensions/SWingAPI.json` | Third-party Input |
| Split GODAN use | Checks `describe()` and `permissions.approved`; keeps standard UI otherwise | Third-party Input |
| Representative zoom operation | Reported confirmed on an Android device in an RDP connection | Device confirmation (details not recorded) |
| SWingRDP JVM tests | Declaration, approval, session, rate-limit and related tests exist | Automated tests |
| SWingRDP v1.3.0 | Published as a Stable Release on 2026-12-18 | Published |
| All-device / all-operation verification | Not done | Unverified |

The representative's device confirmation shows that a zoom operation worked. It
does not individually verify the extension API call path itself
(authorization, error handling, fallback, rate limiting and so on). SWingRDP's
JVM tests cover part of the Runtime path, not the whole call path of a
third-party Input.

Acknowledgement: thanks to **AoneSenbongi** for developing Split GODAN and
proposing the Input-side extension API for local display control. Discussion #3
is the proposal; Discussion #2 is the Runtime-side design summary.

Publishing this guidance does not make the SWingRDP-specific API a W2IN
standard API or a certified API.

## 36.12 EasyW2IN and authoring tools

A general Input authoring tool such as EasyW2IN may continue to support the
standard API only.

- Runtime extension support is not required.
- Generating extension declarations is not required.
- An extension plugin system is not required.
- An Input that uses only the standard API remains a valid choice for
  interoperability across Runtimes.
- A tool that generates extensions should follow each Runtime's published
  declaration schema and approval process rather than inventing one.

## 36.13 Consistency with W2IN 1.0

| W2IN 1.0 rule | Source | Treatment here |
| --- | --- | --- |
| Manifest permissions are known W2IN permissions; unknown ones are rejected | `spec/03` §5.4, `spec/04` §6.2 | Extension permissions live in the declaration, not the manifest |
| Unknown standard message types are rejected | `spec/02` §4.1 | Extension APIs use a Runtime bridge, not standard messages |
| Integrity lists every content file | `spec/03` §5.5 | Declarations are covered |
| `__w2in/` and related paths are reserved | `spec/03` §5.1 | Declarations go in ordinary content paths |
| Capability is not a permission grant | `spec/02` §4.11 | Approval is checked separately |
| Effective permission is declaration ∩ approval ∩ implementation | `spec/04` §6.3 | Extension adds a layer; it does not bypass standard permissions |
| Trust identity is signer key or unsigned install ID | `spec/04` §6.12 | Approval is bound to it |
| Specification, package, protocol and product versions are independent | `spec/06` | Extension contract version is independent too |
| Runtime exposes only allowed input and storage | `spec/01` §3.3(4) | Extension APIs are limited to restricted abstract operations |
| No external network, arbitrary files, native APIs, etc. | `spec/07` §2 | Not allowed even with a declaration or approval |

No contradiction with W2IN 1.0 was found. If one is found, report it as an
issue instead of changing the specification without approval.

### 36.13.1 Extension capability boundary

An extension declaration or approval is a condition for using a Runtime-provided
feature. It does not create native authority.

Not allowed (already prohibited by `spec/01` §3.3 and `spec/07` §2):

- arbitrary file access,
- external network (internet, LAN, localhost),
- raw native / Android APIs or intents,
- process operations,
- RDP credentials or session secrets,
- bypassing package isolation,
- bypassing standard permissions or approval.

Distinguish:

- **Restricted abstract operation**: mediated by the Runtime, with range,
  permission and session checks. Examples: local display zoom/pan, haptic,
  clipboard write, document selection through host UI.
- **Generic native privilege exposure**: filesystem, sockets, processes,
  Android input injection, Binder to privileged services. Do not provide these
  as an extension.

If an extension needs prohibited access, redesign it or reject it. The Runtime
enforces the W2IN 1.0 prohibitions regardless of any declaration or approval.

## 36.14 Intentionally not unified

- Declaration schema and key names.
- Extension permission identifiers.
- API shape (sync/asynchronous, object names).
- Approval store format.
- Rate limits and caps.
- Priority when several Runtimes are supported.
- Whether to adopt a shared API contract.
- Approval UI appearance.
- Approval migration between Runtimes (not in this revision).
- A new common extension descriptor (not in this revision).

These are left to Runtime developers. No central registry is created (§36.9).

## 36.15 Open issues

1. Whether `content/extensions/` should be the long-term convention or each
   Runtime should be free to define another path.
2. Approval UI when several Runtime declarations exist.
3. Who performs systematic third-party Input conformance testing. An execution
   report is not a conformance result.
4. How much EasyW2IN should display or generate for extensions.
5. No Split GODAN 0.1.9 tag was found. The checked manifest says 0.1.9.
6. Device, input type and RDP target of the representative zoom confirmation
   were not recorded.

## 36.16 References

- W2IN 1.0: https://github.com/KAKURITU-P/W2In/tree/spec-v1.0
- W2IN normative index: https://github.com/KAKURITU-P/W2In/blob/main/spec/README.md
- SWingRDP Discussion #2: https://github.com/KAKURITU-P/SWingRDP/discussions/2
- SWingRDP Discussion #3: https://github.com/KAKURITU-P/SWingRDP/discussions/3
- SWingRDP extension API (English): https://github.com/KAKURITU-P/SWingRDP/blob/v1.3.0/docs/swing-extension-api.md
- SWingRDP extension API (Japanese): https://github.com/KAKURITU-P/SWingRDP/blob/v1.3.0/docs/swing-extension-api.ja.md
- SWingRDP schema: https://github.com/KAKURITU-P/SWingRDP/blob/v1.3.0/docs/schemas/SWingAPI.schema.json
- SWingRDP implementation: https://github.com/KAKURITU-P/SWingRDP/tree/v1.3.0/app/src/main/kotlin/dev/swingrdp/w2in/extensions
- Split GODAN: https://github.com/AoneSenbongi/SplitGODAN
  - Extension declaration: `godan-w2in/content/extensions/SWingAPI.json`
