package gruvi.infra.media

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import java.io.IOException

@UnstableApi
class Chain(private val up: DataSource) : DataSource {
    class Factory(private val up: DataSource.Factory) : DataSource.Factory {
        override fun createDataSource(): DataSource = Chain(up.createDataSource())
    }

    private var spec: DataSpec? = null
    private var at = 0L
    private var end = 0L
    private var left = 0L

    override fun addTransferListener(l: TransferListener) = up.addTransferListener(l)

    override fun open(s: DataSpec): Long {
        spec = null
        val ask = s.length.takeIf { it != C.LENGTH_UNSET.toLong() }
        if (ask != null && ask <= CHUNK) return up.open(s)
        val n = up.open(s.subrange(0, CHUNK))
        val total = total(up.responseHeaders)
        val stop = listOfNotNull(ask?.let { s.position + it }, total).minOrNull()
        if (stop == null || n == C.LENGTH_UNSET.toLong()) {
            up.close()
            return up.open(s)
        }
        spec = s
        at = s.position
        end = stop
        left = n
        return end - at
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        val s = spec ?: return up.read(b, off, len)
        if (len == 0) return 0
        if (at >= end) return C.RESULT_END_OF_INPUT
        if (left == 0L) {
            up.close()
            left = up.open(s.buildUpon().setPosition(at).setLength(minOf(CHUNK, end - at)).build())
        }
        val n = up.read(b, off, minOf(len.toLong(), left).toInt())
        if (n == C.RESULT_END_OF_INPUT) throw IOException("short")
        at += n
        left -= n
        return n
    }

    override fun getUri(): Uri? = up.uri

    override fun getResponseHeaders(): Map<String, List<String>> = up.responseHeaders

    override fun close() {
        spec = null
        up.close()
    }

    private fun total(h: Map<String, List<String>>): Long? =
        h.entries
            .firstOrNull { it.key.equals("content-range", ignoreCase = true) }
            ?.value
            ?.firstOrNull()
            ?.substringAfterLast('/')
            ?.toLongOrNull()

    private companion object {
        const val CHUNK = 10L shl 20
    }
}
