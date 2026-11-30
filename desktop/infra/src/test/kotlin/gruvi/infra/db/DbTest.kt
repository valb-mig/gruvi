package gruvi.infra.db

import gruvi.db.Ids
import gruvi.db.Journal
import gruvi.db.Past
import gruvi.db.Store
import gruvi.event.Ctx
import gruvi.event.Event
import gruvi.time.Clock
import gruvi.track.Artist
import gruvi.track.Track
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class DbTest {
    @Test
    fun roundTrip() =
        runBlocking {
            val dir = Files.createTempDirectory("gruvi").toFile()
            val db = Db.open(dir.resolve("t.db"))
            val ids = Ids("desk")
            val lib = Store(db.dao(), Clock.Sys, ids)
            val log = Journal(db.dao(), ids)
            val t = Track(Track.Id("abc"), "Song", listOf(Artist(Artist.Id("a1"), "Band")), ms = 1000)
            val id = lib.make("mix")
            lib.add(id, t)
            lib.like(t, true)
            log.put(Event(Event.Kind.Full, Clock.Sys.now(), 0, Ctx(1, Ctx.Out.Speaker, Ctx.From.Search), t, 1000))
            assertEquals(listOf("abc"), lib.list(id).first().map { it.id.v })
            assertTrue(lib.liked(t.id).first())
            assertEquals(1, Past(db.mind()).events(0).size)
            db.close()
            dir.deleteRecursively()
            Unit
        }
}
