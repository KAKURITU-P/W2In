# 14. Security review response (0.1.0-beta.4 development)

Status: findings reviewed against the source. Fixes are in this tree unless a
row says otherwise. This document separates demonstrated issues from
theoretical ones. No finding was exploited against a user device.

Class: **Verification record / security review**. See `spec/CONVENTIONS.md`.

## 14.1 Session switching and the JavaScript bridge

### Question

`bridgeHandler = { session?.handleWebMessage(message) }` reads a mutable
field. Can an old package's delayed message reach the new package's session?

### Analysis

- **Condition:** a bridge call is already queued on the WebView thread when
  `loadWithPermissions` switches packages, or an old session callback runs
  after the new session is assigned.
- **Impact if real:** the old page could act with the new session's approved
  permissions. This is a serious boundary issue.
- **Reproducibility:** a race, not observed on a device. The code path was
  real: the closure referenced the mutable `session`, and the shared
  `sessionListener` forwarded old events to the mutable `webRuntime`.

### Fix

- Each load gets a `RuntimeBinding(generation)`.
- The bridge closure captures that binding. It rejects calls when
  `closed`, when `generation != sessionGeneration`, or when a host dialog is
  open.
- The session listener is created per binding; `toWeb`, transport callbacks,
  log and security notices are dropped after `closed`.
- `WebRuntime.Bridge.post` and `log` reject calls after `destroyed`.
- `stopPage()` clears history and form data in addition to removing the
  interface and loading `about:blank`.
- Pending document requests are cleared on a new load.

### Residual risk

- WebView engine defects are outside this binding. The runtime cannot prove
  that a removed interface is unreachable in every WebView version.
- No automated race test exists; the fix is enforced by generation checks and
  code review.

## 14.2 Package ID and storage isolation

### Question

Can a package with the same self-asserted ID but a different signer read the
existing package's storage?

### Analysis

Before this change: yes. `PrefsPackageStorage` used only the package ID, and
the WebView origin used only the package ID. A same-ID package signed by a
different key, or an unsigned package, could see the same namespace.

### Fix

- `PackageIdentity` now carries the signer public-key SHA-256.
- `storage.private` namespace:
  `package id + signer fingerprint`, or
  `package id + unsigned install id`.
- WebView origin subject uses the same values.
- Same signer + same ID keeps the namespace across normal updates.
- Different signer or signed/unsigned switch gets a different namespace and
  a different origin.
- Every unsigned import gets a persistent install id. Updating an existing
  unsigned install requires the user to choose it; “install as new” creates a
  separate id.
- Legacy ID-only data is copied only after an explicit user dialog. The old
  data is kept, so a wrong decision is reversible.
- Deleting an Input offers “keep settings” or “remove settings”. When settings
  are removed, the runtime requests deletion of the package's WebView origin
  storage (`WebStorage.deleteOrigin`). Actual deletion by the WebView is not
  verified; the log records that deletion was requested.

### Residual risk

- Unsigned packages are isolated by install id, but the user can deliberately
  choose “update existing”, which shares that install's namespace. The
  approval screen still states that the package is unsigned.
- Legacy WebView `localStorage`/IndexedDB at the old origin is not migrated
  automatically. Durable presets should use `storage.private`, which has the
  migration dialog.
- Package deletion does not delete `storage.private`; a reinstall with the
  same ID and signer can recover it. A data-management UI is future work.

## 14.3 Host APIs and user action

### Question

Can timers or background JavaScript repeatedly overwrite the clipboard,
open the file picker, vibrate, or show the share UI?

### Analysis

Permission and foreground checks alone do not prove that a call came from a
user action. JavaScript self-report cannot be trusted.

### Fix

- The Activity records real touch and key events in
  `dispatchTouchEvent` / `dispatchKeyEvent`. Synthetic DOM events do not
  create native events.
- `clipboard.write`, `storage.document`, and `system.share` each **consume**
  one native gesture. The same gesture cannot authorize a second call.
- `feedback.haptic` requires the foreground session but not the one-shot
  gesture rule, so a delayed hold-complete effect still works.
- Haptic: 45 ms coalescing and at most 6 effects per second; haptics are
  cancelled on backgrounding.
