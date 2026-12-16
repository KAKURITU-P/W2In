# CHANGELOG

## WOSP 1.0 (2026-12-16)

- WOSP 1.0 adopted as the W2IN operating policy.
- Legal items remain unconfirmed; no additional patent license or
  non-assertion promise.
- W2IN specification 1.0 is unchanged.

## W2IN 1.0 (2026-12-15)

- W2IN 1.0 specification adopted (`spec/09-adoption.md`).
- Package format remains `0.1`; session protocol remains `1`.
- WOSP remains a Draft; its adoption is separate (WOSP 1.0 was adopted on 2026-12-16).
- Normative documents are under `spec/`; `docs/03`–`06` are redirects.
- No new feature is required by 1.0. Post-1.0 proposals remain proposals.

## Specification errata (unreleased, documentation only)

No package-format, protocol or runtime behaviour change. Published as a new
specification revision, not as a W2IN Box release.

- Corrected stale implementation-status statements for package icons, package
  updates/rollback and the bundled sample.
- Corrected the SDK delivery URL comment to the relative `/__w2in/sdk.js`.
- Removed the empty `integrity` placeholder from development manifests; the
  build tool still computes and writes integrity for distribution packages.
- Aligned schema descriptions with the runtime's UTF-8 byte limits. No package
  or message that the current runtime accepts is newly rejected.
- Documented the effective message-size limits and the difference between the
  client-to-runtime and runtime-to-client directions.
- Recorded the v0.1.0-beta.9 tag/APK relationship (`docs/25-release-traceability.md`).

## 0.1.0-beta.9 (2026-12-14; APK revised 2026-12-15)

- Product APK no longer bundles a sample `.w2in`.
- Removed the bundled-sample auto-install/update path and the
  `dev.w2in.sample` startup fallback.
- Empty Input state opens Box management with the import route.
- Existing installed Inputs and saved data are preserved.
- Box releases attach only `W2IN-Box.apk` and `SHA256SUMS.txt`; VN/FX and
  sample packages are not release assets.
- Official VN/FX distribution: W2In-Pads.
- Release note: the tag `v0.1.0-beta.9` remains at `2b0fed6`. The published APK
  was rebuilt from `e985a50` to add the launcher icon and was replaced on
  2026-12-15. The tag, APK source commit and APK hash are recorded separately in
  `docs/25-release-traceability.md`.

## 0.1.0-beta.8

- Import trust/consent UI, optional package icons, icon display in Box.
- Runtime-core icon validation and regression tests.

## 0.1.0-beta.7

- Input-first W2IN Box UI: no persistent toolbar or connection bar.
- Android Back opens the full-screen management UI; Back navigates the
  management hierarchy and returns to the Input.
- Management screens: Inputs, Input administration, Box settings, and
  developer details.
- Management display releases held input and blocks package input; closing it
  resumes the same session without reloading the WebView.
- First-run guide is shown in management and can be reopened from settings.
- Startup Input setting, Box theme, language, developer mode, version, and
  license screens.
- Small-screen management checked at 1080x1240 on G8341.
- VN and FX main-screen comparison repeated with the Input-first layout.

## 0.1.0-beta.6

- VN: upstream palette applied to buttons; status/preset/content proportions;
  settings header/hint/reset/license; upstream labels; backlog wheel model.
- FX: light-only Canvas palette from WingRDPad-FX 1.0.1; nearest-free live
  drag preview; remaining pointer continues after two-finger scroll.
- Added upstream vs W2IN main-screen screenshot comparisons and dominant
  colour measurements (`captures/compare-vn-main-after.png`,
  `captures/compare-fx-main-after.png`).
- No new runtime API or specification surface.

## 0.1.0-beta.5

- Native-parity focused VN/FX package updates.
- VN: upstream 1.0.0 layout proportions, palette, status-bar order,
  settings header/reset/license, localized labels, backlog wheel model.
- FX: upstream 1.0.1 component JSON, live nearest-free snapping,
  pointer-up transition after two-finger scroll, inertia approximation.
- Fixed stacked consent dialogs when importing another package while a
  consent dialog is already open.
