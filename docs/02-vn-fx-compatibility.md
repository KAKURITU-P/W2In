# 02. VN / FX 互換性マトリクス

目的: W2IN の参照パッケージで VN/FX の操作感をどこまで再現するかを
事前に切り分ける。ここに挙げた差異は Runtime の例外ではなく、
パッケージ側の実装で吸収する。

凡例: ◯ = 再現対象、△ = 部分再現 / 設計判断が必要、— = 対象外。

## 2.1 入力機能

| 機能 | VN | FX | W2IN 0.1 | 備考 |
| --- | --- | --- | --- | --- |
| キー down/up | ◯ | ◯ | ◯ | Set-1 スキャンコード |
| 同時押し（修飾キー） | ◯ | ◯ | ◯ | 明示的な down/up |
| キーコード表 | 独自 | 独自 | SDK `codes` | パッケージが選択 |
| Unicode テキスト | ◯ | ◯ | ◯（BMP のみ） | `text` |
| マウス移動 | ◯ | ◯ | ◯ | ±2048 / メッセージ |
| 左/右クリック | ◯ | ◯ | ◯ | `left`/`right` |
| ドラッグ（ボタン保持） | ◯ | ◯ | ◯ | button down → move → up |
| 垂直ホイール | ◯ | ◯ | ◯ | ±1200 / メッセージ |
| 水平ホイール | △ | ◯ | ◯ | VN は限定 |
| Display タッチ | ◯ | ◯ | ◯ | `input.display-touch` |
| 切断要求 | ◯ | ◯ | ◯ | `session.disconnect` |

## 2.2 操作感（ジェスチャ）

| 項目 | VN | FX | W2IN 参照パッケージ (予定) |
| --- | --- | --- | --- |
| トラックパッド長押し | 420 ms | 独自 | 420 ms を初期値に設定可能 |
| タップ判定 | ≤24 px / ≤280 ms | 独自 | 同値を設定で再現 |
| ホイール刻み | ±120 / 34 dp | スクロールモード | ±120、累積しきい値 34 CSS px |
| フリックページング | PageUp/PageDown | なし | VN パッケージで再現 |
| 連打（repeat） | 長押し repeat | 独自 | パッケージ側タイマー |
| キーリピート速度 | 端末依存 | 端末依存 | OS/Display に委譲（W2IN は repeat を生成しない） |

## 2.3 レイアウト

| 項目 | VN | FX | W2IN |
| --- | --- | --- | --- |
| 実装方式 | XML View | Canvas | HTML/CSS（任意） |
| ステータスバー比 | 0.18 | 上部 2 行 | CSS で自由 |
| 左右分割 | 0.38 / 0.62 | グリッド | CSS で自由 |
| グリッド | なし | 20×24 | CSS Grid で再現可能 |
| 1 ボタン複数エントリ | なし | 最大 3 | パッケージ側データ構造 |
| 明暗テーマ | color resource | Canvas 色 | `prefers-color-scheme` + display.config |
| フォント | システム | Canvas | Web フォントは同梱のみ（外部取得不可） |

## 2.4 プリセット / 保存

| 項目 | VN | FX | W2IN 0.1 |
| --- | --- | --- | --- |
| 保存先 | アプリ内 | アプリ内 | `storage.presets`（キー/値、合計 256 KiB） |
| export 形式 | `app:"WingRDPad-VN", version:2` | `app:"WingRDPad-FX", version:1` | パッケージ独自 + JSON Schema 例 |
| インポート | 自形式 | 自形式 | 自形式（Runtime は関与しない） |
| VN/FX 形式の取込 | — | — | 参照パッケージで変換を実装（次フェーズ） |

VN/FX の export JSON はアプリ名と version を持つ自己記述形式なので、
W2IN パッケージ側で読み替え可能。Runtime にアプリ名判定を入れない。

## 2.5 プロトコル差

| 項目 | VN / FX | W2IN legacy adapter |
| --- | --- | --- |
| hello | `v:1`, `app`, `displayTouch:true` | `v:1`, `app:"wingrdpad-w2in"`, `displayTouch` |
| 認証 | なし | なし（legacy の制約） |
| ack | なし | なし（Runtime 内の同期 ack のみ） |
| 再接続 | 独自 | 指数バックオフ + 手動 retry |
| 押下解放 | アプリ任せ | 台帳 + flush で保証 |

## 2.6 再現しないもの

- Android ネイティブの入力注入（VN/FX の一部機能）。W2IN は
  `untrusted` 経路のみを使う。
- Binder / LocalSocket の信頼経路。Runtime Core の対象外。
- VN/FX の内部データ構造そのもの。互換は「操作結果」で評価する。
