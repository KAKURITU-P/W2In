# 11. 検証レポート（0.1 Beta）

Status: 実機証跡あり（legacy transport / Display 受信まで）。
**RDP セッションへの最終注入は未検証**。
「コンパイルできた」「ソケットが繋がった」だけでは成功としない方針に従い、
WingRDP Display が実際に受信・解釈したイベント列を証跡とする。

## 11.1 環境

| 項目 | 値 |
| --- | --- |
| 端末 | A142（device codename `Pacman`）、Android 16 / API 36 |
| 画面 | 1084 × 2412、密度 420 dpi |
| ホスト | WingRDP `com.wingrdp.main` 1.4.2（minSdk 28 / target 34） |
| ランタイム | `dev.w2in.reference` 0.1.0-beta.2（debug APK） |
| パッケージ | `dev.w2in.sample` 0.1.1 / `dev.w2in.vn` 0.1.0 / `dev.w2in.fx` 0.1.0 |
| トランスポート | legacy TCP `127.0.0.1:3390` |
| ビルド | JDK 17、Gradle 8.7、AGP 8.4.2、Kotlin 1.9.23、SDK 34 |

A142 は **LG WING ではない**。manufacturer/brand は端末情報で空、
model は `A142`、device は `Pacman`、product は `PacmanJPN`。
端末シリアルは文書・証跡から除外している。

## 11.2 自動テスト（JVM）

```powershell
.\gradlew.bat :runtime-core:test :transport-legacy:test --console=plain
```

すべて成功。主なテスト:

- `InputLedgerTest`: 逆順解放、extended の区別、二重 down/up の冪等性
- `ManifestParserTest`: required/optional、理由の長さ、旧配列形式、
  developer 情報、integrity 任意、未知権限、重複、トラバーサル
- `PackageReaderTest`: ハッシュ不一致、不完全署名、トラバーサル、
  integrity 未列挙、integrity 無しの未署名パッケージ
- `SessionTest`: hello 前の拒否、未宣言/未承認/剥奪の区別、
  未認可入力が transport に転送されないこと、前面/背面、
  bye による実行認可取消、保存の往復、
  **解放 → flush → stop の順序**、切断時の台帳ロールバックと `sent:0`
- `LegacyTcpTransportTest`: hello/config、各フレームの形、
  再接続、`flush` 後の全フレーム書き込み

## 11.3 JSON Schema / パッケージ

```powershell
python tools/validate_schemas.py
```

manifest、protocol の代表メッセージ、preset export の例がすべて成功。

ビルド済みパッケージ:

| パッケージ | ファイル | 署名鍵 |
| --- | --- | --- |
| `dev.w2in.sample` 0.1.1 | `dist/sample.w2in` | `dev.w2in.sample` |
| `dev.w2in.vn` 0.1.0 | `dist/vn.w2in` | `dev.w2in.reference` |
| `dev.w2in.fx` 0.1.0 | `dist/fx.w2in` | `dev.w2in.reference` |

APK: `app/build/outputs/apk/debug/app-debug.apk`。
debug 署名であり、release 署名鍵は未確定。

## 11.4 実機: 入力到達（Display 受信）

以前の制御されたテスト区間（`11ddfc5` 時点のランタイム）で、
未変更 WingRDP Display を起動し、debug のテストフックでセルフテストを
実行した。Display の画面ログ（`captures/display-selftest-uiautomator.xml`）
には次のイベントが記録された。

```
[0:32] ● WingPad 接続（TCP）
[0:32] KEY A sc=0x1E DOWN
[0:32] KEY A sc=0x1E UP
[0:32] KEY Shift(Left) sc=0x2A DOWN
[0:32] KEY A sc=0x1E DOWN
[0:32] KEY A sc=0x1E UP
[0:32] KEY Shift(Left) sc=0x2A UP
[0:32] KEY Ctrl(Left) sc=0x1D DOWN
[0:32] KEY Alt(Left) sc=0x38 DOWN
[0:32] KEY Del sc=0x53 DOWN
[0:32] KEY Del sc=0x53 UP
[0:32] KEY Alt(Left) sc=0x38 UP
[0:32] KEY Ctrl(Left) sc=0x1D UP
[0:32] KEY Enter sc=0x1C DOWN
[0:32] KEY Enter sc=0x1C UP
[0:32] MOUSE dx=24 dy=12
[0:32] TAP left
[0:32] BTN left DOWN
[0:32] MOUSE dx=12 dy=12
[0:32] BTN left UP
[0:32] SCROLL dx=0 dy=-120
[0:32] SCROLL dx=0 dy=120
[0:32] UNICODE 'W' (U+0057)
[0:32] UNICODE '2' (U+0032)
[0:32] UNICODE 'I' (U+0049)
[0:32] UNICODE 'N' (U+004E)
[0:32] UNICODE cp=32
[0:32] UNICODE 'テ' (U+30C6)
[0:32] UNICODE 'ス' (U+30B9)
[0:32] UNICODE 'ト' (U+30C8)
[0:32] Disp タッチ ON
[0:32] KEY Backspace sc=0x0E DOWN
[0:32] KEY Backspace sc=0x0E UP  （×3）
[0:32] BTN left DOWN
[0:32] MOUSE dx=16 dy=16
[0:32] BTN left UP
```

これで次を確認した。

- キー down/up と同時押し（Shift + A、Ctrl + Alt + Del、Enter）
- マウス移動（W2IN の 12,12 が Display 側で 24,12 として受信され、
  ×2 の慣例と一致）
