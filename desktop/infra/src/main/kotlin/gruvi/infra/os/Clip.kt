package gruvi.infra.os

import java.util.concurrent.TimeUnit

object Clip {
    fun put(
        bytes: ByteArray,
        type: String = "text/plain",
    ): Boolean =
        runCatching {
            val p = ProcessBuilder("wl-copy", "--type", type).start()
            p.outputStream.use { it.write(bytes) }
            p.waitFor(3, TimeUnit.SECONDS) && p.exitValue() == 0
        }.getOrDefault(false)
}
