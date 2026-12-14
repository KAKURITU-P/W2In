# 15. VN / FX parity matrix (Beta)

> **Note**: this matrix records the 0.1.0 ports. The 0.2.0 faithful port,
> its verification and remaining gaps are documented in
> [`17-vn-fx-faithful-port.md`](17-vn-fx-faithful-port.md).

This matrix uses the upstream APK sources as the reference, not the earlier
W2IN reference packages.

## 15.1 Provenance

| Project | Version | Git tag / commit | Source archive SHA-256 |
| --- | --- | --- | --- |
| WingRDPad-VN | 1.0.0 (`com.kakuritu.wingrdpad.vn`) | `V1.0.0` / `ceae98a9c1fdea0666b24d7518edce2679a67d22` | `d18e703d07d140eade47416a3fd29bea2cf54a415d7ede3b019bcde4a6f83739` |
| WingRDPad-FX | 1.0.1 (`com.kakuritu.wingrdpad.vol2`) | `V1.0.1` / `4bc5e1a3995fdd71cb464af57825a8e0a2b3323b` | `8745d3cde9112f04fad50358a6fd31f0a23775d2d9ca38a848873b87aa31cf64` |

The archives do not contain `.git`, so the tag/commit was resolved through
the GitHub API. The supplied APKs report versionName 1.0.0 and 1.0.1.

## 15.2 Status legend

- **C** 完全互換
- **F** 機能互換だが操作・外観に差異
- **P** 部分実装
- **N** 未実装
- **D** W2IN の現行仕様では実現困難
- **X** W2IN の仕様拡張により実現可能
- **A** Android 固有機能。代替が必要
- **V** 本家と並べて検証済み

A row is **V** only when it was compared against the upstream APK or source
and an event/log/screenshot was captured. Otherwise it is implementation
status only.

## 15.3 VN

| Feature | Upstream source | W2IN source | Status | Difference / reason | Verification | Fix plan |
| --- | --- | --- | --- | --- | --- | --- |
| VN screen: ESC / Auto / Backlog / large Forward | `activity_main.xml`, `MainActivity.kt` | `packages/vn/content/index.html` | F | HTML/CSS approximation of native view sizes and colors | UI not pixel-compared | Refine CSS from upstream layout metrics |
| Mouse screen: trackpad + bottom L/R halves | `MousePadView.kt` | `packages/vn/content/app.js` | F | Pointer events instead of `MotionEvent`; multi-pointer edge cases simplified | FX/VN self-tests | Port remaining pointer transitions |
| Trackpad sensitivity / scroll factor | `MousePadView.kt` 1.5 / 1.5 | `app.js` | C | Values applied from `display.config` | Source comparison | — |
| Trackpad tap: 24 px / 280 ms | `MousePadView.kt` | `app.js` | C | Same thresholds | Source comparison | Device timing test |
| Trackpad long press: 420 ms | `MousePadView.kt` | `app.js` | C | Same threshold | Source comparison | Device timing test |
| Two-finger tap right click | `MousePadView.kt` | `app.js` | F | Simplified pointer tracking | Self-test | Add remaining-pointer transition test |
| Two-finger scroll | `MousePadView.kt` | `app.js` | C | Same 1.5 factor and natural-scroll direction | Display log | — |
| Save / Load 550 ms hold | `HoldProgressButton.kt` | `app.js` `setupHold` | C | Same duration; CSS progress instead of Animator | Display log | Compare visual progress |
| Hold cancel on release/cancel | `HoldProgressButton.kt` | `app.js` | C | Same conditions | Source comparison | — |
| Haptic feedback | `HoldProgressButton`, `VnActionButton`, `MousePadView` | `W2IN.haptic` | A | Android haptics are host-implemented; package gets short effects only | Not felt on device | Verify on hardware; accept device differences |
| Backlog tap / swipe | `BacklogButton.kt` | `app.js` | C | 34 px wheel step, 18 px tap slop, ±120 wheel frames | Source comparison | Device gesture test |
| 5 actions x 3 slots | `KeyMapping.kt`, `SettingsScreen.kt` | `vn-model.js`, `app.js` | C | Same model and JSON |
| Key catalog | `KeyCatalog.kt` | `vn-model.js` | C | Same scan codes and order |
| Modifier send order | `MainActivity.sendKeySequence` | `app.js` | C | Modifier down → ordinary → reverse up |
| Preset new/rename/delete/switch | `MainActivity` | `app.js` | C | Same operations |
| VN JSON export/import | `MainActivity` | `vn-model.js` | C | `app`, `version:2`, `presets`, flat legacy |
| File picker import/export | `MainActivity` ACTION_OPEN/CREATE_DOCUMENT | `W2IN.document` | X | Generic host API added; SAF is host-side | API implemented, device path limited | Finish SAF round-trip test |
| Clipboard export | `ClipboardManager` | `W2IN.clipboard.write` | X | Write-only generic API | SDK implemented | Device paste test |
| Language from `config.uiLanguage` | `LocaleHelper.kt` | `display.info` + app strings | F | ja/en only; not all upstream strings |
| Settings screen structure | `SettingsScreen.kt` | `app.js` | F | Similar controls, different visual structure | Side-by-side not done | Refine layout |
| Default assignments | `KeyEntry.defaultFor` 1.0.0 | `vn-model.js` | C | E / wheel-up / A / F5 / F7 |
| Initial preset name | localized `preset_default_label` | `Default` | F | Name differs on Japanese devices | Not compared | Localize default name |
| Theme / colors / fonts / spacing | XML resources | CSS | F | Approximate |
| Toast / AlertDialog | Android widgets | HTML dialogs | A | Native alternatives are not available | UI tested |
| Error handling | native logs / Toasts | ack + log | F | Structured ack; no identical toast timing |

