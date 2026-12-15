package gruvi.infra.discord

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File
import java.net.StandardProtocolFamily
import java.net.UnixDomainSocketAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.SocketChannel

class Ipc private constructor(
    private val ch: SocketChannel,
) : AutoCloseable {
    fun send(json: String) = write(FRAME, json)

    fun listen() {
        runCatching {
            while (true) {
                val (op, body) = read() ?: return
                when (op) {
                    PING -> write(PONG, body)
                    CLOSE -> return
                }
            }
        }
    }

    override fun close() {
        runCatching { ch.close() }
    }

    private fun write(
        op: Int,
        json: String,
    ) {
        val body = json.toByteArray()
        val b =
            ByteBuffer
                .allocate(HEAD + body.size)
                .order(ByteOrder.LITTLE_ENDIAN)
                .putInt(op)
                .putInt(body.size)
                .put(body)
                .flip()
        synchronized(ch) { while (b.hasRemaining()) ch.write(b) }
    }

    private fun read(): Pair<Int, String>? {
        val h = fill(HEAD) ?: return null
        val op = h.int
        val n = h.int.takeIf { it in 0..MAX } ?: return null
        val body = fill(n) ?: return null
        return op to String(body.array(), Charsets.UTF_8)
    }

    private fun fill(n: Int): ByteBuffer? {
        val b = ByteBuffer.allocate(n).order(ByteOrder.LITTLE_ENDIAN)
        while (b.hasRemaining()) if (ch.read(b) < 0) return null
        return b.flip()
    }

    private fun ready(id: String): Boolean {
        val hello =
            buildJsonObject {
                put("v", 1)
                put("client_id", id)
            }
        write(HANDSHAKE, hello.toString())
        val (op, body) = read() ?: return false
        val evt = runCatching { Json.parseToJsonElement(body).jsonObject["evt"]?.jsonPrimitive?.content }.getOrNull()
        return op == FRAME && evt == "READY"
    }

    companion object {
        private const val HANDSHAKE = 0
        private const val FRAME = 1
        private const val CLOSE = 2
        private const val PING = 3
        private const val PONG = 4
        private const val HEAD = 8
        private const val MAX = 1 shl 20
        private val subs =
            listOf(
                "",
                "app/com.discordapp.Discord",
                ".flatpak/com.discordapp.Discord/xdg-run",
                "app/dev.vencord.Vesktop",
                "snap.discord",
            )

        fun open(
            id: String,
            places: List<File> = places(),
        ): Ipc? = places.firstNotNullOfOrNull { connect(it, id) }

        fun places(): List<File> {
            val env = System.getenv()
            val roots = listOfNotNull(env["XDG_RUNTIME_DIR"], env["TMPDIR"], env["TMP"], env["TEMP"], "/tmp").distinct()
            return roots.flatMap { r -> subs.flatMap { s -> (0..9).map { File(File(r, s), "discord-ipc-$it") } } }
        }

        private fun connect(
            f: File,
            id: String,
        ): Ipc? {
            if (!f.exists()) return null
            val ch = runCatching { SocketChannel.open(StandardProtocolFamily.UNIX) }.getOrNull() ?: return null
            val ipc = Ipc(ch)
            val ok = runCatching { ch.connect(UnixDomainSocketAddress.of(f.toPath())) && ipc.ready(id) }.getOrDefault(false)
            if (!ok) ipc.close()
            return ipc.takeIf { ok }
        }
    }
}
