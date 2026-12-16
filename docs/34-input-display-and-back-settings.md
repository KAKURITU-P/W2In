# 34. Input Display and Back/Gesture Settings

Status: **Implementation record (W2IN Box, Android host side). Released in
W2IN Box v1.1.0 (2026-12-16).**
No W2IN specification, SDK, package format, protocol, manifest or permission
model change. No Input needs to be rebuilt or re-signed.

## 34.1 Settings

Stored in the Box preferences (`w2in_runtime`):

| Key | Values | Default | Meaning |
| --- | --- | --- | --- |
| `input_fullscreen` | boolean | `true` | Immersive full screen while an Input is shown |
| `back_mode` | `single` / `double` | `single` | Back presses needed to open the runtime menu |
| `gesture_protection` | boolean | `false` | Edge gesture exclusion while an Input is running |

The Box settings screen has an **Input display** section. Each row cycles its
value. Gesture protection is shown only on Android 10 (API 29) and later.

The three settings are independent.

## 34.2 Full-screen mode

- Input screen: immersive full screen by default. Status and navigation bars
  are hidden.
- Management, settings, Input administration and trusted dialogs: normal
  system bars.
- The user can turn full screen off.
- Transient system bars follow Android's standard swipe behavior.
- The viewport is updated from the actual WebView size and insets.

## 34.3 Back operation

- `single` (default, previous behavior): one Back opens the management menu.
- `double`: the first Back shows a short hint; a second Back within 800 ms
  opens the menu. A later Back starts a new pair.
- The decision is runtime-side. The Input cannot change or disable it.
- Back is not taken from the IME or native dialogs. If the IME is visible when
  Back reaches the Activity, the IME is hidden first.
- The double-Back sequence and the hint Toast are reset on screen transition,
  Input switch, IME visibility change, trusted dialog, focus loss and pause.

## 34.4 Gesture protection

- User opt-in, default off, Android 10+.
- Applies only while an Input is running, the Activity is resumed, no
  management screen or trusted dialog is in front, and the IME is hidden.
- Excludes narrow left and right edge bands (24 dp) and leaves the bottom
  48 dp free so the Home gesture is not blocked.
- The exclusion is explicitly cleared on pause, Input stop, Input switch and
  WebView regeneration. A delayed layout callback cannot re-register it while
  the armed flag is false.
- Updated on rotation, resize and WebView layout changes.
- Whether the system's 200 dp vertical limit applies is decided from the
  **actual navigation-bar visibility**, not from the full-screen setting alone.
  Per the Android `View.setSystemGestureExclusionRects` documentation, the
  limit does not apply while the navigation bar is stickily hidden.
- The escape route does not depend on the Input's JavaScript.

This does not claim to solve the Godan flick/Back conflict. It is an optional
mitigation. The conflict remains a known issue.

## 34.5 Host-owned escape route

When full-screen Input is running with edge gesture protection enabled, the Box
shows a small runtime-owned menu handle (`≡`, 36 dp) at the top-left. It is
hidden in normal full-screen use (gesture protection off), in management,
settings, trusted dialogs and when the app is not resumed.

- It is a sibling view above the WebView, not Input HTML.
- It does not depend on the Input's JavaScript.
- Tapping it opens the management menu.
- The Back handler, the transient navigation bar and the Home gesture remain
  available as additional paths.
- The bottom 48 dp gap alone is therefore not the only recovery route.
- The handle appears only when gesture protection can make Back harder; normal
  full-screen Input has no host overlay.

## 34.6 IME and system bars

- API 30+: IME visibility comes from `WindowInsets.Type.ime()`.
- API 28-29: IME visibility is inferred from `getWindowVisibleDisplayFrame`
  (`ImeVisibility.fromVisibleFrame`). This is a heuristic.
- While the IME is visible, system bars stay visible and the Input is not in
  immersive mode.
- The insets listener reacts to IME visibility changes and to navigation-bar
  visibility changes. It does **not** call `applyDisplayMode()` on every inset,
  so transient system bars are not immediately re-hidden.
- Back on API 28-29 still goes through `onBackPressed`; the IME normally
  consumes Back first.

## 34.7 Android APIs used

| API | Use | API level |
| --- | --- | --- |
| `WindowInsetsController.hide/show(Type.systemBars())` | Immersive full screen | 30+ |
| `WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE` | Transient bars | 30+ |
| `SYSTEM_UI_FLAG_*` + `IMMERSIVE_STICKY` | Legacy immersive fallback | 28–29 |
| `OnBackInvokedDispatcher.registerOnBackInvokedCallback` | Back on predictive-back platforms | 33+ |
| `onBackPressed` | Back fallback | 28+ |
| `android:enableOnBackInvokedCallback="true"` | Predictive Back opt-in | 33+ (ignored earlier) |
| `View.setSystemGestureExclusionRects` | Edge gesture exclusion | 29+ |
| `WindowInsets` / `getWindowVisibleDisplayFrame` | Viewport, IME and bar state | 28+ |

No new system permission, Accessibility Service, root or ADB is required.

## 34.8 Verification

Automated on this branch:

| Check | Result |
| --- | --- |
| `:app:testDebugUnitTest` | 37 tests, 0 failures (10 in `InputUiPolicyTest`) |
| `:runtime-core:test` | 74 tests, 0 failures |
| `:transport-legacy:test` | 3 tests, 0 failures |
| Total | **114 tests, 0 failures** |
| `:app:lintDebug` | pass |
| `:app:assembleDebug` | pass |

The unit tests cover:

- single Back opens immediately,
- double Back within 800 ms opens,
- double Back after the window shows the hint again,
- reset clears a pending press,
- switching from double to single opens immediately,
- edge rects keep the bottom area free in immersive mode,
- non-immersive rects stay within the 200 dp vertical limit,
- invalid sizes produce no rects,
- the menu handle is shown only in resumed full-screen Input,
- the API 28-29 IME fallback.

**Not verified (no usable device or emulator in this environment):**

- Full-screen on/off on a device.
- IME, dialog, rotation, Activity recreation, background return.
- Back once / twice with 3-button and gesture navigation.
- Gesture protection on/off with VN/FX and a Godan-equivalent edge flick.
- Whether touch events actually reach the Input at the protected edge.
- Menu recovery from every state.
- Held input / gesture state termination.
- Predictive Back animation behavior.
- The menu handle on a real touch screen.

These remain open. A build and unit test pass is not device evidence.

## 34.9 SWingRDP consistency

Shared meaning where the products can agree:

- Double-Back window: **800 ms**.
- `single`: one Back opens the menu; `double`: two Backs.
- Hint: JA 「もう一度 Back でメニューを開きます」, EN "Press Back again to
  open the menu".

Gesture-protection width and the protected range may differ because the
products have different screen layouts. SWingRDP is a separate project and was
not modified.

## 34.10 Residual issues

- Predictive Back animation progress is not customized.
- Gesture exclusion behavior differs by device and OS. In non-immersive mode
  the 200 dp limit means only part of the edge is protected.
- IME/system-bar interaction needs device testing.
- The Godan conflict remains a known issue.
- Double Back is a mitigation, not proof that a flick no longer reaches the
  system gesture handler.
- The menu handle occupies 36 dp in the top-left of the Input area.

## 34.11 Files changed

- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/dev/w2in/reference/MainActivity.kt`
- `app/src/main/java/dev/w2in/reference/InputUiPolicy.kt` (new)
- `app/src/test/java/dev/w2in/reference/InputUiPolicyTest.kt` (new)
