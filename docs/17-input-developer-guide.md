# 17. W2IN Input developer guide

Status: Beta. This guide is for third-party Input developers. It describes the
public package and SDK surface; it does not require knowledge of the W2IN Box
internals.

## 17.1 What you build

An Input is a `.w2in` package containing:

- `manifest.json`
- an HTML entry point declared by `manifest.entry`
- optional CSS, JavaScript, images, fonts, and other assets
- optional `META-INF/publisher.json` + `publisher.sig` signature

The package runs inside a restricted WebView. It cannot access raw RDP,
Android input injection, the filesystem, arbitrary network sockets, other
packages' storage, or RDP credentials.

## 17.2 Minimal package

```text
my-input/
├── manifest.json
└── content/
    ├── index.html
    ├── app.js
    └── style.css
```

`content/` is a convention, not a requirement. Any safe relative path is
allowed. The entry must be an `.html` file inside the package.

## 17.3 Manifest

```json
{
  "specVersion": "0.1",
  "id": "com.example.myinput",
  "name": "My Input",
  "version": "0.1.0",
  "entry": "content/index.html",
  "description": "Short purpose description.",
  "publisher": { "id": "com.example", "name": "Example" },
  "developer": { "name": "Example", "contact": "dev@example.invalid" },
  "permissions": {
    "required": [
      { "id": "input.keyboard", "reason": "Keys for the main pad." }
    ],
    "optional": [
      { "id": "storage.private", "reason": "Save presets." }
    ]
  },
  "protocol": { "min": 1, "max": 1 },
  "integrity": { "algorithm": "sha256", "files": {} }
}
```

- `permissions` may be an array (legacy; all required) or an object with
  `required` / `optional`.
- Reasons are strongly recommended but not mandatory.
- `integrity` is optional in the source manifest and should normally be
  omitted there. The build tool computes every content hash and writes it.
  Never ZIP a development manifest directly: an empty `integrity.files`
  object is rejected. A signed package must have integrity.
- `publisher` and `developer` are self-asserted claims.
- `version` must be SemVer (`MAJOR.MINOR.PATCH[-PRERELEASE][+BUILD]`, no leading
  zeros). The Box uses it for update ordering; increment it for every package
  update. A package with an invalid version is rejected on import.

## 17.4 SDK

The runtime serves the official SDK at:

```html
<script src="/__w2in/sdk.js"></script>
```

The SDK is optional: the message protocol is the specification. A package may
use its own client as long as it follows the same rules.

The official SDK exposes `window.W2IN`:

```js
W2IN.key.down('CTRL');
W2IN.key.tap('A');
W2IN.key.chord(['CTRL'], 'S');
W2IN.text('Hello');
W2IN.pointer.move(12, -4);
W2IN.pointer.button('left', true);
W2IN.pointer.button('left', false);
W2IN.pointer.click('left');
W2IN.pointer.scroll(0, 120);
W2IN.releaseAll();
```

Storage:

```js
await W2IN.storage.set('preset.main', JSON.stringify(preset));
const value = await W2IN.storage.get('preset.main');
```

User-selected document:

```js
const result = await W2IN.document.open({ mimeTypes: ['application/json'] });
if (!result.cancelled) {
  const text = result.text;
}
await W2IN.document.save(text, {
  suggestedName: 'preset.json',
  mimeType: 'application/json'
});
```

Other host APIs:

```js
W2IN.haptic.play('tap');       // tick, tap, long-press, confirm, reject
W2IN.clipboard.write(text);    // write only
W2IN.share.text(text, 'Title');
```

Events:

```js
W2IN.on('ready', session => {});
W2IN.on('config', config => {});
W2IN.on('transport', event => {});
W2IN.on('viewport', viewport => {});
W2IN.on('permissions', event => {});
W2IN.on('released', event => {});
W2IN.on('document', result => {});
W2IN.on('error', error => {});
```

`TypeScript` definitions are in `sdk/w2in-sdk.d.ts`.

## 17.5 Permissions

Core permissions:

| Permission | Allows |
| --- | --- |
| `input.keyboard` | key down/up/tap |
| `input.pointer` | pointer move, buttons, clicks |
| `input.scroll` | wheel / scroll |
| `input.text` | printable BMP text |
| `storage.private` | package-private key/value storage |
| `display.info` | host display configuration |
| `storage.document` | user-selected document open/save |
| `feedback.haptic` | short haptic effects |
| `clipboard.write` | write-only clipboard |
| `system.share` | standard share UI |

