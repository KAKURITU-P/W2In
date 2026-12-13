# 05. パッケージ形式 `.w2in`

Status: Beta。機械可読スキーマは `schemas/manifest.schema.json`。

## 5.1 全体

`.w2in` は ZIP である。拡張子以外に独自ヘッダは無い。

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

- ルート直下に置けるのは `manifest.json` のみ。
- `content/` と `META-INF/` 以外のパスは拒否。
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
  "id": "dev.w2in.sample",
  "name": "W2IN Sample Pad",
  "version": "0.1.0",
  "entry": "content/index.html",
  "description": "…",
  "publisher": { "id": "dev.w2in", "name": "W2IN Reference" },
  "permissions": ["input.keyboard", "input.pointer"],
  "protocol": { "min": 1, "max": 1 },
  "integrity": { "algorithm": "sha256", "files": { "content/index.html": "…64 hex…" } }
}
```

| フィールド | 必須 | 規則 |
| --- | --- | --- |
| `specVersion` | ◯ | `0.1` または `0.1.N` |
| `id` | ◯ | `^[a-z][a-z0-9]*([._-][a-z0-9]+)*$`、3..64 文字 |
| `name` | ◯ | 1..64 文字、制御文字なし |
| `version` | ◯ | `X.Y.Z`（`+build` / `-pre` 可） |
| `entry` | ◯ | `content/` 配下の `.html` |
| `description` | 任意 | 最大 280 文字 |
| `publisher` | 任意 | `{id, name}`。id は package id と同じ規則 |
| `permissions` | 任意 | 既知の権限のみ、重複不可 |
| `protocol` | ◯ | `min >= 1`、`max >= min`、現在の protocol を含む |
| `integrity` | ◯ | `algorithm` は `sha256` 固定 |

`publisher` は**自己申告**である。値の正しさをランタイムは検証できない。

## 5.4 整合性

- `integrity.files` は `content/` 配下の**全ファイル**を過不足なく列挙する。
  欠落も余剰も拒否する。
- 各値は小文字 64 桁の SHA-256。
- `entry` は必ず含まれる。
- 整合性は「ZIP 内の内容が manifest の記述と一致すること」だけを保証する。
  署名が無い場合、manifest ごと差し替えられた改変は検出できない。

## 5.5 署名（任意）

`META-INF/publisher.json`:

```json
{ "algorithm": "ed25519", "keyId": "dev.w2in.sample", "publicKey": "<base64 32 bytes>" }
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
- Beta では鍵の配布・失効・信頼ストアを規定しない。詳細は
  `docs/06-auth-permissions.md` と `docs/10-limitations.md`。

## 5.6 ビルドの決定性

`tools` の `build` は次を行う。

1. `packages/<name>/manifest.json` を読み、`content/` を再帰走査。
2. 全 content ファイルの SHA-256 を計算し `integrity` を**上書き**する。
3. キー指定時は manifest バイト列に Ed25519 署名し `META-INF/` を追加。
4. キーを辞書順に並べた安定 JSON で manifest を出力。
5. ZIP エントリをパス順に並べ、タイムスタンプを 1980-01-01 に固定。
6. 書き出す前に `PackageReader` で自己検証する。

同じ入力と鍵からは同じバイト列の `.w2in` が得られる。

```powershell
.\gradlew.bat :tools:run --args="build packages/sample dist/sample.w2in --key tools/keys/dev.w2in.sample.private --key-id dev.w2in.sample"
.\gradlew.bat :tools:run --args="inspect dist/sample.w2in"
```

## 5.7 インストール時の展開

参照ランタイム `PackageStore`:

- `PackageReader` で全検証を終えてから書き込む。
- `filesDir/packages/<packageId>/` に staging → rename。
- パッケージ間でファイルを共有しない。
- 既存版の更新は、ユーザー承認後にディレクトリを置換する。
- 展開後の `content/` 以外（manifest、署名）は実行時に公開しない。

## 5.8 サンプル

`packages/sample/` が参照実装。`dist/sample.w2in` は
`dev.w2in.sample` 0.1.0、全 6 権限、Ed25519 署名付き。
`app/src/main/assets/sample.w2in` に同梱され、初回起動時に
インポートできる。