- 左クリック（tap）とボタン保持 + 移動 + 解放（ドラッグ）
- 垂直ホイール（-120 / +120）
- Unicode（ASCII と日本語、空白）
- Display タッチのトグル
- 長押し repeat（Backspace ×3）と長押しドラッグ

## 11.5 実機: 切断時の保持入力解放

同じく以前の制御区間で、A・Shift・左ボタンを保持したまま切断する
テストを実行した（`captures/display-disconnect-uiautomator.xml`）。

```
[0:38] ● WingPad 接続（TCP）
[0:38] KEY A sc=0x1E DOWN
[0:38] KEY Shift(Left) sc=0x2A DOWN
[0:38] BTN left DOWN
[0:38] KEY Shift(Left) sc=0x2A UP
[0:38] KEY A sc=0x1E UP
[0:38] BTN left UP
[0:38] {"t":"disconnect"}
[0:38] ● WingPad 切断（TCP）
```

確認できたこと:

- 解放は**後から押した順**（Shift → A → ボタン）。
- 解放フレームが `disconnect` より**前**に届いている。
- `disconnect` の後に TCP が閉じている。
- 押下が残らない（Display 側に UP が記録されている）。

証跡は UI ダンプ `captures/display-disconnect-uiautomator.xml` を保持する。
（画面スクリーンショットは個人情報を含み得るためリポジトリに含めない。）

## 11.6 現在のランタイムの再検証状況

0.1.0-beta.2 は権限モデル、セッション有効性ゲート、パッケージ別 origin、
承認 UI、鍵連続性を追加した。JVM テストとビルドは成功しているが、
**A142 がセキュアロック状態**にあり、新しい UI フローの実機再検証は
ロック解除待ちである。

- `locksettings set-disabled true` は設定値を変えるが、既に表示中の
  keyguard / bouncer は解除しなかった。
- 端末は `AlternateBouncerView`（PIN 入力）を表示しており、
  PIN は取得していない。
- したがって、§11.4 / §11.5 の証跡を「現在の権限ゲートを含む証跡」と
  して流用してはならない。
- 実機のロック解除、または再起動の許可が得られた時点で、
  selftest / disconnect test / VN / FX を再実行する。

## 11.7 ソケット / プロセス確認

以前の制御区間で確認した内容:

- Display の `127.0.0.1:3390` が LISTEN
  （`/proc/net/tcp6` に v4-mapped `0D3E` として表示）。
- W2IN プロセスと Display が同時に存在し、両方向の ESTABLISHED
  エントリを確認。
- Display の logcat に
  `tcp input client connected (untrusted, RDP only)` を確認。

## 11.8 証跡の限界

- Display の画面ログは、RDP セッションが無いときに
  `formatEvent(json)` で受信イベントを表示したものである。
  これは **Display の入力ハンドラがイベントを受理・解釈した**ことの
  証明であり、**RDP ワイヤへ注入された**ことの証明ではない。
- 実 RDP セッションへの E2E は未実施。ホストの Windows RDP
  (TermService) は 3389 で待ち受けているが、既存コンソール
  セッションを切断するため、今回の検証では使っていない。
- 以前のセルフテストはテスト専用フックで権限ダイアログを省略している。
  現在の版ではそのフックは debug source set にだけ存在する。
- 実機テスト前にユーザーが手動操作した区間があるため、`logcat` を
  クリアし、制御したテストだけを上記に採用した。
- 現在の端末ロック設定は検証後に元へ戻す。
- VN/FX の実機操作互換は未検証（ロック解除待ち）。

## 11.9 再現手順（要約）

1. `.\gradlew.bat :runtime-core:test :transport-legacy:test`
2. `.\gradlew.bat :tools:run --args="build packages/sample dist/sample.w2in --key tools/keys/dev.w2in.sample.private --key-id dev.w2in.sample"`
3. `dist/sample.w2in` を `app/src/main/assets/sample.w2in` にコピー
4. `.\gradlew.bat :app:assembleDebug`
5. `adb install -r app/build/outputs/apk/debug/app-debug.apk`
6. Display を起動 → W2IN を起動
7. debug APK のみ: セルフテスト / 切断テストを intent extra で実行
8. Display のログを `uiautomator dump` で取得し、上記の行を確認

## 11.10 判定

| 受入項目 | 判定 | 根拠 |
| --- | --- | --- |
| 未変更 WingRDP が W2IN を TCP 入力として認識 | 合格（以前の版） | `WingPad 接続（TCP）`、hello 受理 |
| 実際の入力到達 | 合格（Display ハンドラまで、以前の版） | §11.4 |
| キー down/up | 合格（以前の版） | §11.4 |
| 同時押し | 合格（以前の版） | Shift+A、Ctrl+Alt+Del |
| 長押し | 合格（以前の版） | Backspace ×3、長押しドラッグ |
| マウス移動/ボタン/スクロール | 合格（以前の版） | §11.4 |
| 切断 + 保持入力の解放 | 合格（以前の版） | §11.5 |
| 権限ゲート・承認 UI | JVM テスト合格、実機再検証待ち | §11.6 |
| VN/FX 参照パッケージ | ビルド・スキーマ合格、実機検証待ち | §11.3 |
| RDP セッションへの最終注入 | **未検証** | §11.8 |
| インストール可能 APK | 合格 | `app/build/outputs/apk/debug/app-debug.apk` |