- No new runtime API or specification surface in this release.

## 0.1.0-beta.4

- Unsigned packages receive a persistent install ID. Storage and WebView
  origins include it, so same-ID unsigned installs do not share data.
- Importing an unsigned package with existing installs asks whether to update
  one (keeping presets) or create a separate install.
- Package deletion offers “keep settings” or “remove settings”.
- Sensitive host APIs consume one native gesture instead of using a two-second
  window repeatedly. Haptic remains rate-limited but is not blocked by the
  one-shot rule.
- Trusted management dialogs release held input and block package input until
  dismissed.
- WebView is regenerated when the storage/origin subject changes, and reused
  for same-subject updates.
- VN defaults/backlog and FX JSON/inertia were rechecked against the upstream
  sources recorded in `docs/16-source-provenance.md`.
- FX overlapping part drops snap to the nearest free grid position.
- Added `docs/14-security-review.md` and `docs/15-parity-matrix.md` updates.

## 0.1.0-beta.3

- Security: bridge, events, and host services are bound to a session
  generation. Late messages from an old page are rejected.
- Security: package storage and WebView origins include the signer public-key
  fingerprint. Unsigned packages use a separate namespace. Legacy id-only
  storage is migrated only after explicit approval.
- Security: host APIs require a native user interaction; haptic and clipboard
  are rate-limited; share confirmation blocks remote input; document requests
  are bound to their originating session and permission state.
- Security: CSP blocks workers and child contexts; the restriction shim hides
  WebRTC, workers, clipboard, location, and media APIs; WebView reuse clears
  history/form data; renderer crash recovery recreates the WebView.
- Product UI: compact status and menu, WebView-first layout, developer mode
  off by default, diagnostics moved behind it, ja/en runtime labels.
- VN parity: defaults aligned with WingRDPad-VN 1.0.0; backlog flick uses the
  upstream 34 px wheel-step model.
- FX parity: component/backup/selected/shared JSON aligned with
  WingRDPad-FX 1.0.1; parts, palette, editor, presets, inertia, and host APIs.
- Added `docs/14-security-review.md`, `docs/15-parity-matrix.md`, and
  `docs/16-source-provenance.md`.

## 0.1.0-beta.2

- `storage.document`: user-selected document open/save through host SAF.
- `feedback.haptic`: bounded haptic effects, foreground only.
- `clipboard.write`: write-only clipboard with size limit.
- `system.share`: text share through the host's standard UI after confirmation.
- Runtime `HostServices` abstraction; Android implementation stays in W2IN Box.
- VN full functional port: 550 ms save/load hold, backlog flick,
  5 actions x 3 slots, preset management, VN JSON import/export,
  settings, Japanese/English UI, trackpad gestures.
- VN package declares `storage.document`, `feedback.haptic`, `clipboard.write`.
- `tools/vn_model_check.py` and `tools/fx_model_check.py`.
- FX functional port: 20x24 grid, two system rows, part palette, move/add/
  delete/assign editing, trackpad and trackpad-scroll, multiple presets,
  FX backup/selected/shared JSON, document/clipboard/haptic APIs.
- Device verification of the new host APIs is limited and explicitly tracked.

## 0.1.0-beta — 2026-12-14

初回公開 Pre-release（W2IN Box）。

- 実行環境の名称を **W2IN Box** に統一。
- Release APK を RSA 4096 のリリース鍵で署名（鍵はリポジトリ外）。
- Release の `TestHooks` を no-op にし、`grant_all` / `selftest` /
  `disconnect_test` / `eval_js` を debug source set だけに分離。
- Release APK でパッケージの取込・承認・実行・切替を G8341 で確認。
- VN/FX を独立した `.w2in` として配布。

## 0.1.0-beta.2 — 2026-12-14

権限モデルとパッケージ形式の追加仕様への照合、VN/FX 参照パッケージ、
テスト専用経路の分離。

### Added

- required / optional 権限と、権限ごとの開発者理由
  (`permissions: {required, optional}`)。
