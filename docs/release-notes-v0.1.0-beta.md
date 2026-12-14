# W2IN Box v0.1.0-beta

First public pre-release of **W2IN (Beta)**.
APK `versionCode=3`, `versionName=0.1.0-beta`.

---

## English

### What is W2IN?

W2IN is an open, implementation-independent package format and restricted
runtime for remote-desktop **input pads**. A `.w2in` package contains
HTML/CSS/JavaScript and a manifest. The runtime exposes a small, permissioned
input API instead of raw RDP, filesystem, network, or Android input APIs.

**W2IN Box** is the Android reference runtime in this release. It does not
replace the existing WingRDP APK input. It is an additional extension path.

### Connecting to WingRDP

1. Install and open **W2IN Box**.
2. Start **WingRDP Display** on the same Android device. Its input listener
   uses legacy TCP on `127.0.0.1:3390`.
3. W2IN Box connects to that loopback listener. The Display treats the client
   as untrusted and limits it to the RDP session; it can never inject Android
   input.

### Installing a W2IN package

1. Copy `VN.w2in` or `FX.w2in` to the device.
2. Open **W2IN Box** and choose **Import .w2in**.
3. Review the runtime-generated approval screen. It shows the package
   fingerprint, signature result, signing-key continuity status, requested
   capabilities, developer-supplied reasons, runtime descriptions, and risk
   warnings.
4. Approve required and optional permissions separately.
5. The package runs in the sandbox. Use **Packages** to switch and
   **Permissions** to review or revoke grants.

Unsigned packages can be installed only with explicit approval. An invalid
signature or a failed declared integrity check is rejected.

### VN and FX reference packages

- **VN.w2in** follows the WingRDPad-VN interaction model: a trackpad with a
  420 ms hold, tap and flick gestures, modifier keys, repeat, text input, and
  preset shortcut chips.
- **FX.w2in** follows the WingRDPad-FX grid model: a 20x24 grid, two system
  rows, up to three entries per button, Trackpad and Trackpad Scroll overlays,
  an editor, and FX shared-JSON import/export. Its DOM-free grid/preset module
  is intended for reuse by the future W2IN Creator.

These are functional ports, not pixel-perfect copies. Some native VN/FX
behaviour may differ because W2IN uses only the documented input API.

### Permissions and security design

- Default deny. Effective permission is the intersection of package
  declaration, user approval, and runtime capability.
- Input delivery also requires an active, foreground execution session.
- Per-package WebView origin isolates origin-scoped storage.
- Network access, WebSocket, file chooser, camera/microphone, geolocation,
  clipboard APIs, native JS dialogs, and reserved runtime paths are blocked.
- A single ledger tracks held keys and buttons. They are released on blur,
  backgrounding, disconnect, stop, permission revocation, and explicit
  request, then flushed before the socket closes.
- Release builds contain no `grant_all`, `selftest`, `disconnect_test`, or
  `eval_js` hooks.

### Verified Android environments

- A142, Android 16 / API 36, 1084x2412, 420 dpi
- Sony G8341 (`poplar_kddi`), LineageOS 14 / Android 14 / API 34,
  1080x1920, 430 dpi

WingRDP Display was used unmodified. Input delivery was verified up to
Display's input handler, including keyboard, simultaneous modifiers, pointer,
buttons, wheel, Unicode, long-press repeat, VN gestures, and FX grid/overlay
input.

### Legacy TCP limitations

The adapter targets WingRDP's existing protocol:

- no authentication and no acknowledgements
- IPv4 loopback only, one client
- no automatic release of held keys on the host side
- the Display receives it as an untrusted, RDP-only input client

W2IN does not weaken these host protections.

### Not verified

- Final injection into a real RDP session. Display receipt is the Beta
  evidence; a dedicated host or VM is required for end-to-end verification.
- Full side-by-side timing comparison with the original VN/FX applications.
- Automated FX input evidence on the Release APK (the FX package self-test was
  verified on a debug build).

### Beta notice

This is a Beta. The specification, protocol, permission identifiers, and SDK
may change in incompatible ways before 1.0. No release is certified as secure
or complete. Review every package before granting input permissions.

---

## 日本語

### W2IN とは

W2IN は、リモートデスクトップ用 **入力パッド** のための、実装非依存の
オープンなパッケージ形式と制限付きランタイムです。`.w2in` パッケージは
HTML/CSS/JavaScript と manifest を含みます。ランタイムは、生の RDP、
ファイルシステム、ネットワーク、Android 入力 API ではなく、権限付きの
小さな入力 API だけを公開します。

