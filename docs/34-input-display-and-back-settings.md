# 34. Input Display and Back/Gesture Settings

Status: **Implementation record (W2IN Box, Android host side).**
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

The three settings are independent. Changing one does not change the others.

## 34.2 Full-screen mode

- Input screen: immersive full screen by default. Status and navigation bars
  are hidden.
- Management, settings, Input administration and trusted dialogs: normal
  system bars.
- The user can turn full screen off in settings.
- Transient system bars follow Android's standard swipe behavior.
- The viewport is updated from the actual WebView size and insets, so the
  package sees the new CSS size after bars, IME or rotation changes.
- No package regeneration or re-signing is needed.

## 34.3 Back operation

- `single` (default, previous behavior): one Back opens the management menu.
- `double`: the first Back shows a short hint; a second Back within 800 ms
  opens the menu. A later Back starts a new pair.
- The decision is made by the runtime. The Input cannot change or disable it.
- Back is not taken from the IME or native dialogs. If the IME is visible when
  Back reaches the Activity, the IME is hidden first.
- The 800 ms window is a constant (`BackPressPolicy`), not an Input setting.

## 34.4 Gesture protection

- User opt-in, default off, Android 10+.
- Applies only while an Input is running and no management screen or trusted
  dialog is in front.
- Excludes narrow left and right edge bands (24 dp) and leaves the bottom
  48 dp free so the Home gesture is not blocked.
- Cleared on Input exit, switch, management open, trusted dialog, or when the
  setting is turned off.
- Updated on rotation, resize and WebView layout changes.
- The system's 200 dp vertical limit applies in normal display. It is lifted
  while the navigation bar is stickily hidden (immersive), per the Android
  `View.setSystemGestureExclusionRects` documentation.
- Back outside the excluded band, the transient navigation bar and Home remain
  available. The escape route does not depend on the Input's JavaScript.

This does not claim to solve the Godan flick/Back conflict. It is an optional
mitigation. The conflict remains a known issue.

## 34.5 Android APIs used

| API | Use | API level |
| --- | --- | --- |
| `WindowInsetsController.hide/show(Type.systemBars())` | Immersive full screen | 30+ |
| `WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE` | Transient bars | 30+ |
| `SYSTEM_UI_FLAG_*` + `IMMERSIVE_STICKY` | Legacy immersive fallback | 28–29 |
| `OnBackInvokedDispatcher.registerOnBackInvokedCallback` | Back on predictive-back platforms | 33+ |
| `onBackPressed` | Back fallback | 28+ |
| `android:enableOnBackInvokedCallback="true"` | Predictive Back opt-in | 33+ (ignored earlier) |
| `View.setSystemGestureExclusionRects` | Edge gesture exclusion | 29+ |
| `WindowInsets` | Viewport and IME state | 28+ |

No new system permission, Accessibility Service, root or ADB is required.

## 34.6 Verification

Automated on this branch:

| Check | Result |
| --- | --- |
| `:app:testDebugUnitTest` | 35 tests, 0 failures (8 new in `InputUiPolicyTest`) |
| `:runtime-core:test` | 74 tests, 0 failures |
| `:transport-legacy:test` | 3 tests, 0 failures |
| Total | **112 tests, 0 failures** |
| `:app:lintDebug` | pass |
| `:app:assembleDebug` | pass |

The new unit tests cover:

- single Back opens immediately,
- double Back within 800 ms opens,
- double Back after the window shows the hint again,
- reset clears a pending press,
- switching from double to single opens immediately,
- edge rects keep the bottom area free in immersive mode,
- non-immersive rects stay within the 200 dp vertical limit,
- invalid sizes produce no rects.

**Not verified (no usable device or emulator in this environment):**

- Full-screen on/off on a device.
- IME, dialog, rotation, Activity recreation, background return.
- Back once / twice with 3-button and gesture navigation.
- Gesture protection on/off with VN/FX and a Godan-equivalent edge flick.
- Whether touch events actually reach the Input at the protected edge.
- Menu recovery from every state.
- Held input / gesture state termination.
- Predictive Back animation behavior.

These remain open. A build and unit test pass is not device evidence.

## 34.7 Residual issues

- Predictive Back animation progress is not customized; the standard
  `OnBackInvokedCallback` path is used.
- Gesture exclusion behavior differs by device and OS. In non-immersive mode
  the system's 200 dp limit means only part of the edge is protected.
- The IME/system-bar interaction needs device testing.
- The Godan conflict remains a known issue.
- The double-Back mode is a mitigation, not proof that a flick no longer
  reaches the system gesture handler.

## 34.8 Files changed

- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/dev/w2in/reference/MainActivity.kt`
- `app/src/main/java/dev/w2in/reference/InputUiPolicy.kt` (new)
- `app/src/test/java/dev/w2in/reference/InputUiPolicyTest.kt` (new)
