# W2IN Box v0.1.0-beta.5

Native-parity focused pre-release.
APK `versionCode=7`, `versionName=0.1.0-beta.5`.

---

## English

### Summary

This release focuses on VN/FX fidelity. It does **not** claim complete parity.
The remaining differences are recorded in `docs/15-parity-matrix.md`.

### VN

- Layout proportions and status-bar order follow WingRDPad-VN 1.0.0:
  Settings / Save / Load / Mouse, 14% status bar, 34 dp preset bar,
  38/62 split, and the ESC / Auto / Backlog / Forward column weights.
- The light and dark palettes use the upstream WingRDP Input colors.
- The settings screen has the upstream header, hint, reset, and license
  controls.
- Default assignments and backlog wheel stepping follow the 1.0.0 source.
- Japanese and English labels follow the upstream string resources.

Remaining differences: pixel-level native widget appearance, multi-pointer
edge transitions, haptic feel, and the Android file-picker presentation.

### FX

- Component, backup, selected, and shared JSON follow WingRDPad-FX 1.0.1.
- Dragging an overlapping part now previews and drops at the nearest free grid
  cell.
- After a two-finger scroll ends, the remaining pointer continues as a move
  gesture.
- Scroll inertia is approximated from the last scroll velocity.

Remaining differences: Canvas rendering versus DOM/CSS, editor gesture
details, exact fling physics, and some palette interactions.

### Upstream sources

- WingRDPad-VN 1.0.0: `V1.0.0` / `ceae98a9c1fdea0666b24d7518edce2679a67d22`
- WingRDPad-FX 1.0.1: `V1.0.1` / `4bc5e1a3995fdd71cb464af57825a8e0a2b3323b`

### Product UI

The Input-first UI from beta.4 is retained. Consent dialogs no longer stack
when another package is imported while a dialog is open. Developer mode stays
off by default.

### Verified

- JVM tests, JSON Schema checks, and VN/FX model round trips.
- G8341: VN Release trackpad tap reached WingRDP Display as `TAP left`.
- G8341: FX key components reached Display as key events.
- Release APK contains no debug test hooks.

### Not verified

- Complete side-by-side screenshots and timing against the upstream APKs.
- Final injection into a real RDP session.
- Every haptic, clipboard, document, and share path on hardware.
- Multi-pointer corner cases across WebView versions.

### Package and APK size

```text
W2IN-Box.apk   see SHA256SUMS.txt
VN.w2in        see SHA256SUMS.txt
FX.w2in        see SHA256SUMS.txt
```

### Beta notice

The specification, protocol, permission identifiers, and SDK may change before
1.0.

---

## 日本語

### 概要

VN/FX の忠実性を優先したリリースです。
**完全互換を主張するものではありません。** 残存差異は
`docs/15-parity-matrix.md` に記録しています。

### VN

- ステータスバーの順序を WingRDPad-VN 1.0.0 に合わせて
  設定 / セーブ / ロード / マウス に変更。14% ステータスバー、
  34 dp プリセットバー、38/62 分割、ESC / オート / バックログ / 送り の
  縦比率も本家に合わせました。
- 明暗テーマは WingRDP Input 標準パレットを使用。
- 設定画面に本家同様のヘッダー、ヒント、初期化、ライセンスを追加。
- 既定割り当てと Backlog のホイール刻みを 1.0.0 ソースに準拠。
- 日本語・英語のラベルを本家 string resource に合わせて更新。

残存差異: ネイティブウィジェットのピクセル単位の見た目、複数ポインタの
端遷移、触覚の体感、Android ファイル選択の見せ方。

### FX

- 部品・backup・selected・shared JSON を WingRDPad-FX 1.0.1 に準拠。
- 重なる位置へのドラッグ時、最近傍の空きセルをプレビューし、そこへドロップ。
- 2 本指スクロール終了後、残ったポインタを移動ジェスチャーへ引き継ぎ。
- スクロール慣性を最後の速度から近似。

残存差異: Canvas と DOM/CSS の描画差、編集ジェスチャーの細部、
フリング物理の厳密さ、一部パレット操作。

### 移植元

- WingRDPad-VN 1.0.0: `V1.0.0` / `ceae98a9c1fdea0666b24d7518edce2679a67d22`
- WingRDPad-FX 1.0.1: `V1.0.1` / `4bc5e1a3995fdd71cb464af57825a8e0a2b3323b`

### 製品 UI

beta.4 の Input 優先 UI を維持しています。別パッケージ取込時に承認
ダイアログが重ならなくなりました。開発者モードは既定で無効です。

### 検証済み

- JVM テスト、JSON Schema、VN/FX モデル往復。
- G8341: Release APK の VN Trackpad タップが WingRDP Display に
  `TAP left` として到達。
- G8341: FX のキー部品がキーイベントとして Display に到達。
- Release APK に debug テストフックが無いこと。

### 未検証

- 本家 APK との完全な並置スクリーンショット・タイミング比較。
- 実際の RDP セッションへの最終入力注入。
- 実機での全触覚・クリップボード・文書・共有経路。
- WebView バージョン間の複数ポインタ端ケース。

### サイズ

`SHA256SUMS.txt` を参照してください。

### Beta に関する注意

仕様、プロトコル、権限識別子、SDK は 1.0 までに変更される可能性があります。
