# 08. 参照アーキテクチャ

Status: Beta。`W2IN Box` の実装構成と、SWingRDP などへの
再利用境界を示す。

Class: **Informative / implementation note** (W2IN Box reference
architecture). See `spec/CONVENTIONS.md`.

W2IN 本体は Input 非依存の平台である。公式 VN/FX は
[W2In-Pads](https://github.com/KAKURITU-P/W2In-Pads) が開発・配布し、
Runtime から見れば第三者 Input と同じ通常の `.w2in` として動く。

## 8.1 モジュール

```
┌────────────────────────────────────────────────────────────┐
│ app (Android)                                              │
│  MainActivity  UI / 承認 / 権限 / ログ                     │
│  PackageStore  検証済みパッケージの展開                    │
│  WebRuntime    WebView / AssetLoader / CSP / JS bridge     │
│  PrefsPackageStorage                                       │
└───────────────┬───────────────────────────────┬────────────┘
                │                               │
┌───────────────▼──────────────┐  ┌─────────────▼────────────┐
│ runtime-core (pure Kotlin)   │  │ sdk/w2in-sdk.js          │
│  Manifest / PackageReader    │  │  window.W2IN             │
│  Session / InputLedger       │  │  (runtime が配信)        │
│  Protocol / Ed25519          │  └──────────────────────────┘
│  InputTransport (interface)  │
│  PackageStorage (interface)  │
│  HostServices (interface)    │
└───────────────┬──────────────┘
                │
┌───────────────▼──────────────┐
│ transport-legacy             │
│  LegacyTcpTransport          │
│  127.0.0.1:3390 / JSON lines │
└───────────────┬──────────────┘
                │
┌───────────────▼──────────────┐
│ WingRDP Display (unmodified) │
│  InputServer → RDP session   │
└──────────────────────────────┘
```

`runtime-core` は Android API に依存しない（`org.json` のみ）。
JVM 上で単体テストでき、SWingRDP のような別ホストにもそのまま載る。
`app` だけが WebView・ファイル・UI を持つ。

## 8.2 実行時の流れ

1. **起動**: `PackageStore` が導入済みパッケージの現行版を読み込む。
   何も無ければ管理画面を開き、`.w2in` の取り込みを案内する
   （同梱サンプルは v0.1.0-beta.9 で廃止）。
2. **選択**: ユーザーがパッケージを選び、開発者の主張・ランタイム検証情報・
   要求権限を確認する。
3. **セッション生成**: `W2inSession(identity, declaredPermissions,
   approvedPermissions, transport, storage, listener, viewport)`。
4. **トランスポート接続**: `LegacyTcpTransport.start()` →
   `hello` 送信 → `config` 受信。`display.info` が承認済みの場合だけ
   `display.config` イベントとして公開する。
5. **WebView ロード**: `https://p-<hash>.w2in.local/content/index.html`。
   パッケージごとに別 origin。`sdk.js` が `client.hello` を送信。
6. **入力**: JS → `W2INNative.post` → `Session.handleWebMessage`
   → セッション/引数/宣言/承認/実装/接続の検証 → 台帳 →
   `InputTransport.send` → legacy frame。未認可なら転送しない。
7. **終了**: 解放 → flush → stop。WebView 破棄。

## 8.3 押下台帳

`InputLedger` は key（スキャンコード + extended）とボタンを保持する。

- down は冪等。上限（キー 16、ボタン 2）超過は `INVALID_ARGUMENT`
  (`input_limit`)。
- up は保持していない場合無視。
- 一括解放は「キーを後ろから、次にボタンを後ろから」。
- 送信失敗時は台帳をロールバックし、`NOT_CONNECTED`。
- トランスポートが切断済みなら台帳だけ破棄し、`input.released` に
  `sent:0` を記録する（再送しない）。

`Session.releaseAll` は解放イベントを送り、`input.released` に
`count` と `sent` を入れる。`sent` は実際に送れた数であり、
「解放したつもり」を避ける。

## 8.4 WebView サンドボックス

`WebRuntime` の要点:

- オリジンは `https://p-<sha256(storageSubject)[0..16]>.w2in.local`。
  `storageSubject` はパッケージ ID と trust identity（署名鍵指紋、未署名は
  install ID）の合成であり、パッケージごとに別 origin になる。
  `localStorage` などの origin 単位の状態は共有されない。
- `shouldInterceptRequest` はパッケージルートを配信する。`entry` と資産は
  任意の安全な相対パスに置ける。`.w2in/`、`META-INF/`、`__w2in/` とルートの
  予約ファイルは配信しない。URL デコード後に canonical path を検証する。
  `/__w2in/sdk.js` は予約パスとして SDK を返す。`WebViewAssetLoader` は
  使っていない。
- `settings.cacheMode = LOAD_NO_CACHE`、DOM storage は有効、
  データベースは無効。Cookie は拒否。
- ナビゲーションは同一パッケージ origin のみ許可。
  `file://`、`content://`、`javascript:`、外部 URL は拒否。
- CSP: `default-src 'self'` を基本に、self の script/style/img/font と
  `connect-src 'none'`、`frame-src 'none'`、`object-src 'none'`。
- JS bridge は `W2INNative.post(json)` と `log(text)` だけ。
- ファイル選択、カメラ/マイク、位置情報、ネイティブ JS ダイアログは拒否。
  HTML `<dialog>` は許可する。さらに HTML 配信時にランタイム所有の
  shim を先頭へ注入し、`navigator.clipboard` / `geolocation` /
  `mediaDevices` / `getUserMedia` と copy/cut/paste の `execCommand` を
  無効化する（多層防御）。
- 画面回転・マルチウィンドウで `viewport.changed` を送る。
- `grant_all` などのテストフックは debug source set にだけ存在し、
  release には intent 経路が無い。

## 8.5 トランスポート境界

`InputTransport` は 4 メソッドだけの狭い接口:

```kotlin
interface InputTransport {
    val kind: String
    val state: TransportState
    fun start(listener: Listener)
    fun stop()
    fun retryNow() {}
    fun send(event: InputEvent): Boolean
    fun flush(timeoutMs: Long): Boolean = true
}
```

これ以上抽象化しない。W2IN の標準トランスポートは未定であり、
Beta では legacy TCP だけを実装する。将来の transport は
`kind` を変えて追加できる。

`HostServices` は OS 固有の UI・文書選択・触覚・クリップボード・共有を
抽象化する。`runtime-core` は Android 型を参照せず、`W2IN Box` 側が
`storage.document`, `feedback.haptic`, `clipboard.write`, `system.share`
を実装する。非対応ホストは `NOT_SUPPORTED` を返す。

## 8.6 SWingRDP への再利用

再利用するもの:

- `runtime-core`（manifest、package、session、ledger、署名）
- `sdk/w2in-sdk.js` と `.d.ts`
- `schemas/` と仕様

ホスト側で差し替えるもの:

- パッケージ展開先（Android 以外のファイル API）
- WebView（または別の HTML レンダラ）
- トランスポート（SWingRDP の入力 API に合わせた adapter）

APK 仮想化や Android 互換レイヤは不要。`runtime-core` が
Android クラスを参照しないことが条件で、テストで担保する。

VN/FX はランタイムの分岐ではなく、通常の `.w2in` パッケージとして実装する。
FX の `fx-model.js` は DOM に依存せず、W2IN Creator が同じグリッド・プリセット
変換コードを再利用できる。Creator は `docs/12-vn-fx-ports.md` を参照。

## 8.7 設計上の非目標

- 汎用プラグイン機構（権限は列挙型で固定）。
- パッケージ間通信。
- ランタイム内での UI フレームワーク提供。
- VN/FX 固有の分岐。互換はパッケージ側で吸収する。
