# W2IN Box v0.1.0-beta.4

Security and parity follow-up pre-release.
APK `versionCode=6`, `versionName=0.1.0-beta.4`.

---

## English

### Summary

This release continues the security review and the VN/FX parity work. It does
**not** claim complete VN/FX parity. `docs/15-parity-matrix.md` records what is
full, partial, unverified, or blocked by the platform.

### Security changes

- Unsigned packages get a persistent install id. `storage.private` and WebView
  origins use it, so same-ID unsigned installs no longer share data.
- Importing an unsigned package with existing installs asks whether to update
  one (keeping presets) or install separately.
- Deleting an Input offers “keep settings” or “remove settings”.
- Sensitive host APIs consume one native gesture. A gesture cannot authorize
  clipboard, document, and share calls repeatedly.
- Haptic feedback stays rate-limited and foreground-only, but is not blocked
  by the one-shot rule, so delayed long-press feedback still works.
- Trusted management dialogs release held input and block package input until
  dismissed.
- WebView is recreated when the storage/origin subject changes; same-subject
  updates reuse it with generation-bound bridge and listener invalidation.
- Haptics are cancelled when the app goes to the background.

### VN / FX

- VN defaults and backlog wheel stepping follow WingRDPad-VN 1.0.0.
- FX JSON follows WingRDPad-FX 1.0.1 component/backup/selected/shared formats,
  including legacy system labels.
- FX adds parts, palette drag, editor, presets, inertia approximation, and host
  API integration.
- Remaining differences: pixel-level UI, multi-pointer edge cases, native
  haptic feel, file-picker UX, and some FX editor gestures.

### Product UI

- Default screen is Input-first: compact status, `☰` management menu, WebView.
- Logs and diagnostics are hidden until developer mode is enabled.
- Developer mode is off by default and does not disable security checks.
- Main runtime labels support Japanese and English; detailed technical dialogs
  remain partly English.

### Verified environments

- A142, Android 16 / API 36
- Sony G8341 (`poplar_kddi`), LineageOS 14 / Android 14 / API 34

WingRDP Display was unmodified. Input was verified up to Display's input
handler. Network/WebSocket denial, origin-scoped storage isolation, signer-bound
storage isolation, and unsigned-install storage isolation were probed on
G8341.

### Not verified

- Final injection into a real RDP session.
- Complete visual/timing comparison against the upstream VN/FX APKs.
- Every SAF, haptic, clipboard, and share path on hardware.
- Session-switch race reproduction on a device.
- Permission revocation while the file picker is open.
- Activity recreation during a pending document request.

### Compatibility

Application id `dev.w2in.reference` and the existing release signing
certificate are kept. `versionCode` increases for update installation. W2IN is
an additional Input extension, not a replacement for the WingRDP APK Input.

### Beta notice

The specification, protocol, permission identifiers, and SDK may change before
1.0.

---

## 日本語

### 概要

セキュリティレビューと VN/FX 互換性の継続リリースです。
**VN/FX の完全互換を主張するものではありません。**
`docs/15-parity-matrix.md` に完全互換・部分実装・未検証・プラットフォーム制約を
記録しています。

### セキュリティ変更

- 未署名パッケージに永続インストール ID を発行。`storage.private` と
  WebView origin に含め、同一 ID の未署名パッケージ同士が保存領域を
  共有しないようにしました。
- 既存の未署名パッケージがある場合、取り込み時に「既存を更新（プリセット維持）」
  か「別 Input として追加」をユーザーが選択します。
- Input 削除時に「設定を保持」か「設定も削除」を選択できます。
- 機密ホスト API はネイティブ操作 1 回につき 1 回だけ許可されます。
  1 回の操作でクリップボード・文書・共有を連続実行できません。
- 触覚は頻度制限と前面限定を維持しつつ、ワンショット規則では遮断しません。
  550 ms 長押し後の遅延フィードバックも利用できます。
- 信頼された管理ダイアログ表示中は保持入力を解放し、パッケージ入力を
  遮断します。
- 保存／origin の主体が変わった場合は WebView を再生成。同一主体の更新では
  世代束縛付きで再利用します。
- 背面化時に触覚をキャンセルします。

### VN / FX

- VN の既定割り当てと Backlog ホイール刻みは WingRDPad-VN 1.0.0 に準拠。
- FX の部品・backup・selected・shared JSON は WingRDPad-FX 1.0.1 に準拠し、
  旧 system ラベルも正規化。
- FX は部品、パレットドラッグ、編集画面、プリセット、慣性近似、
  ホスト API 連携を実装。
- 残存差異: ピクセル単位の UI、複数ポインタの端ケース、触覚の体感、
  ファイル選択 UX、一部 FX 編集ジェスチャー。

### 製品 UI

- 既定画面は Input 優先: 簡潔な状態表示、`☰` 管理メニュー、WebView。
- ログ・診断は開発者モードを有効にするまで非表示。
- 開発者モードは既定で無効。セキュリティ制約は解除しません。
- ランタイムの主要ラベルは日英対応。詳細な技術ダイアログは一部英語のまま。

### 検証済み環境

- A142、Android 16 / API 36
- Sony G8341（`poplar_kddi`）、LineageOS 14 / Android 14 / API 34

WingRDP Display は未変更です。入力到達は Display の入力ハンドラまで確認。
G8341 でネットワーク／WebSocket 遮断、origin 保存分離、署名鍵単位の保存分離、
未署名インストール単位の保存分離を確認しました。

### 未検証事項

- 実際の RDP セッションへの最終入力注入。
- 本家 VN/FX APK との完全な見た目・タイミング比較。
- 実機での全 SAF / 触覚 / クリップボード / 共有経路。
- セッション切替競合の実機再現。
- ファイル選択中の権限剥奪。
- 文書要求保留中の Activity 再生成。

### 互換性

Application ID `dev.w2in.reference` と既存の Release 署名証明書を維持しています。
`versionCode` を増やしているため、以前の公開版へ上書きインストールできます。
W2IN は既存 WingRDP APK Input を置換せず、追加の拡張方式です。

### Beta に関する注意

仕様、プロトコル、権限識別子、SDK は 1.0 までに変更される可能性があります。
