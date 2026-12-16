package dev.w2in.reference

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.OpenableColumns
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.window.OnBackInvokedDispatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.webkit.WebStorage
import android.webkit.WebView
import android.widget.Button
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import dev.w2in.core.Capabilities
import dev.w2in.core.DisplayConfig
import dev.w2in.core.HapticEffect
import dev.w2in.core.HostServices
import dev.w2in.core.PackageReader
import dev.w2in.core.PackageStorage
import dev.w2in.core.PackageUpdateMode
import dev.w2in.core.PermissionRequest
import dev.w2in.core.SecurityNotice
import dev.w2in.core.TransportState
import dev.w2in.core.Viewport
import dev.w2in.core.W2in
import dev.w2in.core.W2inPermission
import dev.w2in.core.WebOriginPolicy
import dev.w2in.core.W2inSession
import dev.w2in.transport.legacy.LegacyTcpTransport
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val CONSENT_JA = mapOf(
    "title_import" to "外部 Input の取り込み",
    "title_update" to "Input の更新",
    "risk" to "リスク",
    "risk_input" to "この Input は、許可された権限の範囲内で、あなたの直接操作を伴わずに接続先を操作できます。",
    "risk_no_input" to "この Input は接続先を操作する権限を要求していません。",
    "risk_signature" to "開発者の説明や電子署名は、Input の安全性を保証しません。入手元を確認してください。",
    "claims" to "開発者による自己申告（未検証）",
    "verified" to "Runtime が検証した情報",
    "permissions" to "要求権限",
    "update" to "インストール済み版からの変更",
    "details" to "技術情報を表示",
    "publisher_missing" to "開発者情報が提供されていません。",
    "description_missing" to "Input の説明が提供されていません。",
    "source_missing" to "パッケージの入手元を確認できません。",
    "integrity_missing" to "ファイル単位の整合性情報が提供されていません。",
    "sig_unsigned" to "この Input には電子署名がありません。",
    "sig_first_key" to "署名は検証されましたが、この署名鍵は初めて使用されます。",
    "sig_matching_key" to "署名は検証され、以前承認した署名鍵と一致します。",
    "sig_changed_key" to "署名は検証されましたが、以前確認した署名鍵と異なります。",
    "sig_invalid" to "署名検証に失敗しました。",
    "sig_removed" to "以前署名されていた Input から署名が削除されています。",
    "key_note" to "鍵の一致は、このバージョンの安全性を保証しません。",
    "required" to "必須",
    "optional" to "任意",
    "supported" to "この Runtime で利用可能",
    "unsupported" to "この Runtime では利用不可",
    "approved" to "承認済み",
    "not_approved" to "未承認",
    "reason_missing" to "開発者はこの権限の理由を提供していません。",
    "no_permissions" to "権限を要求していません。",
    "allow" to "許可して実行",
    "cancel" to "キャンセル",
    "cannot_run" to "必須権限がこの Runtime で利用できないため実行できません。",
    "update_version" to "バージョン: {0} → {1}",
    "update_added" to "追加された権限: {0}",
    "update_removed" to "削除された権限: {0}",
    "update_key_changed" to "署名鍵が変更されました。",
    "update_sig_removed" to "署名が削除されました。",
    "update_fingerprint" to "パッケージ指紋が変更されました。",
    "update_storage_same" to "保存データ: 同じ署名鍵のため引き継がれます。",
    "update_storage_new" to "保存データ: 別の信頼主体のため自動引き継ぎされません。",
    "title_downgrade" to "Input のダウングレード",
    "title_reinstall" to "Input の再インストール",
    "title_trust_change" to "信頼主体の変更",
    "mode_install" to "新規インストール",
    "mode_update" to "更新",
    "mode_reinstall" to "再インストール",
    "mode_downgrade" to "ダウングレード",
    "mode_trust_change" to "信頼主体の変更（通常の更新ではありません）",
    "trust_signer_changed" to "署名鍵: {0} → {1}",
    "trust_signature_added" to "未署名から署名付きへ変更されます。",
    "trust_signature_removed" to "署名が削除されます。",
    "trust_unsigned_changed" to "未署名の Install ID が変更されます。",
    "data_kept" to "保存データ: 同一信頼主体のため、プリセット・設定・Install ID を維持します。",
    "data_not_inherited" to "保存データ: 信頼主体が変わるため、権限承認・WebView ストレージ・専用保存領域を自動継承しません。",
    "data_migration" to "旧 Input の専用保存データを新しい信頼主体へコピーする（別途承認）",
    "data_migration_title" to "保存データを移行しますか？",
    "data_migration_message" to "旧 Input の専用保存データを新しい信頼主体の領域へコピーします。元データは残ります。WebView の localStorage / IndexedDB は移行できません。必要な場合は Input 自身のエクスポート／インポートを使用してください。",
    "data_migration_confirm" to "移行する",
    "data_migration_skip" to "移行しない",
    "data_migration_approved" to "保存データ移行: 承認済み",
    "data_migration_denied" to "保存データ移行: 行わない",
    "data_migration_target_busy" to "新しい信頼主体に既存データがあるため移行できません。",
    "old_input_kept" to "旧 Input は削除されません。不要な場合は後でアンインストールしてください。",
    "versions" to "バージョン管理",
    "retained_versions" to "保全バージョン（ロールバック用）",
    "current_version" to "現行",
    "retained_version" to "保全",
    "rollback" to "このバージョンへ戻す",
    "rollback_warning" to "保存データの互換性は保証されません。このバージョンを現行版にしますか？",
    "delete_version" to "このバージョンを削除",
    "delete_version_confirm" to "この保全バージョンを削除しますか？",
    "uninstall_package" to "パッケージをアンインストール",
    "uninstall_confirm" to "このパッケージの全バージョンを削除しますか？",
    "delete_current_blocked" to "現行版は直接削除できません。ロールバックするか、アンインストールしてください。",
    "no_other_versions" to "他のバージョンはありません。",
    "update_action" to "更新",
    "reinstall_action" to "再インストール",
    "downgrade_action" to "ダウングレード",
    "trust_action" to "信頼変更を承認",
    "migrate_data" to "保存データを移行…",
    "migrate_data_none" to "同じパッケージ ID の他の信頼主体がありません。",
    "migrate_data_message" to "「{0}」の専用保存データを「{1}」へコピーします。移行先が空の場合のみ実行でき、元データは残ります。WebView の localStorage / IndexedDB は移行できません。",
    "migrate_data_done" to "{0} 件の保存値を移行しました。",
    "migrate_data_failed" to "保存データを移行できませんでした: {0}",
    "package_id" to "パッケージ ID",
    "package_sha" to "パッケージ SHA-256",
    "manifest_sha" to "Manifest SHA-256",
    "signer_fp" to "署名鍵指紋",
    "spec" to "対応仕様",
    "protocol" to "対応プロトコル",
)

private val CONSENT_EN = mapOf(
    "title_import" to "Import external Input",
    "title_update" to "Update Input",
    "risk" to "Risk",
    "risk_input" to "This Input can operate the remote computer without direct physical action, within the permissions you allow.",
    "risk_no_input" to "This Input does not request remote-control permissions.",
    "risk_signature" to "A developer description or signature does not guarantee the Input is safe. Confirm where it came from.",
    "claims" to "Developer-supplied claims (not verified)",
    "verified" to "Runtime-verified information",
    "permissions" to "Requested permissions",
    "update" to "Changes from the installed version",
    "details" to "Show technical details",
    "publisher_missing" to "Developer information has not been provided.",
    "description_missing" to "No Input description has been provided.",
    "source_missing" to "The package source could not be determined.",
    "integrity_missing" to "Per-file integrity information has not been provided.",
    "sig_unsigned" to "This Input is not signed.",
    "sig_first_key" to "The signature is valid, but this signing key has not been seen before.",
    "sig_matching_key" to "The signature is valid and matches the previously approved key.",
    "sig_changed_key" to "The signature is valid, but the key differs from the previously seen key.",
    "sig_invalid" to "Signature verification failed.",
    "sig_removed" to "This Input was previously signed, but the signature has been removed.",
    "key_note" to "A matching key does not guarantee this version is safe.",
    "required" to "required",
    "optional" to "optional",
    "supported" to "available in this runtime",
    "unsupported" to "NOT available in this runtime",
    "approved" to "approved",
    "not_approved" to "not approved",
    "reason_missing" to "The developer has not provided a reason for this permission.",
    "no_permissions" to "This Input requests no permissions.",
    "allow" to "Allow and run",
    "cancel" to "Cancel",
    "cannot_run" to "A required permission is not available in this runtime.",
    "update_version" to "Version: {0} → {1}",
    "update_added" to "Added permissions: {0}",
    "update_removed" to "Removed permissions: {0}",
    "update_key_changed" to "The signing key changed.",
    "update_sig_removed" to "The signature was removed.",
    "update_fingerprint" to "The package fingerprint changed.",
    "update_storage_same" to "Saved data: kept because the signing key is the same.",
    "update_storage_new" to "Saved data: not inherited automatically because the trust identity changed.",
    "title_downgrade" to "Downgrade Input",
    "title_reinstall" to "Reinstall Input",
    "title_trust_change" to "Change trust identity",
    "mode_install" to "New install",
    "mode_update" to "Update",
    "mode_reinstall" to "Reinstall",
    "mode_downgrade" to "Downgrade",
    "mode_trust_change" to "Trust identity change (not a normal update)",
    "trust_signer_changed" to "Signing key: {0} → {1}",
    "trust_signature_added" to "This changes from unsigned to signed.",
    "trust_signature_removed" to "The signature will be removed.",
    "trust_unsigned_changed" to "The unsigned install ID changes.",
    "data_kept" to "Saved data: same trust identity, so presets, settings and the install ID are kept.",
    "data_not_inherited" to "Saved data: the trust identity changes, so approvals, WebView storage and private storage are not inherited.",
    "data_migration" to "Copy the old Input's private saved data to the new trust identity (separate approval)",
    "data_migration_title" to "Migrate saved data?",
    "data_migration_message" to "The old Input's private saved data will be copied into the new trust identity. The original data stays. WebView localStorage / IndexedDB cannot be migrated; use the Input's own export/import if needed.",
    "data_migration_confirm" to "Migrate",
    "data_migration_skip" to "Do not migrate",
    "data_migration_approved" to "Saved data migration: approved",
    "data_migration_denied" to "Saved data migration: not performed",
    "data_migration_target_busy" to "The new trust identity already has saved data, so migration is unavailable.",
    "old_input_kept" to "The old Input is not deleted. Uninstall it later if you no longer need it.",
    "versions" to "Versions",
    "retained_versions" to "Retained versions (rollback only)",
    "current_version" to "current",
    "retained_version" to "retained",
    "rollback" to "Make this version current",
    "rollback_warning" to "Saved data compatibility is not guaranteed. Make this version current?",
    "delete_version" to "Delete this version",
    "delete_version_confirm" to "Delete this retained version?",
    "uninstall_package" to "Uninstall package",
    "uninstall_confirm" to "Delete every installed version of this package?",
    "delete_current_blocked" to "The current version cannot be deleted directly. Roll back or uninstall it.",
    "no_other_versions" to "There are no other versions.",
    "update_action" to "Update",
    "reinstall_action" to "Reinstall",
    "downgrade_action" to "Downgrade",
    "trust_action" to "Approve trust change",
    "migrate_data" to "Migrate saved data…",
    "migrate_data_none" to "There is no other trust identity for this Package ID.",
    "migrate_data_message" to "Copy the private saved data of \"{0}\" into \"{1}\". This only works when the target is empty, and the source is kept. WebView localStorage / IndexedDB cannot be migrated.",
    "migrate_data_done" to "Copied {0} saved values.",
    "migrate_data_failed" to "Saved data could not be migrated: {0}",
    "package_id" to "Package ID",
    "package_sha" to "Package SHA-256",
    "manifest_sha" to "Manifest SHA-256",
    "signer_fp" to "Signer key fingerprint",
    "spec" to "Specification",
    "protocol" to "Protocol",
)

class MainActivity : Activity() {

    private enum class BoxScreen { INPUT, MANAGEMENT, INPUT_ADMIN, SETTINGS, DEVELOPER }

    private lateinit var securityView: TextView
    private lateinit var webView: WebView
    private lateinit var logView: TextView
    private lateinit var logScroll: ScrollView
    private lateinit var webContainer: LinearLayout
    private lateinit var management: ScrollView
    private lateinit var managementContent: LinearLayout
    private var managementVisible = false
    private var boxScreen = BoxScreen.INPUT
    private var resumed = false

    internal lateinit var store: PackageStore
    private var installed: PackageStore.Installed? = null
    internal var session: W2inSession? = null
    private var transport: LegacyTcpTransport? = null
    private var storage: PackageStorage? = null
    internal var webRuntime: WebRuntime? = null

    private val logLines = ArrayDeque<String>()
    private val securityCounts = LinkedHashMap<String, Int>()
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    internal val prefs by lazy { getSharedPreferences("w2in_runtime", MODE_PRIVATE) }

    private var pendingImport: Uri? = null
    private var pendingImportBytes: ByteArray? = null
    private var pendingDocument: PendingDocument? = null
    private var consentDialog: AlertDialog? = null

    @Volatile
    private var sessionGeneration: Int = 0

    @Volatile
    private var binding: RuntimeBinding? = null

    @Volatile
    private var lastUserInteractionUptime: Long = 0L

    private var lastConsumedInteractionUptime: Long = 0L

    private var webViewUsable = true
    private var currentOriginSubject: String? = null
    private var developerMode = false
    private var uiLanguage = "en"

