package gruvi.infra.media

import gruvi.event.Ctx
import gruvi.event.Route
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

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
        val sink = pactl("get-default-sink").trim()
        if (sink.isBlank()) return Ctx.Out.Other
        val port =
            pactl("list", "sinks")
                .substringAfter("Name: $sink\n", "")
                .substringBefore("\nSink #")
                .substringAfter("Active Port:", "")
                .substringBefore('\n')
        val s = "$sink $port".lowercase()
        return when {
            "bluez" in s -> Ctx.Out.Bluetooth
            "usb" in s || "headphone" in s || "headset" in s -> Ctx.Out.Wired
            else -> Ctx.Out.Speaker
        }
    }

    fun outs(): Flow<Ctx.Out> =
        callbackFlow {
            trySend(Unit)
            val p = runCatching { spawn("sh", "-c", "pactl subscribe & cat > /dev/null; kill $!") }.getOrNull()
            p?.let {
                thread(isDaemon = true, name = "route") {
                    runCatching { it.inputStream.bufferedReader().forEachLine { l -> if (moved(l)) trySend(Unit) } }
                }
            }
            awaitClose { p?.outputStream?.close() }
        }.conflate()
            .map { out() }
            .flowOn(Dispatchers.IO)
            .distinctUntilChanged()

    private fun pactl(vararg args: String): String =
        runCatching {
            val p = spawn("pactl", *args)
            p.waitFor(2, TimeUnit.SECONDS)
            p.inputStream.bufferedReader().readText()
        }.getOrDefault("")

    private fun moved(line: String): Boolean = "on server" in line || "on sink #" in line

    private fun spawn(vararg cmd: String): Process =
        ProcessBuilder(*cmd)
            .redirectErrorStream(true)
            .apply { environment()["LC_ALL"] = "C" }
            .start()
}
