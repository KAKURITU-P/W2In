# CHANGELOG

## 0.1.0-beta.1 — 2026-12-14

初回 Beta。仕様・参照実装・実機検証。

### Added

- W2IN 0.1 仕様草案（レイヤ、セキュリティ原則、適合性）
- セッション・プロトコル v1（JSON、同期 ack、権限、台帳、制限）
- `.w2in` パッケージ形式（manifest、整合性、任意の Ed25519 署名）
- Runtime Core（Android 非依存、JVM テスト）
- legacy TCP adapter（WingRDP `127.0.0.1:3390`、再接続、flush）
- Android 参照ランタイム `WingRDPad-W2IN`
  - WebView サンドボックス、CSP、ローカル配信
  - パッケージ承認、権限表示・剥奪、ログ
- 公式 JS SDK と TypeScript 定義
- サンプルパッケージ `dev.w2in.sample` 0.1.0（全 6 権限）
- JSON Schema（manifest / protocol / preset export）と検証スクリプト
- 実機検証（入力到達、同時押し、長押し、マウス、ホイール、
  切断時の保持入力解放）

### Changed

- `session.disconnect` / `reconnect` / `stop` は、解放フレームの
  書き込み完了を `InputTransport.flush` で待ってから切断する。
- legacy adapter に送信完了カウンタを追加し、`flush` を実装。

### Known limitations

- 実 RDP セッションへの最終注入は未検証。
- 署名の trust anchor、鍵失効、更新ポリシーは未実装。
- legacy TCP は認証・ack・自動解放を持たない。
- VN/FX の参照パッケージ移植は次フェーズ。
