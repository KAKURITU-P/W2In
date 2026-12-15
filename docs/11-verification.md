# 11. 検証レポート（0.1 Beta.2 時点）

> **履歴文書**: これは Beta.2 時点の記録である。現在の製品状態は
> `docs/21-package-updates.md`、各 Release 本文、および W2IN の最新文書を
> 参照すること。以下の再現手順のうち、同梱サンプルの assets コピーは
> v1.0.0-beta.9 で廃止された。

> **2026-12-15 update**: 代表による実機確認で、W2IN Box から RDP セッションへの
> 最終入力注入が動作することが報告された。入力種別・端末・RDP ホストは
> 記録されていない。以下の Beta.2 記録は履歴として保持し、他の未検証事項は
> 変更しない。

Status: 実機検証あり（legacy transport / Display 受信まで）。
**RDP セッションへの最終注入は未検証**。
「コンパイルできた」「ソケットが繋がった」だけでは成功としない方針に従い、
WingRDP Display が実際に受信・解釈したイベント列を証跡とする。

## 11.1 環境

| 項目 | A142 | G8341 |
| --- | --- | --- |
| 端末 | A142（device `Pacman`、product `PacmanJPN`） | Sony G8341（device `poplar_kddi`） |
| OS | Android 16 / API 36 | LineageOS 14 / Android 14 / API 34 |
| 画面 | 1084 × 2412、420 dpi | 1080 × 1920、430 dpi |
| ホスト | WingRDP Display 1.4.2 | WingRDP Display 1.3.1（既存 debug ビルド） |
| ランタイム | `dev.w2in.reference` 0.1.0-beta.2（Release） | 同左（最終確認は Release APK） |
| パッケージ | `dev.w2in.sample` 0.1.1 | sample 0.1.1 / VN 0.1.0 / FX 0.1.0 |
| トランスポート | legacy TCP `127.0.0.1:3390` | 同左 |
| ビルド | JDK 17、Gradle 8.7、AGP 8.4.2、Kotlin 1.9.23、SDK 34 | 同左 |

A142 は **LG WING ではない**。manufacturer/brand は端末情報で空、
model は `A142`、device は `Pacman`、product は `PacmanJPN`。
G8341 は Sony Xperia XZ1 相当で、LineageOS が入っている。
端末シリアルは文書・証跡から除外している。

## 11.2 自動テスト（JVM）

```powershell
.\gradlew.bat :runtime-core:test :transport-legacy:test --console=plain
```

すべて成功。主なテスト:

- `InputLedgerTest`: 逆順解放、extended の区別、二重 down/up の冪等性
- `ManifestParserTest`: required/optional、理由の長さ、旧配列形式、
  developer 情報、integrity 任意、entry の任意配置、未知権限、重複、
  トラバーサル
- `PackageReaderTest`: ハッシュ不一致、不完全署名、トラバーサル、
  integrity 未列挙、integrity 無しの未署名パッケージ、ルート entry、
  過大パッケージ、エントリ数超過、エントリサイズ超過、予約パス
- `SessionTest`: hello 前の拒否、未宣言/未承認/剥奪の区別、
  未認可入力が transport に転送されないこと、前面/背面、
  bye による実行認可取消、保存の往復、
  **解放 → flush → stop の順序**、切断時の台帳ロールバックと `sent:0`、
  document/haptic/clipboard/share の権限・サイズ制限・
  非対応ホストの拒否
- `WebOriginPolicyTest`: パッケージ別 origin、外部/非 HTTPS の拒否、
  予約パス
- `LegacyTcpTransportTest`: hello/config、各フレームの形、
  再接続、`flush` 後の全フレーム書き込み

## 11.3 JSON Schema / パッケージ / APK

```powershell
python tools/validate_schemas.py
python tools/fx_model_check.py
```

- manifest（sample / vn / fx）、protocol の代表メッセージ、preset export の例が成功。
- FX モデルの作成 → エントリ設定 → W2IN/FX 書き出し → 再取込が成功。

ビルド済みパッケージ:

| パッケージ | ファイル | 署名鍵 |
| --- | --- | --- |
| `dev.w2in.sample` 0.1.1 | `dist/sample.w2in` | `dev.w2in.sample` |
| `dev.w2in.vn` 0.1.0 | `dist/vn.w2in` | `dev.w2in.reference` |
| `dev.w2in.fx` 0.1.0 | `dist/fx.w2in` | `dev.w2in.reference` |

APK: `app/build/outputs/apk/debug/app-debug.apk`。
debug 署名であり、release 署名鍵は未確定。

## 11.4 A142: Beta.2 実機証跡

