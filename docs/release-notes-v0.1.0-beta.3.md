# W2IN Box v0.1.0-beta.3

Security-hardening and parity-review pre-release.
APK `versionCode=5`, `versionName=0.1.0-beta.3`.

---

## English

### Summary

This release hardens the runtime boundary and re-evaluates VN/FX against the
upstream sources. It does **not** claim 100% VN/FX parity. The parity matrix
records implemented, verified, partial, and unverified items separately.

### Security changes

- The JavaScript bridge, native-to-web events, transport callbacks, and host
  services are bound to a session generation. Messages from an old page are
  rejected after Input switching.
- Package storage and WebView origins use
  `package id + signer public-key fingerprint`, or a separate unsigned
  namespace. Legacy id-only storage is migrated only after explicit approval
  and is not deleted.
- `storage.document`, `feedback.haptic`, `clipboard.write`, and
  `system.share` require a native user interaction recorded by the Activity,
  not a JavaScript claim. Haptic and clipboard calls are rate-limited.
- The share confirmation blocks remote input and releases held input.
- Document requests are bound to their originating session and permission
  state; stale results are discarded without reading or writing the file.
- CSP blocks workers and child contexts. The restriction shim additionally
  hides WebRTC, workers, clipboard, geolocation, and media APIs. JavaScript
  hiding is defense in depth, not the security boundary.
- WebView reuse clears history and form data. A renderer crash releases
  input and recreates the WebView on Reload.

### Product UI

- The default screen is Input-first: compact status, one small menu button,
  and the WebView. Technical logs are hidden.
- Developer mode is off by default and shows logs and diagnostics when
  enabled. It does not disable security checks.
- Runtime labels support Japanese and English. Detailed technical dialogs
  remain partially English.

### VN and FX

- VN defaults and backlog wheel stepping were aligned with WingRDPad-VN
  1.0.0.
- FX component/backup/selected/shared JSON was aligned with WingRDPad-FX
  1.0.1, including legacy system labels.
- Both packages keep their existing IDs (`dev.w2in.vn`, `dev.w2in.fx`).
- The parity matrix (`docs/15-parity-matrix.md`) lists remaining differences:
  pixel-level UI, multi-pointer edge cases, native haptics, file-picker UX,
  and some editor gestures.

### Verified environments

- A142, Android 16 / API 36
- Sony G8341 (`poplar_kddi`), LineageOS 14 / Android 14 / API 34

WingRDP Display was unmodified. Input delivery was verified up to Display's
input handler. Network access, WebSocket, origin-scoped storage isolation, and
signer-bound native storage isolation were probed on G8341.

### Not verified

- Final injection into a real RDP session.
- Complete side-by-side timing and visual comparison with the upstream APKs.
- Every SAF / haptic / clipboard / share path on physical hardware.
- A device reproduction of the session-switch race.
- Revoking `storage.document` while the file picker is open.

### Compatibility

The APK keeps application id `dev.w2in.reference` and the same release signing
certificate as earlier pre-releases. `versionCode` increases so it can update
the previous install. W2IN remains an additional Input extension, not a
replacement for the existing WingRDP APK Input.

### Beta notice

The specification, protocol, permission identifiers, and SDK may still change
before 1.0. Review every package before granting input permissions.

---

## 日本語

### 概要

ランタイム境界を強化し、VN/FX を本家ソースと再照合したリリースです。
**VN/FX の 100% 完全互換を主張するものではありません。** 実装済み・検証済み・
部分実装・未検証は互換性マトリクスで分けて記録しています。

### セキュリティ変更

- JavaScript bridge、native→web イベント、transport コールバック、
  host service をセッション世代へ束縛。Input 切替後の旧ページからの
  遅延メッセージを拒否します。
- パッケージ保存領域と WebView origin を
  「パッケージ ID + 署名公開鍵指紋」に変更。未署名は別名前空間。
  旧 ID のみの保存領域は明示承認後のみコピーし、元データは削除しません。
- `storage.document`, `feedback.haptic`, `clipboard.write`,
  `system.share` は、JavaScript の自己申告ではなく Activity が記録した
  ネイティブのユーザー操作を要求します。触覚とクリップボードは頻度制限付き。
- 共有確認ダイアログ中はリモート入力を遮断し、保持入力を解放します。
- 文書要求は要求元セッションと権限状態へ束縛。失効した結果は
  ファイルを読書きせず破棄します。
- CSP で Worker / child context を遮断。WebRTC、Worker、clipboard、
  位置情報、メディア API は shim でも隠します。JS による無効化は
  多層防御であり、セキュリティ境界そのものではありません。
- WebView 再利用時に history / form data を消去。レンダラークラッシュ時は
  入力を解放し、Reload で WebView を再生成します。

### 製品向け UI

- 既定画面は Input 優先: 簡潔な状態表示、小さなメニューボタン、WebView。
  技術ログは非表示。
- 開発者モードは既定で無効。有効時にログと診断情報を表示します。
  セキュリティ制約は解除しません。
- ランタイムの主要ラベルは日本語・英語対応。詳細な技術ダイアログは
  一部英語のままです。

### VN / FX

- VN の既定割り当てと Backlog のホイール刻みを WingRDPad-VN 1.0.0 に合わせました。
- FX の部品・backup・selected・shared JSON を WingRDPad-FX 1.0.1 に合わせ、
  旧 system ラベルも正規化します。
- パッケージ ID は既存の `dev.w2in.vn` / `dev.w2in.fx` を維持。
- 残存差異は `docs/15-parity-matrix.md` に記載: ピクセル単位の UI、
  複数ポインタの端ケース、ネイティブ触覚、ファイル選択 UX、
  一部エディタ操作など。

### 検証済み環境

- A142、Android 16 / API 36
- Sony G8341（`poplar_kddi`）、LineageOS 14 / Android 14 / API 34

WingRDP Display は未変更です。入力到達は Display の入力ハンドラまで確認。
G8341 でネットワーク・WebSocket 遮断、origin 単位の保存分離、
署名鍵単位のネイティブ保存分離を確認しました。

### 未検証事項

- 実際の RDP セッションへの最終入力注入。
- 本家 APK との完全なタイミング・見た目の並置比較。
- 実機での全 SAF / 触覚 / クリップボード / 共有経路。
- セッション切替競合の実機再現。
- ファイル選択中に `storage.document` を剥奪する試験。

### 互換性

Application ID `dev.w2in.reference` と既存の Release 署名鍵を維持しています。
`versionCode` を増やしているため、以前の公開版へ上書きインストールできます。
W2IN は既存 WingRDP APK Input を置換せず、追加の拡張方式です。

### Beta に関する注意

仕様、プロトコル、権限識別子、SDK は 1.0 までに変更される可能性があります。
入力権限を与える前に必ずパッケージを確認してください。