## 15.4 FX

| Feature | Upstream source | W2IN source | Status | Difference / reason | Verification | Fix plan |
| --- | --- | --- | --- | --- | --- | --- |
| 20 x 24 grid, top 2 system rows | `GridPadView.kt` | `fx-model.js`, `app.js` | C | Same coordinates and bounds rules |
| Component JSON | `compToJson` / `compFromJson` | `fx-model.js` | C | `type`, `label`, `x,y,w,h`, `entries[{kind,value}]` |
| Backup JSON | `exportBackupJson` | `fx-model.js` | C | `app`, `version:1`, `activePreset`, `presets` |
| Selected / shared JSON | `exportSelectedJson`, `importSharedPreset` | `fx-model.js` | C | `name` + `preset` |
| Legacy `layouts` JSON | `loadStateOrDefault` | `fx-model.js` | C | Accepted as backup |
| Legacy system labels | `normalizeSystemValue` | `fx-model.js` | C | Same label order |
| Part types: key / trackpad / trackpad-scroll | `CompType` | `fx-model.js`, `app.js` | C | Same three types |
| Part palette sizes | `paletteDefs` | `fx-model.js` | C | Same 17 definitions |
| Part move by drag | `GridPadView` drag | `app.js` | F | Moves on grid; no live snap-to-nearest-free while dragging |
| Add part by drag from palette | `GridPadView` palette drag | `app.js` | F | Drag ghost implemented; no “palette stays visible behind” polish |
| Delete part | drag to Add/Delete button | assign dialog Delete | F | Same result, different gesture |
| Key assignment editor | `showAssignDialog` | `assign-dialog` | F | Same 3 slots and system list; different dialog layout |
| Component overlap/snap | `nearestFree` logic | `app.js` | P | Rejects overlap for move; palette uses next free |
| Trackpad 1/2 finger gestures | `GridPadView` | `app.js` | F | Move/tap/hold and two-finger scroll implemented; pointer-up transitions simplified |
| Trackpad scroll strip | `trackpad-scroll` | `app.js` | C | Right-edge strip sends wheel |
| Trackpad bottom L/R buttons | `GridPadView` | `app.js` | C | Left/right hold |
| Scroll inertia | `startScrollFling` | `app.js` | F | Approximate JS inertia; not velocity-matched |
| cursorSpeed / scrollSpeed / naturalScroll | `MainActivity` config | `app.js` | C | Applied |
| System row keys | `GridPadView` system rows | `app.js` | P | 20 common keys; upstream has its own full set |
| Preset management | `GridPadView` | `app.js` | C | New / rename / delete / switch |
| JSON backup restore | `importSettingsJson` | `app.js` | C | Rejects invalid JSON without replacing state |
| Shared preset import | `importSharedPreset` | `fx-model.js` | C | Adds/overwrites only that named preset |
| Copy JSON | `copyJsonToClipboard` | `W2IN.clipboard.write` | X | Write-only API | SDK implemented | Device paste test |
| File JSON import/export | ACTION_OPEN/CREATE_DOCUMENT | `W2IN.document` | X | Generic host API | Implemented | SAF round-trip test |
| Haptics | `performHapticFeedback` | `W2IN.haptic` | A | Short abstract effects only |
| Embedded editor UI | Canvas + native dialogs | HTML/CSS | F | Functional, not visually identical |
| Animation / fling / canvas rendering | Canvas | CSS/DOM/JS | F | Different rendering model |
| Language | `LocaleHelper.kt` | `display.info` + app strings | F | ja/en only |
| Theme / colors / spacing | Canvas colors | CSS | F | Approximate |
| Toast / AlertDialog | Android widgets | HTML dialogs | A | Native alternatives unavailable |
| Creator reuse | n/a | `fx-model.js` DOM-free | C | Model remains reusable |

## 15.5 Visual comparison evidence

Device: Sony G8341, 1080x1920, 430 dpi, Android 14. Upstream APKs:
WingRDPad-VN 1.0.0 and WingRDPad-FX 1.0.1. W2IN uses W2IN Box 0.1.0-beta.5/6.

| Comparison | Upstream capture | W2IN capture | Side-by-side | Result |
| --- | --- | --- | --- | --- |
| VN main | `captures/upstream-vn-main.png` | `captures/w2in-vn-main-after.png` | `captures/compare-vn-main-after.png` | Dominant upstream `#2E3440` now matches W2IN; layout is close but not identical |
| FX main | `captures/upstream-fx-main.png` | `captures/w2in-fx-main-after.png` | `captures/compare-fx-main-after.png` | Upstream light palette `#FFFFFF`, `#E2E8F0`, `#EDF2F7` now matches W2IN |

Dominant-colour comparison is a coarse check, not proof of pixel parity.
W2IN Box chrome (header/menu) occupies the top of the W2IN captures; the
upstream APK has no equivalent management bar.

Not yet compared visually: VN settings and dialogs, FX edit mode, FX palette,
key-assignment dialogs, and multi-finger state transitions.

## 15.6 Known gaps that are not hidden

- VN/FX native file pickers and clipboard are replaced by generic W2IN host
  APIs. The APIs exist; their on-device round trips are not fully verified.
- Haptics cannot be identical across devices.
- WebView timing and multi-pointer behaviour can differ from Android View
  `MotionEvent`.
- The FX editor is functionally equivalent but not gesture-identical
  (delete dialog instead of dragging onto the Add button; no live snap).
- VN/FX screenshots have not been placed side by side at the same resolution.
- No claim of 100% parity is made. The matrix records what is implemented and
  what is actually verified.
