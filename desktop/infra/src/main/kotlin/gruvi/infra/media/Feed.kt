package gruvi.infra.media

import gruvi.jvm.media.Line
import gruvi.source.Broke
import gruvi.source.Fault
import gruvi.source.Fault.Kind
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap

class Gone(
    val fault: Fault,
) : IOException(fault.toString())

class Feed(
    private val ok: OkHttpClient,
    val line: Line,
    val cache: Bin,
    val vault: Bin,
) {
    class Up(
        val body: InputStream,
        val from: Long,
        val total: Long?,
        val type: String?,
        val key: String,
        private val r: Response,
    ) {
        fun close() = r.close()
    }

    private val faults = ConcurrentHashMap<String, Fault>()

    fun fault(id: String): Fault? = faults.remove(id)

    fun local(id: String): File? {
        val k = line.known(id) ?: line.last(id)
        return vault.hit(k) ?: cache.hit(k)
    }

    fun open(
        id: String,
        from: Long,
    ): Up =
        try {
            fetch(id, from, true)
        } catch (e: Gone) {
            faults[id] = e.fault
            throw e
        } catch (e: IOException) {
            val f = fault(e)
            faults[id] = f
            throw Gone(f)
        }

    private fun fetch(
        id: String,
        from: Long,
        again: Boolean,
    ): Up {
        val live =
            try {
                runBlocking { line.open(id) }
            } catch (e: Broke) {
                throw Gone(e.fault)
            }
        val req =
            Request
                .Builder()
                .url(live.stream.url)
                .apply { live.stream.headers.forEach { (k, v) -> header(k, v) } }
                .header("Range", "bytes=$from-")
                .build()
        val r = ok.newCall(req).execute()
        if (r.isSuccessful) {
            val body = r.body.byteStream()
            val total = total(r, from) ?: live.stream.len
            return Up(body, from, total, r.header("Content-Type"), live.key, r)
        }
        val code = r.code
        r.close()
        val f = fault(code, live.stream.fmt.client)
        if (again && f.kind in setOf(Kind.Forbidden, Kind.Expired)) {
            line.drop(id)
            return fetch(id, from, false)
        }
        throw Gone(f)
    }

    fun save(
        id: String,
        bin: Bin,
    ): Long {
        val up = open(id, 0)
        val tmp = bin.temp()
        try {
            tmp.outputStream().use { out -> up.body.copyTo(out, 64 * 1024) }
        } catch (e: IOException) {
            tmp.delete()
            throw e
        } finally {
            up.close()
        }
        val n = tmp.length()
        if (up.total != null && n < up.total) {
            tmp.delete()
            throw IOException("short")
        }
        bin.put(up.key, tmp)
        return n
    }

    private fun total(
        r: Response,
        from: Long,
    ): Long? =
        r.header("Content-Range")?.substringAfterLast('/')?.toLongOrNull()
            ?: r.header("Content-Length")?.toLongOrNull()?.let { it + from }

    private fun fault(
        code: Int,
        client: String?,
    ) = when (code) {
        401, 403, 429 -> Fault(Kind.Forbidden, code, client)
        404, 410 -> Fault(Kind.Expired, code, client)
        else -> Fault(Kind.Unknown, code, client)
    }

    private fun fault(e: Throwable): Fault {
        var c: Throwable? = e
        while (c != null) {
            when (c) {
                is Gone -> return c.fault
                is UnknownHostException, is ConnectException, is SocketTimeoutException -> return Fault(Kind.Network)
            }
            c = c.cause
        }
        return Fault(Kind.Unknown)
    }
}