端末のロック解除後、Display を起動し、debug APK のテストフックで
サンプルを実行した。

```powershell
adb shell am start -n dev.w2in.reference/.MainActivity --ez grant_all true --ez selftest true
```

W2IN 側:

```
[web] session ready: proto 1 caps=display.info,input.display-touch,input.keyboard,...
[web] self-test PASSED (session 81a9ff78)
```

Display 側の画面ログ（`captures/display-selftest-beta2.xml`）には、
キー down/up、Shift+A、Ctrl+Alt+Del、Enter、マウス移動（W2IN 12,12 →
Display 24,12）、クリック、ドラッグ、ホイール ±120、Unicode（ASCII /
日本語 / 空白）、Display タッチ、Backspace 長押し repeat ×3、
長押しドラッグが記録された。

切断クリーンアップ（`captures/display-disconnect-beta2.xml`）:

```
[10:12] WingPad 接続（TCP）
[10:12] KEY A sc=0x1E DOWN
[10:12] KEY Shift(Left) sc=0x2A DOWN
[10:12] BTN left DOWN
[10:12] KEY Shift(Left) sc=0x2A UP
[10:12] KEY A sc=0x1E UP
[10:12] BTN left UP
[10:12] WingPad 切断（TCP）
```

- 解放は**後から押した順**（Shift → A → ボタン）。
- `{"t":"disconnect"}` は最新の画面ダンプには現れなかったが、
  W2IN 側は disconnect フレームを queue し、flush タイムアウト無しで
  停止したと記録している。TCP 切断自体は確認できる。
- RDP セッションへの最終注入は未検証（§11.7）。

## 11.5 G8341: Beta.2 実機証跡

代替端末 G8341 に既存の WingRDP Display と W2IN debug APK をインストールし、
同じ legacy TCP 経路で検証した。

### 11.5.1 サンプル

`--ez grant_all true --ez selftest true` で `self-test PASSED`。
Display の logcat には KEY/MOUSE/TAP/BTN/SCROLL/UNICODE/display_touch が
記録された（会話中の制御区間。保存済みの証跡は VN/FX 側）。

### 11.5.2 VN パッケージ

`dist/vn.w2in` を承認画面から導入し、パッケージ側の
`window.runW2inVnTest()` を debug の `eval_js` フックで実行した。

W2IN 側:

```
[web] VN test key A down: ok
...
[web] VN test storage: ok
[web] VN test PASSED
```

Display 側（`captures/g8341-vn-input.log`）:

```
KEY sc=0x1E DOWN / UP
KEY sc=0x2A DOWN
KEY sc=0x1E DOWN / UP
KEY sc=0x2A UP
MOUSE dx=20 dy=10
TAP left
BTN left DOWN
MOUSE dx=10 dy=10
BTN left UP
SCROLL dx=0 dy=120
UNICODE 'V' 'N' 'テ' 'ス' 'ト'
TAP left                     ← タップジェスチャ
BTN left DOWN                ← 420 ms 長押し
MOUSE dx=16 dy=16
BTN left UP
MOUSE dx=0 dy=-90            ← フリック
KEY sc=0x49 DOWN / UP        ← PageUp
KEY sc=0x0E DOWN / UP ×3      ← Backspace repeat
```

### 11.5.3 FX パッケージ

`dist/fx.w2in` を承認し、`window.runW2inFxTest()` を実行した。

```
[web] FX test key A down: ok
...
[web] FX test storage: ok
[web] FX test PASSED
```

Display 側（`captures/g8341-fx-input2.log`）には、修飾キー同時押し、
マウス移動、クリック、ドラッグ、ホイール、Unicode、複数エントリの
キー（A → B）、Trackpad overlay のタップ / 移動 / 長押しドラッグ、
Scroll overlay の `SCROLL dx=0 dy=120` が記録された。

### 11.5.4 ネットワーク隔離

FX パッケージの `window.runW2inNetworkProbe()` で、外部、
`127.0.0.1:3390`、同一 origin の予約 manifest、`.w2in/` メタデータ、
WebSocket を試した。すべてブロックされた
（`captures/g8341-network-isolation.log`）。

```
NETWORK external: BLOCKED TypeError
NETWORK loopback-input: BLOCKED TypeError
NETWORK reserved-manifest: BLOCKED TypeError
NETWORK runtime-metadata: BLOCKED TypeError
WEBSOCKET: BLOCKED
```

### 11.5.5 origin 分離

VN の origin で `localStorage` に値を書き、FX の origin で読んだ。
両 origin をログに出し、値は `null` だった
（`captures/g8341-origin-isolation.log`）。

