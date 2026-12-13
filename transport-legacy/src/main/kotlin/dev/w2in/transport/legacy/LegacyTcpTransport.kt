package dev.w2in.transport.legacy

import dev.w2in.core.DisplayConfig
import dev.w2in.core.InputEvent
import dev.w2in.core.InputTransport
import dev.w2in.core.TransportState
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * WingRDP Display の既存 TCP Input プロトコル (127.0.0.1:3390) に合わせる Adapter。
 *
 * 既存 WingRDP を変更せずに使うための互換層であり、W2IN の標準トランスポートではない。
 * - 認証・応答・capability negotiation は無い。
 * - 1 クライアントのみ。Display 側が閉じたら再接続する。
 * - 切断時に W2IN の押下台帳を再送しない（二重入力より取りこぼしを選ぶ）。
 */
class LegacyTcpTransport(
    private val host: String = "127.0.0.1",
    private val port: Int = DEFAULT_PORT,
    private val appName: String = "wingrdpad-w2in",
    private val protocolVersion: Int = 1,
    private val displayTouch: Boolean = true,
    private val reconnect: Boolean = true,
    private val connectTimeoutMs: Int = 1500,
    private val reconnectMaxMs: Long = 5000L,
) : InputTransport {

    override val kind: String = KIND

    @Volatile
    override var state: TransportState = TransportState.DISCONNECTED
        private set

    @Volatile
    private var lastConfig: DisplayConfig? = null

    private var listener: InputTransport.Listener? = null
    private var thread: Thread? = null
    private var writerThread: Thread? = null
    private var socket: Socket? = null

    @Volatile
    private var running = false

    private val outQueue = LinkedBlockingQueue<String>(4096)
    private val pendingWrites = AtomicInteger(0)
    private val flushLock = Object()

    fun lastConfig(): DisplayConfig? = lastConfig

    override fun start(listener: InputTransport.Listener) {
        if (running) return
        this.listener = listener
        running = true
        setState(TransportState.CONNECTING, null)
        thread = Thread({ connectLoop() }, "w2in-legacy-tcp").apply {
            isDaemon = true
            start()
        }
    }

    override fun stop() {
        if (!running) return
        running = false
        outQueue.clear()
        closeSocket()
        thread?.interrupt()
        writerThread?.interrupt()
        resetPendingWrites()
        setState(TransportState.DISCONNECTED, "stopped")
    }

    override fun retryNow() {
        if (running) thread?.interrupt()
    }

    override fun send(event: InputEvent): Boolean {
        if (state != TransportState.CONNECTED) return false
        val frame = encode(event) ?: return false
        if (!outQueue.offer(frame)) return false
        pendingWrites.incrementAndGet()
        return true
    }

    override fun flush(timeoutMs: Long): Boolean {
        if (pendingWrites.get() == 0) return true
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs)
        synchronized(flushLock) {
            while (pendingWrites.get() > 0) {
                val remaining = deadline - System.nanoTime()
                if (remaining <= 0L) return false
                try {
                    flushLock.wait(TimeUnit.NANOSECONDS.toMillis(remaining).coerceAtLeast(1L))
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    return false
                }
            }
        }
        return true
    }

    private fun connectLoop() {
        var backoff = 500L
        while (running) {
            var connected = false
            try {
                setState(TransportState.CONNECTING, null)
                val s = Socket()
                s.tcpNoDelay = true
                s.connect(InetSocketAddress(host, port), connectTimeoutMs)
                socket = s
                outQueue.clear()
                outQueue.offer(helloFrame())
                writerThread = Thread({ writeLoop(s) }, "w2in-legacy-writer").apply {
                    isDaemon = true
                    start()
                }
                setState(TransportState.CONNECTED, null)
                connected = true
                backoff = 500L
                readLoop(s)
            } catch (e: Exception) {
                if (running) {
                    setState(TransportState.DISCONNECTED, e.javaClass.simpleName)
                }
            } finally {
                closeSocket()
                writerThread?.interrupt()
                writerThread = null
                outQueue.clear()
                resetPendingWrites()
            }
            if (!running) break
            if (!connected) setState(TransportState.DISCONNECTED, "connect failed")
            if (!reconnect) break
            try {
                Thread.sleep(backoff)
            } catch (_: InterruptedException) {
                break
            }
            backoff = (backoff * 2).coerceAtMost(reconnectMaxMs)
        }
        setState(TransportState.DISCONNECTED, "stopped")
    }

    private fun writeLoop(s: Socket) {
        try {
            val writer = BufferedWriter(
                OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8),
            )
            while (running && !s.isClosed) {
                val frame = outQueue.poll(500, TimeUnit.MILLISECONDS) ?: continue
                try {
                    writer.write(frame)
                    writer.write("\n")
                    writer.flush()
                } finally {
                    signalWriteComplete()
                }
            }
        } catch (_: InterruptedException) {
            // stop() or reconnect
        } catch (_: Exception) {
            // readLoop will observe the dead socket and reconnect.
            try {
                s.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun signalWriteComplete() {
        if (pendingWrites.decrementAndGet() <= 0) {
            synchronized(flushLock) { flushLock.notifyAll() }
        }
    }

    private fun resetPendingWrites() {
        pendingWrites.set(0)
        synchronized(flushLock) { flushLock.notifyAll() }
    }

    private fun readLoop(s: Socket) {
        val reader = BufferedReader(
            InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8),
        )
        while (running && !s.isClosed) {
            val line = reader.readLine() ?: break
            if (line.isBlank()) continue
            try {
                val json = JSONObject(line)
                if (json.optString("t") == "config") {
                    val config = DisplayConfig.fromJson(json)
                    lastConfig = config
                    listener?.onConfig(config)
                }
            } catch (_: Exception) {
                // Unknown server lines are ignored; the legacy protocol has no acks.
            }
        }
    }

    private fun closeSocket() {
        val s = socket
        socket = null
        try {
            s?.close()
        } catch (_: Exception) {
        }
    }

    private fun setState(next: TransportState, detail: String?) {
        if (state == next && detail == null) return
        state = next
        listener?.onState(next, detail)
    }

    private fun helloFrame(): String = JSONObject()
        .put("t", "hello")
        .put("app", appName)
        .put("v", protocolVersion)
        .put("displayTouch", displayTouch)
        .toString()

    private fun encode(event: InputEvent): String? = when (event) {
        is InputEvent.Key -> JSONObject()
            .put("t", "key")
            .put("sc", event.scancode)
            .put("down", event.down)
            .put("c", 0)
            .put("s", 0)
            .put("a", 0)
            .put("w", 0)
            .put("e", if (event.extended) 1 else 0)
            .toString()

        is InputEvent.Text -> {
            if (event.codePoint !in 0..0xFFFF) null
            else JSONObject().put("t", "unicode").put("cp", event.codePoint).toString()
        }

        is InputEvent.PointerMove -> JSONObject()
            .put("t", "mouse")
            .put("dx", event.dx)
            .put("dy", event.dy)
            .toString()

        is InputEvent.PointerButtonEvent -> JSONObject()
            .put("t", "btn")
            .put("btn", event.button.wire)
            .put("down", event.down)
            .toString()

        is InputEvent.PointerClick -> JSONObject()
            .put("t", "tap")
            .put("btn", event.button.wire)
            .toString()

        is InputEvent.Wheel -> JSONObject()
            .put("t", "scroll")
            .put("dx", event.dx)
            .put("dy", event.dy)
            .toString()

        is InputEvent.DisplayTouch -> JSONObject()
            .put("t", "display_touch")
            .put("enabled", event.enabled)
            .toString()

        InputEvent.Disconnect -> JSONObject().put("t", "disconnect").toString()
    }

    companion object {
        const val KIND = "legacy-tcp-v1"
        const val DEFAULT_PORT = 3390
    }
}
