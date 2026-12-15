# 04. セッション・プロトコル v1

Status: Beta。`schemas/protocol.schema.json` が機械可読版。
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

## 4.9 サイズ上限の意味

| 層 | 上限 | 適用 |
| --- | --- | --- |
| メッセージ全体 | 16 KiB（UTF-8 JSON） | Web → Runtime の全メッセージ |
| storage value | 64 KiB（UTF-8） | 1 キーの値。合計 256 KiB |
| document text | 256 KiB（UTF-8） | open 結果・save 要求 |
| clipboard text | 8 KiB（UTF-8） | `clipboard.write` |
| share text | 16 KiB（UTF-8） | `share.text` |
| text | 64 コードポイント | `text` |

- 16 KiB は「JSON 全体」の上限であり、フィールドだけの上限ではない。
- フィールド上限が 16 KiB より大きくても、16 KiB を超えるメッセージは
  `message_too_large` で拒否される。メッセージが 16 KiB 以内なら、
  フィールド上限の超過は `INVALID_ARGUMENT` の `detail` で返る。
- Runtime → Web のイベント（`storage.value`, `document.result` など）は
  対応するペイロード上限まで大きくなり得る。v1 の参照実装は 16 KiB の
  同種検査を outbound に行っていない。方向ごとの上限は将来の版で定義する。
- JSON のエスケープにより、文字数とバイト数は一致しない。上限は常に
  エンコード後のバイト数で考える。
- 16 KiB は制御メッセージの上限であり、大容量データの転送方式は
  未定義である。0.2 向けの設計案は `docs/22-message-transfer-design.md`。