Host extensions: `input.display-touch`, `session.disconnect`.

Effective permission is the intersection of:

1. what the manifest declares,
2. what the user approves,
3. what the runtime implements.

Input delivery also requires an active, foreground session. Requesting a
permission does not guarantee it is granted.

## 17.6 Errors

A synchronous ack has the form:

```json
{ "ok": true }
```

```json
{
  "ok": false,
  "error": {
    "code": "PERMISSION_DENIED",
    "permission": "input.keyboard",
    "message": "permission is not granted: input.keyboard"
  }
}
```

Common public codes:

- `PERMISSION_NOT_DECLARED`
- `PERMISSION_DENIED`
- `PERMISSION_REVOKED`
- `NOT_SUPPORTED`
- `NOT_CONNECTED`
- `NOT_ACTIVE`
- `INVALID_ARGUMENT`

`INVALID_ARGUMENT` carries a `detail` such as `invalid_scancode`,
`invalid_delta`, `input_limit`, or `text_unsupported`.
Protocol-level errors include `invalid_json`, `message_too_large`,
`rate_limited`, `handshake_required`, and `unknown_message_type`.

Handle errors gracefully. Do not crash on a denied optional permission.

## 17.7 Viewport and units

`session.viewport` and `viewport.changed` report:

- `widthCss`, `heightCss` in CSS px
- `devicePixelRatio`
- `densityDpi`
- `orientation`
- `displayId`
- `insetsCss {top,right,bottom,left}`

Android `dp` maps to CSS px in the WebView at the default text zoom.
`devicePixelRatio` is the Android density scale. Physical pixels =
CSS px × devicePixelRatio. Do not assume the same pixel size across devices.

The W2IN Box management UI is not part of the Input viewport while it is open;
the Input is paused underneath it.

### 17.7.1 Pointer movement units

`pointer.move` carries integer W2IN pointer units, positive right/down. One
unit is one unit of the relative mouse delta that an Input would hand to the
host, **before host cursor sensitivity**.

Responsibilities:

| Layer | Responsibility |
| --- | --- |
| Input package | Produce a relative delta from its own gesture logic. It may apply its own touchpad sensitivity, as the native pads do. |
| SDK | `pointer.move(dx, dy)` rounds to integers and posts them unchanged. |
| Runtime Core | Reject values outside ±2048; do not scale or reinterpret valid values. |
| Transport | Encode the value in the host protocol. Do not apply cursor sensitivity. |
| WingRDP Display | Apply the host's own `SENSITIVITY=2` (and any host cursor handling). |

Current v1 legacy chain:

```text
Input pointer.move
  -> Runtime Core: validate only
  -> LegacyTcpTransport: dx/dy unchanged
  -> WingRDP Display: SENSITIVITY x2
  -> RDP mouse delta
```

`LegacyTcpTransport` does **not** double the delta. A previous version of this
guide said it did; that was a documentation error. W2In-Pads corrected its
compensation factor to 1.0 in 0.2.1.

Do not add a transport-specific half-scaling rule to new Inputs. If a host has
a different sensitivity, that is the host's responsibility.

### 17.7.2 Extended keys

`key.down`, `key.up`, and `key.tap` accept an optional `extended` boolean.
The Runtime tracks the extended bit separately in its held-key ledger and the
legacy adapter sends it as `e:1`.

The SDK uses the standard E0 table when `extended` is omitted. Pass it
explicitly for keys outside that table:

```js
W2IN.key.down(0x53, true);   // Delete, E0
W2IN.key.up(0x53, true);
```

### 17.7.3 Back navigation

Android Back is owned by W2IN Box. In normal Input use it opens Box management.
A package must not be able to block that path.

W2IN does not make Android Back a normative package requirement. Packages
should provide in-page navigation and their own close controls for HTML
dialogs/settings. If a generic navigation notification is added later, it will
be optional and implementation-independent.

### 17.7.4 System UI, safe area, and IME

- CSS px is the layout unit. On Android WebView at default zoom it corresponds
  to dp; physical px = CSS px × `devicePixelRatio`.
- Use `insetsCss` for safe-area padding instead of assuming a status/navigation
  bar size.
- The Box management UI is trusted host UI, not part of the Input viewport.
- Rotation and inset changes emit `viewport.changed`.
- IME changes resize the available area; listen for `viewport.changed` and do
  not cache the first viewport forever.
