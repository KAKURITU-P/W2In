# W2IN Web Execution Environment (minimum contract)

Status: **1.0 RC1 candidate. Normative minimum; not yet adopted.**
The detailed feature tiers remain post-1.0. See `spec/CONVENTIONS.md`.

W2IN does not require a particular OS, browser engine or WebView. It requires an
HTML execution environment that provides the following contract. A runtime on
another platform may use a browser, a WebView, an embedded engine or another
HTML renderer.

## 1. Runtime profile (minimum)

An HTML execution environment for `.w2in` packages MUST provide:

- HTML parsing and DOM.
- CSS, including Flexbox and Grid.
- ECMAScript 2017 (ES2015 plus `async`/`await`).
- `Promise`, `JSON`, `Map`, `Set`, `Symbol`, `Array.from`, template literals.
- `setTimeout`, `clearTimeout`, `setInterval`, `clearInterval`.
- Pointer Events (`pointerdown`, `pointermove`, `pointerup`,
  `pointercancel`) and keyboard events.
- Focus, text input, IME composition events and HTML `<dialog>`.
- UTF-8 text.
- Relative loading of package resources from the package origin.
- The W2IN message channel (`W2INNative.post` or an equivalent bridge).

Recommended (not required for 1.0):

- ECMAScript 2020 and later features; a package must feature-detect them.
- `requestAnimationFrame`; a runtime without it provides a timer fallback.
- Canvas 2D.
- Touch Events.
- `requestIdleCallback`.
- CSS `env(safe-area-inset-*)`.

May be unavailable (a package MUST degrade):

- IndexedDB.
- WebAssembly.
- Web Audio.
- Web Workers / Shared Workers / Service Workers.
- WebRTC.
- Clipboard read.
- Geolocation, camera, microphone.

## 2. Prohibited in the 0.1 runtime profile

A W2IN runtime MUST NOT expose to a package:

- external network access (internet, LAN, localhost),
- cross-package storage,
- native/Android APIs or intents,
- arbitrary filesystem access,
- clipboard read,
- camera, microphone or location,
- raw RDP credentials or session secrets.

A runtime MAY provide an abstract host service (document picker, haptic,
clipboard write, share) as defined by the permission model.

## 3. Viewport and insets

- The runtime reports `widthCss`, `heightCss`, `devicePixelRatio`, `densityDpi`,
  `orientation`, `displayId` and `insetsCss`.
- The package lays out in CSS pixels.
- The package SHOULD use `insetsCss` for safe areas instead of assuming status
  or navigation bar sizes.
- Rotation, IME and split-screen changes produce `viewport.changed`.
- The trusted runtime management UI is not part of the package viewport.

## 4. Message channel

- One JSON object per message, UTF-8.
- The limits in `spec/02-protocol.md` §4.9 apply.
- The W2IN API boundary provides exactly one synchronous ack per client
  message (`spec/02-protocol.md` §4.13).
- Events are delivered asynchronously and separately from the ack.
- The underlying channel may be a JavaScript bridge, `postMessage` or another
  mechanism. If it is asynchronous, the runtime or a runtime-provided adapter
  MUST preserve the ack and `requestId` correlation at the W2IN API boundary.
- A raw asynchronous channel without an ack adapter is not a v1 W2IN message
  channel.
- The package MUST NOT assume a particular underlying transport.

## 5. Authoring and packaging tools (minimum contract)

A tool that creates or inspects `.w2in` packages does not need a W2IN runtime.
EasyW2IN is one possible tool; no EasyW2IN-specific feature is required. The
minimum tooling contract is:

- Read and write UTF-8 JSON.
- Read and write ZIP archives (stored or deflated entries).
- Compute SHA-256.
- Validate against the JSON Schemas.
- Optionally generate an Ed25519 key pair and sign the manifest bytes.
- Produce deterministic output (SHOULD): stable key order, sorted ZIP entries,
  fixed timestamps.
- Never require the official runtime, the official SDK, a store, an account or
  W2IN Family membership.

A tool MAY be implemented in any language and on any OS. The specification
does not require a particular authoring environment. EasyW2IN-specific features
are not part of the specification.

## 6. Text and Unicode

- `text` messages carry printable BMP code points, at most 64.
- Surrogates, non-BMP and control characters are rejected by the runtime.
- The package SHOULD handle rejection gracefully.
- File and preset formats are UTF-8 unless their own format says otherwise.

## 7. Accessibility (informative)

- A package SHOULD provide readable contrast, focus order and labels.
- An accessibility audit is not a 1.0 requirement, but a runtime or package
  should not claim full accessibility without one.

## 8. Conformance

This contract is part of the runtime profile in `spec/05-conformance.md`.
A manual probe and checklist are in `conformance/web-environment/`.
Testing it does not certify security. A runtime may add features as long as a
package that uses only the minimum still works.
