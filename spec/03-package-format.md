# 05. パッケージ形式 `.w2in`

Status: Beta。機械可読スキーマは `schemas/manifest.schema.json`。

Class: **Normative** for the `.w2in` package format. See `spec/CONVENTIONS.md`.

## 5.1 全体

`.w2in` は ZIP である。拡張子以外に独自ヘッダは無い。

最小構成は次の 2 つだけ。

- `manifest.json`（ルート直下）
- `manifest.entry` が指す HTML

参照実装の配置:

```
sample.w2in
├── manifest.json              (必須、ルート直下)
├── content/
│   ├── index.html             (entry)
│   ├── app.js
│   └── style.css
└── META-INF/                  (任意)
    ├── publisher.json
    └── publisher.sig
```

- `manifest.json` はルート直下に 1 つ。
- entry と資産は任意の安全な相対パスに置ける（ルート直下でもよい）。
- `META-INF/` は署名メタデータ用、`.w2in/` は展開後のランタイム
  メタデータ用、`__w2in/` はランタイム配信 SDK 用として予約する。
  パッケージ内に `.w2in/` や `__w2in/` を含めてはならない。
- ディレクトリエントリは許可するが内容は持たない。
- 重複エントリ、`..`、絶対パス、`\`、`:`、NUL を含むパスは拒否。

## 5.2 制限値

| 項目 | 上限 |
| --- | --- |
| `.w2in` ファイルサイズ | 8 MiB |
| 展開後合計 | 32 MiB |
| 1 エントリ | 8 MiB |
| ZIP エントリ数 | 512 |
| `manifest.json` | 64 KiB |
| パッケージあたりの権限数 | 16 |
| パス長 | 180 文字 |

## 5.3 manifest

```json
{
  "specVersion": "0.1",
  "id": "dev.w2in.fx",
  "name": "W2IN FX Pad",
  "version": "0.1.0",
  "entry": "content/index.html",
  "description": "…",
  "publisher": { "id": "dev.w2in", "name": "W2IN Reference" },
  "developer": { "name": "W2IN Reference", "url": "https://…" },
  "permissions": {
    "required": [
      { "id": "input.keyboard", "reason": "Grid keys and modifiers." }
    ],
    "optional": [
      { "id": "storage.private", "reason": "Save presets." }
    ]
  },
  "protocol": { "min": 1, "max": 1 },
  "integrity": { "algorithm": "sha256", "files": { "content/index.html": "…64 hex…" } }
}
```

| フィールド | 必須 | 規則 |
| --- | --- | --- |
| `specVersion` | ◯ | `0.1` または `0.1.N`。パッケージ形式の版であり、W2IN 規格の版ではない（`spec/06-compatibility.md`） |
| `id` | ◯ | `^[a-z][a-z0-9]*([._-][a-z0-9]+)*$`、3..64 文字 |
| `name` | ◯ | 1..64 文字、制御文字なし |
| `version` | ◯ | `X.Y.Z`（`+build` / `-pre` 可） |
| `entry` | ◯ | パッケージ内の安全な相対パスで `.html`。`META-INF/` と `.w2in/` は不可 |
| `icon` | 任意 | パッケージ内の PNG/JPEG。最大 512 KiB、最大 1024×1024。`META-INF/`・`.w2in/`・`__w2in/` は不可 |
| `description` | 任意 | 最大 280 文字。無い場合はランタイムが代替文を表示 |
| `publisher` | 任意 | `{id, name}`。自己申告 |
| `developer` | 任意 | `{name, contact, url}`。自己申告 |
| `permissions` | 任意 | 配列（旧形式、すべて required）または `{required, optional}` |
| `protocol` | ◯ | `min >= 1`、`max >= min`、現在の protocol を含む |
| `integrity` | 任意 | `algorithm` は `sha256`。ある場合は content 全件を検証 |

`publisher` と `developer` は**自己申告**である。値の正しさをランタイムは
検証できない。

## 5.4 権限宣言

新形式:

```json
"permissions": {
  "required": [
    { "id": "input.keyboard", "reason": "Save, load, and skip." }
  ],
  "optional": [
    { "id": "storage.private", "reason": "Save presets." }
  ]
}
```

- `required` と `optional` を区別する。
- 各項目は文字列または `{id, reason}`。
- `reason` は最大 280 文字。推奨だが必須ではない。
- 同じ権限を required と optional の両方に置けない。
- 未知の権限は拒否。
- 旧形式の配列は「すべて required、理由なし」として解釈する。
- 0.1 のコア権限: `input.keyboard`, `input.pointer`, `input.scroll`,
  `input.text`, `storage.private`, `display.info`, `storage.document`,
  `feedback.haptic`, `clipboard.write`, `system.share`。
- ホスト拡張: `input.display-touch`, `session.disconnect`。

## 5.5 整合性

- `integrity` は任意。
- ある場合、`integrity.files` は `manifest.json` と `META-INF/` を除く
  **全ファイル**を過不足なく列挙する。欠落も余剰も拒否。
- 各値は小文字 64 桁の SHA-256。
- `entry` は必ず含まれる。
- 整合性は「ZIP 内の内容が manifest の記述と一致すること」だけを保証する。
  署名が無い場合、manifest ごと差し替えられた改変は検出できない。
- 整合性が無いパッケージは、明示的なユーザー承認がある場合のみインストールできる。
- 署名がある場合は整合性を必須とする（manifest だけの署名は内容を守らない）。

## 5.6 署名（任意）

`META-INF/publisher.json`:

```json
{ "algorithm": "ed25519", "keyId": "dev.w2in.reference", "publicKey": "<base64 32 bytes>" }
```

`META-INF/publisher.sig`: `manifest.json` の**バイト列そのもの**に対する
Ed25519 署名（64 バイト、生バイナリ）。

規則:

- 2 ファイルは「両方あり」または「両方なし」。片方だけなら拒否。
- `algorithm` は `ed25519` のみ。
- `keyId` は 1..128 文字。
- 検証失敗は常に拒否（fail closed）。
- 公開鍵はパッケージ内に同梱される。したがって署名は
  **「この manifest がこの鍵の持ち主によって作られた」**ことと
  **「manifest が改変されていない」**ことを示すが、
  **発行者が誰か**は保証しない（trust anchor が未定義）。
- 参照ランタイムは署名鍵の SHA-256 指紋を承認に束縛し、初回承認時に
  TOFU でピン留めする。鍵が変わった場合は再承認を要求する。
- 中央認証局は前提にしない。ストア署名・組織ポリシー・鍵失効は
  将来の trust provider として追加できる。
- 詳細は `spec/04-identity-permissions.md` と `docs/10-limitations.md`。

## 5.7 ビルドの決定性

`tools` の `build` は次を行う。

1. `packages/<name>/manifest.json` を読み、`content/` を再帰走査。
   ソース manifest の `integrity` は省略してよい（この手順で必ず上書きされる）。
   空の `integrity.files` を残したまま ZIP 化すると検証に失敗する。
2. 全 content ファイルの SHA-256 を計算し `integrity` を**上書き**する。
3. キー指定時は manifest バイト列に Ed25519 署名し `META-INF/` を追加。
4. キーを辞書順に並べた安定 JSON で manifest を出力。
5. ZIP エントリをパス順に並べ、タイムスタンプを 1980-01-01 に固定。
6. 書き出す前に `PackageReader` で自己検証する。

同じ入力と鍵からは同じバイト列の `.w2in` が得られる。

```powershell
.\gradlew.bat :tools:run --args="build packages/fx dist/fx.w2in --key tools/keys/dev.w2in.reference.private --key-id dev.w2in.reference"
.\gradlew.bat :tools:run --args="inspect dist/fx.w2in"
```

## 5.8 インストール時の展開

参照ランタイム `PackageStore`:

- `PackageReader` で全検証を終えてから書き込む。
- `filesDir/packages/<packageId>/<packageSha256>/` に staging → rename。
- パッケージ間でファイルを共有しない。
- 既存版の更新は、新しい package fingerprint に対する承認後に切り替える。
- パッケージ内容はそのまま展開し、manifest・署名・source・fingerprint は
  `.w2in/` に置く。WebView は `.w2in/`、`META-INF/`、旧配置の予約ファイルを
  配信しない。
- 0.1 パッケージの受理は形式・互換性上の受理である。不正な署名、未宣言・
  未承認の権限、ユーザー承認の欠如を理由とする拒否は妨げない
  （`spec/04-identity-permissions.md` §6.14）。

## 5.9 参照パッケージ

| パッケージ | 内容 |
| --- | --- |
| `packages/sample/` | 全入力プリミティブ、自己テスト、切断クリーンアップ |
| `packages/vn/` | VN 操作互換: 420 ms 長押し、タップ判定、フリック、プリセット |
| `packages/fx/` | FX 互換: 20×24 グリッド、上 2 行、最大 3 エントリ、Trackpad/Scroll、FX JSON 取込 |

VN/FX は `docs/12-vn-fx-ports.md` を参照。
