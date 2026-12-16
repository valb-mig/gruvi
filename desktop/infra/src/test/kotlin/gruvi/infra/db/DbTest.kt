package gruvi.infra.db

import gruvi.db.Hold
import gruvi.db.Ids
import gruvi.db.Journal
import gruvi.db.Past
import gruvi.db.Store
import gruvi.event.Ctx
import gruvi.event.Event
import gruvi.lib.Pull
import gruvi.lib.Saves
import gruvi.time.Clock
import gruvi.track.Artist
import gruvi.track.Track
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Test
    fun saveQueue() =
        runBlocking {
            val dir = Files.createTempDirectory("gruvi").toFile()
            val db = Db.open(dir.resolve("t.db"))
            val hold = Hold(db.dao(), Clock.Sys)
            val ts = listOf("a", "b", "c", "d").map { Track(Track.Id(it), it, listOf(Artist(Artist.Id("x"), "X"))) }
            val ids = ts.map { it.id }
            suspend fun order() = hold.queue().first().map { it.track.id.v }
            hold.want(ts)
            assertEquals(listOf("a", "b", "c", "d"), order())
            hold.move(ids[3], 0)
            assertEquals(listOf("d", "a", "b", "c"), order())
            hold.move(ids[3], 9)
            assertEquals(listOf("a", "b", "c", "d"), order())
            hold.move(ids[0], 2)
            assertEquals(listOf("b", "c", "a", "d"), order())
            hold.pause(listOf(ids[1]))
            assertEquals(Saves.State.Pause, hold.state(ids[1]))
            assertEquals("c", hold.next()?.id?.v)
            hold.fail(ids[1])
            assertEquals(Saves.State.Pause, hold.state(ids[1]))
            hold.fail(ids[2])
            assertEquals(Saves.State.Fail, hold.state(ids[2]))
            hold.resume(listOf(ids[1], ids[2]))
            assertEquals(Saves.State.Want, hold.state(ids[1]))
            assertEquals(Saves.State.Want, hold.state(ids[2]))
            hold.done(ids[1], 10)
            assertEquals(listOf("c", "a", "d"), order())
            hold.drop(listOf(ids[3]))
            assertNull(hold.state(ids[3]))
            val pull = Pull()
            val seen = mutableListOf<String>()
            hold.drain(pull, { true }, { t ->
                seen += t.id.v
                if (t.id.v == "a") error("net")
                if (t.id.v == "c") hold.pause(listOf(t.id))
                1L
            }) { }
            assertEquals(listOf("c", "a"), seen)
            assertEquals(Saves.State.Done, hold.state(ids[2]))
            assertEquals(Saves.State.Fail, hold.state(ids[0]))
            assertNull(pull.run.value)
            db.close()
            dir.deleteRecursively()
            Unit
        }
}