```
[web] https://p-2d7d8a492f8c9220.w2in.local
[web] https://p-5024ac2af346301f.w2in.local
[web] null
```

### 11.5.6 承認 UI と鍵連続性

- 初回の VN 承認で「NEW key ... first approval pins it, no central CA」を確認
  （`captures/g8341-vn-consent.xml`）。
- 同じ鍵で更新した VN/FX では「matches pinned key ... (TOFU)」を確認
  （`captures/g8341-vn-consent2.xml`、`captures/g8341-fx-consent3.xml`）。
- 承認画面には package SHA-256、manifest SHA-256、署名検証結果、
  required / optional、開発者理由、ランタイム説明、警告が表示された。
- Permissions ダイアログで required / optional の個別変更ができることを確認
  （`captures/g8341-permissions-dialog.xml`）。

### 11.5.7 Release APK（0.1.0-beta）

- `app/build/outputs/apk/release/app-release.apk`
- `versionCode=3`, `versionName=0.1.0-beta`
- Release 署名: RSA 4096、証明書 SHA-256
  `71:6C:CB:E6:54:41:A3:C7:2A:D1:A9:C0:57:71:4B:E2:CD:2E:98:0B:D8:B9:3B:C0:73:EE:BE:CF:A3:2A:D3:BA`
  （`captures/release-signing.txt`）
- Release APK の DEX/asset を文字列検索し、`grant_all`, `selftest`,
  `disconnect_test`, `eval_js`, `runW2inSelfTest`,
  `runW2inDisconnectTest`, `Self-test` が**含まれない**ことを確認。
- G8341 で debug APK をアンインストールし、Release APK を新規インストール。
- Release APK で sample の承認 → 実行 → VN の取込・承認 → 実行 →
  FX の取込・承認 → 実行 → VN への切り替えを確認。
- VN の trackpad タップが WingRDP Display に `TAP left` として到達。
- FX の Release 実行は確認したが、Release APK 上での FX 入力の
  自動操作証跡は限定的（debug ビルドでは FX 自己テスト済み）。
- 承認画面の証跡: `captures/g8341-release-vn-consent.xml`,
  `captures/g8341-release-fx-consent.xml`。

### 11.5.8 VN 完全移植と追加ホスト API（Beta.3 開発）

- `packages/vn` を VN 本家の機能構成へ拡張: 550 ms セーブ/ロード、
  Backlog フリック、5 アクション×3 スロット、プリセット管理、
  VN JSON 入出力、設定画面、日英 UI、Trackpad の 1/2 本指操作。
- `storage.document`, `feedback.haptic`, `clipboard.write`,
  `system.share` を権限モデルへ追加。Runtime Core は抽象
  `HostServices` だけを持ち、Android 実装は W2IN Box 側に置く。
- Runtime Core の JVM テストで、未認可時にホスト API が呼ばれないこと、
  文書要求の非同期結果、サイズ制限、権限剥奪を確認。
- `python tools/vn_model_check.py` で VN preset の往復・旧形式取込・
  不正 JSON 拒否を確認。
- 新しい `VN.w2in`（16,829 bytes）を Release APK に取り込み・承認・実行。
  Trackpad タップが WingRDP Display へ `TAP left` として到達。
- `document.open/save` の SAF 往復、触覚、クリップボード、共有 UI は
  実機での操作証跡がまだ限定的。未検証として扱う。
- FX の完全移植は未完。`dist/fx.w2in` は機能サブセットのまま。

### 11.5.9 FX 機能移植と Release 再検証

- `packages/fx` を WingRDPad-FX の JSON 形式へ合わせて再実装:
  `{app:"WingRDPad-FX",version:1,activePreset,presets:{name:[comp]}}`、
  `comp` は `type` / `label` / `x,y,w,h` / `entries[{kind,value}]`。
- shared JSON (`name` + `preset`) と selected export を取り込み・往復可能。
- 旧 system ラベル（`Enter`, `Ctrl`, `左クリック` 等）を stable ID へ正規化。
- 20×24 グリッド、上 2 行システム領域、部品パレット、移動・追加・削除・
  割当、Trackpad / Trackpad+Scroll、複数プリセット、ファイル入出力、
  クリップボード、触覚を実装。
- `python tools/fx_model_check.py` が成功。
- debug APK 上で `window.runW2inFxTest()` が `FX test PASSED`。
  Display 側 logcat（`captures/g8341-fx-final-input.log`）で Esc、Unicode、
  左クリック、マウス移動、2 本指スクロールを確認。
