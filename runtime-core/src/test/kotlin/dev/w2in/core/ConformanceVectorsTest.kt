package dev.w2in.core

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Runs the runtime-level W2IN conformance vectors.
 *
 * Schema-level vectors are run by tools/run_conformance.py. The case files are
 * under conformance/. Gradle runs tests with the module directory as the
 * working directory, so the default path is ../conformance. Override with
 * -Dw2in.conformance.dir=<path>.
 */
class ConformanceVectorsTest {

    private class FakeTransport : InputTransport {
        override val kind: String = "fake"
        override var state: TransportState = TransportState.CONNECTED
        private var listener: InputTransport.Listener? = null
        override fun start(listener: InputTransport.Listener) {
            this.listener = listener
        }
        override fun stop() {
            state = TransportState.DISCONNECTED
        }
        override fun send(event: InputEvent): Boolean = state == TransportState.CONNECTED
        override fun flush(timeoutMs: Long): Boolean = true
        fun emitState(state: TransportState, detail: String?) {
            this.state = state
            listener?.onState(state, detail)
        }
        fun emitConfig(config: DisplayConfig) {
            listener?.onConfig(config)
        }
    }

    private class FakeStorage : PackageStorage {
        private val values = LinkedHashMap<String, String>()
        override fun get(key: String): String? = values[key]
        override fun put(key: String, value: String): Boolean {
            values[key] = value
            return true
        }
        override fun remove(key: String) {
            values.remove(key)
        }
        override fun snapshot(): Map<String, String> = values.toMap()
    }

    private class FakeHostServices : HostServices {
        override fun openDocument(requestId: Any, mimeTypes: List<String>): Boolean = true
        override fun saveDocument(
            requestId: Any,
            suggestedName: String,
            mimeType: String,
            text: String,
        ): Boolean = true
        override fun haptic(effect: HapticEffect): Boolean = true
        override fun writeClipboard(text: String): Boolean = true
        override fun shareText(text: String, subject: String?): Boolean = true
    }

    private class SilentListener : W2inSession.Listener {
        override fun toWeb(message: JSONObject) = Unit
        override fun onTransportState(state: TransportState, detail: String?) = Unit
        override fun onLog(level: String, message: String) = Unit
    }

    private class RecordingListener : W2inSession.Listener {
        val messages = ArrayList<JSONObject>()
        override fun toWeb(message: JSONObject) {
            messages += message
        }
        override fun onTransportState(state: TransportState, detail: String?) = Unit
        override fun onLog(level: String, message: String) = Unit
        fun last(type: String): JSONObject = messages.last { it.getString("type") == type }
    }

    private val identity = PackageIdentity(
        id = "dev.w2in.conformance",
        name = "Conformance",
        version = "1.0.0",
        publisherId = null,
        publisherName = null,
        manifestSha256 = "a".repeat(64),
        packageSha256 = "b".repeat(64),
        signatureVerified = false,
        signerKeyId = null,
    )

    private val viewport = Viewport(400, 800, 2.625, 420, "portrait", 0)

    private fun conformanceDir(): File =
        System.getProperty("w2in.conformance.dir")?.let { File(it) }
            ?: File("../conformance").canonicalFile

    private fun cases(name: String): JSONArray =
        JSONObject(File(conformanceDir(), name).readText(Charsets.UTF_8)).getJSONArray("cases")

    private fun permissions(case: JSONObject, field: String, fallback: Set<W2inPermission>): Set<W2inPermission> {
        if (!case.has(field)) return fallback
        val array = case.getJSONArray(field)
        return (0 until array.length()).map { wire ->
            W2inPermission.fromWire(array.getString(wire))
                ?: throw IllegalArgumentException("unknown permission in vector: $wire")
        }.toSet()
    }

    @Test
    fun manifestVectors() {
        val cases = cases("manifest/cases.json")
        for (index in 0 until cases.length()) {
            val case = cases.getJSONObject(index)
            val bytes = case.getJSONObject("manifest").toString().toByteArray(Charsets.UTF_8)
            val accepted = try {
                ManifestParser.parse(bytes)
                true
            } catch (_: PackageFormatException) {
                false
            }
            val expected = if (case.has("runtimeValid")) {
                case.getBoolean("runtimeValid")
            } else {
                case.getBoolean("valid")
            }
            assertEquals(case.getString("id"), expected, accepted)
        }
    }

