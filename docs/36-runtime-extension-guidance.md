# 36. Runtime 独自拡張の推奨設計指針

Status: **非規範的な補助文書（informative）。W2IN 1.0 の規範要件ではない。**
Date: 2026-12-18
Class: Informative / design guidance

- W2IN 基準: W2IN 1.0（`spec-v1.0`, `e1abd50`）。現行 main `4d9b467` とも照合。
- 先行実装: SWingRDP v1.3.0（2026-12-18 公開）。
- 第三者 Input: 分割GODAN 0.1.9（確認コミット `97cdb53`）。
- 英語版: [36-runtime-extension-guidance.en.md](36-runtime-extension-guidance.en.md)

## 36.1 目的と位置付け

Runtime が W2IN の共通規格を維持したまま独自 API を提供する場合、宣言ファイルの配置、
権限管理、API の公開方法が Runtime ごとに不必要に分散し得る。本指針は、その設計を
そろえるための推奨事項をまとめる。

背景:

- 分割GODAN の開発者である AoneSenbongi 氏から、Input 側の操作で Display の
  ローカル表示を拡大・縮小・移動したいという提案があった（SWingRDP Discussion #3）。
- SWingRDP Discussion #2 で、W2IN 規格を変更しない Runtime 独自拡張方式が整理された。
- SWingRDP が `content/extensions/SWingAPI.json` と `window.SWingAPI` を実装した。
- 分割GODAN 0.1.9 がこれを組み込み、代表が Android 実機・RDP 接続環境で
  拡大操作を確認した（端末・入力種別の詳細は未記録）。

本指針は、既存の独自拡張を W2IN 標準 API として事後認定するものではない。
Runtime への実装を義務付けず、Input への対応も義務付けない。本指針への対応は
W2IN 適合の条件ではない。

W2IN 1.0 の既存 MUST/SHOULD/MAY は引き続き有効である。本指針は正式規格を
上書きせず、安全性要件を緩和しない。

## 36.2 用語

| 用語 | 意味 |
| --- | --- |
| Runtime 独自拡張 | 特定 Runtime が提供する、W2IN 標準プロトコル外の任意機能 |
| 拡張宣言 | パッケージ内の通常の内容ファイル。Runtime 名・契約版・要求権限を記述 |
| 拡張権限 | Runtime が定義する権限。W2IN 標準権限ではない |
| 拡張セッション | 拡張権限と API 呼び出しの有効範囲。標準セッションに従属 |
| capability | 機能が存在することの広告。権限の付与ではない |
| 標準権限 | `manifest.json` の `permissions` に書く W2IN 権限 |
| 信頼主体 | 署名鍵指紋、または未署名 install ID |

## 36.3 基本原則

1. 拡張は Runtime が定義・管理する。W2IN 規格へ独自権限や独自メッセージを追加しない。
2. 拡張宣言は通常のパッケージ資産として置く。標準 `manifest.json` の権限欄に
   独自権限を追加しない。
3. 拡張 API は Runtime が提供する制限付き Bridge から公開する。
   Input が任意のネイティブ関数を定義できる設計にしない。
4. 独自権限は既定拒否とし、宣言・Runtime 能力・利用者承認・有効セッション・
   API 固有条件のすべてが揃った場合だけ付与する。
5. 拡張があっても、標準権限と承認手続を迂回してはならない。
6. 非対応 Runtime でも、Input は標準機能で可能な範囲で動作する。
7. 中央登録・中央承認・統一命名を必須にしない。
8. 特定 Runtime の API を他の Runtime に強制しない。

## 36.4 宣言ファイルの配置

推奨配置:

```text
content/
  index.html
  style.css
  app.js
  extensions/
    SWingAPI.json
    ExampleRuntimeAPI.json
```

- 各 Runtime は自分の宣言ファイル名、Schema、契約内容を定めて公開する。
- W2IN 側で全 Runtime 共通の独自権限宣言 Schema は新設しない。
- 複数 Runtime 向けの宣言を同じ `.w2in` に共存させてよい。
- 宣言の読み取り元は、検証済みのインストール済みパッケージとする。
  JavaScript が渡した JSON を権限の根拠にしない。
- `__w2in/`, `.w2in/`, `META-INF/` は予約済みであり、宣言を置かない。
- 宣言ファイルは通常の内容ファイルとして、整合性検証と署名検証の対象にする。

`content/extensions/` は推奨配置であり、W2IN 1.0 が必須とする配置ではない。Runtime は
別の安全な相対パスを定義できるが、予約領域を避け、宣言を通常の内容ファイルとして
検証対象にすべきである。