    private val backPolicy = BackPressPolicy()
    private var backHint: Toast? = null
    private var backMode = BackMode.SINGLE
    private var fullscreenInput = true
    private var gestureProtection = false
    private lateinit var menuHandle: TextView
    private var gestureExclusionArmed = false
    private var lastImeVisible = false
    private var lastNavBarVisible = true

    /**
     * Binds one WebView runtime to one session generation. A bridge call from an
     * old page is dropped even if the old JavaScript interface is still reachable.
     */
    private inner class RuntimeBinding(val generation: Int) {
        @Volatile var closed: Boolean = false
        @Volatile var hostDialogOpen: Boolean = false
        @Volatile var session: W2inSession? = null
        @Volatile var runtime: WebRuntime? = null
    }

    private data class PendingDocument(
        val requestId: Any,
        val action: String,
        val mimeType: String,
        val text: String?,
        val generation: Int,
        val session: W2inSession,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        uiLanguage = resolveUiLanguage()
        developerMode = prefs.getBoolean("developer_mode", false)
        fullscreenInput = prefs.getBoolean("input_fullscreen", true)
        backMode = BackMode.fromPref(prefs.getString("back_mode", null))
        gestureProtection = prefs.getBoolean("gesture_protection", false)
        buildUi()
        window.decorView.post {
            lastImeVisible = isImeVisible()
            lastNavBarVisible = navigationBarVisible()
            applyDisplayMode()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
            ) { handleBack() }
        }

        store = PackageStore(this)
        val recovery = store.recover()
        if (recovery.rolledBack.isNotEmpty() || recovery.completed.isNotEmpty()) {
            appendLog(
                "warn",
                "package recovery: rolledBack=${recovery.rolledBack.size} " +
                    "completed=${recovery.completed.size}",
            )
        }

        // Debug builds provide TestHooks; release builds are no-ops and have no
        // intent path that can silently grant permissions or launch test flows.
        TestHooks.onCreate(this, intent)

        applyStartupInput()
        val view = intent?.data
        if (view != null) {
            importPackage(view)
        } else {
            openActivePackage()
        }
        if (!prefs.getBoolean("onboarding_shown", false)) {
            showManagement(BoxScreen.MANAGEMENT)
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        if (intent != null) setIntent(intent)
        val view = intent?.data ?: return
        importPackage(view)
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        webView.onResume()
        session?.setForeground(!managementVisible)
        armGestureExclusionIfPossible()
        updateStatus()
        window.decorView.post { applyDisplayMode() }
    }

    override fun onPause() {
        // Releasing held input and rejecting further input while in the background
        // keeps package timers from driving the remote computer off-screen.
        resumed = false
        clearGestureExclusion()
        resetBackSequence()
        session?.setForeground(false)
        cancelHaptics()
        webView.onPause()
        super.onPause()
    }