    @Test
    fun clientProtocolVectors() {
        val cases = cases("protocol/cases.json")
        var ran = 0
        for (index in 0 until cases.length()) {
            val case = cases.getJSONObject(index)
            if (case.optString("direction") != "client" || !case.has("expect")) continue
            val declared = permissions(case, "declared", W2inPermission.all.toSet())
            val granted = permissions(case, "granted", declared)
            val session = W2inSession(
                identity = identity,
                declaredPermissions = declared.map { PermissionRequest(it, true, "conformance") },
                approvedPermissions = granted,
                transport = FakeTransport(),
                storage = FakeStorage(),
                hostServices = FakeHostServices(),
                listener = SilentListener(),
                initialViewport = viewport,
            )
            val hello = session.handleWebMessage(
                """{"v":1,"type":"client.hello","protocolVersion":1}""",
            )
            assertTrue("hello for ${case.getString("id")}", hello.getBoolean("ok"))

            val response = session.handleWebMessage(case.getJSONObject("message").toString())
            val expect = case.getJSONObject("expect")
            assertEquals(case.getString("id"), expect.getBoolean("ok"), response.getBoolean("ok"))
            if (!expect.getBoolean("ok")) {
                val error = response.getJSONObject("error")
                assertEquals(case.getString("id"), expect.getString("code"), error.getString("code"))
                if (expect.has("detail")) {
                    assertEquals(case.getString("id"), expect.getString("detail"), error.optString("detail"))
                }
            }
            ran++
        }
        assertTrue("no client conformance vectors were run", ran > 0)
    }

    @Test
    fun outboundControlMessagesStayWithin16KiB() {
        val transport = FakeTransport()
        val listener = RecordingListener()
        val declared = W2inPermission.all.map { PermissionRequest(it, true, "r".repeat(280)) }
        val session = W2inSession(
            identity = identity,
            declaredPermissions = declared,
            approvedPermissions = W2inPermission.all.toSet(),
            transport = transport,
            storage = FakeStorage(),
            hostServices = FakeHostServices(),
            listener = listener,
            initialViewport = viewport,
        )

        val capabilities = (0 until 150).joinToString(",") { "\"cap-$it-${"x".repeat(60)}\"" }
        val hello = """{"v":1,"type":"client.hello","protocolVersion":1,"capabilities":[$capabilities]}"""
        assertTrue(
            "the hello itself must fit the inbound limit",
            hello.toByteArray(Charsets.UTF_8).size < 16 * 1024,
        )
        assertTrue(session.handleWebMessage(hello).getBoolean("ok"))

        transport.emitConfig(
            DisplayConfig(
                uiLanguage = "u".repeat(10_000),
                keyboardLayout = "k".repeat(10_000),
                theme = "t".repeat(10_000),
            ),
        )
        transport.emitState(TransportState.CONNECTED, "d".repeat(10_000))

        val maxRequestId = "m".repeat(W2in.MAX_REQUEST_ID_CHARS)
        val accepted = session.handleWebMessage(
            """{"v":1,"type":"storage.set","requestId":"$maxRequestId","key":"k","value":"v"}""",
        )
        assertTrue(accepted.getBoolean("ok"))
        assertEquals(maxRequestId, listener.last("storage.ack").getString("requestId"))

        val longRequestId = "r".repeat(W2in.MAX_REQUEST_ID_CHARS + 1)
        val rejected = session.handleWebMessage(
            """{"v":1,"type":"storage.get","requestId":"$longRequestId","key":"k"}""",
        )
        assertFalse(rejected.getBoolean("ok"))
        assertEquals("INVALID_ARGUMENT", rejected.getJSONObject("error").getString("code"))
        assertEquals("invalid_request_id", rejected.getJSONObject("error").getString("detail"))

        val controlTypes = setOf(
            "session.ready", "display.config", "transport.state",
            "permissions.changed", "error", "pong", "input.released", "storage.ack",
        )
        for (message in listener.messages) {
            if (message.getString("type") !in controlTypes) continue
            val json = message.toString()
            val bytes = json.toByteArray(Charsets.UTF_8).size
            assertTrue("${message.getString("type")} is $bytes bytes", bytes <= 16 * 1024)
            // The reference runtime embeds the JSON in a JavaScript string.
            val js = "window.W2IN && window.W2IN._native(${JSONObject.quote(json)})"
                .toByteArray(Charsets.UTF_8).size
            assertTrue("${message.getString("type")} JS source is $js bytes", js <= 64 * 1024)
        }
        val ready = listener.last("session.ready")
        assertTrue(
            ready.getJSONObject("client").getJSONArray("requestedCapabilities").length() <=
                W2in.MAX_ECHOED_CLIENT_CAPABILITIES,
        )
    }
}
