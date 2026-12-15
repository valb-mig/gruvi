package gruvi.jvm.update

import com.sun.net.httpserver.HttpServer
import gruvi.jvm.kv.Kv
import gruvi.jvm.net.Http
import gruvi.update.Asset
import gruvi.update.Channel
import gruvi.update.Release
import gruvi.update.Releases
import gruvi.update.Version
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetSocketAddress
import java.nio.file.Files
import kotlin.random.Random

class UpdaterTest {
    private val body = Random(7).nextBytes(1_500_000)
    private val server =
        HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/gruvi.apk") { x ->
                x.sendResponseHeaders(200, body.size.toLong())
                x.responseBody.use { it.write(body) }
            }
            start()
        }
    private val url = "http://127.0.0.1:${server.address.port}/gruvi.apk"
    private val dir = Files.createTempDirectory("gruvi").toFile()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val kv = Kv.Mem()

    private fun updater(vararg tags: String) =
        Updater(
            object : Releases {
                override suspend fun all() = tags.map { Release(it, 0, "page", listOf(Asset("gruvi.apk", url, body.size.toLong()))) }
            },
            Channel.Phone,
            Version(0, 9, 0),
            "gruvi.apk",
            dir,
            Http.ok(),
            kv,
            scope,
        )

    @After
    fun close() {
        scope.cancel()
        server.stop(0)
        dir.deleteRecursively()
    }

    @Test
    fun findsNewerAndDownloadsIt() =
        runBlocking {
            val u = updater("v0.9.0", "v0.10.0", "desktop-v0.3.0")
            u.check()
            val fresh = u.state.value as Updater.State.Fresh
            assertEquals("v0.10.0", fresh.release.tag)
            assertTrue(u.first(fresh.release))
            assertFalse(u.first(fresh.release))
            u.pull()
            val ready = withTimeout(10_000) { u.state.first { it is Updater.State.Ready } } as Updater.State.Ready
            assertArrayEquals(body, ready.file.readBytes())
            assertFalse(dir.resolve("gruvi.apk.part").exists())
        }

    @Test
    fun nothingNewStaysQuiet() =
        runBlocking {
            val u = updater("v0.9.0", "v0.8.0")
            u.check()
            assertEquals(Updater.State.None, u.state.value)
        }

    @Test
    fun stopGoesBackToFresh() =
        runBlocking {
            val u = updater("v0.10.0")
            u.check()
            u.pull()
            u.stop()
            assertTrue(u.state.value is Updater.State.Fresh)
        }
}
