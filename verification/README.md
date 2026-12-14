# VN / FX 忠実移植の検証成果物

0.2.0 の VN/FX 移植に関する検証用ファイル。公式の `dist/` や署名鍵には
触れていない。詳細な分析と残存差異は
[`docs/17-vn-fx-faithful-port.md`](../docs/17-vn-fx-faithful-port.md) を参照。

## 構成

| パス | 内容 |
| --- | --- |
| `dist/VN.w2in` | `dev.w2in.vn` 0.2.0、**未署名**（公式鍵が無いため） |
| `dist/FX.w2in` | `dev.w2in.fx` 0.2.0、**未署名** |
| `tests/vn_model.test.js` | VN モデルの自動テスト（DOM 不要） |
| `tests/fx_model.test.js` | FX モデルの自動テスト（DOM 不要） |
| `tests/interaction.test.html` | モック SDK 上で VN/FX の操作を自動検証するブラウザテスト |
| `tests/results.json` | 最後に実行したブラウザテストの結果（13 件成功） |
| `captures/vn/` | VN の画面キャプチャ（402×662 CSS px） |
| `captures/fx/` | FX の画面キャプチャ（402×714 CSS px） |
| `captures/compare/` | 本家キャプチャとの並置・差分画像と `metrics.json` |
| `preview/` | ブラウザ確認用の SDK モック |
| `preview_server.py` | リポジトリを配信し `/__w2in/sdk.js` をモックに差し替えるサーバー |
| `run_js_tests.py` | js2py でモデルテストを実行（Node 不要） |

## 実行方法

```powershell
python verification/run_js_tests.py verification/tests/vn_model.test.js verification/tests/fx_model.test.js
python verification/preview_server.py --port 8765
# ブラウザで http://localhost:8765/verification/tests/interaction.test.html
```

キャプチャの再生成は `captures/capture-vn.html` / `capture-fx.html` を
同じサーバーで開き、`crop_capture.py` で各パネルを切り出す。
比較画像は `compare_captures.py` で生成する。

## 注意

- 実機（LG WING）や本家 APK の実行環境はこの作業環境に無い。
- 本家との画像比較ができたのは、リポジトリに保存されていた VN/FX の
  メイン画面キャプチャのみ。
- 未署名パッケージは Runtime の明示的な承認が必要である。
