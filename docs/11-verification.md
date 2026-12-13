# 11. 検証レポート（0.1 Beta）

Status: 実機検証あり。**RDP セッションへの最終注入は未検証**。
「コンパイルできた」「ソケットが繋がった」だけでは成功としない方針に従い、
WingRDP Display が実際に受信・解釈したイベント列を証跡とする。

## 11.1 環境

| 項目 | 値 |
| --- | --- |
| 端末 | LG WING `A142`（シリアル `00053245B000332`） |
| Android | 16（API 36） |
| 画面 | 1084 × 2412、密度 420 dpi |
| ホスト | WingRDP `com.wingrdp.main` 1.4.2（minSdk 28 / target 34） |
| ランタイム | `dev.w2in.reference` 0.1.0-beta.1（APK 2,681,350 bytes） |
| パッケージ | `dev.w2in.sample` 0.1.0（`dist/sample.w2in` 10,318 bytes、署名済み） |
| トランスポート | legacy TCP `127.0.0.1:3390` |
| ビルド | JDK 17、Gradle 8.7、AGP 8.4.2、Kotlin 1.9.23、SDK 34 |

## 11.2 自動テスト（JVM）

```powershell
.\gradlew.bat :runtime-core:test :transport-legacy:test --console=plain
```

すべて成功。主なテスト:

- `InputLedgerTest`: 逆順解放、extended の区別、二重 down/up の冪等性
- `ManifestParserTest`: 不正 protocol 範囲、entry の `content/` 外、
  未知権限、重複権限、トラバーサル
- `PackageReaderTest`: ハッシュ不一致、不完全署名、トラバーサル、
  integrity 未列挙、許可外レイアウト
- `SessionTest`: hello 前の拒否、権限拒否、保存の往復、
  **解放 → flush → stop の順序**、切断時の台帳ロールバック
- `LegacyTcpTransportTest`: hello/config、各フレームの形、
  再接続、`flush` 後の全フレーム書き込み

`flush` の追加後、`session.disconnect` が
`send → send → send → flush → stop` の順で実行されることを
テストで固定した（`flushesReleasedInputBeforeDisconnecting`）。

## 11.3 実機: 入力到達（セルフテスト）

APK をインストールし、WingRDP Display を起動した状態で:

```powershell
adb -s 00053245B000332 shell am start -n dev.w2in.reference/.MainActivity --ez grant_all true --ez selftest true
```

W2IN 側ログ:

```
[state] transport=CONNECTED
[web] session ready: proto 1 caps=input.display-touch,input.keyboard,...
[web] config: layout=auto theme=auto naturalScroll=false
self-test PASSED (session 603cddc4)
```

WingRDP Display の受信ログ（`captures/display-selftest-uiautomator.xml`）:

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

これで次を確認した:

- キー down/up と同時押し（Shift + A、Ctrl + Alt + Del、Enter）
- マウス移動（W2IN の 12,12 が Display 側で 24,12 として受信され、
  ×2 の慣例と一致）
- 左クリック（tap）とボタン保持 + 移動 + 解放（ドラッグ）
- 垂直ホイール（-120 / +120）
- Unicode（ASCII と日本語、空白）
- Display タッチのトグル
- 長押し repeat（Backspace ×3）と長押しドラッグ

## 11.4 実機: 切断時の保持入力解放

意図的に A・Shift・左ボタンを保持したまま切断するテスト:

```powershell
adb -s 00053245B000332 shell am start -n dev.w2in.reference/.MainActivity --ez grant_all true --ez disconnect_test true
```

W2IN 側ログ:

```
[web] disconnect test: holding A, Shift, left button
[info] released 3 held inputs (session.disconnect)
[web] disconnect test: release and disconnect requested
[web] native released 3 input(s): session.disconnect
[state] transport=DISCONNECTED detail=stopped
```

WingRDP Display の受信ログ（`captures/display-disconnect-uiautomator.xml`）:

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

スクリーンショット: `captures/display-receipt-disconnect.png`。

## 11.5 ソケット / プロセス確認

- Display の `127.0.0.1:3390` が LISTEN（`/proc/net/tcp6` に
  v4-mapped `0D3E` として表示）。
- W2IN プロセス（`dev.w2in.reference`）と Display
  （`com.wingrdp.main`）が同時に存在し、両方向の ESTABLISHED
  エントリを確認。
- Display の logcat に
  `tcp input client connected (untrusted, RDP only)` を確認。

## 11.6 証跡の限界

- Display の画面ログは、RDP セッションが無いときに
  `formatEvent(json)` で受信イベントを表示したものである。
  これは **Display の入力ハンドラがイベントを受理・解釈した**ことの
  証明であり、**RDP ワイヤへ注入された**ことの証明ではない。
- 実 RDP セッションへの E2E は未実施。ホストの Windows RDP
  (TermService) は 3389 で待ち受けているが、既存コンソール
  セッションを切断するため、今回の検証では使っていない。
- セルフテストは `grant_all`（テスト専用）で権限ダイアログを
  省略している。UI 同意フローは別途手動で確認したが、自動証跡は
  取得していない。
- 実機テスト前にユーザーが手動操作した区間があるため、
  `logcat` をクリアし、制御したテストだけを上記に採用した。
  Display の画面ログには 00:30 の手動操作も残っている。
- 端末のロック画面は検証のため一時的に無効化し、検証後に
  `locksettings set-disabled false` で戻した（`get-disabled=false` を確認）。
- バックグラウンド freezer を検証中だけ無効化し、検証後に
  `settings delete global cached_apps_freezer` で戻した
  （`settings get` が `null` を返すことを確認）。

## 11.7 再現手順（要約）

1. `.\gradlew.bat :runtime-core:test :transport-legacy:test`
2. `.\gradlew.bat :tools:run --args="build packages/sample dist/sample.w2in --key tools/keys/dev.w2in.sample.private --key-id dev.w2in.sample"`
3. `dist/sample.w2in` を `app/src/main/assets/sample.w2in` にコピー
4. `.\gradlew.bat :app:assembleDebug`
5. `adb install -r app/build/outputs/apk/debug/app-debug.apk`
6. Display を起動 → W2IN を起動
7. セルフテスト / 切断テストを intent extra で実行
8. Display のログを `uiautomator dump` で取得し、上記の行を確認

## 11.8 判定

| 受入項目 | 判定 | 根拠 |
| --- | --- | --- |
| 未変更 WingRDP が W2IN を TCP 入力として認識 | 合格 | `WingPad 接続（TCP）`、hello 受理 |
| 実際の入力到達 | 合格（Display ハンドラまで） | §11.3 の受信ログ |
| キー down/up | 合格 | §11.3 |
| 同時押し | 合格 | Shift+A、Ctrl+Alt+Del |
| 長押し | 合格 | Backspace ×3、長押しドラッグ |
| マウス移動/ボタン/スクロール | 合格 | §11.3 |
| 切断 + 保持入力の解放 | 合格 | §11.4 |
| RDP セッションへの最終注入 | **未検証** | §11.6 |
| インストール可能 APK | 合格 | `app/build/outputs/apk/debug/app-debug.apk` |