- コア権限 `input.scroll`, `input.text`, `storage.private`, `display.info`
  （旧 `input.wheel`, `storage.presets` を置換）。
- `developer` manifest 情報。
- 実効権限 = 宣言 ∩ 承認 ∩ 実装、および前面の実行セッション必須化。
- 構造化 ack: `PERMISSION_NOT_DECLARED`, `PERMISSION_DENIED`,
  `PERMISSION_REVOKED`, `NOT_SUPPORTED`, `NOT_CONNECTED`, `NOT_ACTIVE`,
  `INVALID_ARGUMENT`（詳細は `detail`）。
- 実行中の権限変更 (`permissions.changed`) と剥奪時の保持入力解放。
- ランタイム集約セキュリティ通知バナー。
- 承認 UI: パッケージ指紋、署名検証、鍵指紋の TOFU 連続性、
  開発者の主張とランタイム検証情報の区別、リスク警告。
- パッケージごとの WebView origin
  (`https://p-<hash>.w2in.local`) による origin 単位の分離。
- ネイティブ JS ダイアログ、ファイル選択、カメラ/マイク、位置情報の拒否。
- `packages/vn/` と `dist/vn.w2in`。
- `packages/fx/` と `dist/fx.w2in`。`fx-model.js` は Creator 再利用可能。
- `docs/12-vn-fx-ports.md`。
- debug/release source set の `TestHooks`。release にはテスト用 intent 経路が無い。
- debug 専用の `eval_js` フック（VN/FX のパッケージ自己テスト起動用）。
- VN/FX のパッケージ自己テスト（キー、修飾キー、ポインタ、ホイール、
  テキスト、保存、ジェスチャ、FX グリッド/overlay）。
- G8341 実機で VN/FX の入力到達、origin 分離、ネットワーク遮断、
  承認 UI、鍵の TOFU 連続性を確認。

### Changed

- `integrity` を任意化。署名付きパッケージは integrity 必須。
- `PackageStore` は package fingerprint をディレクトリと承認に使用。
- 同梱サンプルは version と fingerprint が変わった場合に再展開。
- APK versionCode 2 / versionName 0.1.0-beta.2、sample 0.1.1。
- 検証文書の端末情報を A142 / `Pacman` / Android 16 に修正
  （LG WING ではない）。シリアル番号を文書から削除。
- 署名の信頼は中央認証局ではなく、鍵指紋の TOFU ピン留めと
  更新時の再承認を参照実装とする。

### Fixed

- `session.disconnect` は解放フレームの書き込み完了を待ってから切断する。
- 切断検出時に台帳を破棄し、`input.released` に `sent:0` を記録する。
- バックグラウンド中のパッケージタイマーが入力を送れないよう、
  前面/背面をセッションに反映する。

### Known limitations

- 実 RDP セッションへの最終注入は未検証。
- 新ランタイムの実機 UI 再検証は端末ロック解除待ち。
- VN/FX の実機操作互換比較は未実施。
- 署名の trust provider、鍵ローテーション、失効は未実装。
- legacy TCP は認証・ack・自動解放を持たない。

## 0.1.0-beta.1 — 2026-12-14

初回 Beta。仕様・参照実装・実機検証。

### Added

- W2IN 0.1 仕様草案（レイヤ、セキュリティ原則、適合性）
- セッション・プロトコル v1（JSON、同期 ack、権限、台帳、制限）
- `.w2in` パッケージ形式（manifest、整合性、任意の Ed25519 署名）
- Runtime Core（Android 非依存、JVM テスト）
- legacy TCP adapter（WingRDP `127.0.0.1:3390`、再接続、flush）
- Android 参照ランタイム `W2IN Box`（旧称 `WingRDPad-W2IN`）
  - WebView サンドボックス、CSP、ローカル配信
  - パッケージ承認、権限表示・剥奪、ログ
- 公式 JS SDK と TypeScript 定義
- サンプルパッケージ `dev.w2in.sample`
- JSON Schema（manifest / protocol / preset export）と検証スクリプト
- 実機検証（入力到達、同時押し、長押し、マウス、ホイール、
  切断時の保持入力解放）
