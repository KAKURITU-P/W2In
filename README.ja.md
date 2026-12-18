# W2In

[English](README.md) | [ポータル](https://kakuritu-p.github.io/W2IN-Family/)

W2In は、W2IN Input システムの公開仕様と参照実装です。共通のパッケージ形式・セッションプロトコル・信頼/権限モデルにより、Input パネルを作成・配布・再利用できます。

- **こんな用途に**: Input パッケージ、ホスト/Runtime、関連ツールを共通仕様で扱いたい開発者。
- **できること**: W2IN 1.0 仕様ドキュメント、W2IN Box 参照アプリ、サンプルパッケージ、パッケージの keygen/build/inspect 用 Kotlin/Gradle ツール。

## はじめに

- **ダウンロード（W2IN Box）**: [最新リリース](https://github.com/KAKURITU-P/W2In/releases/latest)
- **直接ダウンロード**: [W2IN-Box.apk](https://github.com/KAKURITU-P/W2In/releases/latest/download/W2IN-Box.apk)
- **チェックサム**: [SHA256SUMS.txt](https://github.com/KAKURITU-P/W2In/releases/latest/download/SHA256SUMS.txt)
- **仕様（安定版）**: W2IN 1.0（`spec-v1.0`、commit `e1abd50`）
- **動作環境（Box / ローカルビルド）**: Gradle ビルドには Android Studio / Android SDK と JDK 17。Python 3 は任意の補助スクリプト（スキーマ/適合性チェック）用
- **ライセンス**: Apache License 2.0

## 概要

W2IN は、Input を `.w2in` パッケージとして配布するオープンな Input プラットフォームです。HTML/CSS/JS が主要な開発技術で、Runtime ホストは WebView など特定の UI 実装に依存しません。このリポジトリには、規範仕様、W2IN Box（Android 参照アプリ）、Kotlin/Gradle パッケージツール、サンプル Input パッケージが含まれます。

## W2IN Box（参照アプリ）

W2IN Box は、`.w2in` Input のインストール・管理・実行を行う Android 向け参照アプリです。W2IN 規格そのものではなく、Runtime ホストの参照実装です。

| Input の選択 | VN Input の実行 |
| --- | --- |
| <img src="docs/images/w2in-box/input-selection.webp" alt="W2IN Box の Input 選択画面" width="220"> | <img src="docs/images/w2in-box/vn-running.webp" alt="W2IN Box で VN Input を実行" width="220"> |

## バージョンの区別

| 項目 | 値 / 意味 |
| --- | --- |
| W2IN 仕様 | **1.0**（安定版）。参照タグ/コミット: `spec-v1.0` / `e1abd50` |
| パッケージ形式 | **specVersion 0.1**（パッケージ形式。`spec/03-package-format.md` 参照） |
| セッションプロトコル | **protocolVersion 1**（JSON メッセージプロトコル。特定の通信路に依存しない） |
| W2IN Box（参照アプリ） | 製品リリースは GitHub Releases で公開しています（上の最新リリース導線を参照）。仕様/パッケージ/プロトコルのバージョンはアプリの製品バージョンとは別に管理されます。 |

仕様バージョン、パッケージの specVersion、セッションの protocolVersion、Box アプリの製品バージョンは同じ番号ではありません。

## 主な機能

- **パッケージ形式**: ZIP ルート直下の `manifest.json`、entry HTML と assets、任意の LICENSE/NOTICE/THIRD_PARTY_NOTICES、任意の `META-INF/` 署名ファイルを含む `.w2in` ZIP パッケージ。
- **セッションプロトコル**: 1メッセージ=1 JSON オブジェクトのメッセージプロトコル（特定の通信路に依存しない）と `protocolVersion` ネゴシエーション。
- **信頼と権限**: パッケージ識別/署名/信頼状態と、能力ベースの権限モデル（仕様ドキュメントに規範要件）。
- **W2IN Box**: Input のインストール/実行と Runtime ホストを担う Android 参照アプリ。
- **サンプルとツール**: `packages/` のサンプルパッケージと、Kotlin/Gradle パッケージツール（`:tools` の `keygen` / `build` / `inspect`）。

## 互換性

| 項目 | 内容 |
| --- | --- |
| 仕様ベースライン | W2IN 1.0（[docs/03-spec.md](docs/03-spec.md)）、`spec-v1.0` / `e1abd50` |
| パッケージ specVersion | 0.1 |
| protocolVersion | 1 |
| 参照実装 | W2IN Box（Android）、`app/` の `:app` モジュール |

## 使い方

- 仕様インデックス: [docs/03-spec.md](docs/03-spec.md)
- パッケージの作成/署名/確認（Gradle ツール）: `./gradlew :tools:run --args="keygen tools/keys dev.w2in.sample"`、`./gradlew :tools:run --args="build packages/sample dist/sample.w2in --key tools/keys/dev.w2in.sample.private --key-id dev.w2in.sample"`、`./gradlew :tools:run --args="inspect dist/sample.w2in"`（Windows では `./gradlew` の代わりに `gradlew.bat`）
- W2IN Box（debug）ビルド: `./gradlew :app:assembleDebug`（Windows: `gradlew.bat :app:assembleDebug`）

リリース署名/検証手順は [docs/13-release-signing.md](docs/13-release-signing.md) と [docs/11-verification.md](docs/11-verification.md) を参照してください。

## セキュリティと制限

- **参照実装の位置づけ**: W2IN Box は参照実装です。実運用前に信頼/署名/権限の挙動を評価してください。
- **署名/信頼**: パッケージ検証と信頼判断はセキュリティ上重要です。公式の署名手順に従い、秘密鍵はコミットしないでください。
- **互換性境界**: パッケージ `specVersion` とセッション `protocolVersion` は互換性の境界です。仕様にない前方/後方互換を前提にしないでください。
- **既知の制限**: [docs/10-limitations.md](docs/10-limitations.md) を参照してください。

### パッケージ管理と信頼

- **申告情報と検証情報**: 開発者が申告するメタデータは自己申告として表示し、パッケージ識別・署名検証・信頼状態は Runtime が判定した情報と分けて扱います。
- **署名検証**: 署名が有効でも、対応する鍵で署名されたことの確認にとどまります。開発者の実在性や Input の安全性を保証するものではありません。
- **承認済み鍵の継続性**: 承認した署名鍵との継続性を確認し、鍵が変わる場合は内容を確認してから承認してください。
- **権限管理**: 要求された権限を確認し、理解・信頼できるものだけを承認してください。

| パッケージ情報 | 再インストール確認 |
| --- | --- |
| <img src="docs/images/w2in-box/package-details.webp" alt="申告情報と検証情報を表示したパッケージ詳細" width="220"> | <img src="docs/images/w2in-box/reinstall-confirmation.webp" alt="署名と権限情報を含む再インストール確認" width="220"> |

## 関連プロジェクト

- [W2IN Family ポータル](https://kakuritu-p.github.io/W2IN-Family/)
- [W2In-Pads](https://github.com/KAKURITU-P/W2In-Pads)
- [SWingRDP](https://github.com/KAKURITU-P/SWingRDP)
- [EasyW2IN](https://github.com/KAKURITU-P/EasyW2IN)

## ドキュメントと開発

- [docs/03-spec.md](docs/03-spec.md)（仕様）
- [docs/04-protocol.md](docs/04-protocol.md)（セッションプロトコル）
- [docs/05-package-format.md](docs/05-package-format.md)（パッケージ形式）
- [docs/06-auth-permissions.md](docs/06-auth-permissions.md)（信頼/権限）
- [spec/README.md](spec/README.md)（規範索引）
- [docs/36-runtime-extension-guidance.md](docs/36-runtime-extension-guidance.md)（Runtime 独自拡張の推奨設計指針）
- [docs/36-runtime-extension-guidance.en.md](docs/36-runtime-extension-guidance.en.md)（英語版）
- [GitHub Releases](https://github.com/KAKURITU-P/W2In/releases)

## ライセンスと帰属

Apache License 2.0。[LICENSE](LICENSE) と [NOTICE](NOTICE) を参照してください。
