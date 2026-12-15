# 04. セッション・プロトコル v1

Status: 1.0（protocol v1）。`schemas/protocol.schema.json` が機械可読版。
数値は `runtime-core/src/main/kotlin/dev/w2in/core/Protocol.kt` が正。

Class: **Normative** for session protocol v1. See `spec/CONVENTIONS.md`.

## 4.1 トランスポート非依存

WebView とランタイムの間は、実装では `W2INNative.post(String) -> String`
（Android JS bridge）で 1 メッセージずつ JSON 文字列をやり取りする。
W2IN 仕様としては「1 メッセージ = 1 JSON オブジェクト」であり、
下位が JS bridge か postMessage かは問わない。

- エンコーディング: UTF-8。
- 1 メッセージの上限: **16 KiB**（JSON バイト列）。Web → Runtime の全
  メッセージに適用される。
- レート: **400 msg/s**、バースト **200**。超過は `rate_limited`。
- 未知のフィールドは無視してよい (MAY)。未知の `type` は拒否 (MUST)。
- フィールドごとの上限（`storage.set` の 64 KiB、document の 256 KiB など）は
  **ペイロード上限**であり、16 KiB のメッセージ上限と同時に達成できるとは
  限らない。実効上限は両者の最小値である。§4.9 を参照。

## 4.2 エンベロープ

```json
{ "v": 1, "type": "key.down", "code": 30 }
```

| フィールド | 型 | 必須 | 意味 |
| --- | --- | --- | --- |
| `v` | integer | 任意（既定 1） | メッセージ版。1 以外は拒否 |
| `type` | string | 必須 | メッセージ種別 |

## 4.3 同期 ack と認可

`post()` は同期的に次のいずれかを返す。

```json
{ "ok": true }
```

```json
{
  "ok": false,
  "error": {
    "code": "PERMISSION_NOT_DECLARED",
    "permission": "input.keyboard",
    "message": "permission is not declared by the package: input.keyboard"
  }
}
```

- `ok:true` は「ランタイムが受理した」ことだけを意味する。ホストへの到達や
  RDP への反映を保証しない（legacy TCP に ack が無いため）。
- 権限エラーは入力・セッション・RDP を終了させない。
- 非同期の通知は §4.5 のイベントで届く。

公開 ack コード:

| code | 意味 |
| --- | --- |
| `OK` | 受理（実際は `ok:true`） |
| `PERMISSION_NOT_DECLARED` | manifest に宣言が無い |
| `PERMISSION_DENIED` | 宣言はあるが未承認 |
| `PERMISSION_REVOKED` | 承認後に剥奪された |
| `NOT_SUPPORTED` | ランタイム / トランスポートが未実装 |
| `NOT_CONNECTED` | トランスポート未接続で送れない |
| `NOT_ACTIVE` | セッションが停止・背面・未ハンドシェイク |
| `INVALID_ARGUMENT` | 引数が不正。`detail` に詳細コード |

`INVALID_ARGUMENT` の `detail` 例: `invalid_scancode`, `invalid_delta`,
`invalid_button`, `invalid_wheel`, `input_limit`, `key_already_held`,
`button_already_held`, `empty_text`, `text_too_long`, `text_unsupported`,
`missing_request_id`, `invalid_request_id`, `invalid_storage_key`,
`storage_value_too_large`, `storage_full`, `document_too_large`,
`document_request_pending`, `invalid_mime_types`, `invalid_mime_type`,
`invalid_document_name`, `invalid_haptic_effect`, `invalid_subject`,
`text_too_large`。

プロトコル自体のエラーは別名を持つ: `message_too_large`, `rate_limited`,
`invalid_json`, `protocol_version_unsupported`, `missing_type`,
`handshake_required`, `handshake_duplicate`, `unknown_message_type`,
`internal_error`。

## 4.4 client → runtime

### 4.4.1 ハンドシェイク

```json
{ "v": 1, "type": "client.hello", "protocolVersion": 1,
  "capabilities": ["text.unicode", "pointer.relative", "wheel.axis",
                   "display.touch", "storage.kv", "session.disconnect"] }
```

