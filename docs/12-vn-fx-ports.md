# 12. VN / FX 参照パッケージと W2IN Creator

> **注**: この文書は 0.1.0 時点の記録である。0.2.0 では VN/FX を本家ソースから
> 忠実移植し直した。最新の内容は
> [`17-vn-fx-faithful-port.md`](17-vn-fx-faithful-port.md) を参照。

Status: Beta。VN/FX は Runtime の特別扱いを受けない通常の `.w2in` である。

## 12.1 方針

- VN/FX の互換性は**パッケージ側**で吸収する。`W2inSession` に
  `if (packageId == "dev.w2in.vn")` のような分岐を入れない。
- どちらも公式 SDK (`/__w2in/sdk.js`) だけを使う。
- 権限は manifest で宣言し、Runtime の実効権限計算に従う。
- FX のデータモデルは DOM 非依存にし、将来の W2IN Creator が再利用する。

## 12.2 VN パッケージ

`packages/vn/`:

| ファイル | 役割 |
| --- | --- |
| `manifest.json` | 権限（keyboard/pointer/scroll/text/storage/display/document/haptic/clipboard、任意 disconnect） |
| `content/index.html` | VN 画面、マウス画面、設定画面、プリセット/JSON dialog |
| `content/style.css` | 明暗テーマ、レスポンシブ、HTML dialog |
| `content/vn-model.js` | DOM 非依存のキーカタログ・プリセット JSON 変換 |
| `content/app.js` | trackpad、hold、backlog flick、設定、プリセット |

再現する操作:

- Trackpad: 1 本指移動、≤24 px / ≤280 ms タップで左クリック、
  420 ms 長押しで左ボタン保持（ドラッグ可）。
- 2 本指タップで右クリック、2 本指ドラッグでスクロール
  （sensitivity 1.5、natural scroll 対応）。
- 下部左/右半分のボタンは押している間 left/right を保持。
- Backlog ボタン: タップで割当送信、上下フリックで PageUp/PageDown。
- セーブ/ロードは 550 ms 長押しで確定。進捗表示と触覚フィードバック。
- 5 アクション × 最大 3 スロット。修飾キーは down → 通常キー → up の順。
- プリセットの新規/改名/削除/切替。
- VN JSON（`app:"WingRDPad-VN"`, `version:2`）と旧フラット形式の入出力。
- `storage.document` によるファイル入出力、`clipboard.write` によるコピー。
- 日英 UI（`display.info` の `uiLanguage`）。

## 12.3 FX パッケージ

`packages/fx/`:

| ファイル | 役割 |
| --- | --- |
| `manifest.json` | 権限（document/haptic/clipboard、任意 display-touch / disconnect） |
| `content/index.html` | 20×24 グリッド、system row、palette、assign/editor、preset dialog |
| `content/style.css` | グリッド、部品、palette、dialog |
| `content/fx-model.js` | **DOM 非依存**の部品・プリセット・FX shared JSON 変換 |
| `content/app.js` | 描画、入力、trackpad、編集、プリセット、JSON |

再現する操作:

- 20 列 × 24 行。上 2 行はシステム領域（キー、修飾キー）。
- 部品はキー、Trackpad、Trackpad+スクロール。パレットからドラッグして追加。
- 部品をドラッグして移動、タップでラベル/最大 3 エントリを編集、削除。
- 1 部品最大 3 エントリ。修飾キーは down → 通常キー → up の順。
- Trackpad: 1 本指移動/タップ/500 ms 長押し、2 本指タップ/スクロール、
  下部左右クリック、右端スクロール帯。
- `cursorSpeed` / `scrollSpeed` / `naturalScroll` を `display.info` から適用。
- 複数プリセットの新規/改名/削除/切替。
- FX backup / selected / shared JSON の入出力、旧 system ラベルの正規化。
- `storage.document` のファイル入出力、`clipboard.write` のコピー、
  `feedback.haptic` の触覚。
- 編集内容は `storage.private` に自動保存し、起動時に復元。

## 12.4 W2IN Creator への再利用

`fx-model.js` は `window.W2IN_FX_MODEL` として次を提供する。

- `createEmpty()`
- `normalizePreset(raw)`（自形式 / W2IN canonical / FX shared）
- `toW2inPreset(state)` / `toFxShared(state)`
- `buttonAt` / `setButton` / `setEntry` / `removeEntry`
- `normalizeEntry` / `normalizeButton`

Creator はこのモジュールをそのまま読み込み、DOM エディタと
HTML/CSS/JS テンプレート生成だけを追加できる。生成物は Creator 固有の
Runtime 拡張を要求してはならない。

モデルの往復（作成 → エントリ設定 → W2IN/FX 書き出し → 再取込）は
`python tools/fx_model_check.py`（要 `js2py`）で確認できる。

## 12.5 制限

- VN は本家の機能構成を移植済みだが、UI は HTML/CSS による近似で、
  ピクセル一致ではない。
- FX は機能移植済みだが、UI は HTML/CSS による近似で、複数ポインタの
  端ケースや本家 Canvas の見た目とは差がある。
- VN JSON は本家形式（`app`, `version:2`, `presets`）と旧フラット形式を
  取り込むが、未知フィールドは保持しない。
- FX shared JSON は実データの全バリエーションを網羅していない。
  未知の形は `fx-model.js` の `normalizePreset` で拡張する。
- `storage.document` / `feedback.haptic` / `clipboard.write` /
  `system.share` の実機操作証跡は限定的。
- Creator の GUI はまだ無い。モデルと設計だけを用意している。

## 12.6 次の検証

1. [x] `dist/vn.w2in` と `dist/fx.w2in` を W2IN に取り込む（G8341）。
2. [x] Display の受信ログで、VN の 420 ms 長押し・タップ・フリック、
   FX のグリッド・複数エントリ・Trackpad/Scroll を確認する。
3. [ ] VN/FX 本体と W2IN 版を同じ操作で並べ、タイミングとイベント列を比較する。
4. [ ] その結果を `docs/11-verification.md` に追記する。
