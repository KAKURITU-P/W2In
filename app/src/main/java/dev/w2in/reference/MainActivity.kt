package dev.w2in.reference

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.webkit.WebView
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import dev.w2in.core.DisplayConfig
import dev.w2in.core.PackageStorage
import dev.w2in.core.TransportState
import dev.w2in.core.Viewport
import dev.w2in.core.W2in
import dev.w2in.core.W2inPermission
import dev.w2in.core.W2inSession
import dev.w2in.transport.legacy.LegacyTcpTransport
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : Activity() {

    private lateinit var statusView: TextView
    private lateinit var connectButton: Button
    private lateinit var webView: WebView
    private lateinit var logView: TextView
    private lateinit var logScroll: ScrollView
    private lateinit var webContainer: LinearLayout

    private lateinit var store: PackageStore
    private var installed: PackageStore.Installed? = null
    private var session: W2inSession? = null
    private var transport: LegacyTcpTransport? = null
    private var storage: PackageStorage? = null
    private var webRuntime: WebRuntime? = null

    private val logLines = ArrayDeque<String>()
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private val prefs by lazy { getSharedPreferences("w2in_runtime", MODE_PRIVATE) }

    private var selfTestRequested = false
    private var disconnectTestRequested = false
    private var pageReady = false
    private var pendingImport: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        buildUi()

        store = PackageStore(this)
        try {
            store.installBundledSampleIfNeeded()
        } catch (e: Exception) {
            appendLog("error", "bundled sample failed: ${e.message}")
            Toast.makeText(this, "Bundled sample failed: ${e.message}", Toast.LENGTH_LONG).show()
        }

        if (BuildConfig.DEBUG && intent?.getBooleanExtra("grant_all", false) == true) {
            grantAllForTest()
        }
        selfTestRequested = intent?.getBooleanExtra("selftest", false) == true
        disconnectTestRequested = intent?.getBooleanExtra("disconnect_test", false) == true

        val view = intent?.data
        if (view != null) {
            importPackage(view)
        } else {
            openActivePackage()
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        val view = intent?.data ?: return
        importPackage(view)
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    override fun onPause() {
        session?.releaseAll("activity paused")
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) {
            session?.releaseAll("window lost focus")
        }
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
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFFF4F7FA.toInt())
        }

        statusView = TextView(this).apply {
            textSize = 12f
            setTextColor(0xFF1A2027.toInt())
            setBackgroundColor(0xFFD8E2EC.toInt())
            setPadding(dp(12), dp(8), dp(12), dp(8))
            text = "WingRDPad-W2IN 0.1.0-beta.1"
        }
        root.addView(statusView, LinearLayout.LayoutParams(MATCH, WRAP))

        root.addView(buttonRow(
            listOf(
                "Connect" to { toggleConnection() },
                "Reload" to { reloadCurrent() },
                "Import .w2in" to { pickPackage() },
            ),
        ))
        root.addView(buttonRow(
            listOf(
                "Packages" to { showPackages() },
                "Permissions" to { showPermissions() },
                "Self-test" to { runSelfTest() },
                "Info" to { showInfo() },
            ),
        ))

        webContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        root.addView(webContainer, LinearLayout.LayoutParams(MATCH, 0, 1f))

        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(MATCH, MATCH)
        }
        webContainer.addView(webView)

        logScroll = ScrollView(this).apply {
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        logView = TextView(this).apply {
            textSize = 9f
            typeface = android.graphics.Typeface.MONOSPACE
            setTextColor(0xFF1A2027.toInt())
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        logScroll.addView(logView, ViewGroup.LayoutParams(MATCH, WRAP))
        root.addView(logScroll, LinearLayout.LayoutParams(MATCH, dp(150)))

        setContentView(root)
    }

    private fun buttonRow(buttons: List<Pair<String, () -> Unit>>): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(0xFFF4F7FA.toInt())
        }
        for ((label, action) in buttons) {
            val button = Button(this).apply {
                text = label
                textSize = 11f
                isAllCaps = false
                minHeight = 0
                minimumHeight = 0
                setPadding(dp(10), dp(8), dp(10), dp(8))
                setOnClickListener { action() }
                if (label == "Connect") connectButton = this
            }
            row.addView(button, LinearLayout.LayoutParams(WRAP, WRAP).apply {
                marginStart = dp(4)
                marginEnd = dp(4)
                topMargin = dp(2)
                bottomMargin = dp(2)
            })
        }
        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row, ViewGroup.LayoutParams(WRAP, WRAP))
        }
        return scroll
    }

    // ---------- package lifecycle ----------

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
        val requested = next.manifest.permissions
        val decided = prefs.getBoolean(consentKey(next), false)
        if (requested.isNotEmpty() && !decided) {
            showConsentDialog(next)
            return
        }
        loadWithPermissions(next, grantedPermissions(next))
    }

    private fun grantedPermissions(installed: PackageStore.Installed): Set<W2inPermission> =
        installed.manifest.permissions.filter { prefs.getBoolean(permissionKey(installed, it), false) }.toSet()

    private fun loadWithPermissions(
        pkg: PackageStore.Installed,
        granted: Set<W2inPermission>,
    ) {
        session?.stop("reload")
        session = null
        webRuntime?.stopPage()
        webRuntime = null
        pageReady = false

        val tcp = LegacyTcpTransport()
        val packageStorage = PrefsPackageStorage(this, pkg.identity.id)
        transport = tcp
        storage = packageStorage

        val nextSession = W2inSession(
            identity = pkg.identity,
            requestedPermissions = pkg.manifest.permissions,
            grantedPermissions = granted,
            transport = tcp,
            storage = packageStorage,
            listener = sessionListener,
            initialViewport = currentViewport(),
        )
        session = nextSession
        nextSession.start()

        val runtime = WebRuntime(
            activity = this,
            webView = webView,
            bridgeHandler = { message ->
                session?.handleWebMessage(message) ?: bridgeUnavailable()
            },
            onLog = { level, message -> appendLog(level, message) },
        )
        runtime.configure()
        webRuntime = runtime
        runtime.load(pkg) {
            pageReady = true
            appendLog("info", "page ready: ${pkg.manifest.entry}")
            updateStatus()
            if (selfTestRequested) {
                window.decorView.postDelayed({ runSelfTest() }, 1200)
            }
            if (disconnectTestRequested) {
                window.decorView.postDelayed({ runDisconnectTest() }, 1200)
            }
        }
        appendLog(
            "info",
            "loaded ${pkg.identity.id} ${pkg.identity.version} " +
                "granted=${granted.map { it.wire }} signature=${pkg.signature.verified}",
        )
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
        if (requestCode == REQ_PICK_PACKAGE && resultCode == RESULT_OK) {
            data?.data?.let { importPackage(it) }
        }
    }

    private fun importPackage(uri: Uri) {
        pendingImport = uri
        appendLog("info", "importing $uri")
        Thread {
            try {
                val bytes = readLimited(uri, W2in.MAX_PACKAGE_BYTES)
                val next = store.install(bytes)
                runOnUiThread {
                    appendLog("info", "installed ${next.identity.id} ${next.identity.version}")
                    Toast.makeText(this, "Installed ${next.identity.name}", Toast.LENGTH_SHORT).show()
                    openPackage(next)
                }
            } catch (e: Exception) {
                runOnUiThread {
                    appendLog("error", "import failed: ${e.message}")
                    AlertDialog.Builder(this)
                        .setTitle("Package rejected")
                        .setMessage(e.message ?: "invalid package")
                        .setPositiveButton("OK", null)
                        .show()
                }
            } finally {
                pendingImport = null
            }
        }.start()
    }

    private fun readLimited(uri: Uri, limit: Int): ByteArray {
        val input = contentResolver.openInputStream(uri) ?: throw IOException("cannot open package")
        input.use {
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(64 * 1024)
            var total = 0
            while (true) {
                val read = it.read(buffer)
                if (read < 0) break
                total += read
                if (total > limit) throw IOException("package exceeds ${limit / 1024 / 1024} MiB")
                out.write(buffer, 0, read)
            }
            return out.toByteArray()
        }
    }

    // ---------- permissions ----------

    private fun grantAllForTest() {
        val pkg = store.active() ?: store.findById("dev.w2in.sample") ?: return
        prefs.edit().putBoolean(consentKey(pkg), true).apply()
        for (permission in pkg.manifest.permissions) {
            prefs.edit().putBoolean(permissionKey(pkg, permission), true).apply()
        }
        appendLog("warn", "test mode: granted all requested permissions to ${pkg.identity.id}")
    }

    private fun showConsentDialog(pkg: PackageStore.Installed) {
        val permissions = pkg.manifest.permissions.toList()
        val message = buildString {
            appendLine("${pkg.identity.name} ${pkg.identity.version}")
            appendLine("Publisher: ${pkg.identity.publisherName ?: "unknown"}")
            appendLine(
                "Signature: " + when {
                    pkg.signature.verified -> "verified (${pkg.signature.keyId})"
                    pkg.signature.present -> "present but unverified"
                    else -> "not signed"
                },
            )
            appendLine()
            appendLine("This package requests:")
            for (permission in permissions) appendLine("• ${permissionLabel(permission)}")
            appendLine()
            append("Input is limited to the active RDP session. The package cannot access RDP credentials, Android input injection, the network, or other packages.")
        }
        AlertDialog.Builder(this)
            .setTitle("Allow package permissions?")
            .setMessage(message)
            .setCancelable(false)
            .setPositiveButton("Allow all") { _, _ ->
                prefs.edit().putBoolean(consentKey(pkg), true).apply()
                for (permission in permissions) {
                    prefs.edit().putBoolean(permissionKey(pkg, permission), true).apply()
                }
                loadWithPermissions(pkg, permissions.toSet())
            }
            .setNegativeButton("Deny") { _, _ ->
                prefs.edit().putBoolean(consentKey(pkg), true).apply()
                loadWithPermissions(pkg, emptySet())
            }
            .show()
    }

    private fun showPermissions() {
        val pkg = installed ?: return
        val permissions = pkg.manifest.permissions.toList()
        if (permissions.isEmpty()) {
            Toast.makeText(this, "This package requests no permissions", Toast.LENGTH_SHORT).show()
            return
        }
        val checked = permissions.map { prefs.getBoolean(permissionKey(pkg, it), false) }.toBooleanArray()
        val labels = permissions.map { permissionLabel(it) }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Permissions: ${pkg.identity.name}")
            .setMultiChoiceItems(labels, checked) { _, index, value -> checked[index] = value }
            .setPositiveButton("Save and reload") { _, _ ->
                for ((index, permission) in permissions.withIndex()) {
                    prefs.edit().putBoolean(permissionKey(pkg, permission), checked[index]).apply()
                }
                loadWithPermissions(pkg, permissions.filterIndexed { index, _ -> checked[index] }.toSet())
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun permissionLabel(permission: W2inPermission): String = when (permission) {
        W2inPermission.INPUT_KEYBOARD -> "Keyboard and text input"
        W2inPermission.INPUT_POINTER -> "Pointer movement and mouse buttons"
        W2inPermission.INPUT_WHEEL -> "Mouse wheel / scroll"
        W2inPermission.INPUT_DISPLAY_TOUCH -> "Enable or disable display touch"
        W2inPermission.STORAGE_PRESETS -> "Store presets in app-private storage"
        W2inPermission.SESSION_DISCONNECT -> "Disconnect the RDP session"
    }

    private fun consentKey(pkg: PackageStore.Installed): String =
        "consent:${pkg.identity.id}:${pkg.identity.version}:${pkg.identity.manifestSha256.take(12)}"

    private fun permissionKey(pkg: PackageStore.Installed, permission: W2inPermission): String =
        "grant:${pkg.identity.id}:${permission.wire}"

    // ---------- dialogs ----------

    private fun showPackages() {
        val packages = store.list()
        if (packages.isEmpty()) {
            Toast.makeText(this, "No packages installed", Toast.LENGTH_SHORT).show()
            return
        }
        val labels = packages.map {
            "${it.identity.name} ${it.identity.version}" + if (it.identity.signatureVerified) " ✓" else ""
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Installed packages")
            .setItems(labels) { _, index -> openPackage(packages[index]) }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun showInfo() {
        val pkg = installed
        if (pkg == null) {
            Toast.makeText(this, "No package loaded", Toast.LENGTH_SHORT).show()
            return
        }
        val config = transport?.lastConfig()
        val message = buildString {
            appendLine("Package: ${pkg.identity.id}")
            appendLine("Version: ${pkg.identity.version}")
            appendLine("Publisher: ${pkg.identity.publisherName ?: "unknown"} (${pkg.identity.publisherId ?: "-"})")
            appendLine("Manifest SHA-256: ${pkg.identity.manifestSha256}")
            appendLine("Signature: " + if (pkg.signature.verified) "verified (${pkg.signature.keyId})" else "unsigned/unverified")
            appendLine("Transport: ${transport?.kind} ${transport?.state}")
            appendLine("Display config: ${config ?: "not received"}")
            appendLine("Viewport: ${currentViewport()}")
            appendLine()
            append("RDP credentials are held by WingRDP Display and are never exposed to W2IN packages.")
        }
        AlertDialog.Builder(this)
            .setTitle("W2IN runtime info")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    // ---------- self-test ----------

    private fun runSelfTest() {
        val runtime = webRuntime
        if (runtime == null || session?.isWebReady() != true) {
            appendLog("warn", "self-test waiting for web client")
            window.decorView.postDelayed({ runSelfTest() }, 500)
            return
        }
        appendLog("info", "running web self-test")
        runtime.evaluate(
            "(function(){if(window.runW2inSelfTest){window.runW2inSelfTest();}else{" +
                "W2INNative.log('self-test function is not present');}})()",
        )
    }

    private fun runDisconnectTest() {
        val runtime = webRuntime
        if (runtime == null || session?.isWebReady() != true) {
            appendLog("warn", "disconnect test waiting for web client")
            window.decorView.postDelayed({ runDisconnectTest() }, 500)
            return
        }
        appendLog("info", "running disconnect cleanup test")
        runtime.evaluate(
            "(function(){if(window.runW2inDisconnectTest){window.runW2inDisconnectTest();}else{" +
                "W2INNative.log('disconnect test function is not present');}})()",
        )
    }

    // ---------- status and log ----------

    private val sessionListener = object : W2inSession.Listener {
        override fun toWeb(message: org.json.JSONObject) {
            webRuntime?.sendToWeb(message.toString())
        }

        override fun onTransportState(state: TransportState, detail: String?) {
            runOnUiThread {
                appendLog("state", "transport=$state detail=${detail ?: "-"}")
                updateStatus()
            }
        }

        override fun onLog(level: String, message: String) {
            runOnUiThread { appendLog(level, message) }
        }
    }

    private fun updateStatus() {
        if (!::statusView.isInitialized) return
        val pkg = installed
        val state = session?.transportState() ?: TransportState.DISCONNECTED
        val web = if (session?.isWebReady() == true) "ready" else "waiting"
        val grantedCount = pkg?.let { grantedPermissions(it).size } ?: 0
        statusView.text = buildString {
            append(pkg?.let { "${it.identity.name} ${it.identity.version}" } ?: "no package")
            append("  |  TCP $state")
            append("  |  web $web")
            append("  |  granted $grantedCount")
        }
        if (::connectButton.isInitialized) {
            connectButton.text = when (state) {
                TransportState.CONNECTED, TransportState.CONNECTING -> "Disconnect"
                TransportState.DISCONNECTED -> "Connect"
            }
        }
    }

    private fun appendLog(level: String, message: String) {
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

    private fun bridgeUnavailable(): org.json.JSONObject = org.json.JSONObject()
        .put("ok", false)
        .put(
            "error",
            org.json.JSONObject().put("code", "session_unavailable").put("message", "no session"),
        )

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    companion object {
        private const val REQ_PICK_PACKAGE = 1001
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }
}