- 最初の入力メッセージより前に **必ず** 1 回送る。
- 二重 hello は `handshake_duplicate`。
- 成功で `session.ready` が非同期に届く。
- `capabilities` はクライアントが理解できる**機能**の自己申告であり、
  権限の付与ではない。必須ではない。
- hello 後も、入力の送出自体は「前面かつ停止していない」セッションを要求する。

```json
{ "v": 1, "type": "client.bye" }
```

- 押下をすべて解放し、実行認可を取り消す。以後は再 hello が必要。
- トランスポートは直ちには停止しない（ランタイムのポリシー次第）。

### 4.4.2 キーボード

| type | フィールド | 範囲 | 必要権限 |
| --- | --- | --- | --- |
| `key.down` | `code` | 0..127（Windows Set-1） | `input.keyboard` |
| `key.up` | `code` | 0..127 | `input.keyboard` |
| `key.tap` | `code` | 0..127。down と up を 1 メッセージで行う | `input.keyboard` |
| `text` | `text` | 印刷可能 BMP、最大 64 コードポイント | `input.text` |

- `extended` (boolean, 既定 false): 拡張スキャンコード。
- 同じキーの二重 down は無視、押していないキーの up は無視（冪等）。
- `key.tap` 中に同じキーが押されている場合は `INVALID_ARGUMENT`
  (`key_already_held`)。
- 修飾キーはパッケージが明示的に down/up する。ランタイムは
  `c/s/a/w` フラグを合成しない。同時押しは
  `SHIFT down → A down → A up → SHIFT up` のように送る。
- `text` は 1 コードポイントにつき 1 イベント。サロゲート/非 BMP と
  制御文字は `INVALID_ARGUMENT` (`text_unsupported`)。

```json
{ "v": 1, "type": "key.down", "code": 42 }
{ "v": 1, "type": "key.down", "code": 30, "extended": false }
{ "v": 1, "type": "text", "text": "W2INテキスト" }
```

### 4.4.3 ポインタ

| type | フィールド | 範囲 | 必要権限 |
| --- | --- | --- | --- |
| `pointer.move` | `dx`, `dy` | 各 ±2048 | `input.pointer` |
| `pointer.button` | `button` (`left`/`right`), `down` | — | `input.pointer` |
| `pointer.click` | `button` | — | `input.pointer` |
| `wheel` | `dx`, `dy` | 各 ±1200 | `input.scroll` |

- `pointer.move` の単位は「W2IN ポインタ単位」（デバイス非依存）。
  Runtime Core は範囲検証だけを行い、値を変更せずホストへ渡す。
  Transport もカーソル感度を適用しない。WingRDP Display が自身の
  `SENSITIVITY=2` を適用する。Input は特定 transport の倍率を意識しない
  （`docs/17-input-developer-guide.md` 17.7.1）。
- `button` down/up は冪等。保持中に `pointer.click` は
  `INVALID_ARGUMENT` (`button_already_held`)。
- `wheel` の `dy` 正は下方向（Display の `scroll` にそのまま渡す）。

```json
{ "v": 1, "type": "pointer.move", "dx": 12, "dy": -8 }
{ "v": 1, "type": "pointer.button", "button": "left", "down": true }
{ "v": 1, "type": "wheel", "dx": 0, "dy": 120 }
```

### 4.4.4 表示・制御

| type | フィールド | 意味 | 必要権限 |
| --- | --- | --- | --- |
| `display.touch` | `enabled` (bool) | Display 側タッチ入力を切り替える | `input.display-touch`（拡張） |
| `input.releaseAll` | — | 押下中の key/button をすべて解放 | 不要（常に安全） |
| `session.disconnect` | — | 解放 → `disconnect` → flush → 停止 | `session.disconnect`（拡張） |
| `ping` | `t` (number) | `pong` を返す | 不要 |

`session.disconnect` は解放イベントを送信キューへ積み、
**書き込み完了を待ってから**切断する。切断後の再接続はユーザー操作
（またはランタイムのポリシー）で行う。

### 4.4.5 ストレージ

```json
{ "v": 1, "type": "storage.get", "requestId": 1, "key": "preset.main" }
{ "v": 1, "type": "storage.set", "requestId": 2, "key": "preset.main", "value": "..." }
```

