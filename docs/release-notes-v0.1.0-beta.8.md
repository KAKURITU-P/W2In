# W2IN Box v0.1.0-beta.8

Import trust UI and package icon pre-release.
APK `versionCode=10`, `versionName=0.1.0-beta.8`.

## English

### Added

- Optional manifest `icon` (PNG/JPEG, max 512 KiB, max 1024x1024).
- Runtime validation of icon path, existence, image header, dimensions and
  integrity coverage.
- Icons shown in import consent, Input list and Input management.
- Package icons are identity hints, never trust proof.

### Improved import consent

- Risk text depends on the actual remote-control permissions requested.
- Developer claims and runtime-verified facts are separated.
- Signature states: unsigned, first key, matching key, changed key, removed
  signature. Invalid signatures are rejected before the screen.
- Required permissions are locked; optional permissions default to unchecked.
- Runtime support and approval state are shown per permission.
- Updates show version, permission additions/removals, key change, signature
  removal, fingerprint change and storage carry-over.
- Technical details are collapsed but available without developer mode.
- Allow and Cancel are distinct; Cancel grants and runs nothing.
- Japanese and English text for the consent flow.

### Security

The beta.4–beta.7 boundaries are retained. No package-specific privilege or
approval bypass was added.

### Not verified

- Physical-device screenshots of every trust state.
- W2In-Pads v0.2.1 compatibility on this build.
- Final RDP-session injection.

## 日本語

### 追加

- manifest の任意 `icon`（PNG/JPEG、最大 512 KiB、最大 1024×1024）。
- アイコンのパス・存在・画像ヘッダー・寸法・整合性を Runtime が検証。
- 取り込み承認、Input 一覧、Input 管理でアイコンを表示。
- アイコンは識別の手掛かりであり、信頼性の証明ではありません。

### 取り込み承認 UI の改善

- 実際に要求された接続先操作権限に応じたリスク警告。
- 開発者の自己申告と Runtime 検証情報を分離。
- 未署名、初回鍵、一致鍵、鍵変更、署名削除を区別。不正署名は画面表示前に拒否。
- 必須権限は固定、任意権限は既定で未承認。
- 権限ごとの Runtime 対応可否・承認状態。
- 更新時のバージョン、権限差分、鍵変更、署名削除、指紋変更、保存データ引継ぎ。
- 技術情報は折りたたみ表示。開発者モードを必要としない。
- Allow と Cancel を区別。Cancel は権限付与も実行もしない。
- 承認フローの日本語・英語表示。

### セキュリティ

beta.4〜beta.7 の境界を維持。パッケージ固有の特権や承認迂回は追加していません。

### 未検証

- 各信頼状態の実機スクリーンショット。
- このビルドでの W2In-Pads v0.2.1 互換性。
- 実 RDP セッションへの最終入力注入。
