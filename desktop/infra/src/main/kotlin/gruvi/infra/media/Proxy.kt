package gruvi.infra.media

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.io.RandomAccessFile
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.Executors

class Proxy(
    private val feed: Feed,
) {
    private val server =
        HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 16).apply {
            executor = Executors.newCachedThreadPool { r -> Thread(r, "proxy").apply { isDaemon = true } }
            createContext("/t/") { x -> runCatching { serve(x) }.also { x.close() } }
            start()
        }

    fun url(
        id: String,
        rev: Int = 0,
    ): String = "http://127.0.0.1:${server.address.port}/t/$id" + if (rev > 0) "?r=$rev" else ""

    private fun serve(x: HttpExchange) {
        val id = x.requestURI.path.removePrefix("/t/")
        val from = range(x.requestHeaders.getFirst("Range"))
        val f = feed.local(id)
        if (f != null) return file(x, f, from)
        val up =
            try {
                feed.open(id, from)
            } catch (_: IOException) {
                x.sendResponseHeaders(502, -1)
                return
            }
        try {
            val h = x.responseHeaders
            h.add("Accept-Ranges", "bytes")
            up.type?.let { h.add("Content-Type", it) }
            val total = up.total
            if (total != null) {
                h.add("Content-Range", "bytes $from-${total - 1}/$total")
                x.sendResponseHeaders(if (from > 0) 206 else 200, total - from)
            } else {
                x.sendResponseHeaders(200, 0)
            }
            if (x.requestMethod == "HEAD") return
            pipe(up, x.responseBody, from == 0L && total != null)
        } finally {
            up.close()
        }
    }

    private fun pipe(
        up: Feed.Up,
        out: OutputStream,
        keep: Boolean,
    ) {
        val tmp = if (keep) feed.cache.temp() else null
        val sink = tmp?.outputStream()
        var done = false
        try {
            val buf = ByteArray(64 * 1024)
            var sent = 0L
            while (true) {
                val n = up.body.read(buf)
                if (n < 0) break
                sink?.write(buf, 0, n)
                out.write(buf, 0, n)
                sent += n
            }
            out.flush()
            done = up.total == null || sent >= up.total
        } finally {
            sink?.close()
            if (tmp != null) {
                if (done) feed.cache.put(up.key, tmp) else tmp.delete()
            }
        }
    }

    private fun file(
        x: HttpExchange,
        f: File,
        from: Long,
    ) {
        val len = f.length()
        val start = from.coerceIn(0, len)
        x.responseHeaders.add("Accept-Ranges", "bytes")
        x.responseHeaders.add("Content-Range", "bytes $start-${len - 1}/$len")
        x.sendResponseHeaders(if (start > 0) 206 else 200, len - start)
        if (x.requestMethod == "HEAD") return
        RandomAccessFile(f, "r").use { r ->
            r.seek(start)
            val buf = ByteArray(64 * 1024)
            val out = x.responseBody
            while (true) {
                val n = r.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
            }
            out.flush()
        }
    }

    private fun range(h: String?): Long =
        h
            ?.removePrefix("bytes=")
            ?.substringBefore('-')
            ?.toLongOrNull() ?: 0

    fun close() = server.stop(0)
}
