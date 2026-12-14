package dev.w2in.transport.legacy

import dev.w2in.core.DisplayConfig
import dev.w2in.core.InputEvent
import dev.w2in.core.InputTransport
import dev.w2in.core.PointerButton
import dev.w2in.core.TransportState
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Frames are checked against the unmodified WingRDP Display receiver:
 * newline-delimited UTF-8 JSON on 127.0.0.1:3390, one `config` line from the server.
 */
class LegacyTcpTransportTest {

    @Test
    fun sendsExactLegacyFramesAndReadsConfig() {
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val hellos = LinkedBlockingQueue<String>()
        val received = LinkedBlockingQueue<String>()
        val errors = LinkedBlockingQueue<Throwable>()

        val serverThread = Thread {
            try {
                server.accept().use { socket ->
                    socket.soTimeout = 4000
                    val reader = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
                    val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))
                    hellos.offer(reader.readLine() ?: "")
                    writer.write(
                        JSONObject()
                            .put("t", "config")
                            .put("uiLanguage", "ja")
                            .put("keyboardLayout", "jis")
                            .put("theme", "dark")
                            .put("cursorSpeed", 1.5)
                            .put("scrollSpeed", 2.0)
                            .put("naturalScroll", true)
                            .put("scrollInertia", false)
                            .toString(),
                    )
                    writer.write("\n")
                    writer.flush()
                    while (true) {
                        val line = try {
                            reader.readLine()
                        } catch (_: SocketTimeoutException) {
                            break
                        } ?: break
                        received.offer(line)
                    }
                }
            } catch (t: Throwable) {
                errors.offer(t)
            }
        }.apply { isDaemon = true; start() }

        val connected = CountDownLatch(1)
        val configured = CountDownLatch(1)
        var receivedConfig: DisplayConfig? = null
        val states = ArrayList<TransportState>()

        val transport = LegacyTcpTransport(
            port = server.localPort,
            appName = "w2in-test",
            reconnect = false,
            connectTimeoutMs = 2000,
        )
        transport.start(object : InputTransport.Listener {
            override fun onState(state: TransportState, detail: String?) {
                synchronized(states) { states += state }
                if (state == TransportState.CONNECTED) connected.countDown()
            }

            override fun onConfig(config: DisplayConfig) {
                receivedConfig = config
                configured.countDown()
            }
        })

        try {
            assertTrue("transport did not connect", connected.await(3, TimeUnit.SECONDS))
            val hello = JSONObject(hellos.poll(3, TimeUnit.SECONDS) ?: error("no hello"))
            assertEquals("hello", hello.getString("t"))
            assertEquals("w2in-test", hello.getString("app"))
            assertEquals(1, hello.getInt("v"))
            assertTrue(hello.getBoolean("displayTouch"))

            assertTrue("config was not received", configured.await(3, TimeUnit.SECONDS))
            assertEquals("ja", receivedConfig!!.uiLanguage)
            assertEquals("jis", receivedConfig!!.keyboardLayout)
            assertEquals("dark", receivedConfig!!.theme)
            assertEquals(1.5, receivedConfig!!.cursorSpeed, 0.0)
            assertEquals(2.0, receivedConfig!!.scrollSpeed, 0.0)
            assertTrue(receivedConfig!!.naturalScroll)
            assertFalse(receivedConfig!!.scrollInertia)

            assertTrue(transport.send(InputEvent.Key(30, true, false)))
            assertTrue(transport.send(InputEvent.Key(30, false, false)))
            assertTrue(transport.send(InputEvent.Text(0x3042)))
            assertTrue(transport.send(InputEvent.PointerMove(12, -4)))
            assertTrue(transport.send(InputEvent.PointerButtonEvent(PointerButton.RIGHT, true)))
            assertTrue(transport.send(InputEvent.PointerClick(PointerButton.LEFT)))
            assertTrue(transport.send(InputEvent.Wheel(0, -120)))
            assertTrue(transport.send(InputEvent.DisplayTouch(true)))
            assertTrue(transport.send(InputEvent.Disconnect))
            assertTrue("queued frames were not flushed", transport.flush(3000))

            val frames = ArrayList<JSONObject>()
            repeat(9) {
                val line = received.poll(3, TimeUnit.SECONDS) ?: error("missing frame $it")
                frames += JSONObject(line)
            }
            if (errors.isNotEmpty()) throw errors.poll()

            assertEquals("key", frames[0].getString("t"))
            assertEquals(30, frames[0].getInt("sc"))
            assertTrue(frames[0].getBoolean("down"))
            assertEquals(0, frames[0].getInt("e"))
            assertEquals(0, frames[0].getInt("c"))
            assertFalse(frames[1].getBoolean("down"))

            assertEquals("unicode", frames[2].getString("t"))
            assertEquals(0x3042, frames[2].getInt("cp"))

            assertEquals("mouse", frames[3].getString("t"))
            assertEquals(12, frames[3].getInt("dx"))
            assertEquals(-4, frames[3].getInt("dy"))

            assertEquals("btn", frames[4].getString("t"))
            assertEquals("right", frames[4].getString("btn"))
            assertTrue(frames[4].getBoolean("down"))

            assertEquals("tap", frames[5].getString("t"))
            assertEquals("left", frames[5].getString("btn"))

            assertEquals("scroll", frames[6].getString("t"))
            assertEquals(-120, frames[6].getInt("dy"))

            assertEquals("display_touch", frames[7].getString("t"))
            assertTrue(frames[7].getBoolean("enabled"))

            assertEquals("disconnect", frames[8].getString("t"))

            synchronized(states) {
                assertTrue(states.contains(TransportState.CONNECTING))
                assertTrue(states.contains(TransportState.CONNECTED))
            }
        } finally {
            transport.stop()
            server.close()
            serverThread.interrupt()
        }
    }

    @Test
    fun pointerMoveDeltasArePassedThroughWithoutScaling() {
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val received = LinkedBlockingQueue<String>()
        val serverThread = Thread {
            try {
                server.accept().use { socket ->
                    socket.soTimeout = 4000
                    val reader = BufferedReader(
                        InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8),
                    )
                    while (true) {
                        val line = try {
                            reader.readLine()
                        } catch (_: SocketTimeoutException) {
                            break
                        } ?: break
                        received.offer(line)
                    }
                }
            } catch (_: Throwable) {
            }
        }.apply { isDaemon = true; start() }

        val connected = CountDownLatch(1)
        val transport = LegacyTcpTransport(
            port = server.localPort,
            appName = "w2in-pointer-test",
            reconnect = false,
            connectTimeoutMs = 2000,
        )
        transport.start(object : InputTransport.Listener {
            override fun onState(state: TransportState, detail: String?) {
                if (state == TransportState.CONNECTED) connected.countDown()
            }
            override fun onConfig(config: DisplayConfig) = Unit

        })

        try {
            assertTrue("transport did not connect", connected.await(3, TimeUnit.SECONDS))
            val deltas = listOf(
                0 to 0,
                1 to -1,
                -1 to 1,
                2048 to -2048,
                -2048 to 2048,
                1234 to -567,
            )
            deltas.forEach { (dx, dy) ->
                assertTrue(transport.send(InputEvent.PointerMove(dx, dy)))
            }
            assertTrue("queued frames were not flushed", transport.flush(3000))

            val hello = JSONObject(received.poll(3, TimeUnit.SECONDS) ?: error("no hello"))
            assertEquals("hello", hello.getString("t"))
            deltas.forEach { (dx, dy) ->
                val frame = JSONObject(received.poll(3, TimeUnit.SECONDS) ?: error("missing mouse frame"))
                assertEquals("mouse", frame.getString("t"))
                assertEquals(dx, frame.getInt("dx"))
                assertEquals(dy, frame.getInt("dy"))
            }
        } finally {
            transport.stop()
            server.close()
            serverThread.interrupt()
        }
    }

    @Test
    fun sendFailsWhenNotConnected() {
        val transport = LegacyTcpTransport(port = 1, reconnect = false)
        assertFalse(transport.send(InputEvent.Key(30, true, false)))
    }
}