- Do not hardcode the W2IN Box header height or LG WING dimensions.

## 17.8 Display configuration

With `display.info`, the runtime forwards host settings:

```js
W2IN.on('config', config => {
  // uiLanguage, keyboardLayout, theme, cursorSpeed, scrollSpeed,
  // naturalScroll, scrollInertia
});
```

These are host preferences. They are not RDP credentials or session secrets.

## 17.9 Storage and updates

- Signed package: storage is keyed by package id + signer public-key SHA-256.
- Unsigned package: storage is keyed by package id + persistent install id.
- A same-key update keeps the storage namespace.
- A different signer or a signed-to-unsigned switch gets a different
  namespace.
- Updating an unsigned Input requires choosing the existing install; otherwise
  it becomes a separate install.
- Old id-only Beta storage is migrated only after an explicit user decision.
- The user chooses whether to keep or remove settings when deleting an Input.

Do not store RDP credentials, tokens, or secrets in `storage.private`. They are
not available to the package anyway.

## 17.10 Build and sign

```powershell
# create a development key (private key is git-ignored)
.\gradlew.bat :tools:run --args="keygen tools/keys com.example.myinput"

# build, recompute integrity, and sign
.\gradlew.bat :tools:run --args="build packages/minimal dist/minimal.w2in --key tools/keys/dev.w2in.reference.private --key-id dev.w2in.reference"

# inspect
.\gradlew.bat :tools:run --args="inspect dist/minimal.w2in"
```

Never commit private keys. Distribute the public key or its fingerprint
separately if you want users to check it.

## 17.11 Debugging

- Enable **Developer mode** in W2IN Box settings to see runtime logs,
  protocol/capability information, package and signer fingerprints, transport
  state, viewport, and security events.
- Use `adb logcat -s W2IN:I` while testing.
- In a debug W2IN Box build, `adb shell am start ... --es eval_js "..."` can
  evaluate a script after the page loads. Release builds have no such hook.
- WebView remote debugging is enabled only in debug builds.
- Use your own package logging through `W2INNative.log` where available, or
  the `#log` area in the sample.

## 17.12 Testing checklist

- Approve, deny, and revoke each required/optional permission.
- Rotate the device and check `viewport.changed`.
- Disconnect Display and reconnect; check `transport` events.
- Hold several keys and leave the Input; verify they are released.
- Kill the app while holding input; verify Display has no stuck keys where
  possible.
- Import an old preset and export it again.
- Test a document open, cancel, save, and permission revocation.
- Check the network is blocked (fetch/WebSocket).
- Check the package does not read another package's storage.
- Test on a small/landscape viewport.

## 17.13 Security rules

- Do not expect raw Android APIs, Intents, sockets, or filesystem access.
- Do not try to escape the WebView or the package origin.
- Do not use another package's id to inherit its storage.
- Treat `publisher` and `developer` as claims, not authentication.
- Assume all package content is untrusted by the host.
- Keep presets small and validate imported JSON before applying it.
- Do not use timers to spam host APIs.

## 17.14 Repository independence

An Input project does not need the W2IN Android application source. It can use:

- `sdk/w2in-sdk.js` and `sdk/w2in-sdk.d.ts`
- `schemas/manifest.schema.json` and `schemas/protocol.schema.json`
- the `tools` package build/inspect commands
- `packages/minimal/` as a template
- `docs/03-spec.md` and `docs/04-protocol.md`

Official W2IN VN/FX development is maintained in
[W2In-Pads](https://github.com/KAKURITU-P/W2In-Pads). Official Inputs get no
runtime privilege; they use the same public specification as third-party
Inputs.

## 17.15 Conformance

A package may claim:

- “implements W2IN 0.1 protocol version 1, keyboard and pointer”
- “supports W2IN packages but not input.display-touch”

only for features it actually implements. See `docs/03-spec.md` and
`docs/04-protocol.md` for the normative rules.

## 17.16 Runtime-specific extensions

W2IN does not define Runtime-specific extension APIs. A Runtime may provide
its own namespaced API and declaration file inside the package. If you use one:

- feature-detect the API, contract version and approval state,
- keep the standard W2IN UI working when it is unavailable,
- never treat a declaration or capability as a permission grant,
- do not put extension permissions in the W2IN manifest.

See `docs/36-runtime-extension-guidance.md` (Japanese) or
`docs/36-runtime-extension-guidance.en.md` (English). This is non-normative
guidance, not a W2IN conformance requirement.
