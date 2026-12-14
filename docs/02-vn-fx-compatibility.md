# 02. VN / FX 互換性マトリクス

> **注**: この文書は 0.1.0 時点の記録である。0.2.0 の忠実移植・比較・残存差異は
> [`17-vn-fx-faithful-port.md`](17-vn-fx-faithful-port.md) を参照。

目的: W2IN の参照パッケージで VN/FX の操作感をどこまで再現するかを
切り分ける。ここに挙げた差異は Runtime の例外ではなく、
パッケージ側の実装で吸収する。

凡例: ◯ = 実装済み、△ = 部分実装 / 設計判断が必要、— = 対象外。

## 2.1 入力機能

| 機能 | VN | FX | W2IN 0.1 | 備考 |
| --- | --- | --- | --- | --- |
| キー down/up | ◯ | ◯ | ◯ | Set-1 スキャンコード |
| 同時押し（修飾キー） | ◯ | ◯ | ◯ | 明示的な down/up |
| キーコード表 | 独自 | 独自 | SDK `codes` | パッケージが選択 |
| Unicode テキスト | ◯ | ◯ | ◯（BMP のみ） | `input.text` |
| マウス移動 | ◯ | ◯ | ◯ | ±2048 / メッセージ |
| 左/右クリック | ◯ | ◯ | ◯ | `left`/`right` |
| ドラッグ（ボタン保持） | ◯ | ◯ | ◯ | button down → move → up |
| 垂直ホイール | ◯ | ◯ | ◯ | ±1200 / メッセージ |
| 水平ホイール | △ | ◯ | ◯ | VN は限定 |
| Display タッチ | ◯ | ◯ | ◯ | `input.display-touch`（ホスト拡張） |
| 切断要求 | ◯ | ◯ | ◯ | `session.disconnect`（ホスト拡張） |

## 2.2 操作感（ジェスチャ）

| 項目 | VN | FX | W2IN 参照パッケージ |
| --- | --- | --- | --- |
| トラックパッド長押し | 420 ms | 独自 | VN: 420 ms、FX overlay: 500 ms |
| タップ判定 | ≤24 px / ≤280 ms | 独自 | VN: 同値、FX: ≤24 px / ≤280 ms |
| ホイール刻み | ±120 / 34 dp | スクロールモード | 両方: ±120、累積 34 CSS px |
| フリックページング | PageUp/PageDown | なし | VN で実装（260 ms / 60 px） |
| 連打（repeat） | 長押し repeat | 独自 | パッケージ側タイマー（55 ms、420 ms 後） |
| キーリピート速度 | 端末依存 | 端末依存 | OS/Display に委譲（W2IN は repeat を生成しない） |
| 2 本指スクロール | ◯ | スクロールモード | VN: 2 本指、FX: overlay の SCROLL モード |
| ボタン複数エントリ | なし | 最大 3 | FX: tap / long press / double tap |

## 2.3 レイアウト

| 項目 | VN | FX | W2IN |
| --- | --- | --- | --- |
| 実装方式 | XML View | Canvas | HTML/CSS（任意） |
| ステータスバー比 | 0.18 | 上部 2 行 | CSS で自由 |
| 左右分割 | 0.38 / 0.62 | グリッド | CSS で自由 |
| グリッド | なし | 20×24 | FX パッケージで CSS Grid |
| 上 2 行システム領域 | なし | ◯ | FX の system row |
| 1 ボタン複数エントリ | なし | 最大 3 | FX モデルで最大 3 |
| 明暗テーマ | color resource | Canvas 色 | `display.info` + body class |
| フォント | システム | Canvas | 同梱フォントのみ（外部取得不可） |

## 2.4 プリセット / 保存

| 項目 | VN | FX | W2IN 0.1 |
| --- | --- | --- | --- |
| 保存先 | アプリ内 | アプリ内 | `storage.private`（キー/値、合計 256 KiB） |
| export 形式 | `app:"WingRDPad-VN", version:2` | `app:"WingRDPad-FX", version:1` | W2IN canonical + パッケージ独自 |
| インポート | 自形式 | 自形式 | VN: canonical/互換 shortcuts、FX: FX shared JSON |
| VN/FX 形式の取込 | — | — | 参照パッケージで変換（FX は実装、VN は部分） |

FX の `fx-model.js` は `WingRDPad-FX` shared JSON を正規化し、
W2IN canonical と FX shared の両方へ書き出せる。Runtime にアプリ名判定は
入れない。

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
- VN/FX の完全なピクセル一致。CSS による機能互換を目標とする。

## 2.7 参照パッケージの状態

| パッケージ | ソース | ビルド | スキーマ | 実機 |
| --- | --- | --- | --- | --- |
| `packages/vn` | ◯ 機能完全移植 | ◯ `dist/vn.w2in` | ◯ | Release APK で取込・承認・実行、trackpad 入力到達 |
| `packages/fx` | ◯ 機能移植 | ◯ `dist/fx.w2in` | ◯ | G8341 で自己テスト + Display 受信、Release APK で ESC/Enter 到達 |

## 2.8 VN 完全移植（0.1.0）

| 機能 | 状態 |
| --- | --- |
| セーブ/ロード 550 ms 長押し + 進捗表示 | ◯ |
| 長押し・ボタンの触覚フィードバック | ◯ `feedback.haptic` |
| Backlog の上下フリック → PageUp/PageDown | ◯ |
| Trackpad: 1本指移動/タップ/420 ms 長押し、2本指タップ/スクロール、下部左右ボタン | ◯ |
| 5 アクション × 最大 3 スロット | ◯ |
| プリセットの新規/改名/削除/切替 | ◯ |
| VN JSON 形式の入出力（`app`, `version:2`, `presets`） | ◯ |
| 旧フラット JSON の取込 | ◯ |
| ファイル入出力 | ◯ `storage.document`（SAF はホストが仲介） |
| クリップボードへコピー | ◯ `clipboard.write`（書込のみ） |
| 多言語（日本語/英語） | ◯ `display.info` の `uiLanguage` |
| 設定画面 | ◯ |
| ピクセル単位の UI 一致 | △ HTML/CSS で近似 |

## 2.9 FX 機能移植（0.1.0）

| 機能 | 状態 |
| --- | --- |
| 20×24 グリッド、上 2 行システム領域 | ◯ |
| 部品（キー、Trackpad、Trackpad+スクロール） | ◯ |
| 部品サイズ（パレット 17 種） | ◯ |
| 編集モード: 追加、移動、削除、割当 | ◯ |
| 1 部品あたり最大 3 エントリ | ◯ |
| Trackpad: 1本指移動/タップ/長押し、2本指タップ/スクロール、下部左右、右端スクロール帯 | ◯ |
| cursorSpeed / scrollSpeed / naturalScroll | ◯ |
| 複数プリセットの新規/改名/削除/切替 | ◯ |
| FX backup / selected / shared JSON の入出力 | ◯ |
| 既存 system ラベル（旧日本語ラベル含む）の正規化 | ◯ |
| ファイル入出力・クリップボード | ◯ `storage.document`, `clipboard.write` |
| 触覚フィードバック | ◯ `feedback.haptic` |
| ピクセル単位の UI 一致 | △ HTML/CSS で近似 |

`fx-model.js` は DOM 非依存のまま、W2IN Creator から再利用できる。

VN/FX は Runtime の特別扱いを受けない。どちらも通常の `.w2in` として
同じ SDK と同じ権限モデルを使う。
