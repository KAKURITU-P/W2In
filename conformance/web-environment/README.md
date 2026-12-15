# Web Execution Environment Conformance (manual)

Status: **Not run in this environment.** This checklist tests the minimum
contract in `spec/07-web-environment.md`. It is not a security test.

## How to run

1. Open `feature-probe.html` in the target HTML environment:
   - a runtime's package page, or
   - a browser used for authoring/tool preview.
2. Read the result table. Every item marked **required** must pass for a
   runtime that claims the 1.0 minimum profile.
3. Record the environment (runtime, engine, OS, device, date).
4. Optional items may fail; a package must degrade.

## Required items

| Item | Check |
| --- | --- |
| HTML/DOM | `document.createElement`, `querySelector` |
| CSS Flexbox | `CSS.supports('display', 'flex')` |
| CSS Grid | `CSS.supports('display', 'grid')` |
| ES2017 | `async` function and `await` parse |
| Promise / JSON / Map / Set / Symbol / Array.from | constructors exist |
| Timers | `setTimeout`, `clearTimeout`, `setInterval`, `clearInterval` |
| Pointer Events | `window.PointerEvent` |
| Keyboard Events | `KeyboardEvent` |
| Composition Events (IME) | `CompositionEvent` |
| HTML dialog | `HTMLDialogElement` / `showModal` |
| UTF-8 text | the probe renders Japanese text |
| Message channel | `W2INNative.post` exists in a runtime package |
| Viewport | `session.ready` / `viewport.changed` fields present in a runtime |

## Optional items

- `requestAnimationFrame`
- Canvas 2D
- Touch Events
- `requestIdleCallback`
- ES2020+ syntax (optional chaining, nullish coalescing)

## Must be absent in a 0.1 runtime profile

- external network access,
- cross-package storage,
- native/Android APIs,
- arbitrary filesystem access,
- clipboard read,
- camera/microphone/location.

Test these with the runtime's own security checks, not with this page alone.
See `docs/14-security-review.md` and `spec/07` §2.

## Result template

| Environment | Engine | Required pass | Optional pass | Notes |
| --- | --- | --- | --- | --- |
| W2IN Box beta.9 on Android | Android WebView | not run here | not run here | Device test needed |
