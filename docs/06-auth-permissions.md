# 06. 身元・承認・権限モデル

Status: Beta。ここは「誰が何を保証するか」を混同しないための文書である。

Class: **Normative** for identity, approval and permissions.
See `spec/CONVENTIONS.md`.

## 6.1 異なる概念

| # | 概念 | 主体 | 何を保証する | 何を保証しない |
| --- | --- | --- | --- | --- |
| 1 | パッケージ身元 | 作者（自己申告） | `id`/`version` の文字列 | 一意性・真正性 |
| 2 | 発行者身元 | 作者（自己申告） | `publisher.id`/`name` | 実在性・鍵の所有 |
| 3 | 開発者情報 | 作者（自己申告） | 連絡先の文字列 | 連絡先の有効性 |
| 4 | 完全性 | ランタイム | ZIP 内容と manifest の一致 | manifest 自体の真正性 |
| 5 | 署名 | ランタイム | manifest が同梱鍵で署名されたこと | 発行者の正体 |
| 6 | 鍵連続性 | ユーザー + ランタイム | 前回承認した鍵と同じか | 鍵の社会的信頼 |
| 7 | ユーザー承認 | ユーザー | 実行と権限付与の意思 | 以後の行動の安全性 |
| 8 | セッション認証 | ランタイム | `client.hello` と sessionId | RDP の認証 |
| 9 | リモートデスクトップ認証 | ホスト | RDP 資格情報 | W2IN の外 |

**RDP 資格情報はパッケージにも WebView にも渡さない。**
ランタイムが受け取るのは `display.config`（言語・テーマ・感度など）だけ。

## 6.2 権限一覧

### コア

| 権限 | 許可されること | 主なメッセージ |
| --- | --- | --- |
| `input.keyboard` | キー down/up/tap | `key.*` |
| `input.pointer` | 移動、左/右ボタン、クリック | `pointer.*` |
| `input.scroll` | 垂直/水平スクロール | `wheel` |
| `input.text` | BMP の印刷可能テキスト | `text` |
| `storage.private` | パッケージ専用のキー/値保存 | `storage.*` |
| `display.info` | 表示設定の取得 | `display.config`, `session.ready.display` |
| `storage.document` | ユーザー選択文書の読込・保存 | `document.*`, `document.result` |
| `feedback.haptic` | 短い触覚フィードバック | `haptic.pulse` |
| `clipboard.write` | クリップボードへの書込 | `clipboard.write` |
| `system.share` | OS 標準共有 UI | `share.text` |

### ホスト拡張

| 権限 | 許可されること | 主なメッセージ |
| --- | --- | --- |
| `input.display-touch` | Display 側タッチ入力の切替 | `display.touch` |
| `session.disconnect` | 入力解放とトランスポート切断 | `session.disconnect` |

`text.unicode` と `transport.legacy-tcp-v1` は**能力 (capability)** であり、
パッケージが要求する権限ではない。`input.releaseAll` と `client.bye` は
権限不要（常に安全側に働くため）。

`storage.document` はホストのファイル選択 UI を仲介し、ユーザーが選んだ
内容だけを渡す。`feedback.haptic` と `clipboard.write` は前面セッションでのみ
動作する。`system.share` は共有内容をユーザーが確認できる UI を必須とする。
いずれも Android のクラスや Intent を規格上の API にしない。

## 6.3 要求・許可・能力の関係

```
実効権限 = 宣言 (manifest) ∩ ユーザー承認 ∩ ランタイム実装
入力送出 = 実効権限 ∧ 有効な実行セッション（hello 済み・前面・停止していない）
```

- `session.ready.permissions` = 実効権限。
- `session.ready.capabilities` = ランタイムが実装する機能の全体。
- 宣言が無い操作は `PERMISSION_NOT_DECLARED`。
- 宣言はあるが未承認は `PERMISSION_DENIED`。
- 承認後に剥奪された場合は `PERMISSION_REVOKED`。
- 実装が無い場合は `NOT_SUPPORTED`。
- トランスポート未接続は `NOT_CONNECTED`。
- 背面・停止・未ハンドシェイクは `NOT_ACTIVE`。

## 6.4 必須 / 任意と開発者の説明

manifest は `required` と `optional` を分け、各権限に `reason` を付けられる。
理由は**強く推奨**だが、無いだけではインストールを妨げない。ランタイムは
次の代替文を出す。

- 「No description has been provided. The intended purpose of this Input cannot be sufficiently determined.」
- 「The developer has not provided a reason for requesting this capability.」
- 「Developer information is unavailable.」
- 「The package source could not be verified.」
- 「This package is unsigned.」

表示は**開発者の主張**と**ランタイムが検証した情報**を分ける。

## 6.5 承認フロー（参照ランタイム）

