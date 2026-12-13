# 04. セッション・プロトコル v1

Status: Beta。`schemas/protocol.schema.json` が機械可読版。
数値は `runtime-core/src/main/kotlin/dev/w2in/core/Protocol.kt` が正。

## 4.1 トランスポート非依存

WebView とランタイムの間は、実装では `W2INNative.post(String) -> String`
（Android JS bridge）で 1 メッセージずつ JSON 文字列をやり取りする。
W2IN 仕様としては「1 メッセージ = 1 JSON オブジェクト」であり、
下位が JS bridge か postMessage かは問わない。

- エンコーディング: UTF-8。
- 1 メッセージの上限: **16 KiB**（JSON バイト列）。
- レート: **400 msg/s**、バースト **200**。超過は `rate_limited`。
- 未知のフィールドは無視してよい (MAY)。未知の `type` は拒否 (MUST)。

## 4.2 エンベロープ

```json
{ "v": 1, "type": "key.down", "code": 30 }
```

| フィールド | 型 | 必須 | 意味 |
| --- | --- | --- | --- |
| `v` | integer | 任意（既定 1） | メッセージ版。1 以外は拒否 |
| `type` | string | 必須 | メッセージ種別 |

## 4.3 同期 ack

`post()` は同期的に次のいずれかを返す。

```json
{ "ok": true }
```

```json
{ "ok": false, "error": { "code": "permission_denied", "message": "permission is not granted: input.keyboard" } }
```

- ack は「ランタイムが受理した」ことだけを意味する。ホストへの到達や
  RDP への反映を保証しない（legacy TCP に ack が無いため）。
- 非同期の通知は §4.5 のイベントで届く。

## 4.4 client → runtime

### 4.4.1 ハンドシェイク

```json
{ "v": 1, "type": "client.hello", "protocolVersion": 1,
  "capabilities": ["input.keyboard", "input.pointer", "text.unicode"] }
```

- 最初の入力メッセージより前に **必ず** 1 回送る。
- 二重 hello は `handshake_duplicate`。
- 成功で `session.ready` が非同期に届く。
- `capabilities` はクライアントが理解できる能力の自己申告。必須ではない。

```json
{ "v": 1, "type": "client.bye" }
```

- 押下をすべて解放する。セッション自体は終了しない。

### 4.4.2 キーボード

| type | フィールド | 範囲 |
| --- | --- | --- |
| `key.down` | `code` | 0..127（Windows Set-1） |
| `key.up` | `code` | 0..127 |
| `key.tap` | `code` | 0..127。down と up を 1 メッセージで行う |
| `text` | `text` | 印刷可能 BMP、最大 64 コードポイント |

- `extended` (boolean, 既定 false): 拡張スキャンコード。
- 同じキーの二重 down は無視、押していないキーの up は無視（冪等）。
- `key.tap` 中に同じキーが押されている場合は `key_already_held`。
- 修飾キーはパッケージが明示的に down/up する。ランタイムは
  `c/s/a/w` フラグを合成しない。同時押しは
  `SHIFT down → A down → A up → SHIFT up` のように送る。
- `text` は 1 コードポイントにつき 1 イベント。サロゲート/非 BMP と
  制御文字は `text_unsupported`。

```json
{ "v": 1, "type": "key.down", "code": 42 }
{ "v": 1, "type": "key.down", "code": 30, "extended": false }
{ "v": 1, "type": "text", "text": "W2INテキスト" }
```

### 4.4.3 ポインタ

| type | フィールド | 範囲 |
| --- | --- | --- |
| `pointer.move` | `dx`, `dy` | 各 ±2048 |
| `pointer.button` | `button` (`left`/`right`), `down` | — |
| `pointer.click` | `button` | — |
| `wheel` | `dx`, `dy` | 各 ±1200 |

- `pointer.move` の単位は「デバイス非依存の移動量」。Display 側の
  legacy adapter は WingRDP の慣例に合わせて 2 倍する。