例（形式は Runtime ごとに異なる。いずれも説明用）:

```json
{
  "apiVersion": "1.0",
  "permissions": {
    "optional": [
      {
        "id": "swingrdp.display.zoom",
        "reason": "トラックパッドから RDP 映像を拡大・移動するため"
      }
    ]
  }
}
```

```json
{
  "contract": "example.runtime.display/2",
  "requests": [
    { "name": "display.scale", "required": false }
  ]
}
```

## 36.5 非対応 Runtime の挙動

- Runtime は自分が認識する宣言だけを処理する。
- 宣言ファイルの存在だけで独自権限を付与しない。
- 標準のパッケージ検証に成功している場合、非対応宣言の存在だけを理由に
  パッケージ全体を拒否しない設計が望ましい。
- ただし、通常のパス検証・サイズ検証・整合性検証・署名検証の対象から除外しない。
- 未知の**標準**権限・標準メッセージ型を拒否する W2IN の挙動は維持する。
- Runtime 独自拡張と W2IN 標準プロトコルを混同しない。

例: SWingRDP は他 Runtime 向け宣言を無視する。W2IN 標準の検証結果は変えない。

## 36.6 独自権限と利用者承認

推奨する実効権限:

```text
独自実効権限 = 独自宣言 ∩ Runtime 能力 ∩ 利用者承認
                 ∩ 現在の有効な標準セッション/拡張セッション
                 ∩ API 固有の実行条件
```

推奨事項:

- 最小権限。必要な権限だけを宣言させる。
- 既定拒否。宣言の存在だけでは付与しない。
- 承認は Runtime が管理する UI で行い、剥奪できる。
- 更新時は権限差分を確認し、変更された宣言・追加権限・信頼主体変更では
  再承認を要求する。
- 承認をパッケージ ID、信頼主体、パッケージ SHA-256、宣言 SHA-256、
  契約版、権限意味論の版、承認済み権限集合に結び付ける。
- 署名済みであることだけを理由に自動承認しない。
- 標準権限を使用する操作には、従来の標準承認も必要とする。
- 承認画面に、拡張の提供元、権限の意味、影響範囲、非対応時の挙動を示す。

SWingRDP の承認ストア実装や契約管理方式は一例であり、全 Runtime に必須ではない。
各 Runtime は同等の保証を満たす独自の方式を選べる。

## 36.7 API 公開と名前空間

- Runtime ごとに識別可能な名前空間を設ける。
- 例: `window.SWingAPI`, `swingrdp.display.zoom`。
- これらは例示であり、他の Runtime への採用を強制しない。
- Runtime は可能な限り次を公開する:
  - 宣言ファイル名と配置
  - 宣言形式と JSON Schema（任意）
  - 契約版
  - API 名、引数、戻り値
  - 権限名と意味
  - 利用者承認の方法
  - 非対応・権限拒否時の挙動
  - セッションの有効範囲
  - 更新互換性と廃止方針
- capability の広告は「機能がある」ことだけを示し、承認状態を示さない。
  Input は承認状態を別に照会する。

## 36.8 検出とフォールバック

Input は独自 API の存在を無条件に仮定しない。

推奨する確認順:

1. API オブジェクトの存在。
2. 契約版。
3. 現在の承認状態。
4. セッションが有効か。
5. 引数の範囲。

利用できない場合:

- 標準機能へフォールバックする。
- フォールバックが無い場合は、その機能だけを無効化し、Input 全体を停止しない。

分割GODAN の先行例（確認した実装）:

- `window.SWingAPI?.isAvailable` を確認。
- `describe()` で契約情報を取得。
- `permissions.approved` に `swingrdp.display.zoom` がある場合だけ利用。
- エラー時は `error.code` をログし、標準のポインタ UI を維持。

すべての Input に全 Runtime との完全互換性を要求しない。

## 36.9 複数 Runtime への対応

- 同等機能を複数の Runtime が別 API で提供してよい。
- Input は Runtime ごとの宣言を同梱し、実行環境に応じて選択できる。
- 片方の Runtime の承認が、他方の承認を意味しない。
- Runtime 開発者が自主的に共通契約を採用することを妨げない。
- W2IN 側に全独自 API の登録・承認・命名管理を行う中央機構は設けない。
- 似た名前や似た機能だけを根拠に互換性を仮定しない。

## 36.10 セキュリティとライフサイクル