- Release APK 0.1.0-beta.2（versionCode 4）で FX を取り込み・承認・実行し、
  ESC 部品と Enter 部品のタップが Display に `KEY sc=0x01` /
  `KEY sc=0x1C` として到達（`captures/g8341-release-fx-input.log`）。

### 11.5.10 新しいホスト API と互換性

- `storage.document`, `feedback.haptic`, `clipboard.write`,
  `system.share` は Runtime Core の JVM テストで権限・サイズ制限・
  非対応ホストを確認。
- Android HostServices は SAF、Vibrator、ClipboardManager、共有確認 UI を
  実装したが、実機での全操作（ファイル選択の往復、振動の体感、
  クリップボード貼り付け、共有先選択）はまだ限定的。
- 既存の VN/FX JSON は stable ID へ正規化して取り込む。未知フィールドは
  Runtime ではなくパッケージが扱う。
- 入力イベントの比較は VN/FX 自己テストのイベント列と Display 受信ログで
  行った。本家 APK と同一操作のタイミング比較は未完了。
- 後方互換性: 旧 manifest の権限配列、旧 VN/FX system ラベル、
  `layouts` 形式の FX backup を受け入れるテストがある。

### 11.5.11 セキュリティレビュー対応と製品 UI（0.1.0-beta.3）

- bridge / event / host service を `RuntimeBinding` の世代へ束縛。
  詳細は `docs/14-security-review.md`。
- G8341 の debug フックで、同一パッケージ ID・異なる署名鍵の
  native storage と WebView origin が分離することを確認
  （`captures/g8341-storage-origin-isolation.log`）。
- `clipboard.write` / `storage.document` / `system.share` /
  `feedback.haptic` は Activity が記録したネイティブのユーザー操作を要求。
  JVM テストで未認可時にホスト API が呼ばれないことを確認。
- 文書要求は生成元セッション・世代・権限へ束縛し、結果の前後で再認可。
- CSP に `worker-src`, `child-src`, `manifest-src`, `prefetch-src` を追加。
  WebRTC / Worker / clipboard / geolocation / media は shim でも隠す。
- WebView 再利用時に history / form data を消去。renderer crash 時は
  入力を解放し、Reload で WebView を再生成。
- Release APK 0.1.0-beta.3 を G8341 に新規インストール。
  既定 UI は「パッケージ名 · 接続状態 · 操作可能」と `☰` のみ。
  開発者モードは既定で無効で、有効化するとログが表示される。
- 実機で `TAP left` を含む入力到達は Beta.2 の Release で確認済み。
  Beta.3 は UI 起動とパッケージ承認まで確認。
- VN/FX の本家ソースは `docs/16-source-provenance.md` に記録。
  互換性分類は `docs/15-parity-matrix.md`。

### 11.5.12 Input-first Box UI と Back ナビゲーション（0.1.0-beta.7）

- 常設ツールバー・接続バー・フローティング管理ボタンを廃止し、WebView を
  全面表示。G8341 の Input 画面で WebView が `[0,75][1080,1855]` を占める
  ことを確認。
- Android 標準 Back で管理画面を表示し、再度 Back で Input へ戻ることを
  G8341（Android 14 / API 34）で確認。
- 管理画面の開閉前後で `loaded ...` / `session started` / `page ready` が
  再出力されず、WebView・セッションが維持されることを確認。
- 管理画面表示中は `hostDialogOpen` と前面状態によりパッケージ入力を遮断。
  保持入力は解放される。
- 管理画面を 1080×1240 に縮小した画面でも表示・スクロールできることを確認
  （`captures/box-small-screen.png`）。
- Input-first 配置で VN メイン画面を再比較。支配色は本家と同じ `#2E3440`
  （`captures/compare-vn-inputfirst.png`）。
- 管理画面の証跡: `captures/box-beta7-management.png`,
  `captures/box-beta7-management.xml`。
- IME 表示中の Back、ネイティブダイアログ、ファイル選択、共有画面との
  組み合わせは未検証。
- LG WING 実機は未使用。小型画面は `wm size 1080x1240` で確認し、
  実機確認とは区別する。

### 11.5.13 W2In-Pads v0.2.1 package acceptance

- Downloaded `VN.w2in` (25,468 bytes) and `FX.w2in` (23,717 bytes) from the
  W2In-Pads v0.2.1 pre-release. SHA-256 matched its `SHA256SUMS.txt`.
- Both are accepted by the current `PackageReader`/`tools inspect`:
  spec 0.1, protocol 1..1, package IDs `dev.w2in.vn` / `dev.w2in.fx`,
  version 0.2.1.
- Both are **unsigned** and have no `icon` field. The approval UI must show
  them as unsigned; they are not rejected for that reason.