- `button` down/up は冪等。保持中に `pointer.click` は
  `button_already_held`。
- `wheel` の `dy` 正は下方向（Display の `scroll` にそのまま渡す）。

```json
{ "v": 1, "type": "pointer.move", "dx": 12, "dy": -8 }
{ "v": 1, "type": "pointer.button", "button": "left", "down": true }
{ "v": 1, "type": "wheel", "dx": 0, "dy": 120 }
```

### 4.4.4 表示・制御

| type | フィールド | 意味 |
| --- | --- | --- |
| `display.touch` | `enabled` (bool) | Display 側タッチ入力を切り替える |
| `input.releaseAll` | — | 押下中の key/button をすべて解放 |
| `session.disconnect` | — | 解放 → `disconnect` → flush → トランスポート停止 |
| `ping` | `t` (number) | `pong` を返す |

`session.disconnect` は `session.disconnect` 権限を要求する。
ランタイムは解放イベントを送信キューへ積み、**書き込み完了を待ってから**
切断する。切断後の再接続はユーザー操作（またはランタイムのポリシー）で行う。

### 4.4.5 ストレージ

```json
{ "v": 1, "type": "storage.get", "requestId": 1, "key": "preset.main" }
{ "v": 1, "type": "storage.set", "requestId": 2, "key": "preset.main", "value": "..." }
```

- `requestId` はクライアントが採番し、応答と対応付ける。
- `key`: `^[A-Za-z0-9._-]{1,64}$`。
- `value`: UTF-8 で最大 64 KiB。合計 256 KiB を超えると `storage_full`。
- 応答は `storage.value` / `storage.ack`。失敗時は `storage.ack`
  (`ok:false`) と `error` の両方が届き得る。

## 4.5 runtime → client イベント

| type | 主なフィールド | タイミング |
| --- | --- | --- |
| `session.ready` | §4.5.1 | hello 受理直後 |
| `display.config` | `uiLanguage`, `keyboardLayout`, `theme`, `cursorSpeed`, `scrollSpeed`, `naturalScroll`, `scrollInertia` | ホストから config 受信時 |
| `transport.state` | `state` (`disconnected`/`connecting`/`connected`), `kind`, `detail` | 接続状態の変化 |
| `viewport.changed` | `widthCss`, `heightCss`, `devicePixelRatio`, `densityDpi`, `orientation`, `displayId`, `insetsCss{top,right,bottom,left}` | 画面回転・分割変更 |
| `input.released` | `reason`, `count`, `sent` | 一括解放時 |
| `storage.value` | `requestId`, `key`, `value` (null 可) | `storage.get` 応答 |
| `storage.ack` | `requestId`, `ok`, `key` | `storage.set` 応答 |
| `pong` | `t` | `ping` 応答 |
| `error` | `code`, `message`, `requestId?` | 拒否・失敗 |

### 4.5.1 `session.ready`

```json
{
  "v": 1,
  "type": "session.ready",
  "sessionId": "…UUID…",
  "protocolVersion": 1,
  "specVersion": "0.1",
  "package": {
    "id": "dev.w2in.sample",
    "name": "W2IN Sample Pad",
    "version": "0.1.0",
    "publisherId": "dev.w2in",
    "publisherName": "W2IN Reference",
    "manifestSha256": "…",
    "signatureVerified": true,
    "signerKeyId": "dev.w2in.sample"
  },
  "transport": { "kind": "legacy-tcp-v1", "state": "connected" },
  "capabilities": ["input.display-touch", "input.keyboard", "input.pointer",
                   "input.wheel", "session.disconnect", "storage.presets"],
  "permissions": ["input.keyboard", "input.pointer"],
  "requestedPermissions": ["input.keyboard", "input.pointer", "storage.presets"],
  "viewport": { "widthCss": 400, "heightCss": 900, "devicePixelRatio": 2.625,
                "densityDpi": 420, "orientation": "portrait", "displayId": 0,
                "insetsCss": { "top": 0, "right": 0, "bottom": 0, "left": 0 } },
  "limits": { "maxMessageBytes": 16384, "maxHeldKeys": 16,
              "maxTextCodePoints": 64, "maxDelta": 2048,
              "maxWheel": 1200, "maxStorageValue": 65536 },
  "client": { "requestedCapabilities": ["input.keyboard"] }
}
```

