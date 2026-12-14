package dev.w2in.reference

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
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
import android.view.WindowManager
import android.webkit.WebStorage
import android.webkit.WebView
import android.widget.Button
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import dev.w2in.core.DisplayConfig
import dev.w2in.core.HapticEffect
import dev.w2in.core.HostServices
import dev.w2in.core.PackageReader
import dev.w2in.core.PackageStorage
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
        buildUi()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
            ) { handleBack() }
        }

        store = PackageStore(this)
        try {
            store.installBundledSampleIfNeeded()
        } catch (e: Exception) {
            appendLog("error", "bundled sample failed: ${e.message}")
            Toast.makeText(this, "Bundled sample failed: ${e.message}", Toast.LENGTH_LONG).show()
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
        updateStatus()
    }

    override fun onPause() {
        // Releasing held input and rejecting further input while in the background
        // keeps package timers from driving the remote computer off-screen.
        resumed = false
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
            session?.releaseAll("window lost focus")
        }
    }

    private fun handleBack() {
        // If the IME is visible, Android gives it the Back event first. Only
        // events that reach the Activity are used for Box navigation.
        appendLog("info", "back: screen=$boxScreen management=$managementVisible")
        when (boxScreen) {
            BoxScreen.INPUT -> showManagement(BoxScreen.MANAGEMENT)
            BoxScreen.MANAGEMENT -> showInput()
            BoxScreen.INPUT_ADMIN, BoxScreen.SETTINGS -> showManagement(BoxScreen.MANAGEMENT)
            BoxScreen.DEVELOPER -> showManagement(BoxScreen.SETTINGS)
        }
    }

    private fun isImeVisible(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val insets = window.decorView.rootWindowInsets ?: return false
        return insets.isVisible(android.view.WindowInsets.Type.ime())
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
            session?.setViewport(currentViewport())
            updateStatus()
        }
    }

    override fun onDestroy() {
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
            view.post { session?.setViewport(currentViewport()) }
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

        securityView = TextView(this).apply {
            textSize = 11f
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFFB23A3A.toInt())
            setPadding(dp(12), dp(6), dp(12), dp(6))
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
    }

    private fun showInput() {
        if (!managementVisible) return
        managementVisible = false
        boxScreen = BoxScreen.INPUT
        management.visibility = View.GONE
        endTrustedDialog()
        session?.setForeground(resumed)
        webView.requestFocus()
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
            if (!prefs.getBoolean(consentKey(pkg), false)) badges += t("not_approved")
            val row = boxButton(
                "${pkg.identity.name} ${pkg.identity.version} ${badges.joinToString(" ")}",
            ) {
                if (active) {
                    showInput()
                } else {
                    openPackage(pkg)
                    showInput()
                }
            }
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
                if (!prefs.getBoolean(consentKey(pkg), false)) append(" · ").append(t("not_approved"))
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
                boxButton(t("delete")) {
                    confirmDeletePackage(pkg, deleteSettings = false)
                },
            )
            managementContent.addView(
                boxCard(boxText(title, 13f, true), boxText(meta, 10f), actions),
                LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(5) },
            )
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
        return (if (uiLanguage == "ja") ja else en)[key] ?: key
    }

    private var trustedDialogDepth = 0

    private fun beginTrustedDialog() {
        trustedDialogDepth++
        binding?.hostDialogOpen = true
        session?.releaseAll("trusted dialog")
    }

    private fun endTrustedDialog() {
        trustedDialogDepth = (trustedDialogDepth - 1).coerceAtLeast(0)
        if (trustedDialogDepth == 0) binding?.hostDialogOpen = false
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
        val active = store.active() ?: store.findById("dev.w2in.sample")
        if (active == null) {
            appendLog("error", "no installed package")
            return
        }
        openPackage(active)
    }

    private fun openPackage(next: PackageStore.Installed) {
        store.select(next)
        installed = next
        maybeOfferStorageMigration(next) {
            val requests = next.manifest.permissionRequests
            val decided = prefs.getBoolean(consentKey(next), false)
            if (requests.isNotEmpty() && !decided) {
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
            .filter { prefs.getBoolean(permissionKey(installed, it), false) }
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
        updateStatus()
    }

    private fun ensureWebView() {
        if (webViewUsable) return
        webContainer.removeAllViews()
        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(MATCH, MATCH)
        }
        webContainer.addView(webView)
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
                runOnUiThread { chooseInstallTarget(uri, bytes, loaded) }
            } catch (e: Exception) {
                runOnUiThread { showImportError(e) }
            }
        }.start()
    }

    /**
     * Signed packages keep one identity per (id, signer). Unsigned packages get a
     * persistent install id, so an update must be selected explicitly instead of
     * silently sharing another install's storage.
     */
    private fun chooseInstallTarget(
        uri: Uri,
        bytes: ByteArray,
        loaded: dev.w2in.core.LoadedPackage,
    ) {
        val signer = loaded.identity.signerKeySha256
        val candidates = store.list().filter { it.identity.id == loaded.manifest.id }
        if (signer != null) {
            val sameKey = candidates.filter { it.identity.signerKeySha256 == signer }
            installPackage(bytes, uri.toString(), sameKey.firstOrNull()?.installId)
            return
        }

        val unsigned = candidates.filter { it.identity.signerKeySha256 == null }
        if (unsigned.isEmpty()) {
            installPackage(bytes, uri.toString(), null)
            return
        }
        val labels = ArrayList<String>()
        unsigned.forEach { labels += "Update ${it.identity.name} (${it.installId.take(8)})" }
        labels += "Install as a new Input"
        labels += "Cancel"
        AlertDialog.Builder(this)
            .setTitle("Unsigned Input")
            .setMessage(
                "This package is unsigned. Choose whether to update one of the existing " +
                    "installs (keeping its presets) or create a separate install.",
            )
            .setItems(labels.toTypedArray()) { _, index ->
                when {
                    index < unsigned.size ->
                        installPackage(bytes, uri.toString(), unsigned[index].installId)
                    index == unsigned.size ->
                        installPackage(bytes, uri.toString(), null)
                    else -> pendingImport = null
                }
            }
            .setOnCancelListener { pendingImport = null }
            .showTrusted()
    }

    private fun installPackage(bytes: ByteArray, source: String?, installId: String?) {
        Thread {
            try {
                val next = store.install(bytes, source, installId)
                runOnUiThread {
                    appendLog("info", "installed ${next.identity.id} ${next.identity.version}")
                    Toast.makeText(this, "Installed ${next.identity.name}", Toast.LENGTH_SHORT).show()
                    openPackage(next)
                    pendingImport = null
                }
            } catch (e: Exception) {
                runOnUiThread {
                    showImportError(e)
                    pendingImport = null
                }
            }
        }.start()
    }

    private fun showImportError(e: Exception) {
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

    private fun showConsentDialog(pkg: PackageStore.Installed) {
        consentDialog?.dismiss()
        consentDialog = null
        val requests = pkg.manifest.permissionRequests
        val message = buildString {
            appendLine("${pkg.identity.name} ${pkg.identity.version}")
            appendLine("Package ID: ${pkg.identity.id}")
            appendLine()
            appendLine("DEVELOPER-SUPPLIED INFORMATION (claims, not verified)")
            appendLine(
                "Publisher: " + (
                    pkg.manifest.publisher?.let { "${it.name} (${it.id})" }
                        ?: "Developer information is unavailable."
                    ),
            )
            pkg.manifest.developer?.let { developer ->
                val contact = listOfNotNull(developer.contact, developer.url).joinToString(", ")
                if (developer.name != null || contact.isNotEmpty()) {
                    appendLine("Developer: ${developer.name ?: "unnamed"}${if (contact.isNotEmpty()) " / $contact" else ""}")
                }
            }
            appendLine(
                "Description: " + (
                    pkg.manifest.description.ifBlank {
                        "No description has been provided. The intended purpose of this Input cannot be sufficiently determined."
                    }
                    ),
            )
            appendLine()
            appendLine("RUNTIME-VERIFIED INFORMATION")
            appendLine("Source: ${pkg.source ?: "The package source could not be verified."}")
            appendLine("Package SHA-256: ${pkg.identity.packageSha256}")
            appendLine("Manifest SHA-256: ${pkg.identity.manifestSha256}")
            appendLine("Signature: ${signatureSummary(pkg)}")
            appendLine("Signing-key trust: ${signatureTrustSummary(pkg)}")
            appendLine(
                "Content integrity: " +
                    if (pkg.manifest.integrity != null) "SHA-256 hashes declared"
                    else "NOT declared",
            )
            appendLine()
            appendLine("REQUESTED CAPABILITIES")
            if (requests.isEmpty()) {
                appendLine("None.")
            } else {
                for (request in requests) {
                    appendLine(
                        "• ${permissionLabel(request.permission)} " +
                            "[${if (request.required) "required" else "optional"}]",
                    )
                    appendLine(
                        "  Developer reason: " + request.reason.ifBlank {
                            "The developer has not provided a reason for requesting this capability."
                        },
                    )
                    appendLine("  Runtime description: ${request.permission.runtimeDescription}")
                }
            }
            appendLine()
            appendLine("WARNINGS")
            appendLine("• Authorized Input can generate operations without direct physical user interaction.")
            appendLine("• Malicious Input may cause unintended operations or data loss on the remote computer.")
            appendLine("• A valid signature does not guarantee safe behavior.")
            appendLine("• Developer descriptions do not guarantee actual behavior.")
            append("• Permissions are limited to this Input session; RDP credentials and Android input injection are never exposed.")
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(4))
        }
        container.addView(TextView(this).apply {
            text = message
            textSize = 12f
            setTextColor(0xFF1A2027.toInt())
        })

        val optionalChecks = ArrayList<Pair<PermissionRequest, CheckBox>>()
        val optional = requests.filterNot { it.required }
        if (optional.isNotEmpty()) {
            container.addView(TextView(this).apply {
                text = "Optional permissions"
                textSize = 13f
                setPadding(0, dp(12), 0, dp(2))
            })
            for (request in optional) {
                val check = CheckBox(this).apply {
                    text = permissionLabel(request.permission)
                    textSize = 12f
                    isChecked = prefs.getBoolean(permissionKey(pkg, request.permission), false)
                }
                container.addView(check)
                optionalChecks += request to check
            }
        }

        val scroll = ScrollView(this).apply { addView(container) }
        AlertDialog.Builder(this)
            .setTitle("Review Input before running")
            .setView(scroll)
            .setCancelable(false)
            .setPositiveButton("Allow selected") { _, _ ->
                val selected = LinkedHashSet<W2inPermission>()
                for (request in requests) if (request.required) selected += request.permission
                for ((request, check) in optionalChecks) {
                    if (check.isChecked) selected += request.permission
                }
                persistConsent(pkg, selected, pinKey = true)
                loadWithPermissions(pkg, selected)
            }
            .setNegativeButton("Deny") { _, _ ->
                persistConsent(pkg, emptySet(), pinKey = false)
                loadWithPermissions(pkg, emptySet())
            }
            .showTrusted()
            .also { consentDialog = it }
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
            Toast.makeText(this, "This package requests no permissions", Toast.LENGTH_SHORT).show()
            return
        }
        val permissions = requests.map { it.permission }
        val checked = permissions.map { prefs.getBoolean(permissionKey(pkg, it), false) }.toBooleanArray()
        val labels = requests.map {
            "${permissionLabel(it.permission)} [${if (it.required) "required" else "optional"}]"
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Permissions: ${pkg.identity.name}")
            .setMultiChoiceItems(labels, checked) { _, index, value -> checked[index] = value }
            .setPositiveButton("Apply") { _, _ ->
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
            .setNegativeButton("Cancel", null)
            .showTrusted()
    }

    private fun permissionLabel(permission: W2inPermission): String = when (permission) {
        W2inPermission.INPUT_KEYBOARD -> "Keyboard key events"
        W2inPermission.INPUT_POINTER -> "Pointer movement and mouse buttons"
        W2inPermission.INPUT_SCROLL -> "Mouse wheel / scrolling"
        W2inPermission.INPUT_TEXT -> "Unicode text input"
        W2inPermission.STORAGE_PRIVATE -> "Private package storage (presets)"
        W2inPermission.DISPLAY_INFO -> "Read display configuration"
        W2inPermission.STORAGE_DOCUMENT -> "Open or save a user-selected document"
        W2inPermission.FEEDBACK_HAPTIC -> "Short haptic feedback"
        W2inPermission.CLIPBOARD_WRITE -> "Write text to the clipboard"
        W2inPermission.SYSTEM_SHARE -> "Show the system share UI"
        W2inPermission.INPUT_DISPLAY_TOUCH -> "Toggle display touch mode (host extension)"
        W2inPermission.SESSION_DISCONNECT -> "Disconnect the input session (host extension)"
    }

    /**
     * Approvals are bound to the exact package bytes, signing key, and permission set.
     * A new package, a new key, a removed signature, or an added permission therefore
     * requires a new decision.
     */
    private fun approvalBinding(pkg: PackageStore.Installed): String {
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

    internal fun keyPinKey(pkg: PackageStore.Installed): String = "keypin:${pkg.identity.id}"

    internal fun consentKey(pkg: PackageStore.Installed): String =
        "consent:${pkg.identity.id}:${approvalBinding(pkg)}"

    internal fun permissionKey(pkg: PackageStore.Installed, permission: W2inPermission): String =
        "grant:${pkg.identity.id}:${approvalBinding(pkg)}:${permission.wire}"

    private fun signatureSummary(pkg: PackageStore.Installed): String = when {
        pkg.signature.verified -> "Ed25519 verified (keyId: ${pkg.signature.keyId})"
        pkg.signature.present -> "present but NOT verified"
        else -> "This package is unsigned."
    }

    private fun signatureTrustSummary(pkg: PackageStore.Installed): String {
        if (!pkg.signature.present) return "not applicable (unsigned)"
        if (!pkg.signature.verified) return "unverified"
        val fingerprint = keyFingerprint(pkg) ?: return "verified, but key fingerprint is unavailable"
        val pinned = prefs.getString(keyPinKey(pkg), null)
        val short = fingerprint.take(16)
        return when {
            pinned == null ->
                "NEW key $short (not yet trusted; first approval pins it, no central CA)"
            pinned == fingerprint ->
                "matches pinned key $short (TOFU)"
            else ->
                "CHANGED: pinned ${pinned.take(16)}, package $short - explicit re-approval required"
        }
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
        val actions = arrayOf("Open", "Delete (keep settings)", "Delete (remove settings)")
        AlertDialog.Builder(this)
            .setTitle("${pkg.identity.name} ${pkg.identity.version}")
            .setItems(actions) { _, index ->
                when (index) {
                    0 -> openPackage(pkg)
                    1 -> confirmDeletePackage(pkg, deleteSettings = false)
                    2 -> confirmDeletePackage(pkg, deleteSettings = true)
                }
            }
            .setNegativeButton("Cancel", null)
            .showTrusted()
    }

    private fun confirmDeletePackage(pkg: PackageStore.Installed, deleteSettings: Boolean) {
        AlertDialog.Builder(this)
            .setTitle("Delete Input")
            .setMessage(
                if (deleteSettings) {
                    "Delete ${pkg.identity.name} and its saved settings? This cannot be undone."
                } else {
                    "Delete ${pkg.identity.name} but keep its saved settings for a future reinstall?"
                },
            )
            .setPositiveButton("Delete") { _, _ ->
                if (deleteSettings) {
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
                val wasActive = installed?.directory == pkg.directory
                store.delete(pkg)
                appendLog("info", "deleted ${pkg.identity.id} ${pkg.identity.version} (settings=${!deleteSettings})")
                if (wasActive) {
                    installed = null
                    binding?.closed = true
                    binding = null
                    session?.stop("package deleted")
                    session = null
                    webRuntime?.stopPage()
                    webRuntime = null
                    openActivePackage()
                }
            }
            .setNegativeButton("Cancel", null)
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
        val config = if (isActive) transport?.lastConfig() else null
        val message = buildString {
            appendLine("Package: ${pkg.identity.id}")
            appendLine("Version: ${pkg.identity.version}")
            appendLine("Publisher claim: ${pkg.identity.publisherName ?: "unavailable"} (${pkg.identity.publisherId ?: "-"})")
            appendLine("Source: ${pkg.source ?: "The package source could not be verified."}")
            appendLine("Package SHA-256: ${pkg.identity.packageSha256}")
            appendLine("Manifest SHA-256: ${pkg.identity.manifestSha256}")
            appendLine("Signature: ${signatureSummary(pkg)}")
            appendLine("Signing-key trust: ${signatureTrustSummary(pkg)}")
            appendLine("Content integrity: ${if (pkg.manifest.integrity != null) "declared" else "NOT declared"}")
            appendLine("Required permissions: ${pkg.manifest.requiredPermissions.joinToString { it.id }.ifBlank { "-" }}")
            appendLine("Optional permissions: ${pkg.manifest.optionalPermissions.joinToString { it.id }.ifBlank { "-" }}")
            appendLine("Granted now: ${if (isActive) session?.grantedPermissions()?.joinToString { it.wire }?.ifBlank { "-" } ?: "-" else "-"}")
            appendLine("Transport: ${if (isActive) "${transport?.kind} ${transport?.state}" else "not loaded"}")
            appendLine("Display config: ${config ?: "not received"}")
            appendLine("Viewport: ${currentViewport()}")
            appendLine()
            append("RDP credentials are held by WingRDP Display and are never exposed to W2IN packages.")
        }
        AlertDialog.Builder(this)
            .setTitle("W2IN runtime info")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .showTrusted()
    }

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
