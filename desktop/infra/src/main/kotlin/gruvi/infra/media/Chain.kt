package gruvi.infra.media

import java.io.IOException
import java.io.InputStream

class Chain(
    private var up: Feed.Up,
    private val total: Long,
    private val next: (Long) -> Feed.Up,
) : InputStream() {
    private var at = up.from
    private var fresh = false

    override fun read(): Int {
        val b = ByteArray(1)
        return if (read(b, 0, 1) < 0) -1 else b[0].toInt() and 0xff
    }

    override fun read(
        b: ByteArray,
        off: Int,
        len: Int,
    ): Int {
        while (true) {
            val n = up.body.read(b, off, len)
            if (n >= 0) {
                at += n
                fresh = false
                return n
            }
            if (at >= total) return -1
            if (fresh) throw IOException("short")
            up.close()
            up = next(at)
            fresh = true
        }
    }

    override fun close() = up.close()
}
