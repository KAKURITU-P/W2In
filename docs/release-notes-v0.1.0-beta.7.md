# W2IN Box v0.1.0-beta.7

Input-first product UI pre-release.
APK `versionCode=9`, `versionName=0.1.0-beta.7`.

---

## English

### Summary

W2IN Box no longer shows a persistent toolbar, connection bar, or floating
management button. The selected Input fills the window. Android's standard
Back action opens the Box management UI.

This release does not claim complete VN/FX parity. The parity matrix and
comparison captures remain the record of the remaining differences.

### Back navigation

| Current state | Back action |
| --- | --- |
| Input in use | Open Box management |
| Box management | Return to the current Input |
| Input administration | Return to Box management |
| Box settings | Return to Box management |
| Developer details | Return to Box settings |
| Native dialog | Cancel/close the dialog |
| IME visible | Android/IME handles Back first |

The Activity registers the Android 13+ Back callback and also keeps the legacy
`onBackPressed` path for older versions. The Input screen is never exited by
Back; Exit is an explicit management action.

### Management UI

- Input list with the active Input marked
- Tap an approved Input to switch; selecting the current Input just returns
- Add `.w2in`, Input administration, Box settings, and Exit
- Input administration: import, open, permissions, details, delete
- Box settings: startup Input, theme, language, guide, developer mode,
  version, license
- Developer details: runtime/protocol/capabilities, package fingerprints,
  signer fingerprint, install id, transport, viewport, config, security events,
  and the communication log
- All screens are scrollable for small second-screen displays

### Session and input handling

Opening management releases held keys/buttons and blocks package input. Closing
it resumes the same WebView and session; it does not reload the Input. Back
from management does not replay held input or previously rejected messages.

The Display TCP connection is kept while management is open. The management
screen does not claim that an RDP session is connected.

### Small-screen verification

The management UI was checked on G8341 at 1080x1240 as well as 1080x1920.

### VN / FX

The Input-first layout was used to repeat the main-screen comparison. VN and FX
packages keep their IDs and signatures. No new package-specific privilege or
runtime exception was added.

### Security

The beta.4–beta.6 boundaries are retained: generation-bound bridge, signer and
unsigned install identity in storage/origin, permission intersection,
foreground gating, host-API authorization, asynchronous document binding,
network restrictions, management input blocking, and release-only removal of
debug hooks.

The management UI is trusted runtime UI. Packages cannot hide or spoof it.
Developer mode is off by default and does not disable security checks.

### Not verified

- Final injection into a real RDP session.
- LG WING hardware (small-screen emulation was used).
- Complete VN/FX visual and timing parity.
- Native dialogs, IME, file picker, and share interactions combined with Back.
- Every Android Back implementation on every vendor.

### Compatibility

Application id `dev.w2in.reference` and the existing release certificate are
kept. `versionCode` increases for update installation. Input package IDs
`dev.w2in.vn` and `dev.w2in.fx` are unchanged.

### Beta notice

The specification, protocol, permission identifiers, and SDK may change before
1.0.

---

## 日本語

### 概要

W2IN Box の常設ツールバー・接続バー・フローティング管理ボタンを廃止しました。
選択中の Input が画面全体を使い、Android 標準の Back 操作で Box 管理 UI を
開きます。

VN/FX の完全互換を主張するものではありません。残存差異は互換性マトリクスと
比較画像に記録しています。

### Back ナビゲーション

| 現在の状態 | Back の動作 |
| --- | --- |
| Input 利用中 | Box 管理画面を開く |
| Box 管理画面 | 現在の Input へ戻る |
| Input 管理画面 | Box 管理画面へ戻る |
| Box 設定画面 | Box 管理画面へ戻る |
| 開発者向け詳細 | Box 設定へ戻る |
| ネイティブダイアログ | ダイアログをキャンセル／閉じる |
| IME 表示中 | Android / IME が先に処理 |

Android 13 以降の Back callback と、旧版向けの `onBackPressed` の両方を
維持しています。Input 画面で Back を押しても Box は終了せず、終了は管理画面
から明示的に選びます。

### 管理画面

- Input 一覧。現在使用中の Input を表示
- 承認済み Input をタップして切替。現在の Input を選ぶとそのまま復帰
- `.w2in` 追加、Input 管理、Box 設定、終了
- Input 管理: 取り込み、開く、権限、情報、削除
- Box 設定: 起動時 Input、テーマ、言語、操作案内、開発者モード、
  バージョン、ライセンス
- 開発者向け詳細: Runtime / Protocol / Capability、パッケージ指紋、
  署名鍵指紋、Install ID、Transport、Viewport、Config、セキュリティイベント、
  通信ログ
- 小型セカンドスクリーン向けに全画面をスクロール可能

### セッションと入力

管理画面を開くと保持中のキー／ボタンを解放し、パッケージ入力を遮断します。
管理画面を閉じると同じ WebView・セッションへ戻り、Input を再読み込みしません。
保持入力の再生や、拒否済みメッセージの再送は行いません。

管理画面表示中も Display との TCP 接続は維持します。RDP セッションが接続済み
であるようには表示しません。

### 小型画面

G8341 の 1080×1240 と 1080×1920 で管理 UI を確認しました。

### VN / FX

Input 優先レイアウトでメイン画面の比較を再実施しました。VN/FX のパッケージ
ID と署名を維持し、パッケージ固有の特権や Runtime 例外は追加していません。

### セキュリティ

beta.4〜beta.6 の境界を維持しています: 世代束縛 bridge、署名鍵および
未署名 install ID による保存／origin 分離、権限の積、前面制限、
Host API 認可、非同期文書の束縛、通信制限、管理画面表示中の入力遮断、
Release からの debug フック除去。

管理 UI は信頼された Runtime UI であり、パッケージはこれを隠したり偽装したり
できません。開発者モードは既定で無効で、セキュリティ制約を解除しません。

### 未検証

- 実際の RDP セッションへの最終入力注入。
- LG WING 実機（小型画面はエミュレーションで確認）。
- VN/FX の完全な見た目・タイミング互換。
- Back とネイティブダイアログ、IME、ファイル選択、共有の組み合わせ。
- 全ベンダーの Android Back 実装。

### 互換性

Application ID `dev.w2in.reference` と既存の Release 署名証明書を維持します。
`versionCode` を増やしているため上書き更新できます。Input パッケージ ID
`dev.w2in.vn` / `dev.w2in.fx` も維持します。

### Beta に関する注意

仕様、プロトコル、権限識別子、SDK は 1.0 までに変更される可能性があります。
