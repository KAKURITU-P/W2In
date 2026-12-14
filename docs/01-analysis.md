# 01. 既存実装の調査

対象: WingRDP (v1.4.2)、WingRDPad-VN、WingRDPad-FX、SWingRDP。
調査は読み取り専用のクローンで行い、既存リポジトリは変更していない。

## 1. WingRDP (Display / main-client)

### 1.1 入力経路は 2 つ

WingRDP には入力パッドから RDP セッションへ入力を渡す経路が 2 本ある。

1. **公式パッド (WingPad)**: `PadInputService` を使う Binder / 抽象
   LocalSocket 経路。信頼済みクライアントとして扱われ、Android 側への
   入力注入も許可され得る。
2. **カスタム入力クライアント**: `InputServer` が
   `127.0.0.1:3390` で待ち受ける TCP + 行区切り JSON。**常に untrusted**
   で、RDP セッションだけを操作でき、Android へは注入できない。

W2IN の legacy adapter は (2) を使う。既存 WingRDP を変更せずに済み、
「unmodified WingRDP がそのまま使える」という受け入れ条件に一致する。

### 1.2 `InputServer` の性質

`main-client/src/main/java/com/wingrdp/main/InputServer.kt`:

- `ServerSocket` を IPv4 loopback にだけ bind（`InetAddress` は
  `127.0.0.1`）。IPv6 では待ち受けない。
- backlog は 1。実質 1 クライアントのみ。
- 接続直後にサーバーから `config` を 1 回送る。認証・ack・再送はない。
- 受信は 1 行ずつ。前後空白を trim し、空行は無視。
- 不正 JSON はログに出すだけで切断はしない。
- 切断時にサーバー側が押下キーを自動解放することは**ない**。
  クライアントが責任を持つ必要がある。

`MainActivity` 側の `onEvent(json, trusted)` がイベントを RDP に適用する。
RDP セッションが無いときは、受信イベントを
`formatEvent(json)` の形式で画面ログに追記する。この挙動が、実機で
「入力が実際に届いたか」を RDP なしで観測できる根拠になっている。

### 1.3 プロトコルの正本

`docs/INPUT_PROTOCOL.md` に全イベントが文書化されている。要点:

- 最初のフレームは `hello`。`v:1`、`app`、`displayTouch`。
- 以降は `key`, `tapmod`, `unicode`, `mouse`, `tap`, `btn`, `scroll`,
  `display_touch`, `disconnect`。
- `key` の `sc` は Windows Set-1 スキャンコード。`e` は extended、
  `c/s/a/w` は Ctrl/Shift/Alt/Win の同時押しフラグ。
- Display は key down 時に修飾フラグを先に押し、key up 時にキーを
  離してから修飾キーを離す。
- `mouse` の `dx/dy` はクライアントが相対移動量をそのまま送る。
  Display 側が `SENSITIVITY=2` を掛ける。W2IN の Runtime/legacy adapter は
  追加の倍率を適用しない。
- `tap`/`btn` のボタンは `left`/`right` のみ。
- `scroll` は `dx/dy`（水平/垂直）。
- `display_touch` は Display 側のタッチ入力を有効化するトグル。

### 1.4 `config`

接続直後に 1 回だけ届く。`uiLanguage`, `keyboardLayout`, `theme`,
`cursorSpeed`, `scrollSpeed`, `naturalScroll`, `scrollInertia`。
W2IN はこれを `display.config` としてパッケージへ転送するだけで、
値の意味を再定義しない。

## 2. WingRDPad-VN

- 実装: Android View (XML レイアウト) + Kotlin。HTML/CSS/JS は無い。
- 明暗テーマは color resource。描画は View。
- 独自の長押し判定、タップ判定、ホイール刻み、フリックページングを持つ。
- プリセットの import/export は JSON
  (`{"app":"WingRDPad-VN","version":2,...}`)。
- 入力送信は WingRDP の legacy TCP プロトコル（`hello` v1,
  `displayTouch:true`, app id `wingrdpad-vn`）。

主な操作パラメータ（実装から読み取った値）:

| 項目 | 値 |
| --- | --- |
| Save/Load の長押し | 550 ms |
| トラックパッド長押し | 420 ms |
| タップ判定 | 24 px 以内 / 280 ms 以内 |
| ホイール 1 ノッチ | ±120、34 dp ごと |
| フリック | PageUp / PageDown |
| レイアウト比 | ステータスバー 0.18、左 0.38 / Forward 0.62 |

## 3. WingRDPad-FX

- 実装: 全面 Canvas 描画。HTML/CSS/JS は無い。
- 20×24 のグリッド。上部 2 行はシステム領域。
- `TRACKPAD` / `TRACKPAD_SCROLL` のモード切替。
- 1 ボタンに最大 3 エントリ（キー/テキスト/マクロ等）。
- プリセット export は
  `{"app":"WingRDPad-FX","version":1,"activePreset":...,"presets":...}`。
- CSS 資産を持たないため、見た目の再現は W2IN 側で行う必要がある。
- 入力送信は VN と同じ legacy TCP（app id `wingrdpad-fx`）。

## 4. SWingRDP

- legacy TCP 経路は opt-in。既定では使わない。
- 認証なし、IPv4 loopback のみ、という制約は WingRDP と同じ。
- Binder 経路を前提とした設計で、TCP は互換用の抜け道という位置づけ。

W2IN の Runtime Core は Android 依存を持たないため、SWingRDP 側でも
APK 仮想化なしに同じコアを再利用できる（`docs/08-architecture.md`）。

## 5. 調査から得た設計制約

1. **プロトコルは実装非依存に文書化する。** legacy TCP は W2IN の
   標準ではなく、あくまで WingRDP 互換アダプタ。
2. **押下台帳は必須。** Display は切断時に解放しない。ブリッジ側が
   down を up に戻す責任を持つ。
3. **認証はブリッジより上で行う。** legacy TCP 自体に認証が無いため、
   パッケージ承認・権限・セッション認証は Runtime が担う。
4. **RDP 資格情報をパッケージに渡さない。** Display の config だけを
   転送し、RDP 認証情報には触れない。
5. **VN/FX の互換は「操作感」の再現であり、コード移植ではない。**
   パッケージ固有の例外を Runtime に入れない。
