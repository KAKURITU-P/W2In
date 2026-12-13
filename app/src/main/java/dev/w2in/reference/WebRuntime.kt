package dev.w2in.reference

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.net.Uri
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.net.URLDecoder

/**
 * パッケージ HTML を WebView に閉じ込めて実行する。
 *
 * セキュリティ境界:
 * - 読み込み元は https://w2in.local/ のみ。外部 URL への遷移は拒否。
 * - パッケージ外のファイルは配信しない（canonical path 検証）。
 * - ネットワーク読み込みを禁止し、CSP で connect-src を 'none' にする。
 * - JavaScript bridge は入力メッセージ 1 種類だけ。ネイティブ API は公開しない。
 */
class WebRuntime(
    private val activity: Activity,
    private val webView: WebView,
    private val bridgeHandler: (String) -> JSONObject,
    private val onLog: (level: String, message: String) -> Unit,
) {
    private var packageDirectory: File? = null
    private var entryPath: String = ""
    private var destroyed = false
    private var pageReadyCallback: (() -> Unit)? = null

    private val sdkScript: String by lazy {
        activity.assets.open("w2in-sdk.js").use { String(it.readBytes(), Charsets.UTF_8) }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun configure() {
        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.allowFileAccessFromFileURLs = false
        settings.allowUniversalAccessFromFileURLs = false
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.setSupportMultipleWindows(false)
        settings.setGeolocationEnabled(false)
        settings.saveFormData = false
        settings.savePassword = false
        settings.cacheMode = WebSettings.LOAD_NO_CACHE
        settings.setBlockNetworkLoads(true)
        settings.mediaPlaybackRequiresUserGesture = true
        settings.textZoom = 100
        settings.builtInZoomControls = false
        settings.displayZoomControls = false
        // Older WebView versions may ignore some of the above; navigation and CSP are the
        // enforcing layers, so no package content is allowed to reach the network.

        CookieManager.getInstance().setAcceptCookie(false)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false)

        webView.setBackgroundColor(0xFF101418.toInt())
        webView.overScrollMode = View.OVER_SCROLL_NEVER
        webView.isVerticalScrollBarEnabled = false
        webView.addJavascriptInterface(Bridge(), "W2INNative")
        webView.webViewClient = RuntimeClient()
        webView.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(
                view: WebView,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: android.os.Message,
            ): Boolean = false

            override fun onConsoleMessage(message: android.webkit.ConsoleMessage): Boolean {
                onLog("console", "${message.message()} (${message.lineNumber()})")
                return true
            }
        }
        if (BuildConfig.DEBUG) {
            WebView.setWebContentsDebuggingEnabled(true)
        }
    }

    fun load(installed: PackageStore.Installed, onPageReady: () -> Unit) {
        packageDirectory = installed.directory
        entryPath = installed.manifest.entry
        pageReadyCallback = onPageReady
        val url = "$ORIGIN/$entryPath"
        onLog("info", "loading $url")
        webView.loadUrl(url)
    }

    fun sendToWeb(json: String) {
        if (destroyed) return
        activity.runOnUiThread {
            if (destroyed) return@runOnUiThread
            val quoted = JSONObject.quote(json)
            webView.evaluateJavascript(
                "window.W2IN && window.W2IN._native($quoted)",
                null,
            )
        }
    }

    fun evaluate(script: String) {
        if (destroyed) return
        activity.runOnUiThread {
            if (!destroyed) webView.evaluateJavascript(script, null)
        }
    }

    /** Reload 時に WebView を破棄せず、古いページと bridge だけを切り離す。 */
    fun stopPage() {
        if (destroyed) return
        destroyed = true
        try {
            webView.removeJavascriptInterface("W2INNative")
            webView.stopLoading()
            webView.loadUrl("about:blank")
        } catch (_: Exception) {
        }
    }

    fun destroy() {
        if (destroyed) return
        destroyed = true
        try {
            webView.removeJavascriptInterface("W2INNative")
            webView.stopLoading()
            webView.loadUrl("about:blank")
            webView.clearHistory()
            webView.clearCache(true)
            webView.destroy()
        } catch (_: Exception) {
        }
    }

    private inner class Bridge {
        @JavascriptInterface
        fun post(message: String): String {
            return try {
                bridgeHandler(message).toString()
            } catch (e: Exception) {
                JSONObject()
                    .put("ok", false)
                    .put(
                        "error",
                        JSONObject()
                            .put("code", "bridge_error")
                            .put("message", e.javaClass.simpleName),
                    )
                    .toString()
            }
        }

        @JavascriptInterface
        fun log(message: String) {
            val safe = message.take(500)
            onLog("web", safe)
        }
    }

    private inner class RuntimeClient : WebViewClient() {
        override fun shouldInterceptRequest(
            view: WebView,
            request: WebResourceRequest,
        ): WebResourceResponse? {
            val url = request.url ?: return blocked("bad request")
            if (url.scheme != "https" || url.host != HOST) {
                onLog("warn", "blocked request: ${url.scheme}://${url.host}")
                return blocked("external network is disabled")
            }

            val decoded = try {
                URLDecoder.decode(url.encodedPath ?: "/", "UTF-8")
            } catch (_: Exception) {
                return blocked("bad path")
            }

            if (decoded == "/__w2in/sdk.js") {
                return response(
                    "application/javascript",
                    sdkScript.toByteArray(Charsets.UTF_8),
                    csp = false,
                )
            }

            val dir = packageDirectory ?: return blocked("no package")
            val relative = when {
                decoded == "/" || decoded.isEmpty() -> entryPath
                else -> decoded.removePrefix("/")
            }
            if (relative.isEmpty() || relative.contains('\\') || relative.split('/').any { it == ".." || it == "." }) {
                return blocked("unsafe path")
            }

            val contentRoot = File(dir, "content").canonicalFile
            val file = File(contentRoot, relative.removePrefix("content/")).canonicalFile
            if (!file.path.startsWith(contentRoot.path + File.separator) || !file.isFile) {
                return notFound()
            }

            return try {
                response(mimeOf(file.name), file.readBytes(), csp = file.name.endsWith(".html"))
            } catch (_: Exception) {
                notFound()
            }
        }

        override fun shouldOverrideUrlLoading(
            view: WebView,
            request: WebResourceRequest,
        ): Boolean {
            val url: Uri = request.url
            if (url.scheme == "https" && url.host == HOST) return false
            onLog("warn", "blocked navigation: ${url.scheme}://${url.host}")
            return true
        }

        override fun onPageFinished(view: WebView, url: String) {
            if (destroyed) return
            view.evaluateJavascript("(typeof window.W2IN !== 'undefined')") { present ->
                if (present != "true") {
                    view.evaluateJavascript(sdkScript, null)
                }
                pageReadyCallback?.invoke()
            }
        }
    }

    private fun response(
        mime: String,
        bytes: ByteArray,
        csp: Boolean,
    ): WebResourceResponse {
        val headers = LinkedHashMap<String, String>()
        headers["Cache-Control"] = "no-store"
        headers["X-Content-Type-Options"] = "nosniff"
        if (csp) {
            headers["Content-Security-Policy"] =
                "default-src 'self'; " +
                "script-src 'self' 'unsafe-inline'; " +
                "style-src 'self' 'unsafe-inline'; " +
                "img-src 'self' data:; " +
                "font-src 'self' data:; " +
                "connect-src 'none'; " +
                "media-src 'none'; " +
                "object-src 'none'; " +
                "frame-src 'none'; " +
                "base-uri 'none'; " +
                "form-action 'none'"
        }
        return WebResourceResponse(mime, "UTF-8", ByteArrayInputStream(bytes)).apply {
            setResponseHeaders(headers)
        }
    }

    private fun blocked(reason: String): WebResourceResponse {
        onLog("warn", "blocked: $reason")
        return WebResourceResponse(
            "text/plain",
            "UTF-8",
            403,
            "Blocked",
            mapOf("Cache-Control" to "no-store"),
            ByteArrayInputStream(reason.toByteArray(Charsets.UTF_8)),
        )
    }

    private fun notFound(): WebResourceResponse = WebResourceResponse(
        "text/plain",
        "UTF-8",
        404,
        "Not Found",
        mapOf("Cache-Control" to "no-store"),
        ByteArrayInputStream(ByteArray(0)),
    )

    private fun mimeOf(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "html", "htm" -> "text/html"
        "js", "mjs" -> "application/javascript"
        "css" -> "text/css"
        "json" -> "application/json"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "gif" -> "image/gif"
        "svg" -> "image/svg+xml"
        "webp" -> "image/webp"
        "woff" -> "font/woff"
        "woff2" -> "font/woff2"
        "ttf" -> "font/ttf"
        "ico" -> "image/x-icon"
        "txt" -> "text/plain"
        else -> "application/octet-stream"
    }

    companion object {
        const val HOST = "w2in.local"
        const val ORIGIN = "https://$HOST"
    }
}