- `permissions` は「要求 ∩ 許可 ∩ ランタイム実装」ではなく
  「要求 ∩ 許可」。`capabilities` は「要求 ∩ ランタイム実装」。
  両方に含まれるものだけが実際に使える。
- `display` はホスト config 受信済みの場合のみ含まれる。
- `signatureVerified` は署名の自己整合性のみ。publisher の信頼性ではない。

## 4.6 エラーコード

| code | 発生条件 |
| --- | --- |
| `session_closed` | 停止済みセッションへの送信 |
| `message_too_large` | 16 KiB 超 |
| `rate_limited` | レート超過 |
| `invalid_json` | JSON オブジェクトでない |
| `protocol_version_unsupported` | `v` が 1 以外 |
| `missing_type` | `type` 欠落 |
| `handshake_required` | hello 前の入力 |
| `handshake_duplicate` | hello の二重送信 |
| `unknown_message_type` | 未知の type |
| `permission_denied` | 未許可の権限 |
| `invalid_scancode` | `code` が 0..127 外 |
| `key_already_held` | tap 対象が保持中 |
| `input_limit` | 保持キー 16 / ボタン 2 超過 |
| `empty_text` | 空文字 |
| `text_too_long` | 64 コードポイント超 |
| `text_unsupported` | 非 BMP・制御文字 |
| `invalid_delta` | ±2048 外 |
| `invalid_button` | left/right 以外 |
| `button_already_held` | click 対象が保持中 |
| `invalid_wheel` | ±1200 外 |
| `transport_unavailable` | トランスポート未接続で送れない |
| `missing_request_id` | requestId 欠落 |
| `invalid_storage_key` | キー形式違反 |
| `storage_value_too_large` | 64 KiB 超 |
| `storage_full` | 合計 256 KiB 超 |
| `internal_error` | 想定外 |

SDK 側のブリッジエラー: `bridge_unavailable`, `empty_ack`, `bridge_error`。

## 4.7 押下解放の順序（規範）

1. キー: **後から押した順**に up（結果として修飾キーが最後）。
2. ボタン: **後から押した順**に up。
3. キー解放 → ボタン解放の順。
4. `session.disconnect` では、解放 → `disconnect` フレーム → flush →
   ソケット停止。

例: `A down, Shift down, left button down` の解放は
`Shift up, A up, left up`。

## 4.8 legacy TCP への対応

`transport-legacy` は W2IN イベントを次のフレームへ変換する。
W2IN の意味論（冪等性・台帳・範囲）は Runtime 側で既に適用済み。

| W2IN | legacy TCP |
| --- | --- |
| `Key(sc, down, ext)` | `{"t":"key","sc":sc,"down":down,"c":0,"s":0,"a":0,"w":0,"e":ext?1:0}` |
| `Text(cp)` | `{"t":"unicode","cp":cp}` |
| `PointerMove(dx,dy)` | `{"t":"mouse","dx":dx*2,"dy":dy*2}` |
| `PointerButtonEvent` | `{"t":"btn","btn":"left","down":true}` |
| `PointerClick` | `{"t":"tap","btn":"left"}` |
| `Wheel(dx,dy)` | `{"t":"scroll","dx":dx,"dy":dy}` |
| `DisplayTouch` | `{"t":"display_touch","enabled":true}` |
| `Disconnect` | `{"t":"disconnect"}` |
| （接続時） | `{"t":"hello","v":1,"app":"wingrdpad-w2in","displayTouch":true}` |

legacy の正確な形は `docs/INPUT_PROTOCOL.md`（WingRDP 側）と
`transport-legacy/.../LegacyTcpTransport.kt` を正とする。
