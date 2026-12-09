package gruvi.source

import gruvi.catalog.Catalog
import gruvi.track.Album
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.track.Track.Kind
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ResolveTest {
    private val by = listOf(Artist(null, "Korn"))
    private val clip = Track(Track.Id("clip"), "Freak On a Leash", by, ms = 260_000, kind = Kind.Clip)
    private val topic = Track(Track.Id("topic"), "Freak On a Leash", by, ms = 255_000, kind = Kind.Topic)

    private class Mem : Pins {
        val map = mutableMapOf<Track.Id, Pin>()

        override suspend fun get(id: Track.Id) = map[id]

        override suspend fun set(id: Track.Id, pin: Pin?) {
            if (pin == null) map.remove(id) else map[id] = pin
        }
    }

    private class Cat(val alts: () -> List<Track>) : Catalog {
        var calls = 0

        override suspend fun alts(t: Track): List<Track> {
            calls++
            return alts()
        }

        override suspend fun songs(q: String) = emptyList<Track>()

        override suspend fun artists(q: String) = emptyList<Artist>()

        override suspend fun albums(q: String) = emptyList<Album>()

        override suspend fun hints(q: String) = emptyList<String>()

        override suspend fun artist(id: Artist.Id) = error("unused")

        override suspend fun album(id: Album.Id) = error("unused")

        override suspend fun track(id: Track.Id) = null

        override suspend fun radio(id: Track.Id) = emptyList<Track>()

        override suspend fun videos(q: String) = emptyList<Track>()

        override suspend fun notes(id: Track.Id) = null
    }

    @Test
    fun clipResolvesAndCaches() =
        runTest {
            val pins = Mem()
            val cat = Cat { listOf(topic) }
            val r = Resolve(pins, cat)
            assertEquals(topic, r.of(clip))
            assertEquals(topic, r.of(clip))
            assertEquals(1, cat.calls)
            assertEquals(Pin.By.Auto, pins.map[clip.id]?.by)
        }

    @Test
    fun userPinWins() =
        runTest {
            val pins = Mem()
            val r = Resolve(pins, Cat { listOf(topic) })
            r.pin(topic, clip)
            assertEquals(clip, r.of(topic))
        }

    @Test
    fun failureDoesNotCache() =
        runTest {
            val pins = Mem()
            val r = Resolve(pins, Cat { error("offline") })
            assertEquals(clip, r.of(clip))
            assertNull(pins.map[clip.id])
        }
}
