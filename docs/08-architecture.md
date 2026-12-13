# 08. 参照アーキテクチャ

Status: Beta。`WingRDPad-W2IN` の実装構成と、SWingRDP などへの
再利用境界を示す。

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

1. **起動**: `PackageStore` が同梱サンプルを検証・展開。
2. **選択**: ユーザーがパッケージを選び、要求権限を確認。
3. **セッション生成**: `W2inSession(identity, requested, granted,
   transport, storage, listener, viewport)`。
4. **トランスポート接続**: `LegacyTcpTransport.start()` →
   `hello` 送信 → `config` 受信 → `display.config` イベント。
5. **WebView ロード**: `https://w2in.local/content/index.html`。
   `sdk.js` が `client.hello` を送信。
6. **入力**: JS → `W2INNative.post` → `Session.handleWebMessage`
   → 検証 → 台帳 → `InputTransport.send` → legacy frame。
7. **終了**: 解放 → flush → stop。WebView 破棄。

## 8.3 押下台帳

`InputLedger` は key（スキャンコード + extended）とボタンを保持する。

- down は冪等。上限（キー 16、ボタン 2）超過は `input_limit`。
- up は保持していない場合無視。
- 一括解放は「キーを後ろから、次にボタンを後ろから」。
- 送信失敗時は台帳をロールバックし、`transport_unavailable`。
- トランスポートが切断済みなら台帳だけ破棄（再送しない）。

`Session.releaseAll` は解放イベントを送り、`input.released` に
`count` と `sent` を入れる。`sent` は実際に送れた数であり、
「解放したつもり」を避ける。

## 8.4 WebView サンドボックス

`WebRuntime` の要点:

- オリジンは `https://w2in.local` 固定。`WebViewAssetLoader` で
  `content/` のみをマップ。
- `settings.cacheMode = LOAD_NO_CACHE`、JS/DOM storage は必要最小限。
- ナビゲーションは同一オリジンの `content/` 配下のみ許可。
  `file://`、`content://`、`javascript:`、外部 URL は拒否。
- CSP: `default-src 'none'` を基本に、self の script/style/img/font と
  `connect-src 'none'`。
- JS bridge は `W2INNative.post(json)` と `log(text)` だけ。
- 画面回転・マルチウィンドウで `viewport.changed` を送る。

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

## 8.7 設計上の非目標

- 汎用プラグイン機構（権限は列挙型で固定）。
- パッケージ間通信。
- ランタイム内での UI フレームワーク提供。
- VN/FX 固有の分岐。互換はパッケージ側で吸収する。
