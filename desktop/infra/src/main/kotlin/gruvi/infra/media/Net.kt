package gruvi.infra.media

import gruvi.event.Ctx
import gruvi.event.Route
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

class Net : Route {
    fun metered(): Boolean = false

    fun online(): Boolean =
        runCatching {
            Socket().use { it.connect(InetSocketAddress("music.youtube.com", 443), 2_000) }
            true
        }.getOrDefault(false)

    suspend fun await(ms: Long): Boolean =
        withTimeoutOrNull(ms) {
            while (!withContext(Dispatchers.IO) { online() }) delay(2_000)
            true
        } ?: false

    override fun out(): Ctx.Out {
        val sink =
            runCatching {
                val p = ProcessBuilder("pactl", "get-default-sink").redirectErrorStream(true).start()
                p.waitFor(2, TimeUnit.SECONDS)
                p.inputStream
                    .bufferedReader()
                    .readText()
                    .lowercase()
            }.getOrDefault("")
        return when {
            "bluez" in sink -> Ctx.Out.Bluetooth
            "usb" in sink || "headphone" in sink || "headset" in sink -> Ctx.Out.Wired
            sink.isNotBlank() -> Ctx.Out.Speaker
            else -> Ctx.Out.Other
        }
    }
}