- 必要権限: `storage.private`。
- `requestId` はクライアントが採番し、応答と対応付ける（数値または文字列）。
  文字列は最大 256 文字。超過は `INVALID_ARGUMENT` (`invalid_request_id`)。
- `key`: `^[A-Za-z0-9._-]{1,64}$`。
- `value`: UTF-8 で最大 64 KiB。合計 256 KiB を超えると `storage_full`。
- 応答は `storage.value` / `storage.ack`。失敗時は `storage.ack`
  (`ok:false`) と `error` の両方が届き得る。

### 4.4.6 ホスト API

| type | フィールド | 必要権限 |
| --- | --- | --- |
| `document.open` | `requestId`, `mimeTypes?` | `storage.document` |
| `document.save` | `requestId`, `text`, `suggestedName?`, `mimeType?` | `storage.document` |
| `haptic.pulse` | `effect` (`tick`/`tap`/`long-press`/`confirm`/`reject`) | `feedback.haptic` |
| `clipboard.write` | `text` | `clipboard.write` |
| `share.text` | `text`, `subject?` | `system.share` |

- `document.open/save` の ack は「ホストの選択 UI を開始した」ことだけを意味する。
  実際の結果は非同期の `document.result` で返る。
- `requestId` は同時に 1 件だけ保留できる。
- 文書は UTF-8 テキスト、最大 256 KiB。ユーザーが選んだ内容だけを渡す。
- `haptic.pulse` は前面セッションのみ。非対応端末は `NOT_SUPPORTED`。
- `clipboard.write` は書き込みのみ。読み取り API は無い。
- `share.text` はホストが内容を確認できる UI を出してから共有する。

## 4.5 runtime → client イベント

| type | 主なフィールド | タイミング |
| --- | --- | --- |
| `session.ready` | §4.5.1 | hello 受理直後 |
| `display.config` | `uiLanguage`, `keyboardLayout`, `theme`, `cursorSpeed`, `scrollSpeed`, `naturalScroll`, `scrollInertia` | `display.info` 承認済みでホスト config を受信時 |
| `transport.state` | `state` (`disconnected`/`connecting`/`connected`), `kind`, `detail` | 接続状態の変化 |
| `viewport.changed` | `widthCss`, `heightCss`, `devicePixelRatio`, `densityDpi`, `orientation`, `displayId`, `insetsCss{top,right,bottom,left}` | 画面回転・分割変更 |
| `permissions.changed` | `permissions`, `revoked` | 実行中の承認・剥奪 |
| `input.released` | `reason`, `count`, `sent` | 一括解放時 |
| `storage.value` | `requestId`, `key`, `value` (null 可) | `storage.get` 応答 |
| `storage.ack` | `requestId`, `ok`, `key` | `storage.set` 応答 |
| `document.result` | `requestId`, `action`, `ok`, `cancelled`, `name?`, `mimeType?`, `text?`, `size?`, `error?` | 文書操作の完了 |
| `pong` | `t` | `ping` 応答 |
| `error` | `code`, `message`, `requestId?`, `permission?`, `detail?` | 拒否・失敗 |

### 4.5.1 `session.ready`

