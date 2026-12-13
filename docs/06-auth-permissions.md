# 06. 身元・承認・権限モデル

Status: Beta。ここは「誰が何を保証するか」を混同しないための文書である。

## 6.1 7 つの異なる概念

| # | 概念 | 主体 | 何を保証する | 何を保証しない |
| --- | --- | --- | --- | --- |
| 1 | パッケージ身元 | 作者（自己申告） | `id`/`version` の文字列 | 一意性・真正性 |
| 2 | 発行者身元 | 作者（自己申告） | `publisher.id`/`name` | 実在性・鍵の所有 |
| 3 | 完全性 | ランタイム | ZIP 内容と manifest の一致 | manifest 自体の真正性 |
| 4 | 署名 | ランタイム | manifest が同梱鍵で署名されたこと | 発行者の正体（trust anchor 無し） |
| 5 | ユーザー承認 | ユーザー | 実行と権限付与の意思 | 以後の行動の安全性 |
| 6 | セッション認証 | ランタイム | `client.hello` と sessionId | RDP の認証 |
| 7 | リモートデスクトップ認証 | ホスト | RDP 資格情報 | W2IN の外 |

**RDP 資格情報はパッケージにも WebView にも渡さない。**
ランタイムが受け取るのは `display.config`（言語・テーマ・感度など）だけ。

## 6.2 権限一覧

| 権限 | 許可されること | 主なメッセージ |
| --- | --- | --- |
| `input.keyboard` | キー down/up/tap、Unicode テキスト | `key.*`, `text` |
| `input.pointer` | 移動、左/右ボタン、クリック | `pointer.*` |
| `input.wheel` | 垂直/水平スクロール | `wheel` |
| `input.display-touch` | Display 側タッチ入力の切替 | `display.touch` |
| `storage.presets` | パッケージ専用のキー/値保存 | `storage.*` |
| `session.disconnect` | 入力解放とトランスポート切断 | `session.disconnect` |

`text.unicode` と `transport.legacy-tcp-v1` は**能力 (capability)** であり、
パッケージが要求する権限ではない。`input.releaseAll` と `client.bye` は
権限不要（常に安全側に働くため）。

## 6.3 要求・許可・能力の関係

```
実際に使える = 要求 (manifest) ∩ ユーザー許可 ∩ ランタイム実装
```

- `session.ready.permissions` = 要求 ∩ 許可
- `session.ready.capabilities` = 要求 ∩ 実装
- 両方に無い機能のメッセージは `permission_denied` または
  `unknown_message_type` で拒否。

## 6.4 承認フロー（参照ランタイム）

1. ユーザーが `.w2in` を選択（または同梱パッケージを選択）。
2. `PackageReader` が構文・パス・サイズ・整合性・署名を検証。
3. ダイアログに次を表示:
   - パッケージ名 / id / version
   - 発行者（自己申告であること）
   - 署名の有無と keyId（「検証済み」は「信頼済み」ではない）
   - 要求権限の一覧
4. ユーザーが許可した権限だけを `granted` とする。
5. セッション開始。`session.ready` に実際の許可を反映。
6. 実行中いつでも「Permissions」から剥奪でき、剥奪は次メッセージから
   即時反映される。

参照ランタイムの `grant_all` intent extra は**テスト専用**であり、
UI 上の同意を省略する。製品ビルドでは無効化すべき（`docs/10-limitations.md`）。

## 6.5 セッション認証

- セッションごとに UUID を発行し、`session.ready.sessionId` で通知。
- `client.hello` は 1 回だけ。二重は拒否。
- WebView は `https://w2in.local` の同一オリジンでのみ動作し、
  `file://` や外部 URL へ遷移できない。
- これは「同一ランタイム内の別パッケージ」との分離であり、
  ネットワーク上の認証ではない。legacy TCP には認証が無い。

## 6.6 署名の意味（Beta の限界）

現状の Ed25519 検証は次を満たす:

- manifest の 1 バイト変更を検出する。
- 同梱公開鍵に対応する秘密鍵の保持者を確認する。
- 不完全な署名メタデータを拒否する。

しかし次は**保証しない**:

- `publisher.id` と鍵の結び付き（鍵はパッケージが持ってくる）。
- 鍵の失効・ローテーション。
- 同一 publisher の複数パッケージの関連性。
- ストアによる審査・マルウェア判定。

したがって UI では「署名検証済み」を「安全」「公式」と表現してはならない。
将来の trust anchor（TOFU、鍵ピン留め、ストア署名、組織ポリシー）は
`docs/09-roadmap.md` の課題とする。

## 6.7 権限剥奪と解放

- 権限剥奪時、押下中の入力はランタイムが解放する。
- パッケージの `blur`、WebView 破棄、アプリ停止、画面回転、
  トランスポート切断でも解放する。
- 解放に失敗した場合（未接続など）は `input.released.sent` に
  実際に送れた数を出す。「解放した」と嘘をつかない。

## 6.8 禁止事項（規範）

- パッケージに RDP 資格情報・Cookie・トークンを渡す (MUST NOT)。
- 署名の有無だけで権限を自動付与する (MUST NOT)。
- `publisher` 文字列を認証済み発行者として表示する (MUST NOT)。
- legacy TCP の「untrusted」を理由に Android 側の保護を弱める
  (MUST NOT)。W2IN は RDP セッションだけを操作する。