| 考慮事項 | 推奨 |
| --- | --- |
| 宣言の検証 | サイズ、UTF-8、重複キー、未知フィールド、重複権限、未知権限、契約版を厳格に検証 |
| パッケージ整合性 | 宣言を含む全内容ファイルを検証 |
| 信頼主体との関連付け | 署名者指紋または未署名 install ID に承認を結び付ける |
| 権限剥奪 | 次の API 呼び出しから即時反映 |
| Input 切替 | 旧セッションの実効権限と保留要求を失効。永続承認の削除は要求しない |
| 一時停止・再開 | 再開時にセッションと権限を再確認 |
| 操作対象の変更 | 保留要求を破棄 |
| 引数 | 型、範囲、有限数を検証 |
| 頻度 | レート制限と保留要求数の上限 |
| Bridge | パッケージ origin とセッション世代を確認 |
| 非対応・未承認 | 構造化エラーで安全に拒否 |

具体的な実装方式、上限値、承認ストア形式は Runtime が決める。SWingRDP 固有の数値を
全 Runtime の必須要件にしない。

Input 切替時の失効は、旧セッションの実効権限と保留要求を無効にする意味である。
利用者が与えた永続承認を切替のたびに削除することを要求しない。権限剥奪や操作対象の
変更時は、受付済みで未実行の要求についても、実行直前の有効性を確認する設計を
推奨する。

### 36.10.1 整合性と署名の区別

W2IN 標準パッケージにおける整合性情報と署名は任意である（`spec/03` §5.5、§5.6）。
存在する場合の検証は省略しない。

Runtime が独自権限付与の追加条件として完全な整合性確認を要求することは、
標準パッケージの受理要件を変更することではない。標準パッケージとしての受理と、
独自拡張を有効化する条件を区別する。

## 36.11 先行実装事例: SWingRDP と分割GODAN

| 項目 | 確認結果 | 区分 |
| --- | --- | --- |
| W2IN 標準の拡張権限 | 存在しない | W2IN 標準 |
| SWingRDP 独自 API | `content/extensions/SWingAPI.json`, `window.SWingAPI`, `swingrdp.display.zoom` | SWingRDP 固有 |
| 分割GODAN の宣言 | `content/extensions/SWingAPI.json` を同梱 | 第三者 Input |
| 分割GODAN の利用 | `describe()` と `permissions.approved` を確認し、未対応時は標準 UI | 第三者 Input |
| 代表による拡大操作 | Android 実機・RDP 接続環境で確認と報告 | 実機確認（詳細未記録） |
| SWingRDP の JVM 試験 | 拡張宣言、承認、セッション、レート制限等の試験がある | 自動試験 |
| SWingRDP v1.3.0 | 2026-12-18 に Stable Release として公開 | 公開済み |
| 全端末・全操作の検証 | 未実施 | 未検証 |

代表による実機確認は、拡大操作が成立したことの確認であり、独自 API 呼び出し経路
そのもの（認可、エラー処理、フォールバック、レート制限等）を個別に検証したものでは
ない。SWingRDP の JVM 試験は Runtime 側の一部経路を検証するが、第三者 Input の
呼び出し経路全体を検証したものではない。

謝辞: 分割GODAN の開発、および Input 側からローカル表示を制御する拡張 API の提案について、
**AoneSenbongi 氏**に感謝する。Discussion #3 は氏の提案、Discussion #2 は Runtime 側の設計整理である。

本指針の公開によって、SWingRDP 固有 API が W2IN 標準 API や規格認証済み API になるものではない。

## 36.12 EasyW2IN と制作ツール

EasyW2IN などの汎用 Input 制作ツールは、標準 API のみに対応する構成を引き続き選べる。

- Runtime 独自 API への対応を必須にしない。
- 独自宣言ファイルの生成を必須にしない。
- 拡張プラグイン機構の実装を必須にしない。
- 標準 API のみを使う Input は、Runtime 間の相互運用性を重視する選択肢として維持される。
- 独自拡張を生成する場合も、各 Runtime の宣言 Schema と承認手続を勝手に定義せず、
  Runtime の公開資料に従う。

## 36.13 W2IN 1.0 との整合性確認