1. ユーザーが `.w2in` を選択（または同梱パッケージを選択）。
2. `PackageReader` が構文・パス・サイズ・整合性・署名を検証。
3. ランタイムが生成した承認画面に次を表示する。
   - パッケージ名 / id / version
   - 開発者身元の主張（検証されていないこと）
   - 開発者が書いた説明（無い場合は代替文）
   - 要求された能力
   - 各能力について開発者の理由とランタイムの説明
   - required / optional
   - 判明している場合のパッケージ入手元
   - `.w2in` 全体の SHA-256 指紋
   - 署名検証結果
   - 署名鍵の信頼状態（新規 / ピン留めと一致 / 変更）
   - リモート入力と自動化のリスク警告
4. ユーザーが required / optional を個別に承認する。
5. 承認は「パッケージ指紋 + 署名鍵指紋 + 権限集合」に束縛する。
6. セッション開始。`session.ready` に実効権限を反映。
7. 実行中いつでも「Permissions」から変更でき、剥奪は次メッセージから
   即時反映される。

承認 UI は**ランタイムが生成**し、パッケージ内容で制御されてはならない。
未要求の権限は通常の承認一覧から省略できる。

警告文:

- 許可された Input は、直接の物理操作なしに操作を生成できる。
- 悪意ある Input は、リモートコンピュータで意図しない操作やデータ損失を
  起こし得る。
- 有効な署名は安全な動作を保証しない。
- 開発者の説明は実際の動作を保証しない。

## 6.6 自動化

手動入力・マクロ・タイマー・自動入力は、結果の入力イベントから区別できない。
`input.*` 権限は自動操作の可能性を明示的に含む。ランタイムは**能力**を
強制し、操作の目的が正当かどうかを推測しない。別個の automation 権限は
導入しない。

## 6.7 API の可用性と認可

SDK の API は権限が無くても存在する。呼び出しごとに:

1. 実行セッションとメッセージ送信元を検証。
2. メソッド名と引数を検証。
3. manifest の宣言を確認。
4. ユーザー承認を確認。
5. ランタイム能力と接続状態を確認。
6. すべて揃った場合だけ入力アダプタへ転送。

未認可の操作は入力アダプタやリモートコンピュータへ**決して転送しない**。
代わりに構造化エラーを返す。

```json
{ "ok": false, "error": { "code": "PERMISSION_NOT_DECLARED", "permission": "input.keyboard" } }
```

`OK` はランタイムの受理を意味し、リモート側での実行成功を保証しない。
公式 SDK を使うかどうかにかかわらず、すべての制限はランタイムで強制する。

## 6.8 セキュリティ通知

未宣言・未承認・剥奪・未実装の操作をブロックした場合、ランタイムは Input
とは独立に通知できる。参照実装は上部バナーにカテゴリ別・権限別の回数で集約し、
同じエラーの洪水を防ぐ。未認可呼び出しが権限付与ダイアログを自動で開くことはない。
停止用の信頼された操作を常に用意する。

## 6.9 署名と鍵の信頼（中央認証局なし）

Beta の参照実装:

- 署名は Ed25519、任意の detached 形式。
- `keyId` は自己申告であり、同一性の根拠にしない。
- 承認は公開鍵の SHA-256 指紋に束縛する。
- 初回承認時に指紋を **TOFU** でピン留めする。
- 更新時に指紋が変われば「CHANGED」と表示し、明示的な再承認を要求する。
- 署名の削除、権限の追加、パッケージ内容の変更でも再承認になる。
- 中央認証局・ストア・組織ポリシーを必須にしない。将来 trust provider
  として追加できる。

保証しないもの:

- `publisher.id` と鍵の結び付き（鍵はパッケージが持ってくる）。
- 鍵の失効・ローテーションの自動検証。
- 同一 publisher の複数パッケージの関連性。
- ストアによる審査・マルウェア判定。

UI で「署名検証済み」を「安全」「公式」と表現してはならない。

## 6.10 権限剥奪と解放

- 権限剥奪時、押下中の入力はランタイムが解放する。
- パッケージの `blur`、WebView 破棄、アプリ停止、画面回転、
  トランスポート切断でも解放する。
- 解放に失敗した場合（未接続など）は `input.released.sent` に
  実際に送れた数を出す。「解放した」と嘘をつかない。
- トランスポート切断後の再接続では押下を再生しない（二重入力より
  取りこぼしを選ぶ）。

## 6.11 禁止事項（規範）

- パッケージに RDP 資格情報・Cookie・トークンを渡す (MUST NOT)。
- 署名の有無だけで権限を自動付与する (MUST NOT)。
- `publisher` 文字列を認証済み発行者として表示する (MUST NOT)。
- 未認可の操作を入力アダプタへ転送する (MUST NOT)。
- 権限エラーでセッションや RDP を終了させる (MUST NOT)。
- legacy TCP の「untrusted」を理由に Android 側の保護を弱める
  (MUST NOT)。W2IN は RDP セッションだけを操作する。
