# 03. W2IN 0.1 仕様（概要）— Beta

Status: **Provisional**. 0.1 は実装から得た知見で改訂する前提の草案である。
規範要件は「MUST / SHOULD / MAY」で示す。数値・識別子は
`runtime-core/.../Protocol.kt` と一致させること。

## 3.1 用語

| 用語 | 定義 |
| --- | --- |
| **パッケージ** | `.w2in`（ZIP）。`manifest.json`、`content/`、任意の `META-INF/` を持つ |
| **ランタイム** | パッケージを検証・実行するホスト。例: `WingRDPad-W2IN` |
| **ホスト** | RDP 表示側。例: WingRDP Display / SWingRDP |
| **トランスポート** | ランタイムからホストへ入力を運ぶ経路。例: legacy TCP adapter |
| **セッション** | 1 パッケージの実行と、その WebView ↔ ランタイム間の状態 |
| **承認 (approval)** | ユーザーがパッケージの実行と権限付与を明示的に許可すること |
| **押下台帳 (ledger)** | 送信済みの key/button down を追跡し、必ず up に戻すための状態 |

## 3.2 レイヤ

W2IN は 2 層に分かれる。

1. **パッケージ層**: ZIP レイアウト、manifest、整合性、任意の署名、
   権限要求。実装非依存。
2. **セッション層**: WebView とランタイムの間のメッセージ
   (`docs/04-protocol.md`)。ここも実装非依存だが、ランタイムが
   提供する能力（capability）に依存する。

トランスポートはセッション層の下にあり、W2IN 仕様の一部ではない。
legacy TCP は WingRDP 互換のためのアダプタであり、その制約は
`docs/10-limitations.md` に分離する。

## 3.3 セキュリティ原則（規範）

1. パッケージは**既定で untrusted**。署名の有無は信頼の代替にしない。
2. パッケージに公開する API は**許可された入力と保存だけ**。
   生の RDP、ファイル、ソケット、Android 入力、プロセス API を
   公開してはならない (MUST NOT)。
3. RDP の資格情報・セッション秘密をパッケージへ渡してはならない
   (MUST NOT)。
4. ネットワーク（インターネット / LAN / localhost）は既定で無効。
   パッケージは外部へ通信できない (MUST NOT)。
5. ユーザー承認なしに権限を付与してはならない (MUST NOT)。
   ただしテスト用の明示的な開発モードはこの限りでない。
6. down を送った key/button は、blur・切断・終了・明示要求のいずれでも
   up に戻す (MUST)。戻せない場合は「送れなかった」ことを記録する。
7. 実装は未知の権限・未知のメッセージ・範囲外の値を拒否する (MUST)。
8. パッケージ固有の例外処理をランタイムに入れてはならない (MUST NOT)。

## 3.4 身元の区別

以下は**別物**として扱う。

| 概念 | 何を表すか | 誰が保証するか |
| --- | --- | --- |
| package identity | `manifest.id` + version | パッケージ作者（自己申告） |
| publisher identity | `manifest.publisher` | パッケージ作者（自己申告） |
| integrity | `integrity.files` の SHA-256 | 改変検出のみ |
| signature | `META-INF/publisher.sig` (Ed25519) | 鍵の同一性のみ。信頼の根拠は別途必要 |
| user approval | 実行・権限の同意 | ユーザー |
| granted permissions | 実際に有効な権限 | ランタイム |
| runtime session auth | セッション ID / ハンドシェイク | ランタイム |
| remote desktop auth | RDP の資格情報 | ホスト（W2IN の外） |

## 3.5 適合性 (conformance)

**ランタイム**は次を満たす:

- manifest を厳格に検証し、未知の権限を拒否する。
- セッション層のメッセージを検証し、ack を返す。
- 押下台帳を持ち、解放を保証する。
- 実装する capability を `session.ready` で正しく列挙する。
- 実装しない機能を「実装済み」と詐称しない。

**パッケージ**は次を満たす:

- 有効な manifest と整合性を持つ。
- 要求する権限を最小にする (SHOULD)。
- `client.hello` を最初に送る。
- 受信した `error` を無視せず、必要に応じて UI に出す (SHOULD)。

**アダプタ**は次を満たす:

- 対象ホストのプロトコルに忠実で、W2IN の意味論を壊さない。
- 能力差（認証なし・ack なし等）を文書化する。
- 切断時に二重入力を避ける（再送より取りこぼしを選ぶ）。

## 3.6 バージョニング

- `specVersion`: パッケージ仕様。現在 `0.1`（`0.1.x` 可）。
- `protocolVersion`: セッション層のワイヤ互換。現在 `1`。
- 破壊的変更は protocolVersion を上げ、manifest の `protocol.min/max`
  で交渉する。0.1 の間は互換保証をしない。

## 3.7 非目標

- RDP クライアント自体の再実装。
- Android への入力注入（untrusted 経路のみ）。
- パッケージストア、決済、配信、DRM。
- 特定 UI フレームワークの強制。
- VN/FX の完全なコード移植（次フェーズで操作互換を評価）。
