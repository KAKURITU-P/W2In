# 12. VN / FX 参照パッケージと W2IN Creator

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
| `manifest.json` | 権限（keyboard/pointer/scroll/text/storage/display、任意 disconnect） |
| `content/index.html` | VN レイアウト、キー、テキスト、プリセット dialog |
| `content/style.css` | 明暗テーマ、レスポンシブ、HTML dialog |
| `content/app.js` | trackpad、modifier、repeat、preset |

再現する操作:

- Trackpad 420 ms 長押し → 左ボタン保持。移動でドラッグ、離して小移動なら
  右クリック。
- ≤24 px / ≤280 ms のタップ → 左クリック。
- 2 本指 → 34 px ごとに ±120 ホイール（natural scroll を反映）。
- 素早い上下移動 → PageUp / PageDown。
- 修飾キーの one-shot / lock、キー長押し repeat。
- プリセット shortcut chips の保存・読込・JSON 入出力。

## 12.3 FX パッケージ

`packages/fx/`:

| ファイル | 役割 |
| --- | --- |
| `manifest.json` | 権限（+ 任意 display-touch / disconnect） |
| `content/index.html` | 20×24 グリッド、system row、editor、preset dialog |
| `content/style.css` | グリッド、overlay、dialog |
| `content/fx-model.js` | **DOM 非依存**のグリッド・エントリ・プリセット変換 |
| `content/app.js` | 描画、入力、trackpad overlay、編集 UI |

再現する操作:

- 20 列 × 24 行。上 2 行はシステム領域（キー、修飾キー、TRACK/SCROLL）。
- 1 ボタン最大 3 エントリ。tap = 1、long press = 2、double tap = 3。
- TRACKPAD overlay: tap=クリック、drag=移動、長押し=左ボタン保持。
- SCROLL overlay: 累積 34 px ごとに ±120 ホイール。
- Edit モードでボタンの label と 3 エントリを編集。
- FX shared JSON の取込、W2IN canonical / FX shared の書き出し。
- 編集・取込は `storage.private` に自動保存し、起動時に復元。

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

- G8341 実機で VN/FX のパッケージ自己テストと Display 受信を確認済み。
  VN/FX 本体との操作感の並置比較はまだ完全ではない。
- VN の旧 export 形式（`WingRDPad-VN` version 2）は未知フィールドが多いため、
  現状は `shortcuts` を持つ互換 JSON のみ取り込む。
- FX shared JSON は実データの全バリエーションを網羅していない。
  未知の形は `fx-model.js` の `normalizePreset` で拡張する。
- ピクセル単位の VN/FX 再現は目標ではない。
- Creator の GUI はまだ無い。モデルと設計だけを用意している。

## 12.6 次の検証

1. [x] `dist/vn.w2in` と `dist/fx.w2in` を W2IN に取り込む（G8341）。
2. [x] Display の受信ログで、VN の 420 ms 長押し・タップ・フリック、
   FX のグリッド・複数エントリ・Trackpad/Scroll を確認する。
3. [ ] VN/FX 本体と W2IN 版を同じ操作で並べ、タイミングとイベント列を比較する。
4. [ ] その結果を `docs/11-verification.md` に追記する。