- On-device import on A142 was not completed: the DocumentsUI file picker
  could not be navigated to the downloaded files through ADB in this session.
  This is an environment/UI automation limitation, not a package rejection.
- Therefore this is package-format compatibility, not a completed end-to-end
  runtime compatibility test.

## 11.6 ソケット / プロセス確認

- Display の `127.0.0.1:3390` が LISTEN。
- W2IN プロセスと Display が同時に存在し、TCP 接続が確立。
- Display の logcat に
  `tcp input client connected (untrusted, RDP only)` を確認。

## 11.7 証跡の限界

- Display の受信ログは、**Display の入力ハンドラがイベントを受理・解釈した**
  ことの証明であり、**RDP ワイヤへ注入された**ことの証明ではない。
- 実 RDP セッションへの E2E は未実施。既存の RDP / コンソールセッションを
  切断しない方針のため、専用の検証ホストまたは VM を用意する。
- 承認・権限の実機証跡は G8341 で取得した。A142 の承認フローは
  パッケージ導入時に同じ UI が出るところまで確認した。
- VN/FX はパッケージ側の自己テストで操作経路を駆動している。
  VN/FX 本体との操作感の並置比較はまだ完全ではない。
- 権限剥奪時の保持入力解放は JVM テストで固定している。実機での
  剥奪→入力拒否の証跡はまだ限定的。
- `grant_all` / `selftest` / `disconnect_test` / `eval_js` は
  debug source set 専用。release には経路が無い。

## 11.8 再現手順（要約）

1. `.\gradlew.bat :runtime-core:test :transport-legacy:test`
2. `.\gradlew.bat :tools:run --args="build packages/sample dist/sample.w2in --key tools/keys/dev.w2in.sample.private --key-id dev.w2in.sample"`
3. （Beta.2 当時）`dist/sample.w2in` を `app/src/main/assets/sample.w2in` にコピー。
   v0.1.0-beta.9 以降は同梱しないため、この手順は不要。APK 起動後に
   `.w2in` を取り込む。
4. `.\gradlew.bat :app:assembleDebug`
5. `adb install -r app/build/outputs/apk/debug/app-debug.apk`
6. Display を起動 → W2IN を起動
7. debug APK のみ: `grant_all` / `selftest` / `disconnect_test` /
   `eval_js` の intent extra を利用
8. Display の logcat または画面ログで受信イベントを確認

## 11.9 判定

| 受入項目 | 判定 | 根拠 |
| --- | --- | --- |
| 未変更 WingRDP が W2IN を TCP 入力として認識 | 合格 | `WingPad 接続（TCP）`、hello 受理 |
| 実際の入力到達 | 合格（Display ハンドラまで） | §11.4, §11.5 |
| キー down/up | 合格 | A142 / G8341 |
| 同時押し | 合格 | Shift+A、Ctrl+Alt、Ctrl+Alt+Del |
| 長押し | 合格 | Backspace repeat、長押しドラッグ |
| マウス移動/ボタン/スクロール | 合格 | A142 / G8341 |
| 切断 + 保持入力の解放 | 合格（disconnect フレームの表示は要確認） | §11.4 |
| 権限ゲート・承認 UI | 合格 | §11.5.6 |
| 鍵連続性（TOFU） | 合格 | §11.5.6 |
| origin 分離 | 合格 | §11.5.5 |
| ネットワーク遮断 | 合格 | §11.5.4 |
| VN 参照パッケージ | 合格（機能移植 + 自己テスト + Release で入力到達） | §11.5.2, §11.5.8 |
| FX 参照パッケージ | 合格（機能移植 + 自己テスト + Release で入力到達） | §11.5.3, §11.5.9 |
| 新規ホスト API | 実装・JVM 合格、実機操作は一部未検証 | §11.5.10 |
| セッション切替の bridge 束縛 | 実装済み、実機競合テストは未実施 | §11.5.11, `docs/14-security-review.md` |
| 署名鍵単位の保存・origin 分離 | 合格（G8341 debug フック） | §11.5.11 |
| 製品向け既定 UI / 開発者モード | 合格（Release APK 起動確認） | §11.5.11 |
| Release APK の署名・取込・承認・実行・切替 | 合格 | §11.5.7 |
| Release APK に debug フックが無いこと | 合格 | §11.5.7 |
| RDP セッションへの最終注入 | **代表実機確認済み（2026-12-15、詳細未記録）** | §11.7 + 更新注記 |
| インストール可能 APK | 合格 | `app/build/outputs/apk/debug/app-debug.apk`, `app-release.apk` |
