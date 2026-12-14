package dev.w2in.reference

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.OpenableColumns
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.webkit.WebView
import android.widget.Button
import android.widget.CheckBox
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import dev.w2in.core.DisplayConfig
import dev.w2in.core.HapticEffect
import dev.w2in.core.HostServices
import dev.w2in.core.PackageStorage
import dev.w2in.core.PermissionRequest
import dev.w2in.core.SecurityNotice
import dev.w2in.core.TransportState
import dev.w2in.core.Viewport
import dev.w2in.core.W2in
import dev.w2in.core.W2inPermission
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

    private lateinit var statusView: TextView
    private lateinit var securityView: TextView
    private lateinit var connectButton: Button
    private lateinit var webView: WebView
    private lateinit var logView: TextView
    private lateinit var logScroll: ScrollView
    private lateinit var webContainer: LinearLayout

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

    private data class PendingDocument(
        val requestId: Any,
        val action: String,
        val mimeType: String,
        val text: String?,
    )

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

        // Debug builds provide TestHooks; release builds are no-ops and have no
        // intent path that can silently grant permissions or launch test flows.
        TestHooks.onCreate(this, intent)

        val view = intent?.data
        if (view != null) {
            importPackage(view)
        } else {
            openActivePackage()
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
        webView.onResume()
        session?.setForeground(true)
        updateStatus()
    }

    override fun onPause() {
        // Releasing held input and rejecting further input while in the background
        // keeps package timers from driving the remote computer off-screen.
        session?.setForeground(false)
        webView.onPause()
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
            text = "W2IN Box ${BuildConfig.VERSION_NAME}"
        }
        root.addView(statusView, LinearLayout.LayoutParams(MATCH, WRAP))

        securityView = TextView(this).apply {
            textSize = 11f
            setTextColor(0xFF7A1F1F.toInt())
            setBackgroundColor(0xFFFFE1E1.toInt())
            setPadding(dp(12), dp(6), dp(12), dp(6))
            visibility = View.GONE
            setOnClickListener {
                securityCounts.clear()
                renderSecurityBanner()
            }
        }
        root.addView(securityView, LinearLayout.LayoutParams(MATCH, WRAP))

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
        val requests = next.manifest.permissionRequests
        val decided = prefs.getBoolean(consentKey(next), false)
        if (requests.isNotEmpty() && !decided) {
            showConsentDialog(next)
            return
        }
        loadWithPermissions(next, grantedPermissions(next))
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
        session?.stop("reload")
        session = null
        webRuntime?.stopPage()
        webRuntime = null
        securityCounts.clear()
        renderSecurityBanner()

        val tcp = LegacyTcpTransport()
        val packageStorage = PrefsPackageStorage(this, pkg.identity.id)
        transport = tcp
        storage = packageStorage

        val nextSession = W2inSession(
            identity = pkg.identity,
            declaredPermissions = pkg.manifest.permissionRequests,
            approvedPermissions = granted,
            transport = tcp,
            storage = packageStorage,
            hostServices = AndroidHostServices(),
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
            onRendererGone = { session?.releaseAll("webview renderer gone") },
        )
        runtime.configure()
        webRuntime = runtime
        runtime.load(pkg) {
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

    private fun handleDocumentResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val pending = pendingDocument ?: return
        pendingDocument = null
        val uri = data?.data
        if (resultCode != RESULT_OK || uri == null) {
            session?.deliverDocumentResult(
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
                session?.deliverDocumentResult(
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
                session?.deliverDocumentResult(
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
            session?.deliverDocumentResult(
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
                val next = store.install(bytes, uri.toString())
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
            .show()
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
        val pkg = installed ?: return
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
                val current = session
                if (current != null) current.updateGrants(selected)
                else loadWithPermissions(pkg, selected)
                updateStatus()
            }
            .setNegativeButton("Cancel", null)
            .show()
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
            appendLine("Publisher claim: ${pkg.identity.publisherName ?: "unavailable"} (${pkg.identity.publisherId ?: "-"})")
            appendLine("Source: ${pkg.source ?: "The package source could not be verified."}")
            appendLine("Package SHA-256: ${pkg.identity.packageSha256}")
            appendLine("Manifest SHA-256: ${pkg.identity.manifestSha256}")
            appendLine("Signature: ${signatureSummary(pkg)}")
            appendLine("Signing-key trust: ${signatureTrustSummary(pkg)}")
            appendLine("Content integrity: ${if (pkg.manifest.integrity != null) "declared" else "NOT declared"}")
            appendLine("Required permissions: ${pkg.manifest.requiredPermissions.joinToString { it.id }.ifBlank { "-" }}")
            appendLine("Optional permissions: ${pkg.manifest.optionalPermissions.joinToString { it.id }.ifBlank { "-" }}")
            appendLine("Granted now: ${session?.grantedPermissions()?.joinToString { it.wire }?.ifBlank { "-" } ?: "-"}")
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

        override fun onSecurityNotice(notice: SecurityNotice) {
            runOnUiThread {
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

    private inner class AndroidHostServices : HostServices {

        override fun openDocument(requestId: Any, mimeTypes: List<String>): Boolean {
            if (pendingDocument != null) return false
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = if (mimeTypes.size == 1) mimeTypes[0] else "*/*"
                if (mimeTypes.isNotEmpty()) {
                    putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes.toTypedArray())
                }
            }
            return try {
                pendingDocument = PendingDocument(
                    requestId,
                    "open",
                    mimeTypes.firstOrNull() ?: "application/octet-stream",
                    null,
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
            if (pendingDocument != null) return false
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = mimeType
                putExtra(Intent.EXTRA_TITLE, suggestedName)
            }
            return try {
                pendingDocument = PendingDocument(requestId, "save", mimeType, text)
                @Suppress("DEPRECATION")
                startActivityForResult(intent, REQ_DOCUMENT_SAVE)
                true
            } catch (_: Exception) {
                pendingDocument = null
                false
            }
        }

        override fun haptic(effect: HapticEffect): Boolean {
            if (session?.isActive() != true) return false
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
            if (session?.isActive() != true) return false
            val clipboard = getSystemService(ClipboardManager::class.java) ?: return false
            clipboard.setPrimaryClip(ClipData.newPlainText("W2IN", text))
            return true
        }

        override fun shareText(text: String, subject: String?): Boolean {
            if (session?.isActive() != true) return false
            val preview = if (text.length > 500) text.take(500) + "…" else text
            AlertDialog.Builder(this@MainActivity)
                .setTitle("Share from W2IN")
                .setMessage(preview)
                .setPositiveButton("Share") { _, _ ->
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
        if (!::statusView.isInitialized) return
        val pkg = installed
        val state = session?.transportState() ?: TransportState.DISCONNECTED
        val web = if (session?.isWebReady() == true) "ready" else "waiting"
        val active = if (session?.isActive() == true) "active" else "inactive"
        val grantedCount = session?.grantedPermissions()?.size ?: pkg?.let { grantedPermissions(it).size } ?: 0
        statusView.text = buildString {
            append(pkg?.let { "${it.identity.name} ${it.identity.version}" } ?: "no package")
            append("  |  TCP $state")
            append("  |  web $web")
            append("  |  $active")
            append("  |  granted $grantedCount")
        }
        if (::connectButton.isInitialized) {
            connectButton.text = when (state) {
                TransportState.CONNECTED, TransportState.CONNECTING -> "Disconnect"
                TransportState.DISCONNECTED -> "Connect"
            }
        }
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

    private fun bridgeUnavailable(): org.json.JSONObject = org.json.JSONObject()
        .put("ok", false)
        .put(
            "error",
            org.json.JSONObject().put("code", "NOT_ACTIVE").put("message", "no session"),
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