- Clipboard: 250 ms coalescing.
- Document picker: one pending request, 750 ms cooldown.
- Share: one dialog at a time, 1 second cooldown.
- While the share confirmation is open, the bridge returns `NOT_ACTIVE` and
  held input is released.
- Normal input APIs (macros, long press, timers) keep their existing rules.

### Residual risk

- A package can make several calls inside the 2 second window. Rate limits
  bound the damage, but there is no per-call proof of intent.
- A package can call the clipboard while the user is interacting with the
  pad for another reason. That is still an authorized `clipboard.write`.
- Haptic and clipboard overload are coalesced rather than reported as a
  distinct error.

## 14.4 Asynchronous document operations

### Question

What happens if the package switches, loses permission, or stops while the
file picker is open? What if two sessions use the same requestId?

### Analysis

The result used to be delivered through the mutable `session`. A stale result
could reach a new session with a colliding requestId.

### Fix

- `PendingDocument` stores the binding generation and the owning session.
- Before reading or writing the URI, the runtime checks: current binding,
  same generation, same session, session not closed, and
  `storage.document` still effective.
- The check is repeated immediately before delivering the result.
- A stale request is discarded with `STALE_REQUEST`; the file is not read or
  written.
- A new load clears the host-side pending request.
- Activity recreation loses the pending request (safe timeout, no delivery).

### Residual risk

- The system file picker itself is trusted Android UI.
- The URI grant is held by the Activity; the package never receives the URI.

## 14.5 WebView sandbox re-evaluation

| Defense | Assessment | Change |
| --- | --- | --- |
| Origin isolation | Enforced by WebView origin; now signer-bound | `WebOriginPolicy` |
| CSP | Good, but worker/child fallbacks were missing | added `worker-src`, `child-src`, `manifest-src`, `prefetch-src` |
| JS bridge | Bound by generation and `destroyed` | runtime binding |
| External communication | WebView network loads + interception + CSP; device probe blocked fetch/WebSocket | verified on G8341 |
| iframe | `frame-src 'none'` | unchanged |
| Worker / Service Worker | CSP now blocks; shim also hides constructors | added |
| Reserved paths | Native path policy, not only JS | `WebOriginPolicy` |
| WebView reuse | Interface removed, page blanked, history/form data cleared | added |
| JS API hiding | Defense in depth, **not** a security boundary | documented |
| Renderer crash | Previously logged without recovery | new WebView recreated on Reload |

The restriction shim hides clipboard, geolocation, media devices, WebRTC,
Worker and SharedWorker. A malicious page may still find WebView-specific APIs
not listed here. Native WebView settings, CSP, navigation interception and the
permissioned bridge remain the enforcing layers.

### WebView lifecycle comparison

| Criterion | Reuse always | Recreate always | Current: recreate across subjects |
| --- | --- | --- | --- |
| Security boundary | Relies on generation + WebView cleanup | Strongest | Strong across different principals |
| Delayed messages | Generation check required | Cleared with process view | Generation check + fresh view |
| Async callbacks | Must be invalidated manually | Dropped with old page | Per-binding invalidation |
| JavaScript state | Old globals may survive until navigation | Fresh | Fresh across principals |
| Worker / service worker state | Needs CSP + engine cleanup | Fresh | Fresh across principals |
| Origin isolation | Origin-scoped | Origin-scoped | Origin-scoped |
| Memory | Lowest | Highest | Moderate |
| Switch time | Fastest | Slowest | Fast for same-subject updates |
| Renderer crash recovery | Must recreate | Recreated | Recreated |

Decision: keep reuse for the same storage/origin subject (normal package
update), recreate when the subject changes (different package, signer,
unsigned install id). This avoids paying the cost on every same-identity
reload while not trusting cross-principal cleanup.

## 14.6 Verified and unverified

Verified:

- JVM tests for permission intersection, host API refusal, document result
  binding, release order, malformed messages, archive limits, origin policy.
- G8341: network probe blocked external, loopback, reserved manifest,
  runtime metadata and WebSocket.
- G8341: VN and FX origins differ and `localStorage` does not cross them.
- G8341: native storage namespaces differ by signer fingerprint and by
  unsigned install id; origins differ too
  (`captures/g8341-storage-origin-isolation.log`).

Unverified:

- A device reproduction of the session-switch race.
- Revoking `storage.document` while the SAF picker is open.
- Every WebView version and vendor build.
- RDP final injection (separate from this review).
