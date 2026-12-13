package dev.w2in.core

import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.UUID

class SessionException(
    val code: String,
    message: String,
    val requestId: Any? = null,
) : Exception(message)

/**
 * トランスポート非依存の W2IN セッション。
 *
 * - WebView / SDK からのメッセージを検証し、権限と押下台帳を適用する。
 * - 実際の入力送出は [InputTransport] に委譲する（Beta では LegacyTcpTransport）。
 * - RDP 資格情報には一切触れない。Display の設定は config として受け取るだけ。
 */
class W2inSession(
    private val identity: PackageIdentity,
    requestedPermissions: Set<W2inPermission>,
    grantedPermissions: Set<W2inPermission>,
    private val transport: InputTransport,
    private val storage: PackageStorage,
    private val listener: Listener,
    initialViewport: Viewport,
    private val nowNanos: () -> Long = System::nanoTime,
) {
    interface Listener {
        /** WebView へ渡す native→web イベント。UI スレッドで実行されることは保証しない。 */
        fun toWeb(message: JSONObject)
        fun onTransportState(state: TransportState, detail: String?)
        fun onLog(level: String, message: String)
    }

    private val sessionId: String = UUID.randomUUID().toString()
    private val requested: Set<W2inPermission> = requestedPermissions.toSet()
    private val granted: Set<W2inPermission> = grantedPermissions.intersect(requested)
    private val ledger = InputLedger()

    @Volatile
    private var viewport: Viewport = initialViewport

    @Volatile
    private var displayConfig: DisplayConfig? = null

    @Volatile
    private var webReady = false

    @Volatile
    private var stopped = false

    private var tokenBucket = W2in.MESSAGE_BURST.toDouble()
    private var lastRefillNanos = nowNanos()

    private val transportListener = object : InputTransport.Listener {
        override fun onState(state: TransportState, detail: String?) {
            if (state == TransportState.DISCONNECTED) {
                // 送れないので台帳だけ破棄する。再接続時に押下を再生しない（安全側）。
                ledger.clear()
            }
            listener.onTransportState(state, detail)
            emit(
                "transport.state",
                JSONObject()
                    .put("state", state.name.lowercase())
                    .put("kind", transport.kind)
                    .put("detail", detail ?: JSONObject.NULL),
            )
        }

        override fun onConfig(config: DisplayConfig) {
            displayConfig = config
            emit("display.config", configToJson(config))
        }
    }

    fun start() {
        if (stopped) return
        transport.start(transportListener)
        listener.onLog("info", "session started: ${identity.id} ${identity.version}")
    }

    /** ユーザー操作で再接続する。押下状態は解放してから繋ぎ直す。 */
    fun reconnect() {
        if (stopped) return
        releaseAll("reconnect")
        transport.flush(1000)
        transport.start(transportListener)
        transport.retryNow()
    }

    /** セッションと WebView は維持したまま TCP 接続だけを閉じる。 */
    fun disconnectTransport(reason: String) {
        releaseAll(reason)
        transport.flush(1000)
        transport.stop()
    }

    fun isWebReady(): Boolean = webReady

    fun transportState(): TransportState = transport.state

    fun setViewport(next: Viewport) {
        viewport = next
        emit("viewport.changed", viewportToJson(next))
    }

    fun availableCapabilities(): List<String> {
        val supported = Capabilities.native.toSet()
        return requested.map { it.wire }.filter { it in supported }.sorted()
    }

    /** WebView の準備完了時に呼ぶ。client.hello 前でも state を確認できる。 */
    fun snapshot(): JSONObject = sessionReady(JSONObject())

    fun stop(reason: String) {
        if (stopped) return
        stopped = true
        releaseAll(reason)
        transport.flush(1000)
        transport.stop()
        webReady = false
        listener.onLog("info", "session stopped: $reason")
    }

    /** フォーカス喪失・画面離脱・WebView 破棄時に必ず呼ぶ。 */
    fun releaseAll(reason: String): Int {
        val events = synchronized(this) { ledger.releaseEvents() }
        var sent = 0
        for (event in events) {
            if (transport.send(event)) sent++
        }
        if (events.isNotEmpty()) {
            emit(
                "input.released",
                JSONObject()
                    .put("reason", reason)
                    .put("count", events.size)
                    .put("sent", sent),
            )
            listener.onLog("info", "released ${events.size} held inputs ($reason)")
        }
        return events.size
    }

    /**
     * WebView からの 1 メッセージを処理する。
     * 返り値は同期 ack。非同期の結果は native→web イベントで返す。
     */
    fun handleWebMessage(raw: String): JSONObject = synchronized(this) {
        try {
            if (stopped) throw SessionException("session_closed", "session is closed")
            val rawBytes = raw.toByteArray(StandardCharsets.UTF_8)
            if (rawBytes.size > W2in.MAX_WEB_MESSAGE_BYTES) {
                throw SessionException("message_too_large", "message exceeds the size limit")
            }
            if (!consumeToken()) {
                throw SessionException("rate_limited", "too many messages")
            }

            val message = try {
                JSONObject(raw)
            } catch (_: Exception) {
                throw SessionException("invalid_json", "message is not a JSON object")
            }
            val version = message.optInt("v", W2in.PROTOCOL_VERSION)
            if (version != W2in.PROTOCOL_VERSION) {
                throw SessionException(
                    "protocol_version_unsupported",
                    "unsupported message version: $version",
                )
            }
            val type = message.optString("type")
            if (type.isEmpty()) throw SessionException("missing_type", "message.type is required")

            when (type) {
                "client.hello" -> handleHello(message)
                "client.bye" -> releaseAll("client.bye")
                else -> {
                    if (!webReady) {
                        throw SessionException("handshake_required", "send client.hello first")
                    }
                    handleInput(type, message)
                }
            }
            JSONObject().put("ok", true)
        } catch (e: SessionException) {
            val error = JSONObject()
                .put("code", e.code)
                .put("message", e.message ?: e.code)
            if (e.requestId != null) error.put("requestId", e.requestId)
            emit("error", error)
            listener.onLog("warn", "rejected ${e.code}: ${e.message}")
            JSONObject().put("ok", false).put("error", error)
        } catch (e: InputLimitException) {
            val error = JSONObject()
                .put("code", "input_limit")
                .put("message", e.message ?: "input limit reached")
            emit("error", error)
            JSONObject().put("ok", false).put("error", error)
        } catch (e: Exception) {
            val error = JSONObject()
                .put("code", "internal_error")
                .put("message", "internal error")
            listener.onLog("error", "internal error: ${e.javaClass.simpleName}")
            JSONObject().put("ok", false).put("error", error)
        }
    }

    private fun handleHello(message: JSONObject) {
        val version = message.optInt("protocolVersion", -1)
        if (version != W2in.PROTOCOL_VERSION) {
            throw SessionException(
                "protocol_version_unsupported",
                "runtime supports protocol ${W2in.PROTOCOL_VERSION}",
            )
        }
        if (webReady) {
            throw SessionException("handshake_duplicate", "client.hello was already sent")
        }
        webReady = true
        emit("session.ready", sessionReady(message))
        listener.onLog("info", "web client hello accepted")
    }

    private fun sessionReady(hello: JSONObject): JSONObject {
        val body = JSONObject()
            .put("sessionId", sessionId)
            .put("protocolVersion", W2in.PROTOCOL_VERSION)
            .put("specVersion", W2in.SPEC_VERSION)
            .put(
                "package",
                JSONObject()
                    .put("id", identity.id)
                    .put("name", identity.name)
                    .put("version", identity.version)
                    .put("publisherId", identity.publisherId ?: JSONObject.NULL)
                    .put("publisherName", identity.publisherName ?: JSONObject.NULL)
                    .put("manifestSha256", identity.manifestSha256)
                    .put("signatureVerified", identity.signatureVerified)
                    .put("signerKeyId", identity.signerKeyId ?: JSONObject.NULL),
            )
            .put("transport", JSONObject().put("kind", transport.kind).put("state", transport.state.name.lowercase()))
            .put("capabilities", JSONArray(availableCapabilities()))
            .put("permissions", JSONArray(granted.map { it.wire }.sorted()))
            .put("requestedPermissions", JSONArray(requested.map { it.wire }.sorted()))
            .put("viewport", viewportToJson(viewport))
            .put(
                "limits",
                JSONObject()
                    .put("maxMessageBytes", W2in.MAX_WEB_MESSAGE_BYTES)
                    .put("maxHeldKeys", W2in.MAX_HELD_KEYS)
                    .put("maxTextCodePoints", W2in.MAX_TEXT_CODE_POINTS)
                    .put("maxDelta", W2in.MAX_DELTA)
                    .put("maxWheel", W2in.MAX_WHEEL)
                    .put("maxStorageValue", W2in.MAX_STORAGE_VALUE),
            )
            .put("client", JSONObject().put("requestedCapabilities", hello.optJSONArray("capabilities") ?: JSONArray()))
        displayConfig?.let { body.put("display", configToJson(it)) }
        return body
    }

    private fun handleInput(type: String, message: JSONObject) {
        when (type) {
            "key.down" -> {
                requirePermission(W2inPermission.INPUT_KEYBOARD)
                val code = readScanCode(message)
                val extended = message.optBoolean("extended", false)
                if (ledger.keyDown(code, extended)) {
                    if (!transport.send(InputEvent.Key(code, true, extended))) {
                        ledger.keyUp(code, extended)
                        unavailable()
                    }
                }
            }
            "key.up" -> {
                requirePermission(W2inPermission.INPUT_KEYBOARD)
                val code = readScanCode(message)
                val extended = message.optBoolean("extended", false)
                if (ledger.keyUp(code, extended)) {
                    if (!transport.send(InputEvent.Key(code, false, extended))) unavailable()
                }
            }
            "key.tap" -> {
                requirePermission(W2inPermission.INPUT_KEYBOARD)
                val code = readScanCode(message)
                val extended = message.optBoolean("extended", false)
                if (ledger.isKeyHeld(code, extended)) {
                    throw SessionException("key_already_held", "key is already held")
                }
                ledger.keyDown(code, extended)
                if (!transport.send(InputEvent.Key(code, true, extended))) {
                    ledger.keyUp(code, extended)
                    unavailable()
                }
                if (ledger.keyUp(code, extended)) {
                    if (!transport.send(InputEvent.Key(code, false, extended))) unavailable()
                }
            }
            "text" -> {
                requirePermission(W2inPermission.INPUT_KEYBOARD)
                val text = message.optString("text", "")
                if (text.isEmpty()) throw SessionException("empty_text", "text is empty")
                val codePoints = text.codePoints().toArray()
                if (codePoints.size > W2in.MAX_TEXT_CODE_POINTS) {
                    throw SessionException("text_too_long", "text exceeds ${W2in.MAX_TEXT_CODE_POINTS} characters")
                }
                for (codePoint in codePoints) {
                    if (codePoint > 0xFFFF || codePoint < 0x20) {
                        throw SessionException("text_unsupported", "only printable BMP characters are supported")
                    }
                }
                for (codePoint in codePoints) {
                    if (!transport.send(InputEvent.Text(codePoint))) unavailable()
                }
            }
            "pointer.move" -> {
                requirePermission(W2inPermission.INPUT_POINTER)
                val dx = readDelta(message, "dx")
                val dy = readDelta(message, "dy")
                if (!transport.send(InputEvent.PointerMove(dx, dy))) unavailable()
            }
            "pointer.button" -> {
                requirePermission(W2inPermission.INPUT_POINTER)
                val button = readButton(message)
                val down = message.optBoolean("down", false)
                val changed = if (down) ledger.buttonDown(button) else ledger.buttonUp(button)
                if (changed) {
                    if (!transport.send(InputEvent.PointerButtonEvent(button, down))) {
                        if (down) ledger.buttonUp(button)
                        unavailable()
                    }
                }
            }
            "pointer.click" -> {
                requirePermission(W2inPermission.INPUT_POINTER)
                val button = readButton(message)
                if (ledger.isButtonHeld(button)) {
                    throw SessionException("button_already_held", "button is already held")
                }
                if (!transport.send(InputEvent.PointerClick(button))) unavailable()
            }
            "wheel" -> {
                requirePermission(W2inPermission.INPUT_WHEEL)
                val dx = readWheel(message, "dx")
                val dy = readWheel(message, "dy")
                if (!transport.send(InputEvent.Wheel(dx, dy))) unavailable()
            }
            "display.touch" -> {
                requirePermission(W2inPermission.INPUT_DISPLAY_TOUCH)
                val enabled = message.optBoolean("enabled", true)
                if (!transport.send(InputEvent.DisplayTouch(enabled))) unavailable()
            }
            "input.releaseAll" -> releaseAll("web request")
            "session.disconnect" -> {
                requirePermission(W2inPermission.SESSION_DISCONNECT)
                releaseAll("session.disconnect")
                transport.send(InputEvent.Disconnect)
                // 送信キューを閉じる前に release と disconnect を書き切る。
                transport.flush(1000)
                transport.stop()
            }
            "storage.get" -> handleStorageGet(message)
            "storage.set" -> handleStorageSet(message)
            "ping" -> emit("pong", JSONObject().put("t", message.optLong("t", 0L)))
            else -> throw SessionException("unknown_message_type", "unknown message type: $type")
        }
    }

    private fun handleStorageGet(message: JSONObject) {
        requirePermission(W2inPermission.STORAGE_PRESETS)
        val requestId = readRequestId(message)
        val key = readStorageKey(message)
        val value = storage.get(key)
        emit(
            "storage.value",
            JSONObject()
                .put("requestId", requestId)
                .put("key", key)
                .put("value", value ?: JSONObject.NULL),
        )
    }

    private fun handleStorageSet(message: JSONObject) {
        requirePermission(W2inPermission.STORAGE_PRESETS)
        val requestId = readRequestId(message)
        val key = readStorageKey(message)
        val value = message.optString("value", "")
        if (value.toByteArray(StandardCharsets.UTF_8).size > W2in.MAX_STORAGE_VALUE) {
            throw SessionException("storage_value_too_large", "storage value is too large", requestId)
        }
        val ok = storage.put(key, value)
        emit("storage.ack", JSONObject().put("requestId", requestId).put("ok", ok).put("key", key))
        if (!ok) throw SessionException("storage_full", "storage limit reached", requestId)
    }

    private fun readScanCode(message: JSONObject): Int {
        val code = message.optInt("code", -1)
        if (code !in 0..0x7F) throw SessionException("invalid_scancode", "code must be 0..127")
        return code
    }

    private fun readButton(message: JSONObject): PointerButton {
        val wire = message.optString("button", "")
        return PointerButton.fromWire(wire)
            ?: throw SessionException("invalid_button", "button must be left or right")
    }

    private fun readDelta(message: JSONObject, name: String): Int {
        val value = message.optInt(name, Int.MIN_VALUE)
        if (value == Int.MIN_VALUE || kotlin.math.abs(value) > W2in.MAX_DELTA) {
            throw SessionException("invalid_delta", "$name is out of range")
        }
        return value
    }

    private fun readWheel(message: JSONObject, name: String): Int {
        val value = message.optInt(name, Int.MIN_VALUE)
        if (value == Int.MIN_VALUE || kotlin.math.abs(value) > W2in.MAX_WHEEL) {
            throw SessionException("invalid_wheel", "$name is out of range")
        }
        return value
    }

    private fun readRequestId(message: JSONObject): Any {
        return message.opt("requestId")
            ?: throw SessionException("missing_request_id", "requestId is required")
    }

    private fun readStorageKey(message: JSONObject): String {
        val key = message.optString("key", "")
        if (!Regex("^[A-Za-z0-9._-]{1,64}$").matches(key)) {
            throw SessionException("invalid_storage_key", "invalid storage key")
        }
        return key
    }

    private fun requirePermission(permission: W2inPermission) {
        if (permission !in granted) {
            throw SessionException(
                "permission_denied",
                "permission is not granted: ${permission.wire}",
            )
        }
    }

    private fun unavailable() {
        throw SessionException("transport_unavailable", "input transport is not connected")
    }

    private fun consumeToken(): Boolean {
        val now = nowNanos()
        val elapsed = (now - lastRefillNanos).coerceAtLeast(0L) / 1_000_000_000.0
        lastRefillNanos = now
        tokenBucket = (tokenBucket + elapsed * W2in.MESSAGE_RATE_PER_SECOND)
            .coerceAtMost(W2in.MESSAGE_BURST.toDouble())
        if (tokenBucket < 1.0) return false
        tokenBucket -= 1.0
        return true
    }

    private fun emit(type: String, body: JSONObject) {
        val message = JSONObject()
            .put("v", W2in.PROTOCOL_VERSION)
            .put("type", type)
        val keys = body.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            message.put(key, body.get(key))
        }
        listener.toWeb(message)
    }

    private fun configToJson(config: DisplayConfig): JSONObject = JSONObject()
        .put("uiLanguage", config.uiLanguage)
        .put("keyboardLayout", config.keyboardLayout)
        .put("theme", config.theme)
        .put("cursorSpeed", config.cursorSpeed)
        .put("scrollSpeed", config.scrollSpeed)
        .put("naturalScroll", config.naturalScroll)
        .put("scrollInertia", config.scrollInertia)

    private fun viewportToJson(viewport: Viewport): JSONObject = JSONObject()
        .put("widthCss", viewport.widthCss)
        .put("heightCss", viewport.heightCss)
        .put("devicePixelRatio", viewport.devicePixelRatio)
        .put("densityDpi", viewport.densityDpi)
        .put("orientation", viewport.orientation)
        .put("displayId", viewport.displayId)
        .put(
            "insetsCss",
            JSONObject()
                .put("top", viewport.insetTopCss)
                .put("right", viewport.insetRightCss)
                .put("bottom", viewport.insetBottomCss)
                .put("left", viewport.insetLeftCss),
        )
}
