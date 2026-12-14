# W2IN Box v0.1.0-beta.6

Native reference comparison and faithful reproduction follow-up.
APK `versionCode=8`, `versionName=0.1.0-beta.6`.

---

## English

### Summary

This release focuses on VN/FX fidelity against the upstream APKs. It does
**not** claim complete parity. Upstream and W2IN main screens were captured at
the same device resolution and compared as side-by-side images and dominant
colour sets.

### Why the comparison was previously missing

The earlier work had source archives and interaction summaries, but the
upstream APKs were not installed on the test device. The remaining reason was
time/priority: the runtime security work was completed first. The upstream
APKs are now installed on G8341, and the comparison images are in `captures/`.

### VN improvements

- Upstream dark/light palette applied to VN buttons.
- Status bar, preset bar, and content proportions follow VN 1.0.0 more
  closely.
- Settings header, hint, reset, and license controls added.
- Upstream English/Japanese labels for the main controls.
- Backlog flick uses the upstream 34 px wheel-step model.
- Default assignments follow the 1.0.0 source.
- Backlog no longer filters extended PageUp/PageDown on tap.

### FX improvements

- The FX palette is now the upstream light Canvas palette
  (`#EDF2F7`, `#FFFFFF`, `#E2E8F0`, `#8A97A5`, `#03A1FC`).
- Overlapping part drags preview and drop at the nearest free grid cell.
- After two-finger scroll ends, the remaining pointer continues as a move
  gesture.
- Component/backup/selected/shared JSON remains aligned with FX 1.0.1.

### Comparison evidence

- `captures/compare-vn-main-after.png`
- `captures/compare-fx-main-after.png`
- `docs/15-parity-matrix.md`

Dominant-colour measurements now match the upstream main-screen palettes.
This is not a pixel-parity claim.

### Not verified

- Complete visual comparison of settings, dialogs, palette, and edit screens.
- Full gesture timing comparison.
- Final RDP-session injection.
- Every haptic/clipboard/document/share path.

### Compatibility

The APK keeps `dev.w2in.reference` and the existing release certificate.
`versionCode` increases for update installation. VN/FX keep `dev.w2in.vn` and
`dev.w2in.fx`.

### Beta notice

The specification, protocol, permission identifiers, and SDK may change
before 1.0.

---

## 日本語

### 概要

本家 APK に対する VN/FX の忠実性を優先したリリースです。
**完全互換を主張するものではありません。** 同一解像度で本家と W2IN 版の
メイン画面を取得し、並置画像と主要色で比較しました。

### これまで比較試験が未実施だった理由

以前は本家のソースアーカイブと操作概要だけがあり、本家 APK を検証端末へ
インストールしていませんでした。また、Runtime のセキュリティ作業を優先した
時間・優先順位の理由もありました。現在は G8341 に本家 APK を導入し、
比較画像を `captures/` に保存しています。

### VN の改善

- 本家の明暗パレットを VN ボタンへ適用。
- ステータスバー、プリセットバー、コンテンツの比率を 1.0.0 に接近。
- 設定画面のヘッダー、ヒント、初期化、ライセンスを追加。
- 主要操作の日英ラベルを本家 string resource に合わせて更新。
- Backlog フリックを本家の 34 px ホイール刻みへ変更。
- 既定割り当てを 1.0.0 ソースに準拠。
- Backlog タップ時の extended PageUp/PageDown 除外を削除。

### FX の改善

- FX の light Canvas パレット
  (`#EDF2F7`, `#FFFFFF`, `#E2E8F0`, `#8A97A5`, `#03A1FC`) を適用。
- 重なる位置への部品ドラッグで、最近傍の空きセルをプレビューしてドロップ。
- 2 本指スクロール終了後、残ったポインタを移動ジェスチャーへ引き継ぎ。
- 部品・backup・selected・shared JSON は FX 1.0.1 形式を維持。

### 比較証跡

- `captures/compare-vn-main-after.png`
- `captures/compare-fx-main-after.png`
- `docs/15-parity-matrix.md`

主要色は本家メイン画面と一致しましたが、ピクセル単位の一致を主張するものでは
ありません。

### 未検証

- 設定画面、ダイアログ、パレット、編集画面の完全な見た目比較。
- ジェスチャーの完全なタイミング比較。
- 実 RDP セッションへの最終入力注入。
- 触覚・クリップボード・文書・共有の全経路。

### 互換性

APK は `dev.w2in.reference` と既存の Release 署名証明書を維持します。
`versionCode` を増やしているため上書き更新できます。VN/FX のパッケージ ID
`dev.w2in.vn` / `dev.w2in.fx` も維持します。

### Beta に関する注意

仕様、プロトコル、権限識別子、SDK は 1.0 までに変更される可能性があります。
