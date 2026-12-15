package gruvi.infra.os

import java.io.File
import java.net.StandardProtocolFamily
import java.net.UnixDomainSocketAddress
import java.nio.ByteBuffer
import java.nio.channels.Channels
import java.nio.channels.ServerSocketChannel
import java.nio.channels.SocketChannel
import kotlin.concurrent.thread

class Solo(
    file: File,
) : AutoCloseable {
    private val at = UnixDomainSocketAddress.of(file.toPath())
    private var server: ServerSocketChannel? = null

    fun claim(msg: String): Boolean {
        if (send(msg)) return false
        at.path.toFile().delete()
        server = runCatching { ServerSocketChannel.open(StandardProtocolFamily.UNIX).bind(at) }.getOrNull()
        return true
    }

    fun serve(on: (String) -> Unit) {
        val s = server ?: return
        thread(isDaemon = true, name = "solo") {
            runCatching {
                while (true) {
                    s.accept().use { c -> on(Channels.newInputStream(c).readNBytes(MAX).toString(Charsets.UTF_8)) }
                }
            }
        }
    }

    fun stop() {
        if (!send(QUIT)) return
        repeat(100) {
            if (!at.path.toFile().exists()) return
            Thread.sleep(100)
        }
    }

    override fun close() {
        val s = server ?: return
        server = null
        runCatching { s.close() }
        at.path.toFile().delete()
    }

    private fun send(msg: String): Boolean =
        runCatching {
            SocketChannel.open(at).use { c ->
                val b = ByteBuffer.wrap(msg.toByteArray())
                while (b.hasRemaining()) c.write(b)
            }
            true
        }.getOrDefault(false)

    companion object {
        const val QUIT = "--quit"
        private const val MAX = 64 * 1024
    }
}
