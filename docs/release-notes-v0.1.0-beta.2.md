# W2IN Box v0.1.0-beta.2

Second public pre-release of **W2IN (Beta)**.
APK `versionCode=4`, `versionName=0.1.0-beta.2`.

---

## English

### Summary

This release adds the general host APIs needed by the VN/FX ports and replaces
the earlier functional subsets with much closer ports of WingRDPad-VN and
WingRDPad-FX. W2IN remains an additional Input extension: it does not remove or
replace the existing WingRDP APK Input.

### New host APIs

- `storage.document` — open/save a document the user explicitly chooses.
  The host mediates the picker; packages never receive filesystem access.
- `feedback.haptic` — short haptic effects, foreground sessions only.
- `clipboard.write` — write-only clipboard access with a size limit.
- `system.share` — the host's standard share UI for user-visible text.

These are abstract capabilities. Android classes and Intents are not part of
the W2IN interface.

### VN and FX

- **VN.w2in** ports the WingRDPad-VN model: 550 ms save/load hold, backlog
  flick, trackpad gestures, 5 actions x 3 slots, preset management, VN JSON
  import/export, settings, Japanese/English UI, and document/clipboard/haptic
  integration.
- **FX.w2in** ports the WingRDPad-FX model: 20x24 grid, two system rows, part
  palette, move/add/delete/assign editing, trackpad and trackpad-scroll parts,
  multiple presets, FX backup/selected/shared JSON, and document/clipboard/
  haptic integration. `fx-model.js` remains DOM-free for W2IN Creator reuse.

### Connecting and installing

1. Start **WingRDP Display**. It listens on legacy TCP `127.0.0.1:3390`.
2. Install and open **W2IN Box**.
3. Import `VN.w2in` or `FX.w2in` with **Import .w2in**.
4. Review the runtime-generated approval screen and grant required/optional
   permissions.
5. Use **Packages** to switch between Inputs.

### Permissions and security

- Effective permission is declaration ∩ user approval ∩ runtime capability.
- Input requires an active, foreground execution session.
- Per-package WebView origins isolate origin-scoped storage.
- Network, WebSocket, file chooser, camera/microphone, geolocation, clipboard
  reads, native JS dialogs, and runtime metadata paths are blocked.
- Held keys/buttons are released on blur, backgrounding, disconnect, stop,
  and permission revocation, then flushed before the socket closes.
- Release builds contain no `grant_all`, `selftest`, `disconnect_test`, or
  `eval_js` hooks.

### Verified environments

- A142, Android 16 / API 36, 1084x2412, 420 dpi
- Sony G8341 (`poplar_kddi`), LineageOS 14 / Android 14 / API 34,
  1080x1920, 430 dpi

WingRDP Display was unmodified. Input delivery was verified up to Display's
input handler. The legacy TCP adapter has no authentication, no
acknowledgements, IPv4-loopback-only binding, one client, and no host-side
automatic release.

### Not verified

- Final injection into a real RDP session. Display receipt is the Beta
  evidence; a dedicated host or VM is required for end-to-end testing.
- Full timing comparison with the original VN/FX APKs.
- Every host-API path on a physical device (SAF round-trip, haptic feel,
  clipboard paste, share target selection).
- Live permission-revocation behaviour on device beyond the JVM tests.

### Beta notice

The specification, protocol, permission identifiers, and SDK may change before
1.0. No release is certified secure or complete. Review every package before
granting input permissions.

---

## 日本語

### 概要

今回のリリースでは、VN/FX の移植に必要な汎用ホスト API を追加し、
以前の機能サブセットを WingRDPad-VN / WingRDPad-FX に大きく近づけました。
W2IN は追加の Input 拡張であり、既存の WingRDP APK Input を廃止・置換する
ものではありません。

### 新しいホスト API

- `storage.document` — ユーザーが明示的に選んだ文書の読込・保存。
  選択 UI はホストが仲介し、パッケージにファイルシステム権限は渡しません。
- `feedback.haptic` — 前面セッション限定の短い触覚効果。
- `clipboard.write` — サイズ制限付きの書込専用クリップボード。
- `system.share` — ユーザーが内容を確認できる標準共有 UI。

これらは抽象的な能力であり、Android のクラスや Intent は W2IN の
インターフェースではありません。

### VN / FX

- **VN.w2in**: 550 ms のセーブ/ロード長押し、Backlog フリック、
  Trackpad ジェスチャ、5 アクション×3 スロット、プリセット管理、
  VN JSON 入出力、設定画面、日英 UI、文書・クリップボード・触覚連携。
- **FX.w2in**: 20×24 グリッド、上 2 行システム領域、部品パレット、
  移動・追加・削除・割当編集、Trackpad / Trackpad+Scroll、
  複数プリセット、FX backup / selected / shared JSON、
  文書・クリップボード・触覚連携。`fx-model.js` は DOM 非依存のまま
  W2IN Creator から再利用できます。

### 接続と導入

1. **WingRDP Display** を起動します。legacy TCP `127.0.0.1:3390` で待ち受けます。
2. **W2IN Box** をインストールして起動します。
3. **Import .w2in** で `VN.w2in` または `FX.w2in` を取り込みます。
4. ランタイムが生成した承認画面で required / optional を確認して許可します。
5. **Packages** で Input を切り替えます。

### 権限とセキュリティ

- 実効権限 = 宣言 ∩ ユーザー承認 ∩ ランタイム実装。
- 入力には前面で有効な実行セッションが必要。
- パッケージごとの WebView origin で保存領域を分離。
- ネットワーク、WebSocket、ファイル選択、カメラ/マイク、位置情報、
  クリップボード読取、ネイティブ JS ダイアログ、ランタイム予約パスを遮断。
- blur、背面化、切断、停止、権限剥奪時に保持キー/ボタンを解放し、
  ソケットを閉じる前に flush。
- Release APK に `grant_all` / `selftest` / `disconnect_test` / `eval_js`
  は含まれません。

### 検証済み環境

- A142、Android 16 / API 36、1084×2412、420 dpi
- Sony G8341（`poplar_kddi`）、LineageOS 14 / Android 14 / API 34、
  1080×1920、430 dpi

WingRDP Display は未変更です。入力到達は Display の入力ハンドラまで確認
しています。legacy TCP は認証・ack・ホスト側の自動解放を持たず、
IPv4 loopback 限定・1 クライアントです。

### 未検証事項

- 実際の RDP セッションへの最終入力注入。Display の受信までを Beta の
  証跡とし、E2E には専用ホストまたは VM が必要です。
- 本家 VN/FX APK との完全なタイミング比較。
- ホスト API の全経路の実機確認（SAF 往復、触覚の体感、
  クリップボード貼り付け、共有先選択）。
- JVM テスト以上の実機での権限剥奪動作。

### Beta に関する注意

仕様、プロトコル、権限識別子、SDK は 1.0 までに非互換に変更される可能性が
あります。安全・完全であると認定されたものではありません。入力権限を
与える前に必ずパッケージを確認してください。
