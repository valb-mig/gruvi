package gruvi.infra.win

import gruvi.infra.media.Deck
import gruvi.track.Artist
import gruvi.track.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File
import java.nio.file.Files

class SongTest {
    private val dir = Files.createTempDirectory("gruvi").toFile()
    private val file = File(dir, "now.json")
    private val scope = CoroutineScope(Dispatchers.Default)
    private val track =
        Track(Track.Id("CHIWNDAwTqQ"), "Canção \"nova\"", listOf(Artist(Artist.Id("a1"), "Band"), Artist(Artist.Id("a2"), "Duo")))

    @After
    fun close() {
        scope.cancel()
        dir.deleteRecursively()
    }

    private suspend fun until(ok: () -> Boolean) = withTimeout(5_000) { while (!ok()) delay(10) }

    private fun read(k: String) =
        runCatching {
            Json
                .parseToJsonElement(file.readText())
                .jsonObject[k]
                ?.jsonPrimitive
                ?.content
        }.getOrNull()

    @Test
    fun followsTheDeck() =
        runBlocking {
            val now = MutableStateFlow(Deck.Now(track = track, playing = true, len = 200_000))
            Song(now, file).start(scope)
            until { read("state") == "playing" }
            assertEquals("Canção \"nova\"", read("title"))
            assertEquals("Band, Duo", read("artist"))
            assertEquals("https://music.youtube.com/watch?v=CHIWNDAwTqQ", read("url"))
            assertEquals("200000", read("ms"))
            assertEquals(ProcessHandle.current().pid().toString(), read("pid"))
            now.value = now.value.copy(playing = false)
            until { read("state") == "paused" }
            now.value = Deck.Now()
            until { !file.exists() }
            assertFalse(File(dir, "now.json.tmp").exists())
        }
}
