package io.github.nadfri.nadfriptv.core.player.external

import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.common.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hands a stream to an external player through this device: the player reads a local address and
 * NadfriPTV fetches the stream itself. Some providers refuse other players' connections (VLC is
 * cut off at once) while they serve NadfriPTV; the player also never sees the user's credentials.
 *
 * The relay outlives the player screen: VLC and others open in a task of their own, and Android
 * answers « done » to NadfriPTV at once while they play. It stops when a new stream replaces it,
 * or once no player has read it for [IDLE_MS].
 */
interface StreamRelay {
    /** Starts relaying [url], replacing any previous one; returns the address to give the player. */
    suspend fun open(url: String): String

    fun close()
}

/** A tiny HTTP server on the loopback interface, one random path per stream, GET and HEAD only. */
@Singleton
internal class LocalStreamRelay
    @Inject
    constructor(
        private val client: dagger.Lazy<OkHttpClient>,
        private val dispatchers: AppDispatchers,
        private val clock: Clock,
        private val keepAlive: RelayKeepAlive,
    ) : StreamRelay {
        private var server: ServerSocket? = null
        private var scope: CoroutineScope? = null
        private val readers = AtomicInteger(0)

        @Volatile private var lastRead = 0L

        override suspend fun open(url: String): String {
            close()
            val routes = RelayRoutes(url, UUID.randomUUID().toString())
            val socket = withContext(dispatchers.io) { ServerSocket(0, BACKLOG, Loopback) }
            val relayScope = CoroutineScope(SupervisorJob() + dispatchers.io)
            synchronized(this) {
                server = socket
                scope = relayScope
            }
            lastRead = clock.now()
            keepAlive.start()
            relayScope.launch {
                while (isActive) {
                    val player = runCatching { socket.accept() }.getOrNull() ?: break
                    launch { serve(player, routes) }
                }
            }
            relayScope.launch {
                while (isActive) {
                    delay(CHECK_MS)
                    closeIfIdle()
                }
            }
            return "http://$LOOPBACK:${socket.localPort}${routes.mainPath}"
        }

        override fun close() {
            val (socket, relayScope) =
                synchronized(this) {
                    val running = server to scope
                    server = null
                    scope = null
                    running
                }
            relayScope?.cancel()
            runCatching { socket?.close() }
            if (socket != null) keepAlive.stop()
        }

        /** Players reading right now. */
        val reading: Int get() = readers.get()

        /** Closes the relay when no player is reading and none has read for [IDLE_MS]. */
        fun closeIfIdle() {
            if (readers.get() == 0 && clock.now() - lastRead >= IDLE_MS) close()
        }

        /** Never logs: the target address carries the user name and password. */
        private fun serve(player: Socket, routes: RelayRoutes) {
            readers.incrementAndGet()
            try {
                player.use { serveOrThrow(it, routes) }
            } catch (_: IOException) {
                // The player stopped reading (seek, back, closed): nothing to do.
            } finally {
                readers.decrementAndGet()
                lastRead = clock.now()
            }
        }

        private fun serveOrThrow(player: Socket, routes: RelayRoutes) {
            player.soTimeout = SOCKET_TIMEOUT_MS
            val input = player.getInputStream().buffered()
            val out = player.getOutputStream().buffered()
            val (method, path) = input.readLine()?.split(' ')?.let { it.getOrNull(0) to it.getOrNull(1) } ?: return
            val headers = generateSequence { input.readLine()?.takeIf { it.isNotEmpty() } }.toList()
            val target = path?.let(routes::target)
            if (target == null || method == null || method !in RelayHeaders.Methods) {
                out.writeHead("HTTP/1.1 404 Not Found", listOf("Content-Length" to "0"))
                return
            }
            val request =
                Request
                    .Builder()
                    .url(target)
                    .method(method, null)
                    // Bytes as served: a gzip unpacked here would no longer match Content-Length and Range.
                    .header("Accept-Encoding", "identity")
                    .apply { RelayHeaders.range(headers)?.let { header("Range", it) } }
                    .build()
            client.get().newCall(request).execute().use { response ->
                out.writeHead("HTTP/1.1 ${response.code} ${response.message.ifEmpty { "OK" }}", response.kept())
                if (method == "GET") response.body.byteStream().copyTo(out)
                out.flush()
            }
        }

        private fun Response.kept() =
            RelayHeaders.kept(code) { name -> header(name) }

        private fun OutputStream.writeHead(status: String, headers: List<Pair<String, String>>) {
            val head =
                buildString {
                    append(status).append("\r\n")
                    headers.forEach { (name, value) -> append(name).append(": ").append(value).append("\r\n") }
                    append("Connection: close\r\n\r\n")
                }
            write(head.toByteArray(Charsets.ISO_8859_1))
            flush()
        }

        companion object {
            /** Long enough to pause, look at the menu or restart; short enough not to linger. */
            const val IDLE_MS = 3 * 60_000L
            private const val CHECK_MS = 30_000L
            private const val BACKLOG = 8
            private const val SOCKET_TIMEOUT_MS = 60_000
            private const val LOOPBACK = "127.0.0.1"

            /**
             * IPv4 on purpose: on Android `InetAddress.getLoopbackAddress()` is `::1`, and a player
             * given 127.0.0.1 was refused.
             */
            private val Loopback: InetAddress = InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))
        }
    }