```json
{
  "v": 1,
  "type": "session.ready",
  "sessionId": "…UUID…",
  "protocolVersion": 1,
  "specVersion": "0.1",
  "package": {
    "id": "dev.w2in.fx",
    "name": "W2IN FX Pad",
    "version": "0.1.0",
    "publisherId": "dev.w2in",
    "publisherName": "W2IN Reference",
    "manifestSha256": "…",
    "packageSha256": "…",
    "signatureVerified": true,
    "signerKeyId": "dev.w2in.reference"
  },
  "transport": { "kind": "legacy-tcp-v1", "state": "connected" },
  "capabilities": ["display.info", "input.display-touch", "input.keyboard",
                   "input.pointer", "input.scroll", "input.text",
                   "session.disconnect", "storage.private", "text.unicode",
                   "transport.legacy-tcp-v1"],
  "permissions": ["input.keyboard", "input.pointer", "input.scroll", "input.text"],
  "requestedPermissions": ["input.keyboard", "input.pointer", "input.scroll",
                           "input.text", "storage.private"],
  "requiredPermissions": ["input.keyboard", "input.pointer", "input.scroll", "input.text"],
  "optionalPermissions": ["storage.private"],
  "permissionDetails": [
    { "id": "input.keyboard", "required": true, "reason": "…",
      "runtimeDescription": "Generate keyboard key press and release events.",
      "declared": true, "supported": true, "granted": true, "revoked": false }
  ],
  "viewport": { "widthCss": 400, "heightCss": 900, "devicePixelRatio": 2.625,
                "densityDpi": 420, "orientation": "portrait", "displayId": 0,
                "insetsCss": { "top": 0, "right": 0, "bottom": 0, "left": 0 } },
  "limits": { "maxMessageBytes": 16384, "maxHeldKeys": 16,
              "maxTextCodePoints": 64, "maxDelta": 2048,
              "maxWheel": 1200, "maxStorageValue": 65536 },
  "client": { "requestedCapabilities": ["text.unicode"] }
}
```

- `permissions` は実効権限（宣言 ∩ 承認 ∩ 実装）。
- `capabilities` はランタイムが実装する機能の全体であり、権限の付与ではない。
  パッケージはこれを見て graceful degradation できる。
- `permissionDetails` は required/optional、開発者理由、ランタイム説明、
  承認・剥奪状態を区別して返す。
- `display` は `display.info` が承認され、ホスト config を受信済みの場合のみ。
- `signatureVerified` は署名の自己整合性のみ。publisher の信頼性ではない。
- `client.requestedCapabilities` は `client.hello` で自己申告された値の写しで
  あり、権限でも交渉結果でもない。Runtime は制御メッセージのサイズを保つため、
  件数・長さを制限して返すことがある (MAY)。パッケージはこれを権限判断に
  使ってはならない (MUST NOT)。

## 4.6 エラーと通知

- `error` イベントは ack と同じ内容を非同期にも通知する。
- ランタイムは未宣言・未承認・剥奪・未実装の操作を検出したとき、
  パッケージとは独立した UI 通知を出せる。参照実装は上部バナーに集約する。
- 未認可操作は権限付与ダイアログを自動で開かない。

## 4.7 押下解放の順序（規範）

1. キー: **後から押した順**に up（結果として修飾キーが最後）。
2. ボタン: **後から押した順**に up。
3. キー解放 → ボタン解放の順。
4. `session.disconnect` では、解放 → `disconnect` フレーム → flush →
   ソケット停止。
5. トランスポート切断を検出した場合、台帳は再送せず破棄し、
   `input.released` に `sent:0` を記録する。

例: `A down, Shift down, left button down` の解放は
`Shift up, A up, left up`。

## 4.8 legacy TCP への対応

`transport-legacy` は W2IN イベントを次のフレームへ変換する。
W2IN の意味論（冪等性・台帳・範囲・権限）は Runtime 側で既に適用済み。

| W2IN | legacy TCP |
| --- | --- |
| `Key(sc, down, ext)` | `{"t":"key","sc":sc,"down":down,"c":0,"s":0,"a":0,"w":0,"e":ext?1:0}` |
| `Text(cp)` | `{"t":"unicode","cp":cp}` |
| `PointerMove(dx,dy)` | `{"t":"mouse","dx":dx,"dy":dy}` |
| `PointerButtonEvent` | `{"t":"btn","btn":"left","down":true}` |
| `PointerClick` | `{"t":"tap","btn":"left"}` |
| `Wheel(dx,dy)` | `{"t":"scroll","dx":dx,"dy":dy}` |
| `DisplayTouch` | `{"t":"display_touch","enabled":true}` |
| `Disconnect` | `{"t":"disconnect"}` |
| （接続時） | `{"t":"hello","v":1,"app":"wingrdpad-w2in","displayTouch":true}` |

legacy の正確な形は `docs/INPUT_PROTOCOL.md`（WingRDP 側）と
`transport-legacy/.../LegacyTcpTransport.kt` を正とする。

## 4.9 サイズ上限の契約

### 4.9.1 二種類の上限