| W2IN 1.0 の規則 | 根拠 | 本指針での扱い |
| --- | --- | --- |
| 標準 manifest の権限は既知の W2IN 権限のみ。未知は拒否 | `spec/03` §5.4、`spec/04` §6.2 | 独自権限を manifest に入れず、拡張宣言に置く |
| 未知の標準メッセージ型は拒否 | `spec/02` §4.1 | 独自 API を標準メッセージとして送らず、Runtime Bridge を使う |
| integrity は content 全ファイルを列挙 | `spec/03` §5.5 | 拡張宣言も検証対象 |
| `__w2in/` 等は予約 | `spec/03` §5.1 | 宣言は `content/extensions/` 等の通常領域に置く |
| capability は権限付与ではない | `spec/02` §4.11 | 拡張 capability でも承認状態を別に確認 |
| 実効権限は宣言・承認・実装の積 | `spec/04` §6.3 | 独自権限も同じ考え方。標準権限を迂回しない |
| 信頼主体は署名鍵または未署名 install ID | `spec/04` §6.12 | 承認を信頼主体に結び付ける |
| 規格・パッケージ・プロトコル・製品版は独立 | `spec/06` | 拡張契約版も独立 |
| Runtime は許可された入力と保存だけを公開 | `spec/01` §3.3(4) | 独自 API は制限された抽象操作に限定 |
| 外部ネットワーク・任意ファイル・ネイティブ API 等を公開しない | `spec/07` §2 | 宣言・承認があっても許可しない |

確認の結果、本指針と W2IN 1.0 の規範要件に矛盾は見つからなかった。
新たな矛盾が見つかった場合は、規格を無断で改訂せず論点として報告する。

### 36.13.1 独自拡張の機能範囲

独自拡張の宣言・承認は、Runtime が提供する機能を利用するための条件であり、
ネイティブ権限を新たに発生させるものではない。

許可してはならない例（`spec/01` §3.3、`spec/07` §2 が既に禁止）:

- 任意のファイルアクセス
- 外部ネットワーク（インターネット、LAN、localhost）
- 生のネイティブ / Android API や Intent
- プロセス操作
- RDP 資格情報・セッション秘密の取得
- パッケージ間の分離境界の迂回
- 標準権限・承認手続の迂回

区別:

- **制限された抽象操作**: Runtime が媒介し、範囲・権限・セッションを検証する操作。
  例: ローカル表示の拡大・移動、触覚、クリップボード書き込み、
  ホスト UI による文書選択。
- **汎用的なネイティブ権限の開放**: ファイルシステム、ソケット、プロセス、
  Android 入力注入、特権サービスへの Binder など。独自拡張として提供しない。

拡張が禁止されたアクセスを必要とする場合は、設計を見直すか拒否する。
Runtime は、宣言や承認の有無にかかわらず W2IN 1.0 の禁止事項を強制する。

## 36.14 意図的に統一しなかった事項

- 宣言ファイルの Schema とキー名。
- 独自権限の識別子。
- API の形（同期・非同期、オブジェクト名）。
- 承認ストアの形式。
- レート制限・上限値。
- 複数 Runtime が対応する場合の優先順位。
- 共通 API 契約を採用するかどうか。
- 承認 UI の見た目。
- Runtime 間の承認移行（今回は行わない）。
- 共通拡張記述子の新設（今回は行わない）。

これらは Runtime 開発者の裁量に委ねる。中央登録制度は設けない（§36.9）。

## 36.15 残存する論点

1. `content/extensions/` を長期の共通配置とするか、各 Runtime が別パスを定義できる
   十分な余白を残すか。
2. 複数 Runtime 向け宣言が増えた場合の、利用者向け承認 UI の整理。
3. 第三者 Input の体系的適合性試験を誰が行うか。実行報告と適合性検証は別である。
4. EasyW2IN が独自拡張をどこまで表示・生成するか。
5. 分割GODAN 0.1.9 のタグは確認できなかった。確認した manifest は 0.1.9 と
   記載している。
6. 代表による実機拡大操作の端末・入力種別・RDP 接続先は未記録。

## 36.16 参照資料

- W2IN 1.0: https://github.com/KAKURITU-P/W2In/tree/spec-v1.0
- W2IN 規範索引: https://github.com/KAKURITU-P/W2In/blob/main/spec/README.md
- SWingRDP Discussion #2: https://github.com/KAKURITU-P/SWingRDP/discussions/2
- SWingRDP Discussion #3: https://github.com/KAKURITU-P/SWingRDP/discussions/3
- SWingRDP 拡張 API（英）: https://github.com/KAKURITU-P/SWingRDP/blob/v1.3.0/docs/swing-extension-api.md
- SWingRDP 拡張 API（日）: https://github.com/KAKURITU-P/SWingRDP/blob/v1.3.0/docs/swing-extension-api.ja.md
- SWingRDP Schema: https://github.com/KAKURITU-P/SWingRDP/blob/v1.3.0/docs/schemas/SWingAPI.schema.json
- SWingRDP 実装: https://github.com/KAKURITU-P/SWingRDP/tree/v1.3.0/app/src/main/kotlin/dev/swingrdp/w2in/extensions
- 分割GODAN: https://github.com/AoneSenbongi/SplitGODAN
  - 独自拡張宣言: `godan-w2in/content/extensions/SWingAPI.json`
