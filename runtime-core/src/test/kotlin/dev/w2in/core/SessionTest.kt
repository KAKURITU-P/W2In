package dev.w2in.core

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionTest {

    private class FakeTransport(
        var connected: Boolean = true,
        override val kind: String = "fake",
    ) : InputTransport {
        val events = ArrayList<InputEvent>()
        val operations = ArrayList<String>()
        override var state: TransportState =
            if (connected) TransportState.CONNECTED else TransportState.DISCONNECTED
            private set
        private var listener: InputTransport.Listener? = null

        override fun start(listener: InputTransport.Listener) {
            this.listener = listener
        }

        override fun stop() {
            operations += "stop"
            state = TransportState.DISCONNECTED
        }

        override fun send(event: InputEvent): Boolean {
            if (!connected) return false
            operations += "send"
            events += event
            return true
        }

        override fun flush(timeoutMs: Long): Boolean {
            operations += "flush"
            return true
        }

        fun emitConfig(config: DisplayConfig) {
            listener?.onConfig(config)
        }

        fun emitDisconnect() {
            state = TransportState.DISCONNECTED
            listener?.onState(TransportState.DISCONNECTED, "test")
        }
    }

    private class FakeStorage : PackageStorage {
        val values = LinkedHashMap<String, String>()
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

    private class RecordingListener : W2inSession.Listener {
        val messages = ArrayList<JSONObject>()
        val notices = ArrayList<SecurityNotice>()
        override fun toWeb(message: JSONObject) {
            messages += message
        }
        override fun onTransportState(state: TransportState, detail: String?) = Unit
        override fun onLog(level: String, message: String) = Unit
        override fun onSecurityNotice(notice: SecurityNotice) {
            notices += notice
        }
    }

    private val identity = PackageIdentity(
        id = "dev.w2in.test",
        name = "Test",
        version = "1.0.0",
        publisherId = null,
        publisherName = null,
        manifestSha256 = "a".repeat(64),
        packageSha256 = "b".repeat(64),
        signatureVerified = false,
        signerKeyId = null,
    )

    private val viewport = Viewport(400, 800, 2.625, 420, "portrait", 0)

    private fun declarations(
        permissions: List<W2inPermission> = W2inPermission.all,
        required: Boolean = true,
    ): List<PermissionRequest> = permissions.map {
        PermissionRequest(it, required, "test reason for ${it.wire}")
    }

    private fun session(
        granted: Set<W2inPermission> = W2inPermission.all.toSet(),
        declared: List<PermissionRequest> = declarations(),
        transport: FakeTransport = FakeTransport(),
        listener: RecordingListener = RecordingListener(),
        storage: FakeStorage = FakeStorage(),
    ): Triple<W2inSession, FakeTransport, RecordingListener> {
        val session = W2inSession(
            identity = identity,
            declaredPermissions = declared,
            approvedPermissions = granted,
            transport = transport,
            storage = storage,
            listener = listener,
            initialViewport = viewport,
        )
        return Triple(session, transport, listener)
    }

    private fun hello(session: W2inSession) {
        val response = session.handleWebMessage("""{"v":1,"type":"client.hello","protocolVersion":1}""")
        assertTrue(response.getBoolean("ok"))
    }

    private fun error(response: JSONObject): JSONObject = response.getJSONObject("error")

    @Test
    fun requiresHandshakeBeforeInput() {
        val (session, transport, _) = session()
        val response = session.handleWebMessage("""{"v":1,"type":"key.down","code":30}""")
        assertFalse(response.getBoolean("ok"))
        assertEquals("handshake_required", error(response).getString("code"))
        assertTrue(transport.events.isEmpty())
    }

    @Test
    fun sendsKeyDownAndUp() {
        val (session, transport, _) = session()
        hello(session)
        assertTrue(session.handleWebMessage("""{"v":1,"type":"key.down","code":30}""").getBoolean("ok"))
        assertTrue(session.handleWebMessage("""{"v":1,"type":"key.up","code":30}""").getBoolean("ok"))
        assertEquals(
            listOf(InputEvent.Key(30, true, false), InputEvent.Key(30, false, false)),
            transport.events,
        )
    }

    @Test
    fun supportsSimultaneousModifiersAndKeys() {
        val (session, transport, _) = session()
        hello(session)
        session.handleWebMessage("""{"v":1,"type":"key.down","code":29}""")
        session.handleWebMessage("""{"v":1,"type":"key.down","code":42}""")
        session.handleWebMessage("""{"v":1,"type":"key.down","code":30}""")
        session.handleWebMessage("""{"v":1,"type":"key.up","code":30}""")
        session.handleWebMessage("""{"v":1,"type":"key.up","code":42}""")
        session.handleWebMessage("""{"v":1,"type":"key.up","code":29}""")
        assertEquals(
            listOf(
                InputEvent.Key(29, true, false),
                InputEvent.Key(42, true, false),
                InputEvent.Key(30, true, false),
                InputEvent.Key(30, false, false),
                InputEvent.Key(42, false, false),
                InputEvent.Key(29, false, false),
            ),
            transport.events,
        )
    }

    @Test
    fun rejectsUndeclaredPermissionWithoutForwardingInput() {
        val declared = declarations(listOf(W2inPermission.INPUT_POINTER))
        val (session, transport, listener) = session(
            granted = W2inPermission.all.toSet(),
            declared = declared,
        )
        hello(session)
        val response = session.handleWebMessage("""{"v":1,"type":"key.down","code":30}""")
        assertFalse(response.getBoolean("ok"))
        assertEquals("PERMISSION_NOT_DECLARED", error(response).getString("code"))
        assertEquals("input.keyboard", error(response).getString("permission"))
        assertTrue(transport.events.isEmpty())
        assertEquals(SecurityNoticeKind.UNDECLARED_CAPABILITY, listener.notices.single().kind)
    }

    @Test
    fun deniesDeclaredPermissionThatIsNotGranted() {
        val (session, transport, listener) = session(granted = setOf(W2inPermission.INPUT_POINTER))
        hello(session)
        val response = session.handleWebMessage("""{"v":1,"type":"key.down","code":30}""")
        assertFalse(response.getBoolean("ok"))
        assertEquals("PERMISSION_DENIED", error(response).getString("code"))
        assertEquals("input.keyboard", error(response).getString("permission"))
        assertTrue(transport.events.isEmpty())
        assertEquals(SecurityNoticeKind.DECLARED_BUT_DENIED, listener.notices.single().kind)
        assertTrue(listener.messages.any { it.optString("type") == "error" })
    }

    @Test
    fun revokedPermissionIsReportedAndHeldInputIsReleased() {
        val (session, transport, listener) = session()
        hello(session)
        session.handleWebMessage("""{"v":1,"type":"key.down","code":30}""")
        transport.events.clear()

        session.updateGrants(setOf(W2inPermission.INPUT_POINTER))
        assertEquals(listOf(InputEvent.Key(30, false, false)), transport.events)

        val response = session.handleWebMessage("""{"v":1,"type":"key.down","code":31}""")
        assertFalse(response.getBoolean("ok"))
        assertEquals("PERMISSION_REVOKED", error(response).getString("code"))
        assertEquals(SecurityNoticeKind.REVOKED, listener.notices.last().kind)
        assertTrue(transport.events.none { it is InputEvent.Key && it.scancode == 31 })
    }

    @Test
    fun backgroundSessionRejectsInputUntilForeground() {
        val (session, transport, _) = session()
        hello(session)
        session.setForeground(false)
        val response = session.handleWebMessage("""{"v":1,"type":"key.down","code":30}""")
        assertFalse(response.getBoolean("ok"))
        assertEquals("NOT_ACTIVE", error(response).getString("code"))
        assertTrue(transport.events.isEmpty())

        session.setForeground(true)
        assertTrue(session.handleWebMessage("""{"v":1,"type":"key.down","code":30}""").getBoolean("ok"))
    }

    @Test
    fun goodbyeRevokesExecutionAuthorization() {
        val (session, transport, _) = session()
        hello(session)
        session.handleWebMessage("""{"v":1,"type":"client.bye"}""")
        val response = session.handleWebMessage("""{"v":1,"type":"key.down","code":30}""")
        assertFalse(response.getBoolean("ok"))
        assertEquals("handshake_required", error(response).getString("code"))
        assertTrue(transport.events.isEmpty())
    }

    @Test
    fun validatesScancodesAndDeltas() {
        val (session, transport, _) = session()
        hello(session)
        val scancode = error(session.handleWebMessage("""{"v":1,"type":"key.down","code":128}"""))
        assertEquals("INVALID_ARGUMENT", scancode.getString("code"))
        assertEquals("invalid_scancode", scancode.getString("detail"))

        val button = error(
            session.handleWebMessage("""{"v":1,"type":"pointer.button","button":"middle","down":true}"""),
        )
        assertEquals("INVALID_ARGUMENT", button.getString("code"))
        assertEquals("invalid_button", button.getString("detail"))

        val delta = error(
            session.handleWebMessage("""{"v":1,"type":"pointer.move","dx":100000,"dy":0}"""),
        )
        assertEquals("INVALID_ARGUMENT", delta.getString("code"))
        assertEquals("invalid_delta", delta.getString("detail"))
        assertTrue(transport.events.isEmpty())
    }

    @Test
    fun rejectsOversizedAndMalformedMessages() {
        val (session, _, _) = session()
        val huge = """{"v":1,"type":"text","text":"${"a".repeat(W2in.MAX_WEB_MESSAGE_BYTES)}"}"""
        assertEquals(
            "message_too_large",
            error(session.handleWebMessage(huge)).getString("code"),
        )
        assertEquals(
            "invalid_json",
            error(session.handleWebMessage("not json")).getString("code"),
        )
    }

    @Test
    fun releasesHeldInputOnStop() {
        val (session, transport, _) = session()
        hello(session)
        session.handleWebMessage("""{"v":1,"type":"key.down","code":29}""")
        session.handleWebMessage("""{"v":1,"type":"key.down","code":30}""")
        session.handleWebMessage("""{"v":1,"type":"pointer.button","button":"left","down":true}""")
        session.stop("test")
        assertEquals(
            listOf(
                InputEvent.Key(29, true, false),
                InputEvent.Key(30, true, false),
                InputEvent.PointerButtonEvent(PointerButton.LEFT, true),
                InputEvent.Key(30, false, false),
                InputEvent.Key(29, false, false),
                InputEvent.PointerButtonEvent(PointerButton.LEFT, false),
            ),
            transport.events,
        )
    }

    @Test
    fun flushesReleasedInputBeforeDisconnecting() {
        val (session, transport, _) = session()
        hello(session)
        session.handleWebMessage("""{"v":1,"type":"key.down","code":30}""")
        session.handleWebMessage("""{"v":1,"type":"pointer.button","button":"left","down":true}""")
        transport.operations.clear()

        assertTrue(
            session.handleWebMessage("""{"v":1,"type":"session.disconnect"}""").getBoolean("ok"),
        )

        assertEquals(
            listOf(
                InputEvent.Key(30, false, false),
                InputEvent.PointerButtonEvent(PointerButton.LEFT, false),
                InputEvent.Disconnect,
            ),
            transport.events.takeLast(3),
        )
        assertEquals(listOf("send", "send", "send", "flush", "stop"), transport.operations)
        assertTrue(transport.state == TransportState.DISCONNECTED)
    }

    @Test
    fun rollsBackLedgerWhenTransportIsNotConnected() {
        val transport = FakeTransport(connected = false)
        val (session, _, _) = session(transport = transport)
        hello(session)
        val response = session.handleWebMessage("""{"v":1,"type":"key.down","code":30}""")
        assertFalse(response.getBoolean("ok"))
        assertEquals("NOT_CONNECTED", error(response).getString("code"))
        assertEquals("transport_unavailable", error(response).getString("detail"))
        assertTrue(transport.events.isEmpty())

        // Reconnecting must not replay a key that was never delivered.
        transport.connected = true
        session.reconnect()
        assertTrue(transport.events.isEmpty())
    }

    @Test
    fun transportLossDiscardsLedgerAndReportsIt() {
        val (session, transport, listener) = session()
        session.start()
        hello(session)
        session.handleWebMessage("""{"v":1,"type":"key.down","code":30}""")
        transport.emitDisconnect()
        val released = listener.messages.last { it.optString("type") == "input.released" }
        assertEquals("transport.disconnected", released.getString("reason"))
        assertEquals(1, released.getInt("count"))
        assertEquals(0, released.getInt("sent"))
        session.reconnect()
        assertTrue(transport.events.none { it is InputEvent.Key && !it.down })
    }

    @Test
    fun storageRoundTripAndLimits() {
        val storage = FakeStorage()
        val (session, _, listener) = session(storage = storage)
        hello(session)
        assertTrue(
            session.handleWebMessage(
                """{"v":1,"type":"storage.set","requestId":1,"key":"preset","value":"値"}""",
            ).getBoolean("ok"),
        )
        assertEquals("値", storage.get("preset"))
        assertTrue(
            session.handleWebMessage(
                """{"v":1,"type":"storage.get","requestId":2,"key":"preset"}""",
            ).getBoolean("ok"),
        )
        val value = listener.messages.last { it.optString("type") == "storage.value" }
        assertEquals("値", value.getString("value"))

        val invalidKey = error(
            session.handleWebMessage(
                """{"v":1,"type":"storage.get","requestId":3,"key":"../x"}""",
            ),
        )
        assertEquals("INVALID_ARGUMENT", invalidKey.getString("code"))
        assertEquals("invalid_storage_key", invalidKey.getString("detail"))
    }

    @Test
    fun displayInfoIsGatedButViewportStaysAvailable() {
        val (session, transport, listener) = session(
            granted = W2inPermission.all.toSet() - W2inPermission.DISPLAY_INFO,
        )
        session.start()
        hello(session)
        transport.emitConfig(DisplayConfig(uiLanguage = "ja", theme = "dark"))
        val ready = listener.messages.first { it.optString("type") == "session.ready" }
        assertFalse(ready.has("display"))
        assertNotNull(ready.getJSONObject("viewport"))
        assertTrue(listener.messages.none { it.optString("type") == "display.config" })

        session.updateGrants(W2inPermission.all.toSet())
        assertTrue(listener.messages.any { it.optString("type") == "display.config" })
    }

    @Test
    fun reportsSessionSnapshot() {
        val (session, transport, _) = session()
        session.start()
        hello(session)
        transport.emitConfig(
            DisplayConfig(
                uiLanguage = "ja",
                keyboardLayout = "jis",
                theme = "dark",
                cursorSpeed = 1.5,
                scrollSpeed = 2.0,
                naturalScroll = true,
                scrollInertia = true,
            ),
        )
        val snapshot = session.snapshot()
        assertEquals(W2in.PROTOCOL_VERSION, snapshot.getInt("protocolVersion"))
        assertEquals("dev.w2in.test", snapshot.getJSONObject("package").getString("id"))
        assertEquals("b".repeat(64), snapshot.getJSONObject("package").getString("packageSha256"))
        assertEquals("ja", snapshot.getJSONObject("display").getString("uiLanguage"))
        assertNotNull(snapshot.getJSONArray("permissions"))
        assertEquals(
            JSONArray(W2inPermission.all.map { it.wire }.sorted()).toString(),
            snapshot.getJSONArray("permissions").toString(),
        )
        assertEquals(
            W2inPermission.all.size,
            snapshot.getJSONArray("permissionDetails").length(),
        )
    }
}