W2IN は「メッセージ全体」と「個別ペイロード」を区別する。

| 層 | 上限 | 単位 | 適用 |
| --- | --- | --- | --- |
| 制御メッセージ全体 | 16 KiB | UTF-8 JSON バイト列 | 双方向。`storage.value` / `document.result.text` など大容量ペイロードを持つイベントを除く |
| storage value | 64 KiB | デコード後の UTF-8 | 1 キーの値。パッケージ合計 256 KiB |
| document text | 256 KiB | デコード後の UTF-8 | open 結果・save 要求 |
| clipboard text | 8 KiB | デコード後の UTF-8 | `clipboard.write` |
| share text | 16 KiB | デコード後の UTF-8 | `share.text` |
| text | 64 コードポイント | Unicode | `text` |

「ペイロード上限」は、そのフィールド単体の最大値である。メッセージ全体の
上限を置き換えない。

### 4.9.2 実効容量

ペイロードを含むメッセージの実効上限は、メッセージ上限とペイロード上限の
最小値である。

```text
実効ペイロード <= メッセージ上限
                  - エンベロープ（v, type, requestId, key, メタデータ）
                  - JSON エスケープによる増加
```

- 上限は常に**エンコード後の UTF-8 バイト数**で数える。文字数ではない。
- JSON エスケープは、`"` と `\` を 2 バイト、制御文字を最大 6 バイト
  (`\u0000`) に増やす。非 ASCII は UTF-8 のバイト数（日本語は 1 文字 3 バイト）
  で数える。
- メタデータ（`requestId`、`key`、`suggestedName`、`mimeType`、`subject` など）も
  メッセージ予算を消費する。
- したがって、64 KiB の storage value や 256 KiB の document を 1 メッセージで
  送れるとは限らない。ASCII の実測例では、16 KiB に収まる storage value は
  約 16.3 KiB、document は約 16.3 KiB であった。
- **Runtime は、実装上利用できない容量を保証してはならない (MUST NOT)。**
  `session.ready.limits` の値は上限であり、1 メッセージで同時に達成できる
  ことを意味しない。`maxMessageBytes` と併記して解釈する。

### 4.9.3 方向

- **Web → Runtime**: メッセージ全体の 16 KiB 上限を Runtime が検査する。
  ペイロードを含む要求は、両方の上限の最小値に従う。
- **Runtime → Web**: 制御メッセージは 16 KiB 以下でなければならない (MUST)。
  `storage.value` や `document.result.text` のような大容量ペイロードを持つ
  イベントは、対応するペイロード上限以下でなければならない (MUST)。
  Runtime は、ペイロード上限を超える単一イベントを送ってはならない
  (MUST NOT)。
- 参照実装は outbound のバイト数検査をまだ実装していない。現状の制御イベントは
  小さいが、16 KiB 以下であることはテストで確認する必要がある。outbound の
  ハード上限は防御の深さとして 1.0 後の実装課題とする。
- 方向ごとの非対称性は v1 の性質である。将来の拡張で解消できる。

### 4.9.4 読み込み可能だが書き戻せないデータ

v1 では、次の非対称性があり得る。

- `storage.get` は 64 KiB の値を返せるが、`storage.set` は 16 KiB の
  メッセージ上限のため同じ値を 1 メッセージで書き戻せない。
- `document.open` は 256 KiB の本文を返せるが、`document.save` は同じ本文を
  1 メッセージで送れない。

規則:

- Runtime はデータを黙って切り捨ててはならない (MUST NOT)。
- パッケージは、読み込んだデータが書き戻せない可能性を扱わなければならない
  (MUST)。キー分割、Input 自身のエクスポート、ホストの保存 UI、
  将来の能力拡張などを使う。
- Runtime は `limits` で `maxMessageBytes` と各ペイロード上限を公開し、
  実効書き込み上限を利用者が誤解しない説明を提供する (SHOULD)。
- この非対称性は不具合ではなく v1 の制限である。1.0 で新しい転送方式を
  必須にしない。

### 4.9.5 構造化エラー

上限超過は、次の順序で判定し、構造化して返す。

1. メッセージ全体が 16 KiB を超える: `message_too_large`
2. メッセージが収まり、ペイロードがフィールド上限を超える:
   `INVALID_ARGUMENT` + `detail`

| 状況 | ack | 追加情報 |
| --- | --- | --- |
| メッセージ全体 > 16 KiB | `{ok:false,error:{code:"message_too_large",...}}` | 非同期 `error` も可 |
| storage value > 64 KiB | `INVALID_ARGUMENT` | `detail:"storage_value_too_large"` |
| storage 合計 > 256 KiB | `INVALID_ARGUMENT` | `detail:"storage_full"` |
| document > 256 KiB | `INVALID_ARGUMENT` | `detail:"document_too_large"` |
| clipboard > 8 KiB | `INVALID_ARGUMENT` | `detail:"text_too_large"` |
| share > 16 KiB | `INVALID_ARGUMENT` | `detail:"text_too_large"` |
| text > 64 コードポイント | `INVALID_ARGUMENT` | `detail:"text_too_long"` |
| text が空 | `INVALID_ARGUMENT` | `detail:"empty_text"` |

- 上限超過はセッション、入力、RDP を終了させない (MUST)。
- エラーは `code`、`message`、必要なら `requestId`、`permission`、`detail` を
  持つ構造化オブジェクトである (MUST)。
- 同じ要求に対して `storage.ack` (`ok:false`) と `error` の両方が届くことが
  ある。パッケージは両方を処理する。

### 4.9.6 既存 0.1 Input との互換性

- 1.0 は既存のペイロード上限を引き下げない。
- 現在 16 KiB 以内で動作している 0.1 Input のメッセージは、そのまま受理される。
- 16 KiB を超える単一メッセージを送っていた Input は、現行 Runtime でも
  動作していない。1.0 はそれを新たに壊すものではない。
- 0.1 パッケージの受理義務は**形式・互換性上の受理**である。不正な署名、
  未宣言・未承認の権限、ユーザー承認の欠如、範囲外の値は、従来どおり拒否する。
  「0.1 だから実行する」ではない。
- capability 付きの拡張は、capability を広告しない旧 Runtime / 旧 Input に
  影響しない。

### 4.9.7 双方向制限の既存動作への影響

- 今回の W2IN 1.0 は、Runtime → Web の大容量イベントに新たな 16 KiB 制限を
  課さない。既存の 256 KiB document 結果や 64 KiB storage 値は変わらない。
- 新たに明文化するのは「制御メッセージは双方向で 16 KiB 以下」という境界で
  あり、参照実装はこれを実質満たす。
- もし将来の Runtime が outbound に追加のハード上限を設ける場合、ペイロード
  上限内の正当なイベントを拒否してはならない。拒否するなら capability で
  交渉し、パッケージへ影響を文書化する。
- 攻撃面: inbound は 16 KiB × 400 msg/s で抑えられる。outbound は Runtime が
  生成するため、パッケージの要求レートとペイロード上限で抑えられる。
  チャンク転送を追加する場合は、総量・同時数・タイムアウトを併せて定義する。

### 4.9.8 将来の大容量転送

1.0 はチャンク転送を必須にしない。1.0 後の設計案は
`docs/22-message-transfer-design.md` を参照。導入する場合は capability
（例 `transfer.chunked-v1`）で交渉し、16 KiB の制御メッセージ上限を
引き上げない。

## 4.10 エラーコードと detail

- `error.code` は主要なエラー種別、`error.detail` は補助的な詳細コードである。
- v1 の `code` には、歴史的に一部の detail 値も入っている。受信側は
  `schemas/protocol.schema.json` に列挙された値を受け入れなければならない
  (MUST)。
- 新しい値は追加してよい (MAY)。既存値を削除・意味変更してはならない
  (MUST NOT)。削除や意味変更は protocol の major 変更を必要とする。
- パッケージは未知の `code` / `detail` を安全に無視し、ログに記録すべきである
  (SHOULD)。

## 4.11 capability

- v1 の capability は**不透明な文字列**である。パッケージは完全一致で
  feature detection しなければならない (MUST)。未知の capability は無視する
  (MUST)。
- capability は権限付与ではない。`session.ready.capabilities` に
  `input.keyboard` があっても `input.keyboard` 権限が付与されたことにはならない。
- v1 の capability には、権限名（`input.keyboard`）、プロトコル機能
  （`text.unicode`）、transport 名（`transport.legacy-tcp-v1`）が混在し得る。
  これは名前空間としては未整理である。1.0 は完全一致による検出を要求し、
  中央レジストリを要求しない。
- クライアントの `client.hello.capabilities` は、クライアントが理解できる
  機能の自己申告であり、権限でも Runtime の保証でもない。
- 将来の版で名前空間と登録規則を定義できる（`docs/19` §19.9）。

## 4.12 必須フィールドと既定値

| メッセージ | フィールド | Schema | v1 参照実装 | 1.0 の扱い |
| --- | --- | --- | --- | --- |
| `pointer.button` | `down` | 必須 | 省略時 `false` | パッケージは明示する (SHOULD)。Runtime は v1 互換のため既定値を維持してよい (MAY) |
| `display.touch` | `enabled` | 必須 | 省略時 `true` | 同左 |

- Runtime は、上記以外の既定値を独自に作ってはならない (MUST NOT)。
- 将来の protocol 版で必須化する場合は、互換性影響を評価し、移行期間を設ける。
- Schema は必須、Runtime が寛容である状態は、意図的な v1 の差として記録する。

## 4.13 同期 ack と非同期イベントの契約

- Web → Runtime の各メッセージは、Runtime が受理した場合も拒否した場合も、
  同期 ack を 1 つ返す (MUST)。ack は `{"ok":true}` または
  `{"ok":false,"error":{...}}` である。
- ack は W2IN API 境界の契約であり、下位トランスポートの性質ではない。
  下位が非同期（`postMessage` 等）の場合、Runtime または Runtime 提供の
  アダプタが ack と `requestId` の対応を境界で提供する (MUST)。
  ack を提供できない生の非同期チャネルは v1 のメッセージチャネルではない。
- ack は「Runtime が受理または拒否した」ことだけを意味する。ホストへの到達、
  RDP への反映、非同期処理の完了を意味しない。
- 非同期イベントは別メッセージである。`requestId` を持つ要求には、最終結果
  （`storage.value`, `storage.ack`, `document.result`）または `error` が
  非同期で届き得る。

| 要求 | 同期 ack | 非同期イベント |
| --- | --- | --- |
| `client.hello` | `ok:true` | `session.ready` |
| `ping` | `ok:true` | `pong` |
| `storage.get` | `ok:true` | `storage.value` |
| `storage.set` | `ok:true` | `storage.ack` |
| `document.open` / `save` | `ok:true`（ホスト UI 開始） | `document.result` |
| `input.releaseAll` | `ok:true` | `input.released` |
| 入力・権限エラー | `ok:false` | `error`（ack と同内容のことがある） |

- ack と非同期イベントの順序は保証しない。スレッド境界により、イベントが
  ack より先にページへ届くことがある。パッケージは `requestId` で対応付け、
  順序に依存してはならない (MUST)。
- `ok:false` の ack に対して、追加の非同期イベントを仮定してはならない
  (MUST NOT)。ただし `storage.ack` (`ok:false`) と `error` の両方が届く
  場合はある。
- 同じ `requestId` に対する最終結果は 1 回だけ届く (MUST)。パッケージは
  未知の `requestId` の結果を無視する (MUST)。
- `session.ready` は `client.hello` への非同期イベントであり、hello の ack は
  `ok:true` である。SDK は `session.ready` で ready を立てる (SHOULD)。
- `session.disconnect` の後、そのセッション世代の非同期イベントを送っては
  ならない (MUST)。停止後の結果は破棄する。
- 非同期イベントの配送は、セッション世代とページの active 状態を確認する
  (MUST)。旧世代のイベントを新しいページへ配送してはならない (MUST NOT)。

実装メモ（W2IN Box）: bridge 呼び出しは同期処理し、`toWeb` は UI スレッドへ
キューする。したがって ack の返却とイベント配送の順序は保証されない。
パッケージ側はイベント駆動で待つこと。