/** Which local paths lead where: the stream itself, and files next to it (HLS segments). */
internal class RelayRoutes(private val url: String, token: String) {
    private val prefix = "/$token/"
    private val name =
        url
            .toHttpUrlOrNull()
            ?.pathSegments
            ?.lastOrNull()
            ?.ifEmpty { null } ?: "stream"

    /** Ends with the stream's own file name, so the player can tell the format from it. */
    val mainPath = prefix + name

    /** The address behind a local [path], or null for anything not handed out by this relay. */
    fun target(path: String): String? {
        if (!path.startsWith(prefix)) return null
        val rest = path.removePrefix(prefix)
        return when {
            rest == name -> url
            rest.isEmpty() || rest.contains("..") -> null
            else -> url.toHttpUrlOrNull()?.resolve(rest)?.toString()
        }
    }
}

internal object RelayHeaders {
    val Methods = setOf("GET", "HEAD")

    /** What a player needs to know the size and to seek; nothing that would tie it to the provider. */
    val Kept = listOf("Content-Type", "Content-Length", "Content-Range", "Accept-Ranges", "Last-Modified", "ETag")

    /**
     * The [Kept] headers of a response. A provider that answers a range (206 or Content-Range)
     * serves ranges: « Accept-Ranges: bytes » then, whatever it wrote, or players will not seek.
     */
    fun kept(code: Int, header: (String) -> String?): List<Pair<String, String>> {
        val ranges = code == HTTP_PARTIAL || header("Content-Range") != null
        return Kept.mapNotNull { name ->
            val value = if (name == "Accept-Ranges" && ranges) "bytes" else header(name)
            value?.let { name to it }
        }
    }

    private const val HTTP_PARTIAL = 206

    fun range(headers: List<String>): String? =
        headers.firstNotNullOfOrNull { line ->
            val colon = line.indexOf(':')
            if (colon > 0 && line.substring(0, colon).trim().equals("Range", ignoreCase = true)) {
                line.substring(colon + 1).trim()
            } else {
                null
            }
        }
}

/** One header line, without its CR LF; null at the end of the stream. */
private fun InputStream.readLine(): String? {
    val line = StringBuilder()
    while (true) {
        when (val byte = read()) {
            -1 -> return line.takeIf { it.isNotEmpty() }?.toString()
            '\n'.code -> return line.toString().trimEnd('\r')
            else -> line.append(byte.toChar())
        }
    }
}
