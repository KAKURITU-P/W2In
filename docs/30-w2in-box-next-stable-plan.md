# 30. W2IN Box Next Stable Candidate Work Plan

Status: **Proposal. Informative.**
This is a product work plan for W2IN Box, not a W2IN specification requirement.
No date is promised. W2IN Box Stable is separate from W2IN 1.0 RC2.

## 30.1 Goal

Move W2IN Box from the RC2 reference state to a stable candidate without
claiming unverified conformance.

The candidate is ready only when:

- no GAP remains in the claimed profile,
- every PARTIAL / UNVERIFIED item is either resolved or declared as a
  documented limitation,
- the APK is built from the recorded source commit,
- the release has a complete traceability record,
- the representative approves the product release.

## 30.2 Work packages

### WP-A: WebRuntime path hardening (GAP)

Problem: `WebRuntime` decodes a URL path and checks dot segments and
backslashes, but it does not reject NUL or `:`, reserved names are matched
case-sensitively, and canonicalization exceptions are not caught.

Plan:

1. Extract a pure path decision function into `runtime-core`, for example
   `WebOriginPolicy.resolveContentPath(root, urlPath, reserved...)`.
2. Rules:
   - decode exactly once,
   - reject absolute paths, empty segments, `.`, `..`, `\`, NUL and `:`,
   - match reserved names case-insensitively,
   - canonicalize and require the result to stay under the content root,
   - return a not-found decision instead of throwing.
3. `WebRuntime` uses the function; rejected paths get 404 and a log entry.
4. Tests:
   - `%00`, `%3a`, `%2e%2e`, `%252e%252e`, `..\`, `/abs`, `META-INF`,
     `meta-inf`, long paths, malformed percent escapes,
   - a valid entry and a valid nested asset.

Acceptance: JVM tests pass; no request can read outside the package root or
read runtime metadata.

Effort: small.

### WP-B: Web execution environment conformance

Plan:

1. Run `conformance/web-environment/feature-probe.html` on W2IN Box
   (Android WebView) on A142 and G8341.
2. Record the WebView/Chrome version and Android version.
3. Required items must all pass; optional items are recorded.
4. Additional manual checks:
   - pointer, keyboard, IME composition,
   - HTML dialog,
   - viewport/inset changes on rotation,
   - external network, WebSocket and loopback fetch blocked,
   - clipboard read, camera, microphone, location unavailable.
5. Write the result table into the release record.

Acceptance: a complete table; any required failure is a GAP.

Effort: small to medium (device time).

### WP-C: Outbound control-message bounds in the APK

The RC2 source caps the client capability echo, limits string request IDs to
256 characters, and bounds display/transport/document metadata. The published
beta.9 APK does not contain these fixes.

Plan:

1. Build the next APK from the RC2 source.
2. Run `outboundControlMessagesStayWithin16KiB` in CI.
3. On a device, import a test package that sends a maximal hello capability
   list and a 256-character request ID.
4. Record the largest control message and the JavaScript wrapper size.

Acceptance: every control message is at most 16 KiB of UTF-8 JSON; no request
ID is silently changed.

Effort: small.

### WP-D: Device verification backlog

From `docs/21` §21.9 and `spec/08`:

- VN/FX update with real presets.
- Restart after a real update.
- WebView storage across a trust change.
- Signed-data migration with a real Input.
- Icon screenshots (PNG/JPEG, boundary sizes, invalid, missing).
- Permission revocation while the document picker is open.
- Activity recreation with a pending document request.
- WebView origin storage deletion.
- Consent UI screenshots in Japanese, English and small screens.

Acceptance: each item is PASS or declared as a limitation in the release notes.

Effort: medium to large.

### WP-E: Release integrity

Plan:

1. Build from the tagged source commit.
2. Record APK SHA-256, signing certificate, `versionCode`, `versionName`.
3. Attach `SHA256SUMS.txt`.
4. Update `docs/25-release-traceability.md`.
5. Do not replace a published APK in place. Publish a new version.

Acceptance: a user can reproduce or verify the artifact from the record.

Effort: small.

### WP-F: Accessibility and performance (optional for stable)

These are UNVERIFIED, not GAPs. Decide whether to:

- audit before Stable, or
- declare them unverified in the Stable notes.

Recommendation: declare them unverified unless the representative requires an
audit. They do not block the W2IN specification.

## 30.3 Order and dependencies

1. WP-A and WP-C (source, JVM-testable).
2. WP-B (device/browser).
3. WP-D (device).
4. WP-E (release).
5. WP-F (optional).

WP-A and WP-C can run in parallel with WP-B preparation. WP-D needs a built APK.

## 30.4 What this plan does not do

- It does not change the W2IN 1.0 specification.
- It does not promise a release date.
- It does not make W2IN Box conformance a condition for adopting W2IN 1.0.
- It does not authorize a Stable release; the representative approves that.

## 30.5 Acceptance summary

| Item | Required for Stable | Current |
| --- | --- | --- |
| Product RC | — | **v1.0.0 candidate prepared (versionCode 13); not published** |
| Representative basic device check | — | v1.0.0-rc.1 reported good; detailed checklist pending |
| Path hardening GAP | Yes | Fixed in v1.0.0-rc.1 source; device not run |
| Outbound bounds in APK | Yes | In v1.0.0-rc.1 |
| Web environment probe | Yes | Probe prepared; not run |
| Update device flows | Yes or declared | Unverified |
| Icon screenshots | Yes or declared | Unverified |
| WebView storage deletion | Yes or declared | Unverified |
| RDP final injection | Host-dependent | Representative confirmed working (2026-12-15); details not recorded |
| Reproducible build record | Yes | Partial; the RC build is not confirmed reproducible |
| Accessibility / performance | Declared | Unverified |

## 30.6 Product version proposal

The W2IN Box product version is independent of the W2IN specification.

| Item | Proposal |
| --- | --- |
| Next product candidate | **W2IN Box v1.0.0-rc.1** |
| `versionCode` | 12 (beta.9 is 11) |
| Base | W2IN 1.0 RC2 source + the WP-A/WP-C fixes |
| Stable target | W2IN Box v1.0.0 |
| Spec it references | W2IN 1.0 (final), package format 0.1, protocol 1 |

This is a proposal. `app/build.gradle.kts` is not changed until the
representative approves the product version. The product tag and Release are
separate from `spec-v1.0-rc1` / `spec-v1.0-rc2`.

## 30.7 Environment limitation

This development environment has no Android SDK configured, so `:app` cannot
be built or tested here. The shared `runtime-core` changes are tested on the
JVM. APK build, install and device verification must run in an environment with
the Android SDK and a device.