    private fun cancelHaptics() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator?.cancel()
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Vibrator::class.java)?.cancel()
            }
        } catch (_: Exception) {
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            lastUserInteractionUptime = SystemClock.uptimeMillis()
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            lastUserInteractionUptime = SystemClock.uptimeMillis()
        }
        return super.dispatchKeyEvent(event)
    }

    private fun hasRecentUserInteraction(maxAgeMs: Long = 2000L): Boolean {
        val age = SystemClock.uptimeMillis() - lastUserInteractionUptime
        return age in 0..maxAgeMs
    }

    /** One native gesture authorizes at most one sensitive host operation. */
    private fun consumeUserInteraction(maxAgeMs: Long = 2000L): Boolean {
        val stamp = lastUserInteractionUptime
        val age = SystemClock.uptimeMillis() - stamp
        if (age !in 0..maxAgeMs) return false
        synchronized(this) {
            if (lastConsumedInteractionUptime == stamp) return false
            lastConsumedInteractionUptime = stamp
            return true
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) {
            resetBackSequence()
            session?.releaseAll("window lost focus")
        } else {
            applyDisplayMode()
        }
    }

    private fun handleBack() {
        // The IME and native dialogs get Back first. Only events that reach the
        // Activity are used for Box navigation.
        appendLog(
            "info",
            "back: screen=$boxScreen management=$managementVisible mode=${backMode.prefValue}",
        )
        if (boxScreen != BoxScreen.INPUT) {
            resetBackSequence()
            when (boxScreen) {
                BoxScreen.MANAGEMENT -> showInput()
                BoxScreen.INPUT_ADMIN, BoxScreen.SETTINGS -> showManagement(BoxScreen.MANAGEMENT)
                BoxScreen.DEVELOPER -> showManagement(BoxScreen.SETTINGS)
                BoxScreen.INPUT -> Unit
            }
            return
        }
        if (trustedDialogDepth > 0) return
        if (isImeVisible()) {
            hideIme()
            return
        }
        when (backPolicy.onBack(backMode, SystemClock.uptimeMillis())) {
            BackAction.OPEN_MENU -> showManagement(BoxScreen.MANAGEMENT)
            BackAction.SHOW_HINT -> {
                backHint?.cancel()
                backHint = Toast.makeText(this, t("back_again_hint"), Toast.LENGTH_SHORT)
                    .also { it.show() }
            }
        }
    }

    /**
     * Applies the Input display mode. Immersive full screen is the default for
     * the Input screen only; management, settings and trusted dialogs keep the
     * normal system bars.
     */
    private fun applyDisplayMode() {
        if (!::webView.isInitialized) return
        val showBars = managementVisible ||
            trustedDialogDepth > 0 ||
            !fullscreenInput ||
            isImeVisible()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val controller = window.insetsController ?: return
            val insets = window.decorView.rootWindowInsets
            val barsVisible = insets?.isVisible(WindowInsets.Type.systemBars()) ?: true
            if (showBars && !barsVisible) {
                controller.show(WindowInsets.Type.systemBars())
            } else if (!showBars && barsVisible) {
                controller.hide(WindowInsets.Type.systemBars())
            }
            controller.systemBarsBehavior = if (showBars) {
                WindowInsetsController.BEHAVIOR_DEFAULT
            } else {
                WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = if (showBars) {
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            } else {
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            }
        }
        updateGestureExclusion()
        updateMenuHandle()
    }

    private fun armGestureExclusionIfPossible() {
        gestureExclusionArmed = !managementVisible &&
            boxScreen == BoxScreen.INPUT &&
            session != null
        updateGestureExclusion()
    }

    private fun clearGestureExclusion() {
        gestureExclusionArmed = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && ::webView.isInitialized) {
            webView.systemGestureExclusionRects = emptyList()
        }
    }

    /**
     * Excludes narrow left/right edge bands while an Input is running and the
     * user enabled protection. The bottom band is kept free for Home.
     * API 29+. The system's 200dp limit is lifted while the navigation bar is
     * stickily hidden (immersive), so the actual bar visibility is used.
     */
    private fun updateGestureExclusion() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || !::webView.isInitialized) return
        val active = gestureExclusionArmed &&
            gestureProtection &&
            resumed &&
            boxScreen == BoxScreen.INPUT &&
            !managementVisible &&
            trustedDialogDepth == 0 &&
            session != null &&
            webViewUsable &&
            !isImeVisible()
        val rects = if (active) {
            GestureExclusion.rects(
                webView.width,
                webView.height,
                resources.displayMetrics.density,
                immersive = !navigationBarVisible(),
            ).map { Rect(it.left, it.top, it.right, it.bottom) }
        } else {
            emptyList()
        }
        webView.systemGestureExclusionRects = rects
    }

    private fun updateMenuHandle() {
        if (!::menuHandle.isInitialized) return
        val show = RuntimeMenuHandle.shouldShow(
            fullscreen = fullscreenInput,
            inputScreen = boxScreen == BoxScreen.INPUT,
            resumed = resumed,
            managementVisible = managementVisible,
            trustedDialogDepth = trustedDialogDepth,
            hasSession = session != null,
            gestureProtection = gestureProtection,
        )
        menuHandle.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun resetBackSequence() {
        backPolicy.reset()
        backHint?.cancel()
        backHint = null
    }

    private fun isImeVisible(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val insets = window.decorView.rootWindowInsets ?: return false
            return insets.isVisible(WindowInsets.Type.ime())
        }
        val visible = Rect()
        window.decorView.getWindowVisibleDisplayFrame(visible)
        return ImeVisibility.fromVisibleFrame(
            window.decorView.rootView.height,
            visible.bottom,
        )
    }

    /** The 200dp gesture-exclusion limit does not apply while this is false. */
    private fun navigationBarVisible(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.decorView.rootWindowInsets?.isVisible(WindowInsets.Type.navigationBars())
                ?: true
        } else {
            @Suppress("DEPRECATION")
            (window.decorView.systemUiVisibility and View.SYSTEM_UI_FLAG_HIDE_NAVIGATION) == 0
        }
    }

    private fun hideIme() {
        try {
            getSystemService(android.view.inputmethod.InputMethodManager::class.java)
                ?.hideSoftInputFromWindow(window.decorView.windowToken, 0)
            webView.clearFocus()
        } catch (_: Exception) {
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        handleBack()
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        window.decorView.post {
            resetBackSequence()
            applyDisplayMode()
            session?.setViewport(currentViewport())
            updateStatus()
        }
    }

    override fun onDestroy() {
        clearGestureExclusion()
        session?.stop("activity destroyed")
        session = null
        webRuntime?.destroy()
        webRuntime = null
        super.onDestroy()
    }

    // ---------- UI ----------

    private fun buildUi() {
        val root = FrameLayout(this)
        root.setOnApplyWindowInsetsListener { view, insets ->
            view.post {
                val ime = isImeVisible()
                if (ime != lastImeVisible) {
                    lastImeVisible = ime
                    resetBackSequence()
                    applyDisplayMode()
                }
                val nav = navigationBarVisible()
                if (nav != lastNavBarVisible) {
                    lastNavBarVisible = nav
                    updateGestureExclusion()
                }
                session?.setViewport(currentViewport())
            }
            insets
        }

        webContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        root.addView(webContainer, FrameLayout.LayoutParams(MATCH, MATCH))

        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(MATCH, MATCH)
        }
        webContainer.addView(webView)
        webView.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            updateGestureExclusion()
        }

        securityView = TextView(this).apply {
            textSize = 11f
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFFB23A3A.toInt())
            setPadding(dp(48), dp(6), dp(12), dp(6))
            visibility = View.GONE
            setOnClickListener {
                securityCounts.clear()
                renderSecurityBanner()
            }
        }
        root.addView(
            securityView,
            FrameLayout.LayoutParams(MATCH, WRAP, Gravity.TOP),
        )

        // Host-owned escape route for full-screen Input. It does not depend on
        // the Input's JavaScript and is hidden outside the Input screen.
        menuHandle = TextView(this).apply {
            text = "≡"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(0x992E6FA0.toInt())
            }
            contentDescription = t("management")
            visibility = View.GONE
            setOnClickListener { showManagement(BoxScreen.MANAGEMENT) }
        }
        root.addView(
            menuHandle,
            FrameLayout.LayoutParams(dp(36), dp(36), Gravity.TOP or Gravity.START).apply {
                leftMargin = dp(8)
                topMargin = dp(8)
            },
        )

        management = ScrollView(this).apply {
            visibility = View.GONE
            isFillViewport = true
            setBackgroundColor(boxBg())
        }
        managementContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(20))
        }
        management.addView(
            managementContent,
            ViewGroup.LayoutParams(MATCH, WRAP),
        )
        root.addView(management, FrameLayout.LayoutParams(MATCH, MATCH))

        logScroll = ScrollView(this).apply {
            setBackgroundColor(boxPanel())
        }
        logView = TextView(this).apply {
            textSize = 9f
            typeface = android.graphics.Typeface.MONOSPACE
            setTextColor(boxFg())
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        logScroll.addView(logView, ViewGroup.LayoutParams(MATCH, WRAP))

        setContentView(root)
    }

    // ---------- product UI: Input first, Back opens management ----------

    private fun boxDark(): Boolean {
        return when (prefs.getString("box_theme", "system")) {
            "dark" -> true
            "light" -> false
            else -> (resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
        }
    }

    private fun boxBg(): Int = if (boxDark()) 0xFF101418.toInt() else 0xFFF4F7FA.toInt()
    private fun boxPanel(): Int = if (boxDark()) 0xFF202B36.toInt() else 0xFFFFFFFF.toInt()
    private fun boxPanel2(): Int = if (boxDark()) 0xFF2E3440.toInt() else 0xFFEDF2F7.toInt()
    private fun boxFg(): Int = if (boxDark()) 0xFFECEFF4.toInt() else 0xFF1A2027.toInt()
    private fun boxMuted(): Int = if (boxDark()) 0xFFAAB7C4.toInt() else 0xFF5A6B7A.toInt()
    private fun boxAccent(): Int = if (boxDark()) 0xFF4A90C4.toInt() else 0xFF2E6FA0.toInt()
    private fun boxDanger(): Int = if (boxDark()) 0xFFE37F7F.toInt() else 0xFFB23A3A.toInt()
    private fun boxOk(): Int = if (boxDark()) 0xFF7FE3A0.toInt() else 0xFF21825B.toInt()

    private fun boxText(value: String, size: Float = 14f, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(boxFg())
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(2), 0, dp(2))
        }

    private fun packageIconView(pkg: PackageStore.Installed, sizeDp: Int = 44): ImageView? {
        val file = pkg.iconFile ?: return null
        if (!file.isFile) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val target = dp(sizeDp).coerceAtLeast(1)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= target ||
            bounds.outHeight / (sample * 2) >= target
        ) {
            sample *= 2
        }
        val bitmap = BitmapFactory.decodeFile(
            file.path,
            BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: return null
        return ImageView(this).apply {
            setImageBitmap(bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)).apply {
                marginEnd = dp(8)
            }
        }
    }

    private fun boxButton(label: String, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 12f
            minHeight = 0
            minimumHeight = 0
            setTextColor(boxFg())
            setBackgroundColor(boxPanel2())
            setPadding(dp(10), dp(8), dp(10), dp(8))
            setOnClickListener { onClick() }
        }

    private fun boxSection(title: String): TextView = boxText(title, 12f, true).apply {
        setTextColor(boxAccent())
        setPadding(0, dp(12), 0, dp(4))
    }

    private fun boxCard(vararg children: View): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(boxPanel())
            setPadding(dp(10), dp(8), dp(10), dp(8))
            children.forEach { addView(it, LinearLayout.LayoutParams(MATCH, WRAP)) }
        }

    private fun boxRow(vararg children: View): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            children.forEach { addView(it) }
        }

    private fun showManagement(screen: BoxScreen) {
        if (!managementVisible) {
            managementVisible = true
            session?.setForeground(false)
            beginTrustedDialog()
        }
        boxScreen = screen
        management.visibility = View.VISIBLE
        renderManagement()
        clearGestureExclusion()
        resetBackSequence()
        applyDisplayMode()
    }

    private fun showInput() {
        if (!managementVisible) return
        managementVisible = false
        boxScreen = BoxScreen.INPUT
        management.visibility = View.GONE
        endTrustedDialog()
        session?.setForeground(resumed)
        webView.requestFocus()
        resetBackSequence()
        armGestureExclusionIfPossible()
        applyDisplayMode()
    }

    private fun connectionText(): String {
        val state = session?.transportState() ?: TransportState.DISCONNECTED
        val base = when (state) {
            TransportState.CONNECTED -> t("display_connected")
            TransportState.CONNECTING -> t("display_connecting")
            TransportState.DISCONNECTED -> t("display_disconnected")
        }
        return if (state == TransportState.CONNECTED && session?.isActive() != true) {
            base + " · " + t("input_stopped")
        } else {
            base
        }
    }

    private fun renderManagement() {
        if (!::managementContent.isInitialized) return
        (logScroll.parent as? ViewGroup)?.removeView(logScroll)
        managementContent.removeAllViews()
        management.setBackgroundColor(boxBg())
        managementContent.setBackgroundColor(boxBg())

        val header = boxRow(
            boxText("W2IN Box", 20f, true).apply {
                layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
            },
            boxButton("×") { showInput() },
        )
        managementContent.addView(header, LinearLayout.LayoutParams(MATCH, WRAP))

        val dot = boxText("●", 12f).apply {
            setTextColor(
                when (session?.transportState()) {
                    TransportState.CONNECTED -> boxOk()
                    TransportState.CONNECTING -> boxMuted()
                    else -> boxDanger()
                },
            )
            setPadding(0, 0, dp(5), 0)
        }
        val connection = boxRow(dot, boxText(connectionText(), 12f))
        managementContent.addView(connection, LinearLayout.LayoutParams(MATCH, WRAP))
        if ((session?.transportState() ?: TransportState.DISCONNECTED) == TransportState.DISCONNECTED) {
            managementContent.addView(
                boxButton(t("reconnect")) { session?.reconnect(); updateStatus() },
                LinearLayout.LayoutParams(MATCH, WRAP),
            )
        }

        when (boxScreen) {
            BoxScreen.MANAGEMENT -> renderManagementHome()
            BoxScreen.INPUT_ADMIN -> renderInputAdmin()
            BoxScreen.SETTINGS -> renderBoxSettings()
            BoxScreen.DEVELOPER -> renderDeveloper()
            BoxScreen.INPUT -> Unit
        }
    }

    private fun renderManagementHome() {
        if (!prefs.getBoolean("onboarding_shown", false)) {
            managementContent.addView(
                boxCard(
                    boxText(t("onboarding"), 12f),
                    boxButton(t("onboarding_ok")) {
                        prefs.edit().putBoolean("onboarding_shown", true).apply()
                        renderManagement()
                    },
                ),
                LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8) },
            )
        }

        managementContent.addView(boxSection(t("inputs")))
        val packages = store.list()
        if (packages.isEmpty()) {
            managementContent.addView(boxText(t("no_inputs"), 12f))
        }
        packages.forEach { pkg ->
            val active = installed?.directory == pkg.directory
            val badges = ArrayList<String>()
            if (active) badges += "✓"
            if (!pkg.identity.signatureVerified) badges += t("unsigned")
            if (!isConsented(pkg)) badges += t("not_approved")
            val button = boxButton(
                "${pkg.identity.name} ${pkg.identity.version} ${badges.joinToString(" ")}",
            ) {
                if (active) {
                    showInput()
                } else {
                    openPackage(pkg)
                    showInput()
                }
            }
            val row = boxRow()
            packageIconView(pkg, 40)?.let { row.addView(it) }
            row.addView(button, LinearLayout.LayoutParams(0, WRAP, 1f))
            managementContent.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply {
                topMargin = dp(3)
            })
        }
        managementContent.addView(
            boxButton("＋ " + t("add_input")) { pickPackage() },
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(6) },
        )

        managementContent.addView(boxSection(t("management")))
        managementContent.addView(
            boxButton(t("input_admin")) { showManagement(BoxScreen.INPUT_ADMIN) },
            LinearLayout.LayoutParams(MATCH, WRAP),
        )
        managementContent.addView(
            boxButton(t("box_settings")) { showManagement(BoxScreen.SETTINGS) },
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3) },
        )
        managementContent.addView(
            boxButton(t("exit")) { confirmExit() },
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3) },
        )
    }

    private fun renderInputAdmin() {
        managementContent.addView(
            boxButton(t("import_w2in")) { pickPackage() },
            LinearLayout.LayoutParams(MATCH, WRAP),
        )
        managementContent.addView(boxSection(t("installed_inputs")))
        val packages = store.list()
        if (packages.isEmpty()) managementContent.addView(boxText(t("no_inputs"), 12f))
        packages.forEach { pkg ->
            val active = installed?.directory == pkg.directory
            val title = "${pkg.identity.name} ${pkg.identity.version}" + if (active) " ✓" else ""
            val signer = pkg.identity.signerKeySha256
            val meta = buildString {
                append(if (pkg.identity.signatureVerified) t("signed") else t("unsigned"))
                if (!isConsented(pkg)) append(" · ").append(t("not_approved"))
                if (signer != null) {
                    append(" · ").append(t("key")).append(" ")
                        .append(signer.take(8))
                } else {
                    append(" · ").append(t("install")).append(" ")
                        .append(pkg.installId.take(8))
                }
            }
            val actions = boxRow(
                boxButton(t("open")) {
                    openPackage(pkg)
                    if (active) showInput()
                },
                boxButton(t("permissions")) { showPermissions(pkg) },
                boxButton(t("details")) { showInfo(pkg) },
            )
            val actions2 = boxRow(
                boxButton(t("versions")) { showVersions(pkg) },
                boxButton(t("delete")) {
                    confirmDeletePackage(pkg, deleteSettings = false)
                },
            )
            val titleRow = boxRow()
            packageIconView(pkg, 36)?.let { titleRow.addView(it) }
            titleRow.addView(boxText(title, 13f, true), LinearLayout.LayoutParams(0, WRAP, 1f))
            managementContent.addView(
                boxCard(titleRow, boxText(meta, 10f), actions, actions2),
                LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(5) },
            )
        }

        val retained = store.retainedVersions()
        if (retained.isNotEmpty()) {
            managementContent.addView(boxSection(t("retained_versions")))
            retained.forEach { pkg ->
                managementContent.addView(
                    boxCard(
                        boxText("${pkg.identity.name} ${pkg.identity.version}", 12f, true),
                        boxText(
                            (if (pkg.identity.signatureVerified) t("signed") else t("unsigned")) +
                                " · " + pkg.identity.packageSha256.take(10) +
                                " · " +
                                if (store.isCurrent(pkg)) t("current_version") else t("retained_version"),
                            10f,
                        ),
                        boxRow(
                            boxButton(t("rollback")) { confirmRollback(pkg) },
                            boxButton(t("delete")) { confirmDeleteVersion(pkg) },
                        ),
                    ),
                    LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(4) },
                )
            }
        }
    }

    private fun renderBoxSettings() {
        managementContent.addView(boxSection(t("box_settings")))
        val startup = prefs.getString("startup_input", "last") ?: "last"
        val startupLabel = if (startup == "last") {
            t("startup_last")
        } else {
            store.list().firstOrNull { it.directory.absolutePath == startup }
                ?.identity?.name ?: t("startup_last")
        }
        managementContent.addView(boxButton(t("startup_input") + ": " + startupLabel) {
            chooseStartupInput()
        }, LinearLayout.LayoutParams(MATCH, WRAP))

        val theme = prefs.getString("box_theme", "system") ?: "system"
        managementContent.addView(boxButton(t("theme") + ": " + themeLabel(theme)) {
            prefs.edit().putString(
                "box_theme",
                when (theme) { "system" -> "light"; "light" -> "dark"; else -> "system" },
            ).apply()
            renderManagement()
        }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3) })

        managementContent.addView(boxButton(t("language") + ": " + languageLabel()) {
            val current = prefs.getString("ui_language", "system") ?: "system"
            val next = when (current) { "system" -> "ja"; "ja" -> "en"; else -> "system" }
            prefs.edit().putString("ui_language", next).apply()
            uiLanguage = resolveUiLanguage()
            renderManagement()
        }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3) })

        managementContent.addView(boxSection(t("input_display")))
        managementContent.addView(boxButton(
            t("fullscreen_input") + ": " + if (fullscreenInput) t("on") else t("off"),
        ) {
            fullscreenInput = !fullscreenInput
            prefs.edit().putBoolean("input_fullscreen", fullscreenInput).apply()
            applyDisplayMode()
            renderManagement()
        }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3) })

        managementContent.addView(boxButton(
            t("back_mode") + ": " +
                if (backMode == BackMode.DOUBLE) t("back_double") else t("back_single"),
        ) {
            backMode = if (backMode == BackMode.DOUBLE) BackMode.SINGLE else BackMode.DOUBLE
            prefs.edit().putString("back_mode", backMode.prefValue).apply()
            resetBackSequence()
            renderManagement()
        }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3) })

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            managementContent.addView(boxButton(
                t("gesture_protection") + ": " + if (gestureProtection) t("on") else t("off"),
            ) {
                gestureProtection = !gestureProtection
                prefs.edit().putBoolean("gesture_protection", gestureProtection).apply()
                updateGestureExclusion()
                updateMenuHandle()
                renderManagement()
            }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3) })
            managementContent.addView(boxText(t("gesture_protection_note"), 11f))
        }

        managementContent.addView(boxButton(t("show_guide")) {
            prefs.edit().putBoolean("onboarding_shown", false).apply()
            showManagement(BoxScreen.MANAGEMENT)
        }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3) })

        managementContent.addView(boxButton(
            t("developer_mode") + ": " + if (developerMode) t("on") else t("off"),
        ) {
            developerMode = !developerMode
            prefs.edit().putBoolean("developer_mode", developerMode).apply()
            renderManagement()
        }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3) })

        if (developerMode) {
            managementContent.addView(boxButton(t("developer_details")) {
                showManagement(BoxScreen.DEVELOPER)
            }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3) })
        }

        managementContent.addView(boxSection(t("about")))
        managementContent.addView(boxText("W2IN Box ${BuildConfig.VERSION_NAME}", 12f))
        managementContent.addView(boxButton(t("license")) { showLicense() },
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3) })
        managementContent.addView(boxButton(t("delete_web_data")) {
            AlertDialog.Builder(this)
                .setTitle(t("delete_web_data"))
                .setMessage(t("delete_web_data_confirm"))
                .setPositiveButton(t("delete")) { _, _ ->
                    WebStorage.getInstance().deleteAllData()
                    webView.clearCache(true)
                    appendLog("warn", "requested deletion of all WebView origin data")
                }
                .setNegativeButton(t("cancel"), null)
                .showTrusted()
        }, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3) })
    }

    private fun renderDeveloper() {
        if (!developerMode) {
            showManagement(BoxScreen.SETTINGS)
            return
        }
        managementContent.addView(boxSection(t("developer_details")))
        val pkg = installed
        val info = buildString {
            appendLine("Runtime: W2IN Box ${BuildConfig.VERSION_NAME}")
            appendLine("Package: ${pkg?.identity?.id ?: "-"} ${pkg?.identity?.version ?: ""}")
            appendLine("Package SHA-256: ${pkg?.identity?.packageSha256 ?: "-"}")
            appendLine("Manifest SHA-256: ${pkg?.identity?.manifestSha256 ?: "-"}")
            appendLine("Signer key SHA-256: ${pkg?.let { keyFingerprint(it) } ?: "-"}")
            appendLine("Install ID: ${pkg?.installId ?: "-"}")
            appendLine("Transport: ${transport?.kind ?: "-"} ${session?.transportState() ?: "-"}")
            appendLine("Capabilities: ${session?.availableCapabilities()?.joinToString(",") ?: "-"}")
            appendLine("Granted: ${session?.grantedPermissions()?.joinToString(",") ?: "-"}")
            appendLine("Viewport: ${currentViewport()}")
            appendLine("Display config: ${transport?.lastConfig() ?: "not received"}")
            appendLine("Security events: ${securityCounts.entries.joinToString { "${it.key} x${it.value}" }.ifBlank { "-" }}")
        }
        managementContent.addView(boxText(info, 10f))
        managementContent.addView(boxRow(
            boxButton(t("clear_log")) {
                logLines.clear()
                logView.text = ""
            },
            boxButton(t("back")) { showManagement(BoxScreen.SETTINGS) },
        ))
        managementContent.addView(logScroll, LinearLayout.LayoutParams(MATCH, dp(240)).apply {
            topMargin = dp(6)
        })
    }

    private fun confirmExit() {
        AlertDialog.Builder(this)
            .setTitle(t("exit"))
            .setMessage(t("exit_confirm"))
            .setPositiveButton(t("exit")) { _, _ -> finish() }
            .setNegativeButton(t("cancel"), null)
            .showTrusted()
    }

    private fun chooseStartupInput() {
        val packages = store.list()
        val labels = ArrayList<String>()
        val values = ArrayList<String>()
        labels += t("startup_last"); values += "last"
        packages.forEach { labels += "${it.identity.name} ${it.identity.version}"; values += it.directory.absolutePath }
        AlertDialog.Builder(this)
            .setTitle(t("startup_input"))
            .setItems(labels.toTypedArray()) { _, index ->
                prefs.edit().putString("startup_input", values[index]).apply()
                renderManagement()
            }
            .setNegativeButton(t("cancel"), null)
            .showTrusted()
    }

    private fun themeLabel(value: String): String = when (value) {
        "light" -> t("theme_light")
        "dark" -> t("theme_dark")
        else -> t("theme_system")
    }

    private fun languageLabel(): String = when (prefs.getString("ui_language", "system")) {
        "ja" -> "日本語"
        "en" -> "English"
        else -> t("language_system")
    }

    private fun resolveUiLanguage(): String {
        return when (prefs.getString("ui_language", "system")) {
            "ja" -> "ja"
            "en" -> "en"
            else -> if (java.util.Locale.getDefault().language == "ja") "ja" else "en"
        }
    }

    private fun showLicense() {
        AlertDialog.Builder(this)
            .setTitle(t("license"))
            .setMessage(
                "W2IN Box - Apache License 2.0\n\n" +
                    "WingRDP/VN/FX are independent projects and are not modified by this runtime.\n\n" +
                    "https://www.apache.org/licenses/LICENSE-2.0",
            )
            .setPositiveButton("OK", null)
            .showTrusted()
    }

    private fun t(key: String): String {
        val ja = mapOf(
            "display_connected" to "Display 接続済み",
            "display_connecting" to "接続中",
            "display_disconnected" to "Display 未接続",
            "input_stopped" to "入力停止中",
            "reconnect" to "再接続",
            "onboarding" to "Android の戻る操作で、Input の切替や W2IN Box の設定を開くことができます。",
            "onboarding_ok" to "了解",
            "inputs" to "Input",
            "no_inputs" to "Input がありません",
            "unsigned" to "未署名",
            "not_approved" to "未承認",
            "add_input" to "Input を追加",
            "management" to "メニュー",
            "input_admin" to "Input 管理",
            "box_settings" to "Box 設定",
            "exit" to "終了",
            "exit_confirm" to "W2IN Box を終了しますか？",
            "import_w2in" to ".w2in を取り込む",
            "installed_inputs" to "インストール済み Input",
            "signed" to "署名済み",
            "key" to "鍵",
            "install" to "Install",
            "open" to "開く",
            "permissions" to "権限",
            "details" to "情報",
            "delete" to "削除",
            "startup_input" to "起動時の Input",
            "startup_last" to "前回使用した Input",
            "theme" to "テーマ",
            "theme_system" to "システム",
            "theme_light" to "ライト",
            "theme_dark" to "ダーク",
            "language" to "言語",
            "language_system" to "システム",
            "input_display" to "Input の表示",
            "fullscreen_input" to "Input 使用中は全画面",
            "back_mode" to "メニューを開く Back 操作",
            "back_single" to "1 回",
            "back_double" to "2 回（800ms 以内）",
            "back_again_hint" to "もう一度 Back でメニューを開きます",
            "gesture_protection" to "画面端のジェスチャー保護",
            "gesture_protection_note" to "Android 10 以上。左端・右端の限られた領域だけを保護します。Home 操作は妨げません。有効時は左上にメニューボタンを表示します。端末により効果が異なります。",
            "show_guide" to "操作案内を再表示",
            "developer_mode" to "開発者モード",
            "on" to "オン",
            "off" to "オフ",
            "developer_details" to "開発者向け詳細",
            "about" to "このアプリ",
            "license" to "ライセンス",
            "clear_log" to "ログを消去",
            "delete_web_data" to "すべての WebView データを削除",
            "delete_web_data_confirm" to "全 Input の localStorage / IndexedDB 等を削除します。続行しますか？",
            "back" to "戻る",
            "cancel" to "キャンセル",
            "close" to "閉じる",
            "no_input" to "Input 未選択",
            "disconnected" to "未接続",
            "connecting" to "接続中",
            "connected" to "接続済み",
            "active" to "操作可能",
            "inactive" to "停止中",
        )
        val en = mapOf(
            "display_connected" to "Display connected",
            "display_connecting" to "Connecting",
            "display_disconnected" to "Display not connected",
            "input_stopped" to "Input stopped",
            "reconnect" to "Reconnect",
            "onboarding" to "Use Android's Back action to switch Inputs or open W2IN Box settings.",
            "onboarding_ok" to "Got it",
            "inputs" to "Inputs",
            "no_inputs" to "No Input installed",
            "unsigned" to "Unsigned",
            "not_approved" to "Not approved",
            "add_input" to "Add Input",
            "management" to "Menu",
            "input_admin" to "Input management",
            "box_settings" to "Box settings",
            "exit" to "Exit",
            "exit_confirm" to "Exit W2IN Box?",
            "import_w2in" to "Import .w2in",
            "installed_inputs" to "Installed Inputs",
            "signed" to "Signed",
            "key" to "Key",
            "install" to "Install",
            "open" to "Open",
            "permissions" to "Permissions",
            "details" to "Details",
            "delete" to "Delete",
            "startup_input" to "Startup Input",
            "startup_last" to "Last used Input",
            "theme" to "Theme",
            "theme_system" to "System",
            "theme_light" to "Light",
            "theme_dark" to "Dark",
            "language" to "Language",
            "language_system" to "System",
            "input_display" to "Input display",
            "fullscreen_input" to "Full screen while using an Input",
            "back_mode" to "Back to open the menu",
            "back_single" to "1 press",
            "back_double" to "2 presses (within 800 ms)",
            "back_again_hint" to "Press Back again to open the menu",
            "gesture_protection" to "Edge gesture protection",
            "gesture_protection_note" to "Android 10+. Protects a narrow left/right edge only. Does not block Home. A menu button appears at the top-left while enabled. Results vary by device.",
            "show_guide" to "Show the guide again",
            "developer_mode" to "Developer mode",
            "on" to "On",
            "off" to "Off",
            "developer_details" to "Developer details",
            "about" to "About",
            "license" to "License",
            "clear_log" to "Clear log",
            "delete_web_data" to "Delete all WebView data",
            "delete_web_data_confirm" to "Delete localStorage / IndexedDB and other WebView data for every Input?",
            "back" to "Back",
            "cancel" to "Cancel",
            "close" to "Close",
            "no_input" to "No Input selected",
            "disconnected" to "Disconnected",
            "connecting" to "Connecting",
            "connected" to "Connected",
            "active" to "Active",
            "inactive" to "Inactive",
        )
        return (if (uiLanguage == "ja") ja else en)[key]
            ?: PackagePresentationStrings.get(key, uiLanguage)
            ?: key
    }

    private var trustedDialogDepth = 0

    private fun beginTrustedDialog() {
        trustedDialogDepth++
        binding?.hostDialogOpen = true
        session?.releaseAll("trusted dialog")
        clearGestureExclusion()
        resetBackSequence()
        applyDisplayMode()
    }

    private fun endTrustedDialog() {
        trustedDialogDepth = (trustedDialogDepth - 1).coerceAtLeast(0)
        if (trustedDialogDepth == 0) binding?.hostDialogOpen = false
        armGestureExclusionIfPossible()
        applyDisplayMode()
    }

    /** Native management UI blocks package input while it is visible. */
    private fun AlertDialog.Builder.showTrusted(): AlertDialog {
        beginTrustedDialog()
        setOnDismissListener { endTrustedDialog() }
        return show()
    }

    // ---------- package lifecycle ----------

    private fun applyStartupInput() {
        val startup = prefs.getString("startup_input", "last") ?: "last"
        if (startup == "last") return
        val match = store.list().firstOrNull { it.directory.absolutePath == startup } ?: return
        store.select(match)
    }

    private fun openActivePackage() {
        val active = store.active()
        if (active == null) {
            showManagement(BoxScreen.MANAGEMENT)
            return
        }
        openPackage(active)
    }

    private fun openPackage(next: PackageStore.Installed) {
        store.select(next)
        installed = next
        maybeOfferStorageMigration(next) {
            val decided = isConsented(next)
            if (!decided) {
                showConsentDialog(next)
            } else {
                loadWithPermissions(next, grantedPermissions(next))
            }
        }
    }

    /**
     * Pre-fingerprint Beta builds stored package data by id only. Copying it into
     * the signer-bound namespace is an explicit user decision; the old data is kept.
     */
    private fun maybeOfferStorageMigration(pkg: PackageStore.Installed, proceed: () -> Unit) {
        val signer = keyFingerprint(pkg)
        val decisionKey = "migration:${pkg.identity.id}:${signer ?: "unsigned"}"
        if (prefs.getBoolean(decisionKey, false) ||
            !PrefsPackageStorage.hasLegacyData(this, pkg.identity.id) ||
            PrefsPackageStorage.targetHasData(this, pkg.identity.id, signer, pkg.installId)
        ) {
            proceed()
            return
        }
        val target = if (signer == null) "unsigned packages" else "signer ${signer.take(16)}"
        AlertDialog.Builder(this)
            .setTitle("Migrate old Input data?")
            .setMessage(
                "Data from an older W2IN version was found for ${pkg.identity.id}. " +
                    "Copy it into the storage bound to $target? " +
                    "The old data is kept, and other keys or unsigned packages cannot read the copy.",
            )
            .setCancelable(false)
            .setPositiveButton("Migrate") { _, _ ->
                val count = PrefsPackageStorage.migrateLegacy(
                    this,
                    pkg.identity.id,
                    signer,
                    pkg.installId,
                )
                prefs.edit().putBoolean(decisionKey, true).apply()
                appendLog("info", "migrated $count legacy storage entries for ${pkg.identity.id}")
                proceed()
            }
            .setNegativeButton("Skip") { _, _ ->
                prefs.edit().putBoolean(decisionKey, true).apply()
                proceed()
            }
            .showTrusted()
    }

    private fun grantedPermissions(installed: PackageStore.Installed): Set<W2inPermission> =
        installed.manifest.permissionRequests
            .map { it.permission }
            .filter { isPermissionGranted(installed, it) }
            .toSet()

    private fun loadWithPermissions(
        pkg: PackageStore.Installed,
        granted: Set<W2inPermission>,
    ) {
        // Close the old generation before stopping it. Any late bridge call,
        // transport callback, or pending JS event belonging to the old page is
        // then rejected even though the WebView object is reused.
        consentDialog?.dismiss()
        consentDialog = null
        clearGestureExclusion()
        resetBackSequence()
        val originSubject = WebOriginPolicy.storageSubject(
            pkg.identity.id,
            keyFingerprint(pkg),
            pkg.installId,
        )
        val sameOriginSubject = currentOriginSubject == originSubject

        binding?.closed = true
        binding = null
        pendingDocument = null
        session?.stop("reload")
        session = null
        if (sameOriginSubject) {
            webRuntime?.stopPage()
        } else {
            // Reusing a WebView across trust principals is hard to justify.
            // The old one is destroyed; a same-principal update still reuses it.
            webRuntime?.destroy()
            webViewUsable = false
        }
        webRuntime = null
        currentOriginSubject = originSubject
        securityCounts.clear()
        renderSecurityBanner()

        val nextBinding = RuntimeBinding(++sessionGeneration)
        binding = nextBinding

        val tcp = LegacyTcpTransport()
        val packageStorage = PrefsPackageStorage(
            this,
            pkg.identity.id,
            keyFingerprint(pkg),
            pkg.installId,
        )
        transport = tcp
        storage = packageStorage

        val nextSession = W2inSession(
            identity = pkg.identity,
            declaredPermissions = pkg.manifest.permissionRequests,
            approvedPermissions = granted,
            transport = tcp,
            storage = packageStorage,
            hostServices = AndroidHostServices(nextBinding),
            listener = sessionListenerFor(nextBinding),
            initialViewport = currentViewport(),
        )
        nextBinding.session = nextSession
        session = nextSession
        nextSession.start()

        ensureWebView()
        val runtime = WebRuntime(
            activity = this,
            webView = webView,
            bridgeHandler = { message ->
                val current = nextBinding
                when {
                    current.closed || current.generation != sessionGeneration ->
                        bridgeUnavailable("STALE_SESSION")
                    current.hostDialogOpen ->
                        bridgeUnavailable("NOT_ACTIVE")
                    else ->
                        current.session?.handleWebMessage(message) ?: bridgeUnavailable("NOT_ACTIVE")
                }
            },
            onLog = { level, message ->
                if (!nextBinding.closed) appendLog(level, message)
            },
            onRendererGone = { handleRendererGone(nextBinding) },
        )
        nextBinding.runtime = runtime
        runtime.configure()
        webRuntime = runtime
        runtime.load(pkg) {
            if (nextBinding.closed) return@load
            appendLog("info", "page ready: ${pkg.manifest.entry}")
            updateStatus()
            TestHooks.onPageReady(this)
        }
        appendLog(
            "info",
            "loaded ${pkg.identity.id} ${pkg.identity.version} " +
                "granted=${granted.map { it.wire }} signature=${pkg.signature.verified}",
        )
        armGestureExclusionIfPossible()
        applyDisplayMode()
        updateStatus()
    }

    private fun ensureWebView() {
        if (webViewUsable) return
        clearGestureExclusion()
        webContainer.removeAllViews()
        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(MATCH, MATCH)
        }
        webContainer.addView(webView)
        webView.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            updateGestureExclusion()
        }
        webViewUsable = true
    }

    private fun handleRendererGone(deadBinding: RuntimeBinding) {
        if (deadBinding !== binding) return
        deadBinding.closed = true
        binding = null
        deadBinding.session?.releaseAll("webview renderer gone")
        deadBinding.session?.stop("webview renderer gone")
        session = null
        webRuntime = null
        webViewUsable = false
        val deadView = webView
        try {
            webContainer.removeView(deadView)
        } catch (_: Exception) {
        }
        window.decorView.post {
            try {
                deadView.destroy()
            } catch (_: Exception) {
            }
        }
        appendLog("error", "WebView renderer crashed; press Reload to recreate it")
        updateStatus()
    }

    private fun toggleConnection() {
        val s = session ?: return
        when (s.transportState()) {
            TransportState.CONNECTED, TransportState.CONNECTING -> {
                s.disconnectTransport("user request")
                appendLog("info", "transport disconnect requested")
            }
            TransportState.DISCONNECTED -> {
                s.reconnect()
                appendLog("info", "transport reconnect requested")
            }
        }
        updateStatus()
    }

    private fun reloadCurrent() {
        val pkg = installed ?: store.active() ?: return
        loadWithPermissions(pkg, grantedPermissions(pkg))
    }

    private fun pickPackage() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, REQ_PICK_PACKAGE)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQ_PICK_PACKAGE -> {
                if (resultCode == RESULT_OK) data?.data?.let { importPackage(it) }
            }
            REQ_DOCUMENT_OPEN, REQ_DOCUMENT_SAVE -> {
                handleDocumentResult(requestCode, resultCode, data)
            }
        }
    }

    private fun documentStillAuthorized(pending: PendingDocument): Boolean {
        val current = binding ?: return false
        return !current.closed &&
            current.generation == sessionGeneration &&
            pending.generation == current.generation &&
            pending.session === current.session &&
            pending.session === session &&
            !pending.session.isClosed() &&
            pending.session.hasEffectivePermission(W2inPermission.STORAGE_DOCUMENT)
    }

    private fun handleDocumentResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val pending = pendingDocument ?: return
        pendingDocument = null

        if (!documentStillAuthorized(pending)) {
            appendLog("warn", "discarded stale document result for ${pending.requestId}")
            pending.session.deliverDocumentResult(
                pending.requestId,
                pending.action,
                ok = false,
                error = "STALE_REQUEST",
            )
            return
        }

        val uri = data?.data
        if (resultCode != RESULT_OK || uri == null) {
            pending.session.deliverDocumentResult(
                pending.requestId,
                pending.action,
                ok = false,
                cancelled = true,
            )
            return
        }
        try {
            if (requestCode == REQ_DOCUMENT_OPEN) {
                val bytes = contentResolver.openInputStream(uri)?.use {
                    readLimited(it, W2in.MAX_DOCUMENT_BYTES)
                } ?: throw IOException("cannot open the selected document")
                if (!documentStillAuthorized(pending)) {
                    pending.session.deliverDocumentResult(
                        pending.requestId,
                        "open",
                        ok = false,
                        error = "STALE_REQUEST",
                    )
                    return
                }
                pending.session.deliverDocumentResult(
                    pending.requestId,
                    "open",
                    ok = true,
                    name = displayName(uri),
                    mimeType = contentResolver.getType(uri) ?: pending.mimeType,
                    text = String(bytes, Charsets.UTF_8),
                    size = bytes.size,
                )
            } else {
                val text = pending.text ?: ""
                val bytes = text.toByteArray(Charsets.UTF_8)
                contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: throw IOException("cannot write the selected document")
                if (!documentStillAuthorized(pending)) {
                    pending.session.deliverDocumentResult(
                        pending.requestId,
                        "save",
                        ok = false,
                        error = "STALE_REQUEST",
                    )
                    return
                }
                pending.session.deliverDocumentResult(
                    pending.requestId,
                    "save",
                    ok = true,
                    name = displayName(uri),
                    mimeType = pending.mimeType,
                    size = bytes.size,
                )
            }
        } catch (e: Exception) {
            appendLog("error", "document operation failed: ${e.message}")
            pending.session.deliverDocumentResult(
                pending.requestId,
                pending.action,
                ok = false,
                error = e.javaClass.simpleName,
            )
        }
    }

    private fun displayName(uri: Uri): String? = try {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    } catch (_: Exception) {
        null
    }

    private fun importPackage(uri: Uri) {
        pendingImport = uri
        appendLog("info", "importing $uri")
        Thread {
            try {
                val bytes = readLimited(uri, W2in.MAX_PACKAGE_BYTES)
                val loaded = PackageReader.read(bytes)
                try {
                    val prepared = store.prepare(loaded, source = uri.toString())
                    runOnUiThread {
                        pendingImportBytes = bytes
                        showConsentDialog(prepared.next, prepared.target, prepared)
                    }
                } catch (e: PackageStore.AmbiguousTarget) {
                    runOnUiThread {
                        pendingImportBytes = bytes
                        chooseUnsignedTarget(uri, e.candidates)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { showImportError(e) }
            }
        }.start()
    }

    /**
     * Unsigned installs are separate trust identities. When more than one could
     * be updated, the user chooses the target; saved data is inherited only by
     * that install.
     */
    private fun chooseUnsignedTarget(uri: Uri, candidates: List<PackageStore.Installed>) {
        val labels = ArrayList<String>()
        candidates.forEach { labels += "Update ${it.identity.name} (${it.installId.take(8)})" }
        labels += "Install as a new Input"
        labels += "Cancel"
        AlertDialog.Builder(this)
            .setTitle("Unsigned Input")
            .setMessage(
                "Several unsigned installs exist. Choose the update target. " +
                    "Presets and approvals are inherited only by the selected install.",
            )
            .setItems(labels.toTypedArray()) { _, index ->
                when {
                    index < candidates.size -> reprepare(
                        uri,
                        targetInstallId = candidates[index].installId,
                        newInstall = false,
                    )
                    index == candidates.size -> reprepare(uri, targetInstallId = null, newInstall = true)
                    else -> pendingImportBytes = null
                }
            }
            .setOnCancelListener { pendingImportBytes = null }
            .showTrusted()
    }

    private fun reprepare(uri: Uri, targetInstallId: String?, newInstall: Boolean) {
        val bytes = pendingImportBytes ?: return
        Thread {
            try {
                val loaded = PackageReader.read(bytes)
                val prepared = store.prepare(loaded, uri.toString(), targetInstallId, newInstall)
                runOnUiThread { showConsentDialog(prepared.next, prepared.target, prepared) }
            } catch (e: Exception) {
                runOnUiThread { showImportError(e) }
            }
        }.start()
    }

    private fun showImportError(e: Exception) {
        pendingImport = null
        pendingImportBytes = null
        appendLog("error", "import failed: ${e.message}")
        AlertDialog.Builder(this)
            .setTitle("Package rejected")
            .setMessage(e.message ?: "invalid package")
            .setPositiveButton("OK", null)
            .showTrusted()
    }

    private fun readLimited(uri: Uri, limit: Int): ByteArray {
        val input = if (uri.scheme == "file") {
            val path = uri.path ?: throw IOException("invalid file URI")
            File(path).inputStream()
        } else {
            contentResolver.openInputStream(uri) ?: throw IOException("cannot open package")
        }
        return readLimited(input, limit)
    }

    private fun readLimited(input: InputStream, limit: Int): ByteArray = input.use {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        var total = 0
        while (true) {
            val read = it.read(buffer)
            if (read < 0) break
            total += read
            if (total > limit) throw IOException("input exceeds ${limit / 1024} KiB")
            out.write(buffer, 0, read)
        }
        out.toByteArray()
    }

    // ---------- permissions ----------

    private fun showConsentDialog(
        pkg: PackageStore.Installed,
        previousOverride: PackageStore.Installed? = null,
        prepared: PackageStore.Prepared? = null,
    ) {
        consentDialog?.dismiss()
        consentDialog = null
        val requests = pkg.manifest.permissionRequests
        val fingerprint = keyFingerprint(pkg)
        val pinned = pinnedKey(pkg)
        val previous = previousOverride ?: run {
            val candidates = store.list().filter {
                it.identity.id == pkg.identity.id && it.directory != pkg.directory
            }
            candidates.firstOrNull {
                it.identity.signerKeySha256 == pkg.identity.signerKeySha256
            } ?: candidates.firstOrNull()
        }
        val assessment = prepared?.assessment
        var migrateData = false

        fun c(key: String): String {
            val map = if (uiLanguage == "ja") CONSENT_JA else CONSENT_EN
            return map[key] ?: CONSENT_EN[key] ?: key
        }
        fun fill(key: String, vararg values: Any?): String {
            var result = c(key)
            values.forEachIndexed { index, value ->
                result = result.replace("{$index}", value?.toString() ?: "")
            }
            return result
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(10), dp(18), dp(4))
        }
        fun addText(value: String, size: Float = 12f, bold: Boolean = false, color: Int = 0xFF1A2027.toInt()) {
            container.addView(TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, dp(2), 0, dp(2))
            })
        }
        fun addHeading(key: String) {
            container.addView(TextView(this).apply {
                text = c(key)
                textSize = 13f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(0xFF1F5C8B.toInt())
                setPadding(0, dp(12), 0, dp(2))
            })
        }

        val titleKey = when (assessment?.mode) {
            PackageUpdateMode.UPDATE -> "title_update"
            PackageUpdateMode.DOWNGRADE -> "title_downgrade"
            PackageUpdateMode.TRUST_CHANGE -> "title_trust_change"
            PackageUpdateMode.REINSTALL ->
                if (previous != null) "title_reinstall" else "title_import"
            else -> if (previous != null) "title_update" else "title_import"
        }
        addText(c(titleKey), 18f, true)
        addText("${pkg.identity.name} ${pkg.identity.version}", 14f, true)
        packageIconView(pkg, 56)?.let { container.addView(it) }

        addHeading("risk")
        addText(
            c(PackagePresentation.riskWarningKey(requests.map { it.permission.wire })),
            12f,
            true,
            0xFFB23A3A.toInt(),
        )
        addText(c("risk_signature"), 11f)

        addHeading("claims")
        PackagePresentation.claimsRows(
            DeveloperClaims(
                description = pkg.manifest.description,
                publisherId = pkg.manifest.publisher?.id,
                publisherName = pkg.manifest.publisher?.name,
                developerName = pkg.manifest.developer?.name,
                developerContact = pkg.manifest.developer?.contact,
                developerUrl = pkg.manifest.developer?.url,
            ),
        ).forEach { info ->
            addText(
                t(info.labelKey) + ": " +
                    (info.value ?: info.valueKey?.let { t(it) } ?: "-"),
            )
        }

        addHeading("verified")
        addText(c("source") + ": " + (pkg.source ?: c("source_missing")))
        val signatureState = PackagePresentation.signatureState(
            VerifiedFacts(
                packageSha256 = pkg.identity.packageSha256,
                manifestSha256 = pkg.identity.manifestSha256,
                source = pkg.source,
                integrityDeclared = pkg.manifest.integrity != null,
                integrityFileCount = pkg.manifest.integrity?.files?.size ?: 0,
                signaturePresent = pkg.signature.present,
                signatureVerified = pkg.signature.verified,
                signerFingerprint = fingerprint,
                pinnedFingerprint = pinned,
                signatureWasPresentBefore = previous?.signature?.present == true || pinned != null,
            ),
        )
        addText(c(PackagePresentation.signatureKey(signatureState)), 12f, true)
        if (signatureState == SignatureState.MATCHING_KEY ||
            signatureState == SignatureState.FIRST_KEY
        ) {
            addText(c("key_note"), 10f)
        }
        addText(
            c("integrity") + ": " +
                if (pkg.manifest.integrity != null) {
                    t("integrity_declared") + " (" + pkg.manifest.integrity!!.files.size + ")"
                } else {
                    c("integrity_missing")
                },
        )

        addHeading("permissions")
        if (requests.isEmpty()) {
            addText(c("no_permissions"))
        }
        val permissionChecks = LinkedHashMap<PermissionRequest, CheckBox>()
        requests.forEach { request ->
            val supported = Capabilities.supports(request.permission)
            val check = CheckBox(this).apply {
                text = permissionLabel(request.permission) +
                    " [" + (if (request.required) c("required") else c("optional")) + "]"
                textSize = 12f
                isChecked = request.required ||
                    isPermissionGranted(pkg, request.permission, previous)
                isEnabled = !request.required
            }
            container.addView(check)
            permissionChecks[request] = check
            val stateLine = buildString {
                append(if (supported) c("supported") else c("unsupported"))
                if (!request.required) {
                    append(" · ")
                    append(
                        if (check.isChecked) c("approved") else c("not_approved"),
                    )
                }
            }
            addText(
                permissionRuntimeDescription(request.permission) + "\n" +
                    c("developer_reason") + ": " +
                    request.reason.ifBlank { c("reason_missing") } + "\n" +
                    stateLine,
                10f,
                false,
                0xFF5A6B7A.toInt(),
            )
        }

        if (previous != null && assessment != null) {
            addHeading("update")
            addText(fill("update_version", previous.manifest.version, pkg.identity.version))
            val modeKey = when (assessment.mode) {
                PackageUpdateMode.INSTALL -> "mode_install"
                PackageUpdateMode.UPDATE -> "mode_update"
                PackageUpdateMode.REINSTALL -> "mode_reinstall"
                PackageUpdateMode.DOWNGRADE -> "mode_downgrade"
                PackageUpdateMode.TRUST_CHANGE -> "mode_trust_change"
            }
            addText(
                c(modeKey),
                12f,
                true,
                if (assessment.mode == PackageUpdateMode.UPDATE) 0xFF1F5C8B.toInt()
                else 0xFFB23A3A.toInt(),
            )
            addText("${c("package_id")}: ${pkg.identity.id}", 10f)
            val added = assessment.permissionChanges
                .filter { it.kind == dev.w2in.core.PermissionChangeKind.ADDED ||
                    it.kind == dev.w2in.core.PermissionChangeKind.NOW_REQUIRED }
                .map { it.wire }
            val removed = assessment.permissionChanges
                .filter { it.kind == dev.w2in.core.PermissionChangeKind.REMOVED ||
                    it.kind == dev.w2in.core.PermissionChangeKind.NOW_OPTIONAL }
                .map { it.wire }
            if (added.isNotEmpty()) {
                addText(fill("update_added", added.sorted().joinToString(", ")), 11f, true, 0xFFB23A3A.toInt())
            }
            if (removed.isNotEmpty()) {
                addText(fill("update_removed", removed.sorted().joinToString(", ")), 11f)
            }
            when (assessment.trust) {
                dev.w2in.core.PackageTrustRelation.SIGNER_CHANGED ->
                    addText(
                        fill(
                            "trust_signer_changed",
                            (previous.identity.signerKeySha256 ?: "-").take(16),
                            (fingerprint ?: "-").take(16),
                        ),
                        11f, true, 0xFFB23A3A.toInt(),
                    )
                dev.w2in.core.PackageTrustRelation.SIGNATURE_ADDED ->
                    addText(c("trust_signature_added"), 11f, true, 0xFFB23A3A.toInt())
                dev.w2in.core.PackageTrustRelation.SIGNATURE_REMOVED ->
                    addText(c("trust_signature_removed"), 11f, true, 0xFFB23A3A.toInt())
                dev.w2in.core.PackageTrustRelation.UNSIGNED_INSTALL_CHANGED ->
                    addText(c("trust_unsigned_changed"), 11f, true, 0xFFB23A3A.toInt())
                else -> Unit
            }
            if (previous.identity.packageSha256 != pkg.identity.packageSha256) {
                addText(c("update_fingerprint"), 10f)
            }
            if (assessment.keepsStorageNamespace) {
                addText(c("data_kept"), 10f)
            } else {
                addText(c("data_not_inherited"), 11f, true, 0xFFB23A3A.toInt())
                val targetHasData = PrefsPackageStorage.targetHasData(
                    this,
                    pkg.identity.id,
                    keyFingerprint(pkg),
                    pkg.installId,
                )
                val migrationState = TextView(this).apply {
                    text = if (targetHasData) {
                        c("data_migration_target_busy")
                    } else {
                        c("data_migration_denied")
                    }
                    textSize = 10f
                    setTextColor(0xFF5A6B7A.toInt())
                }
                val migrationCheck = CheckBox(this).apply {
                    text = c("data_migration")
                    textSize = 11f
                    isEnabled = !targetHasData
                    setOnCheckedChangeListener { _, checked ->
                        if (!checked) {
                            migrateData = false
                            migrationState.text = c("data_migration_denied")
                            return@setOnCheckedChangeListener
                        }
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle(c("data_migration_title"))
                            .setMessage(c("data_migration_message"))
                            .setPositiveButton(c("data_migration_confirm")) { _, _ ->
                                migrateData = true
                                migrationState.text = c("data_migration_approved")
                            }
                            .setNegativeButton(c("data_migration_skip")) { _, _ ->
                                isChecked = false
                                migrateData = false
                                migrationState.text = c("data_migration_denied")
                            }
                            .setOnCancelListener {
                                isChecked = false
                                migrateData = false
                            }
                            .showTrusted()
                    }
                }
                container.addView(migrationCheck)
                container.addView(migrationState)
                addText(c("old_input_kept"), 10f)
            }
        } else if (previous != null) {
            addHeading("update")
            addText(fill("update_version", previous.manifest.version, pkg.identity.version))
            if (previous.identity.signerKeySha256 != pkg.identity.signerKeySha256) {
                addText(c("update_key_changed"), 11f, true, 0xFFB23A3A.toInt())
            }
            if (previous.signature.present && !pkg.signature.present) {
                addText(c("update_sig_removed"), 11f, true, 0xFFB23A3A.toInt())
            }
        } else if (assessment?.mode == PackageUpdateMode.INSTALL) {
            addHeading("update")
            addText(c("mode_install"), 12f, true, 0xFF1F5C8B.toInt())
        }

        val details = TextView(this).apply {
            text = buildString {
                appendLine("${c("package_id")}: ${pkg.identity.id}")
                appendLine("${c("package_sha")}: ${pkg.identity.packageSha256}")
                appendLine("${c("manifest_sha")}: ${pkg.identity.manifestSha256}")
                appendLine("${c("signer_fp")}: ${fingerprint ?: "-"}")
                appendLine("${c("spec")}: ${pkg.manifest.specVersion}")
                appendLine("${c("protocol")}: ${pkg.manifest.protocol.min}..${pkg.manifest.protocol.max}")
            }
            textSize = 9f
            setTextColor(0xFF5A6B7A.toInt())
            visibility = View.GONE
        }
        val detailsToggle = CheckBox(this).apply {
            text = c("details")
            textSize = 11f
            setOnCheckedChangeListener { _, checked ->
                details.visibility = if (checked) View.VISIBLE else View.GONE
            }
        }
        container.addView(detailsToggle)
        container.addView(details)

        val unsupportedRequired = requests.any {
            it.required && !Capabilities.supports(it.permission)
        }
        if (unsupportedRequired) addText(c("cannot_run"), 11f, true, 0xFFB23A3A.toInt())

        val actionKey = when (assessment?.mode) {
            PackageUpdateMode.UPDATE -> "update_action"
            PackageUpdateMode.DOWNGRADE -> "downgrade_action"
            PackageUpdateMode.TRUST_CHANGE -> "trust_action"
            PackageUpdateMode.REINSTALL -> "reinstall_action"
            else -> "allow"
        }
        val scroll = ScrollView(this).apply { addView(container) }
        val dialog = AlertDialog.Builder(this)
            .setView(scroll)
            .setCancelable(false)
            .setPositiveButton(c(actionKey), null)
            .setNegativeButton(c("cancel"), null)
            .showTrusted()
        consentDialog = dialog

        val runButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        runButton.isEnabled = !unsupportedRequired
        runButton.setOnClickListener {
            val selected = LinkedHashSet<W2inPermission>()
            requests.forEach { request ->
                if (request.required || permissionChecks[request]?.isChecked == true) {
                    selected += request.permission
                }
            }
            dialog.dismiss()
            if (prepared != null) {
                applyPreparedUpdate(prepared, selected, migrateData)
            } else {
                persistConsent(pkg, selected, pinKey = true)
                loadWithPermissions(pkg, selected)
            }
        }
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
            dialog.dismiss()
            pendingImport = null
            pendingImportBytes = null
            if (prepared != null) Thread { store.discard(prepared) }.start()
        }
    }

    /** Closes the old generation and releases held input before a package switch. */
    private fun stopActiveSession(reason: String) {
        consentDialog?.dismiss()
        consentDialog = null
        binding?.closed = true
        binding = null
        pendingDocument = null
        session?.stop(reason)
        session = null
        clearGestureExclusion()
        resetBackSequence()
        updateMenuHandle()
    }

    private fun applyPreparedUpdate(
        prepared: PackageStore.Prepared,
        granted: Set<W2inPermission>,
        migrateData: Boolean,
    ) {
        val oldTarget = prepared.target
        stopActiveSession("package update")
        Thread {
            try {
                val installed = store.commit(prepared)
                runOnUiThread {
                    persistConsent(installed, granted, pinKey = true)
                    if (migrateData && oldTarget != null) {
                        try {
                            val count = PrefsPackageStorage.copyInto(
                                this,
                                oldTarget.identity.id,
                                keyFingerprint(oldTarget),
                                oldTarget.installId,
                                installed.identity.id,
                                keyFingerprint(installed),
                                installed.installId,
                            )
                            appendLog("info", "migrated $count saved values to the new trust identity")
                        } catch (e: Exception) {
                            appendLog("error", "saved data migration failed: ${e.message}")
                            Toast.makeText(
                                this,
                                "Saved data migration failed",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                    pendingImport = null
                    pendingImportBytes = null
                    appendLog("info", "installed ${installed.identity.id} ${installed.identity.version}")
                    Toast.makeText(
                        this,
                        "Installed ${installed.identity.name}",
                        Toast.LENGTH_SHORT,
                    ).show()
                    loadWithPermissions(installed, granted)
                }
            } catch (e: PackageStore.AlreadyInstalled) {
                runOnUiThread {
                    appendLog("warn", "no changes: ${e.message}")
                    Toast.makeText(this, e.message, Toast.LENGTH_LONG).show()
                    val fallback = oldTarget
                    if (fallback != null) openPackage(fallback) else openActivePackage()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    appendLog("error", "update failed: ${e.message}")
                    showImportError(e)
                    val fallback = oldTarget
                    if (fallback != null && store.listAll().any {
                            it.directory.absolutePath == fallback.directory.absolutePath
                        }
                    ) {
                        openPackage(fallback)
                    } else {
                        openActivePackage()
                    }
                }
            }
        }.start()
    }

    private fun persistConsent(
        pkg: PackageStore.Installed,
        granted: Set<W2inPermission>,
        pinKey: Boolean,
    ) {
        val editor = prefs.edit().putBoolean(consentKey(pkg), true)
        for (request in pkg.manifest.permissionRequests) {
            editor.putBoolean(permissionKey(pkg, request.permission), request.permission in granted)
        }
        if (pinKey) keyFingerprint(pkg)?.let { editor.putString(keyPinKey(pkg), it) }
        editor.apply()
    }

    private fun showPermissions() {
        installed?.let { showPermissions(it) }
    }

    private fun showPermissions(pkg: PackageStore.Installed) {
        val requests = pkg.manifest.permissionRequests
        if (requests.isEmpty()) {
            Toast.makeText(this, t("no_permissions"), Toast.LENGTH_SHORT).show()
            return
        }
        val permissions = requests.map { it.permission }
        val checked = permissions.map { isPermissionGranted(pkg, it) }.toBooleanArray()
        val labels = requests.map {
            permissionLabel(it.permission) +
                " [" + (if (it.required) t("permission_required") else t("permission_optional")) + "]"
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(t("permissions") + ": " + pkg.identity.name)
            .setMultiChoiceItems(labels, checked) { _, index, value -> checked[index] = value }
            .setPositiveButton(t("apply")) { _, _ ->
                val selected = permissions.filterIndexed { index, _ -> checked[index] }.toSet()
                val editor = prefs.edit()
                for ((index, permission) in permissions.withIndex()) {
                    editor.putBoolean(permissionKey(pkg, permission), checked[index])
                }
                editor.apply()
                // Revocation takes effect in the running session; no page reload is needed.
                val isActive = installed?.directory == pkg.directory
                val current = if (isActive) session else null
                if (current != null) current.updateGrants(selected)
                else if (isActive) loadWithPermissions(pkg, selected)
                updateStatus()
            }
            .setNegativeButton(t("cancel"), null)
            .showTrusted()
    }

    private fun permissionLabel(permission: W2inPermission): String =
        PermissionText.label(permission, uiLanguage)

    private fun permissionRuntimeDescription(permission: W2inPermission): String =
        PermissionText.description(permission, uiLanguage)

    private fun trustBinding(pkg: PackageStore.Installed): String =
        keyFingerprint(pkg) ?: "unsigned:${pkg.installId}"

    /**
     * Approvals are bound to the exact package bytes, trust identity, and permission set.
     * A new package, a new key, a removed signature, or an added permission therefore
     * requires a new decision.
     */
    private fun approvalBinding(pkg: PackageStore.Installed): String {
        val fingerprint = pkg.identity.packageSha256.ifBlank { pkg.identity.manifestSha256 }
        val permissions = pkg.manifest.permissionRequests.joinToString("+") {
            "${it.permission.wire}:${if (it.required) "r" else "o"}"
        }
        return "$fingerprint:${trustBinding(pkg)}:$permissions"
    }

    /** Binding written by earlier beta builds; read only so existing approvals survive. */
    private fun legacyApprovalBinding(pkg: PackageStore.Installed): String {
        val fingerprint = pkg.identity.packageSha256.ifBlank { pkg.identity.manifestSha256 }
        val signer = keyFingerprint(pkg) ?: "unsigned"
        val permissions = pkg.manifest.permissionRequests.joinToString("+") {
            "${it.permission.wire}:${if (it.required) "r" else "o"}"
        }
        return "$fingerprint:$signer:$permissions"
    }

    internal fun keyFingerprint(pkg: PackageStore.Installed): String? {
        pkg.identity.signerKeySha256?.let { return it }
        val encoded = pkg.signature.publicKeyBase64 ?: return null
        return try {
            dev.w2in.core.sha256Hex(Base64.getDecoder().decode(encoded))
        } catch (_: Exception) {
            null
        }
    }

    internal fun keyPinKey(pkg: PackageStore.Installed): String =
        "keypin:${pkg.identity.id}:${trustBinding(pkg)}"

    private fun pinnedKey(pkg: PackageStore.Installed): String? =
        prefs.getString(keyPinKey(pkg), null)
            ?: if (keyFingerprint(pkg) != null) {
                prefs.getString("keypin:${pkg.identity.id}", null)
            } else {
                null
            }

    internal fun consentKey(pkg: PackageStore.Installed): String =
        "consent:${pkg.identity.id}:${approvalBinding(pkg)}"

    private fun legacyConsentKey(pkg: PackageStore.Installed): String =
        "consent:${pkg.identity.id}:${legacyApprovalBinding(pkg)}"

    internal fun isConsented(pkg: PackageStore.Installed): Boolean =
        prefs.getBoolean(consentKey(pkg), false) ||
            prefs.getBoolean(legacyConsentKey(pkg), false)

    internal fun permissionKey(pkg: PackageStore.Installed, permission: W2inPermission): String =
        "grant:${pkg.identity.id}:${trustBinding(pkg)}:${permission.wire}"

    private fun legacyPermissionKey(
        pkg: PackageStore.Installed,
        permission: W2inPermission,
    ): String = "grant:${pkg.identity.id}:${legacyApprovalBinding(pkg)}:${permission.wire}"

    private fun isPermissionGranted(
        pkg: PackageStore.Installed,
        permission: W2inPermission,
        previous: PackageStore.Installed? = null,
    ): Boolean {
        if (prefs.getBoolean(permissionKey(pkg, permission), false)) return true
        if (prefs.getBoolean(legacyPermissionKey(pkg, permission), false)) return true
        // A legacy grant belongs to the exact old package hash. Carry it across
        // a same-identity update after showing the permission diff.
        if (previous != null &&
            dev.w2in.core.PackageVersion.sameTrustIdentity(
                previous.identity.signerKeySha256,
                previous.installId,
                pkg.identity.signerKeySha256,
                pkg.installId,
            )
        ) {
            return prefs.getBoolean(permissionKey(previous, permission), false) ||
                prefs.getBoolean(legacyPermissionKey(previous, permission), false)
        }
        return false
    }

    // ---------- dialogs ----------

    private fun showPackages() {
        val packages = store.list()
        if (packages.isEmpty()) {
            Toast.makeText(this, "No packages installed", Toast.LENGTH_SHORT).show()
            return
        }
        val labels = packages.map {
            "${it.identity.name} ${it.identity.version}" +
                (if (it.identity.signatureVerified) " ✓" else " [unsigned ${it.installId.take(6)}]")
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Installed packages")
            .setItems(labels) { _, index -> showPackageActions(packages[index]) }
            .setNegativeButton("Close", null)
            .showTrusted()
    }

    private fun showPackageActions(pkg: PackageStore.Installed) {
        val actions = arrayOf(
            "Open",
            "Versions",
            "Delete (keep settings)",
            "Delete (remove settings)",
        )
        AlertDialog.Builder(this)
            .setTitle("${pkg.identity.name} ${pkg.identity.version}")
            .setItems(actions) { _, index ->
                when (index) {
                    0 -> openPackage(pkg)
                    1 -> showVersions(pkg)
                    2 -> confirmDeletePackage(pkg, deleteSettings = false)
                    3 -> confirmDeletePackage(pkg, deleteSettings = true)
                }
            }
            .setNegativeButton("Cancel", null)
            .showTrusted()
    }

    private fun showVersions(pkg: PackageStore.Installed) {
        val versions = store.versionsOf(pkg)
        val labels = versions.map {
            "${it.identity.version} [${it.identity.packageSha256.take(8)}] " +
                if (store.isCurrent(it)) "[${t("current_version")}]" else "[${t("retained_version")}]"
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("${pkg.identity.name}: ${t("versions")}")
            .setItems(labels) { _, index -> showVersionActions(versions[index]) }
            .setNegativeButton(t("close"), null)
            .showTrusted()
    }

    private fun showVersionActions(pkg: PackageStore.Installed) {
        val current = store.isCurrent(pkg)
        val actions = if (current) {
            arrayOf(t("uninstall_package"), t("migrate_data"), t("details"))
        } else {
            arrayOf(t("rollback"), t("delete_version"), t("details"))
        }
        AlertDialog.Builder(this)
            .setTitle("${pkg.identity.name} ${pkg.identity.version}")
            .setItems(actions) { _, index ->
                if (current) {
                    when (index) {
                        0 -> confirmDeletePackage(pkg, deleteSettings = false)
                        1 -> migrateSavedData(pkg)
                        2 -> showInfo(pkg)
                    }
                } else {
                    when (index) {
                        0 -> confirmRollback(pkg)
                        1 -> confirmDeleteVersion(pkg)
                        2 -> showInfo(pkg)
                    }
                }
            }
            .setNegativeButton(t("cancel"), null)
            .showTrusted()
    }

    private fun confirmRollback(pkg: PackageStore.Installed) {
        AlertDialog.Builder(this)
            .setTitle(t("rollback"))
            .setMessage(t("rollback_warning"))
            .setPositiveButton(t("rollback")) { _, _ ->
                store.rollback(pkg)
                appendLog("warn", "rolled back ${pkg.identity.id} to ${pkg.identity.version}")
                openPackage(pkg)
            }
            .setNegativeButton(t("cancel"), null)
            .showTrusted()
    }

    private fun confirmDeleteVersion(pkg: PackageStore.Installed) {
        if (store.isCurrent(pkg)) {
            Toast.makeText(this, t("delete_current_blocked"), Toast.LENGTH_LONG).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(t("delete_version"))
            .setMessage(t("delete_version_confirm"))
            .setPositiveButton(t("delete")) { _, _ ->
                store.deleteVersion(pkg)
                appendLog("info", "deleted retained ${pkg.identity.id} ${pkg.identity.version}")
                renderManagement()
            }
            .setNegativeButton(t("cancel"), null)
            .showTrusted()
    }

    private fun migrateSavedData(pkg: PackageStore.Installed) {
        val targetKey = trustStorageKey(pkg)
        val sources = store.listAll()
            .filter {
                it.identity.id == pkg.identity.id && trustStorageKey(it) != targetKey
            }
            .distinctBy { trustStorageKey(it) }
        if (sources.isEmpty()) {
            Toast.makeText(this, t("migrate_data_none"), Toast.LENGTH_LONG).show()
            return
        }
        val labels = sources.map {
            "${it.identity.name} ${it.identity.version} · " +
                (keyFingerprint(it)?.take(10) ?: "unsigned:" + it.installId.take(8))
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(t("migrate_data"))
            .setItems(labels) { _, index -> confirmMigration(sources[index], pkg) }
            .setNegativeButton(t("cancel"), null)
            .showTrusted()
    }

    private fun trustStorageKey(pkg: PackageStore.Installed): String =
        pkg.identity.id + ":" + (keyFingerprint(pkg) ?: "unsigned:" + pkg.installId)

    private fun confirmMigration(
        source: PackageStore.Installed,
        target: PackageStore.Installed,
    ) {
        AlertDialog.Builder(this)
            .setTitle(t("data_migration_title"))
            .setMessage(
                t("migrate_data_message")
                    .replace("{0}", "${source.identity.name} ${source.identity.version}")
                    .replace("{1}", "${target.identity.name} ${target.identity.version}"),
            )
            .setPositiveButton(t("data_migration_confirm")) { _, _ ->
                try {
                    val count = PrefsPackageStorage.copyInto(
                        this,
                        source.identity.id,
                        keyFingerprint(source),
                        source.installId,
                        target.identity.id,
                        keyFingerprint(target),
                        target.installId,
                    )
                    appendLog("info", "migrated $count saved values to ${target.identity.id}")
                    Toast.makeText(
                        this,
                        t("migrate_data_done").replace("{0}", count.toString()),
                        Toast.LENGTH_SHORT,
                    ).show()
                } catch (e: Exception) {
                    appendLog("error", "saved data migration failed: ${e.message}")
                    Toast.makeText(
                        this,
                        t("migrate_data_failed").replace("{0}", e.message ?: ""),
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
            .setNegativeButton(t("cancel"), null)
            .showTrusted()
    }

    private fun confirmDeletePackage(pkg: PackageStore.Installed, deleteSettings: Boolean) {
        val current = store.isCurrent(pkg)
        val versions = store.versionsOf(pkg)
        val message = when {
            current && versions.size > 1 ->
                "Uninstall ${pkg.identity.name} and all ${versions.size} installed versions? " +
                    if (deleteSettings) {
                        "Its saved settings are removed too. This cannot be undone."
                    } else {
                        "Saved settings are kept for a future reinstall."
                    }
            current ->
                if (deleteSettings) {
                    "Delete ${pkg.identity.name} and its saved settings? This cannot be undone."
                } else {
                    "Delete ${pkg.identity.name} but keep its saved settings for a future reinstall?"
                }
            else ->
                "Delete retained ${pkg.identity.name} ${pkg.identity.version}? " +
                    if (deleteSettings && versions.size == 1) {
                        "Its saved settings are removed too."
                    } else {
                        "Other versions and saved settings are kept."
                    }
        }
        AlertDialog.Builder(this)
            .setTitle(if (current) t("uninstall_package") else t("delete_version"))
            .setMessage(message)
            .setPositiveButton(t("delete")) { _, _ ->
                val wasActive = installed?.let { active ->
                    versions.any {
                        it.directory.absolutePath == active.directory.absolutePath
                    }
                } == true
                val remaining = if (current) {
                    val count = store.uninstall(pkg)
                    appendLog("warn", "uninstalled ${pkg.identity.id} ($count versions)")
                    0
                } else {
                    store.deleteVersion(pkg)
                    appendLog("info", "deleted retained ${pkg.identity.id} ${pkg.identity.version}")
                    versions.size - 1
                }
                if (deleteSettings && remaining == 0) {
                    PrefsPackageStorage.delete(
                        this,
                        pkg.identity.id,
                        keyFingerprint(pkg),
                        pkg.installId,
                    )
                    try {
                        val origin = WebOriginPolicy.origin(
                            pkg.identity.id,
                            keyFingerprint(pkg),
                            pkg.installId,
                        )
                        WebStorage.getInstance().deleteOrigin(origin)
                        appendLog("info", "requested WebView origin storage deletion: $origin")
                    } catch (e: Exception) {
                        appendLog("warn", "WebView origin deletion failed: ${e.message}")
                    }
                }
                if (wasActive) {
                    installed = null
                    stopActiveSession("package deleted")
                    webRuntime?.stopPage()
                    webRuntime = null
                    openActivePackage()
                } else {
                    renderManagement()
                }
            }
            .setNegativeButton(t("cancel"), null)
            .showTrusted()
    }

    private fun showInfo() {
        val pkg = installed
        if (pkg == null) {
            Toast.makeText(this, "No package loaded", Toast.LENGTH_SHORT).show()
            return
        }
        showInfo(pkg)
    }

    private fun showInfo(pkg: PackageStore.Installed) {
        val isActive = installed?.directory == pkg.directory
        val fingerprint = keyFingerprint(pkg)
        val pinned = pinnedKey(pkg)
        val facts = VerifiedFacts(
            packageSha256 = pkg.identity.packageSha256,
            manifestSha256 = pkg.identity.manifestSha256,
            source = pkg.source,
            integrityDeclared = pkg.manifest.integrity != null,
            integrityFileCount = pkg.manifest.integrity?.files?.size ?: 0,
            signaturePresent = pkg.signature.present,
            signatureVerified = pkg.signature.verified,
            signerFingerprint = fingerprint,
            pinnedFingerprint = pinned,
            signatureWasPresentBefore = false,
        )
        val claims = DeveloperClaims(
            description = pkg.manifest.description,
            publisherId = pkg.manifest.publisher?.id,
            publisherName = pkg.manifest.publisher?.name,
            developerName = pkg.manifest.developer?.name,
            developerContact = pkg.manifest.developer?.contact,
            developerUrl = pkg.manifest.developer?.url,
        )

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(10), dp(18), dp(4))
        }

        fun section(titleKey: String) {
            container.addView(TextView(this).apply {
                text = t(titleKey)
                textSize = 13f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(0xFF1F5C8B.toInt())
                setPadding(0, dp(12), 0, dp(2))
            })
        }

        fun row(info: InfoRow) {
            val value = info.value ?: info.valueKey?.let { t(it) } ?: "-"
            val detail = info.detail?.let { " ($it)" } ?: ""
            container.addView(TextView(this).apply {
                text = t(info.labelKey) + ": " + value + detail
                textSize = 11f
                setTextColor(
                    when (info.trust) {
                        InfoTrust.SELF_ASSERTED -> 0xFF8A5A00.toInt()
                        InfoTrust.RUNTIME_VERIFIED -> 0xFF1F5C8B.toInt()
                        InfoTrust.STATUS -> 0xFF1A2027.toInt()
                    },
                )
                setPadding(0, dp(1), 0, dp(1))
            })
        }

        fun rows(list: List<InfoRow>) = list.forEach(::row)

        section("info_identity")
        rows(
            listOf(
                InfoRow("info_name", value = pkg.identity.name),
                InfoRow("info_id", value = pkg.identity.id),
                InfoRow("info_version", value = pkg.identity.version),
                InfoRow(
                    "info_status",
                    valueKey = PackagePresentation.versionKey(store.isCurrent(pkg), isActive),
                ),
            ),
        )

        section("info_claims")
        rows(PackagePresentation.claimsRows(claims))

        section("info_verified")
        rows(PackagePresentation.verifiedRows(facts))

        section("info_permissions")
        val requests = pkg.manifest.permissionRequests
        val activeSession = if (isActive) session else null
        val granted = activeSession?.grantedPermissions()
            ?: requests.mapNotNull { request ->
                request.permission.takeIf { isPermissionGranted(pkg, it) }
            }.toSet()
        val revoked = activeSession?.revokedPermissions() ?: emptySet()
        if (requests.isEmpty()) {
            container.addView(TextView(this).apply {
                text = t("no_permissions")
                textSize = 11f
            })
        }
        requests.forEach { request ->
            val permission = request.permission
            val supported = Capabilities.supports(permission)
            val state = listOf(
                if (supported) t("permission_supported") else t("permission_unsupported"),
                when {
                    permission in revoked -> t("permission_revoked")
                    permission in granted -> t("permission_granted")
                    else -> t("permission_not_granted")
                },
            ).joinToString(" · ")
            container.addView(TextView(this).apply {
                text = permissionLabel(permission) +
                    " [" +
                    (if (request.required) t("permission_required") else t("permission_optional")) +
                    "]"
                textSize = 12f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, dp(6), 0, dp(1))
            })
            container.addView(TextView(this).apply {
                text = permissionRuntimeDescription(permission) + "\n" +
                    t("permission_reason") + ": " +
                    request.reason.ifBlank { t("reason_missing") } + "\n" +
                    t("permission_state") + ": " + state
                textSize = 10f
                setTextColor(0xFF5A6B7A.toInt())
            })
        }

        section("info_session")
        if (!isActive) {
            container.addView(TextView(this).apply {
                text = t("info_not_loaded")
                textSize = 11f
            })
        } else {
            val transportLabel = when (transport?.kind) {
                "legacy-tcp-v1" -> t("transport_legacy_tcp")
                else -> t("transport_unknown")
            } + " · " + t(transport?.state?.name?.lowercase() ?: "disconnected")
            container.addView(TextView(this).apply {
                text = t("info_transport") + ": " + transportLabel
                textSize = 11f
            })
            val v = currentViewport()
            val orientation = t(
                if (v.orientation == "landscape") "orientation_landscape" else "orientation_portrait",
            )
            container.addView(TextView(this).apply {
                text = t("info_viewport") + ": " +
                    "${v.widthCss}×${v.heightCss} CSS px · " +
                    String.format(Locale.US, "%.2f", v.devicePixelRatio) + " dpr · " +
                    "${v.densityDpi} dpi · $orientation · display ${v.displayId}\n" +
                    t("insets_format")
                        .replace("{0}", v.insetTopCss.roundToInt().toString())
                        .replace("{1}", v.insetRightCss.roundToInt().toString())
                        .replace("{2}", v.insetBottomCss.roundToInt().toString())
                        .replace("{3}", v.insetLeftCss.roundToInt().toString())
                textSize = 11f
            })
            val config = transport?.lastConfig()
            container.addView(TextView(this).apply {
                text = t("info_display_config") + ":\n" +
                    (config?.let { displayConfigText(it) } ?: t("display_config_missing"))
                textSize = 11f
            })
        }

        val scroll = ScrollView(this).apply { addView(container) }
        AlertDialog.Builder(this)
            .setTitle("${pkg.identity.name} ${pkg.identity.version}")
            .setView(scroll)
            .setPositiveButton(t("close"), null)
            .showTrusted()
    }

    private fun displayConfigText(config: DisplayConfig): String = listOf(
        t("display_language") + ": " + config.uiLanguage.ifBlank { "-" },
        t("display_layout") + ": " + config.keyboardLayout.ifBlank { "-" },
        t("display_theme") + ": " + config.theme.ifBlank { "-" },
        t("display_cursor") + ": " + config.cursorSpeed,
        t("display_scroll") + ": " + config.scrollSpeed,
        t("display_natural") + ": " + if (config.naturalScroll) t("on") else t("off"),
        t("display_inertia") + ": " + if (config.scrollInertia) t("on") else t("off"),
    ).joinToString("\n")

    // ---------- status and log ----------

    private fun sessionListenerFor(binding: RuntimeBinding): W2inSession.Listener =
        object : W2inSession.Listener {
            override fun toWeb(message: org.json.JSONObject) {
                if (binding.closed) return
                binding.runtime?.sendToWeb(message.toString())
            }

            override fun onTransportState(state: TransportState, detail: String?) {
                if (binding.closed) return
                runOnUiThread {
                    if (binding.closed) return@runOnUiThread
                    appendLog("state", "transport=$state detail=${detail ?: "-"}")
                    updateStatus()
                }
            }

            override fun onLog(level: String, message: String) {
                if (binding.closed) return
                runOnUiThread { if (!binding.closed) appendLog(level, message) }
            }

            override fun onSecurityNotice(notice: SecurityNotice) {
                if (binding.closed) return
                runOnUiThread {
                    if (binding.closed) return@runOnUiThread
                    // Aggregate by category and permission; never open a grant dialog here.
                    val key = "${notice.kind}:${notice.permission ?: "-"}"
                    securityCounts[key] = (securityCounts[key] ?: 0) + 1
                    appendLog(
                        "security",
                        "${notice.kind} ${notice.permission ?: ""} x${securityCounts[key]}: ${notice.message}",
                    )
                    renderSecurityBanner()
                }
            }
        }

    private inner class AndroidHostServices(
        private val binding: RuntimeBinding,
    ) : HostServices {

        private var lastHapticAt = 0L
        private var hapticWindowStart = 0L
        private var hapticCount = 0
        private var lastClipboardAt = 0L
        private var lastDocumentAt = 0L
        private var lastShareAt = 0L
        private var shareDialogOpen = false

        private fun sessionAuthorized(): Boolean =
            !binding.closed &&
                binding.generation == sessionGeneration &&
                binding.session?.isActive() == true

        private fun hostAuthorized(): Boolean =
            !binding.hostDialogOpen && sessionAuthorized()

        private fun userAuthorizedOnce(): Boolean =
            hostAuthorized() && consumeUserInteraction()

        override fun openDocument(requestId: Any, mimeTypes: List<String>): Boolean {
            if (!userAuthorizedOnce()) return false
            val now = SystemClock.uptimeMillis()
            if (now - lastDocumentAt < 750) return false
            if (pendingDocument != null) return false
            lastDocumentAt = now
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = if (mimeTypes.size == 1) mimeTypes[0] else "*/*"
                if (mimeTypes.isNotEmpty()) {
                    putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes.toTypedArray())
                }
            }
            val owner = binding.session ?: return false
            return try {
                pendingDocument = PendingDocument(
                    requestId,
                    "open",
                    mimeTypes.firstOrNull() ?: "application/octet-stream",
                    null,
                    binding.generation,
                    owner,
                )
                @Suppress("DEPRECATION")
                startActivityForResult(intent, REQ_DOCUMENT_OPEN)
                true
            } catch (_: Exception) {
                pendingDocument = null
                false
            }
        }

        override fun saveDocument(
            requestId: Any,
            suggestedName: String,
            mimeType: String,
            text: String,
        ): Boolean {
            if (!userAuthorizedOnce()) return false
            val now = SystemClock.uptimeMillis()
            if (now - lastDocumentAt < 750) return false
            if (pendingDocument != null) return false
            lastDocumentAt = now
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = mimeType
                putExtra(Intent.EXTRA_TITLE, suggestedName)
            }
            val owner = binding.session ?: return false
            return try {
                pendingDocument = PendingDocument(
                    requestId,
                    "save",
                    mimeType,
                    text,
                    binding.generation,
                    owner,
                )
                @Suppress("DEPRECATION")
                startActivityForResult(intent, REQ_DOCUMENT_SAVE)
                true
            } catch (_: Exception) {
                pendingDocument = null
                false
            }
        }

        override fun haptic(effect: HapticEffect): Boolean {
            // Delayed feedback (for example after a 550 ms hold) must not be
            // blocked by the one-shot gesture rule. Foreground + rate limit.
            if (!hostAuthorized()) return false
            val now = SystemClock.uptimeMillis()
            if (now - lastHapticAt < 45) return true // coalesce rapid feedback
            if (now - hapticWindowStart > 1000) {
                hapticWindowStart = now
                hapticCount = 0
            }
            if (hapticCount >= 6) return true // best-effort cap
            hapticCount++
            lastHapticAt = now
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Vibrator::class.java)
            }
            if (vibrator == null || !vibrator.hasVibrator()) return false
            val (duration, amplitude) = when (effect) {
                HapticEffect.TICK -> 10L to 80
                HapticEffect.TAP -> 20L to 120
                HapticEffect.LONG_PRESS -> 40L to 180
                HapticEffect.CONFIRM -> 30L to 160
                HapticEffect.REJECT -> 60L to 255
            }
            return try {
                vibrator.vibrate(VibrationEffect.createOneShot(duration, amplitude))
                true
            } catch (_: Exception) {
                false
            }
        }

        override fun writeClipboard(text: String): Boolean {
            if (!userAuthorizedOnce()) return false
            val now = SystemClock.uptimeMillis()
            if (now - lastClipboardAt < 250) return true // coalesce repeated writes
            lastClipboardAt = now
            val clipboard = getSystemService(ClipboardManager::class.java) ?: return false
            clipboard.setPrimaryClip(ClipData.newPlainText("W2IN", text))
            return true
        }

        override fun shareText(text: String, subject: String?): Boolean {
            if (!userAuthorizedOnce()) return false
            val now = SystemClock.uptimeMillis()
            if (shareDialogOpen || now - lastShareAt < 1000) return false
            shareDialogOpen = true
            lastShareAt = now
            // Remote input is blocked while the trusted confirmation is open.
            binding.hostDialogOpen = true
            binding.session?.releaseAll("host share confirmation")
            val preview = if (text.length > 500) text.take(500) + "…" else text
            AlertDialog.Builder(this@MainActivity)
                .setTitle("Share from W2IN")
                .setMessage(preview)
                .setPositiveButton("Share") { _, _ ->
                    if (!sessionAuthorized()) {
                        appendLog("warn", "share cancelled: session is no longer authorized")
                        return@setPositiveButton
                    }
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                        subject?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
                    }
                    try {
                        startActivity(Intent.createChooser(send, "Share W2IN text"))
                    } catch (e: Exception) {
                        appendLog("warn", "share failed: ${e.message}")
                    }
                }
                .setNegativeButton("Cancel", null)
                .setOnDismissListener {
                    shareDialogOpen = false
                    binding.hostDialogOpen = false
                }
                .show()
            return true
        }
    }

    private fun renderSecurityBanner() {
        if (!::securityView.isInitialized) return
        if (securityCounts.isEmpty()) {
            securityView.visibility = View.GONE
            updateMenuHandle()
            return
        }
        val text = securityCounts.entries.joinToString("  |  ") { (key, count) ->
            val parts = key.split(':', limit = 2)
            val label = when (parts[0]) {
                "UNDECLARED_CAPABILITY" -> "Blocked undeclared operation"
                "DECLARED_BUT_DENIED" -> "Blocked: permission not approved"
                "REVOKED" -> "Blocked: permission revoked"
                "UNSUPPORTED" -> "Blocked: not supported"
                else -> "Security event"
            }
            "$label (${parts.getOrElse(1) { "-" }}) x$count"
        }
        securityView.text = "Security notices: $text\n(tap to dismiss)"
        securityView.visibility = View.VISIBLE
        updateMenuHandle()
    }

    private fun updateStatus() {
        if (managementVisible) renderManagement()
    }

    internal fun appendLog(level: String, message: String) {
        val line = "${timeFormat.format(Date())} [$level] $message"
        Log.i("W2IN", line)
        runOnUiThread {
            logLines.addLast(line)
            while (logLines.size > 300) logLines.removeFirst()
            logView.text = logLines.joinToString("\n")
            logScroll.post { logScroll.fullScroll(View.FOCUS_DOWN) }
        }
    }

    private fun currentViewport(): Viewport {
        val metrics = resources.displayMetrics
        val density = metrics.density.toDouble().coerceAtLeast(0.1)
        val widthPx = webView.width.takeIf { it > 0 } ?: metrics.widthPixels
        val heightPx = webView.height.takeIf { it > 0 } ?: (metrics.heightPixels * 0.55).toInt()
        val insets = try {
            val values = IntArray(4)
            @Suppress("DEPRECATION")
            val windowInsets: WindowInsets? = window.decorView.rootWindowInsets
            if (windowInsets != null) {
                @Suppress("DEPRECATION")
                values[0] = windowInsets.systemWindowInsetTop
                @Suppress("DEPRECATION")
                values[1] = windowInsets.systemWindowInsetRight
                @Suppress("DEPRECATION")
                values[2] = windowInsets.systemWindowInsetBottom
                @Suppress("DEPRECATION")
                values[3] = windowInsets.systemWindowInsetLeft
            }
            values
        } catch (_: Exception) {
            IntArray(4)
        }
        @Suppress("DEPRECATION")
        val displayId = try {
            windowManager.defaultDisplay.displayId
        } catch (_: Exception) {
            0
        }
        return Viewport(
            widthCss = (widthPx / density).roundToInt().coerceAtLeast(1),
            heightCss = (heightPx / density).roundToInt().coerceAtLeast(1),
            devicePixelRatio = density,
            densityDpi = metrics.densityDpi,
            orientation = if (widthPx >= heightPx) "landscape" else "portrait",
            displayId = displayId,
            insetTopCss = insets[0] / density,
            insetRightCss = insets[1] / density,
            insetBottomCss = insets[2] / density,
            insetLeftCss = insets[3] / density,
        )
    }

    private fun bridgeUnavailable(code: String = "NOT_ACTIVE"): org.json.JSONObject =
        org.json.JSONObject()
            .put("ok", false)
            .put(
                "error",
                org.json.JSONObject().put("code", code).put("message", "no active session"),
            )

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    companion object {
        private const val REQ_PICK_PACKAGE = 1001
        private const val REQ_DOCUMENT_OPEN = 1002
        private const val REQ_DOCUMENT_SAVE = 1003
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }
}