**W2IN Box** は今回の Android 参照ランタイムです。既存の WingRDP APK
Input を廃止・置換するものではなく、追加の拡張方式として扱います。

### WingRDP への接続

1. **W2IN Box** をインストールして起動します。
2. 同じ Android 端末で **WingRDP Display** を起動します。入力リスナーは
   legacy TCP の `127.0.0.1:3390` で待ち受けます。
3. W2IN Box がその loopback リスナーへ接続します。Display はクライアントを
   untrusted として扱い、RDP セッションの操作だけを許可します。
   Android への入力注入はできません。

### W2IN パッケージの導入

1. `VN.w2in` または `FX.w2in` を端末へコピーします。
2. **W2IN Box** で **Import .w2in** を選びます。
3. ランタイムが生成した承認画面を確認します。パッケージ指紋、署名結果、
   署名鍵の連続性、要求能力、開発者の理由、ランタイムの説明、リスク警告が
   表示されます。
4. required と optional の権限を個別に承認します。
5. パッケージはサンドボックスで実行されます。**Packages** で切り替え、
   **Permissions** で確認・剥奪できます。

未署名パッケージは明示的な承認がある場合のみ導入できます。
不正な署名、または宣言された整合性の不一致は拒否されます。

### VN / FX 参照パッケージ

- **VN.w2in**: WingRDPad-VN の操作系を再現します。420 ms の長押し、
  タップ、フリック、修飾キー、リピート、テキスト入力、プリセット
  ショートカットを含みます。
- **FX.w2in**: WingRDPad-FX のグリッド操作を再現します。20×24 グリッド、
  上 2 行のシステム領域、1 ボタン最大 3 エントリ、Trackpad / Trackpad
  Scroll、エディタ、FX shared JSON の入出力を含みます。DOM 非依存の
  グリッド／プリセットモジュールは将来の W2IN Creator で再利用できます。

これらは機能互換の移植であり、ピクセル単位の完全一致ではありません。
W2IN は文書化された入力 API だけを使うため、VN/FX のネイティブ実装と
挙動が異なる場合があります。

### 権限管理とセキュリティ設計

- 既定で拒否。実効権限は「パッケージ宣言 ∩ ユーザー承認 ∩ ランタイム実装」。
- 入力の送出には、前面で有効な実行セッションも必要。
- パッケージごとの WebView origin で origin 単位の保存領域を分離。
- ネットワーク、WebSocket、ファイル選択、カメラ／マイク、位置情報、
  clipboard API、ネイティブ JS ダイアログ、予約パスを遮断。
- 単一の押下台帳でキーとボタンを追跡し、blur、背面化、切断、停止、
  権限剥奪、明示要求時に解放し、ソケットを閉じる前に flush。
- Release APK には `grant_all` / `selftest` / `disconnect_test` /
  `eval_js` のフックを含めていません。

### 検証済みの Android 環境

- A142、Android 16 / API 36、1084×2412、420 dpi
- Sony G8341（`poplar_kddi`）、LineageOS 14 / Android 14 / API 34、
  1080×1920、430 dpi

WingRDP Display は未変更のものを使用しました。キーボード、同時修飾キー、
ポインタ、ボタン、ホイール、Unicode、長押しリピート、VN ジェスチャ、
FX グリッド／overlay の入力が Display の入力ハンドラに到達するところまで
確認しています。

### legacy TCP の制約

- 認証なし、ack なし
- IPv4 loopback 限定、1 クライアント
- ホスト側に保持キーの自動解放なし
- Display 側では untrusted な RDP 専用入力クライアントとして扱われる

W2IN はこれらのホスト側保護を弱めません。

### 未検証事項

- 実際の RDP セッションへの最終入力注入。Beta では Display の受信までを
  証跡としています。E2E には専用ホストまたは VM が必要です。
- 元の VN/FX アプリとの操作タイミングの完全な並置比較。
- Release APK 上での FX 入力の自動証跡（FX パッケージの自己テストは
  debug ビルドで確認済み）。

### Beta に関する注意

これは Beta です。仕様、プロトコル、権限識別子、SDK は 1.0 までに
非互換に変更される可能性があります。安全・完全であると認定されたものでは
ありません。入力権限を与える前に必ずパッケージを確認してください。
