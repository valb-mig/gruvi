package gruvi.infra.db

import gruvi.db.Ids
import gruvi.db.Journal
import gruvi.db.Past
import gruvi.db.Store
import gruvi.event.Ctx
import gruvi.event.Event
import gruvi.jvm.backup.Backup
import gruvi.jvm.kv.Kv
import gruvi.time.Clock
import gruvi.track.Artist
import gruvi.track.Track
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.file.Files

class BackupTest {
    @Test
    fun packRestoresIntoAnotherDb() =
        runBlocking {
            val dir = Files.createTempDirectory("gruvi").toFile()
            val src = dir.resolve("src.db")
            val db = Db.open(src)
            val ids = Ids("desk")
            val lib = Store(db.dao(), Clock.Sys, ids)
            val log = Journal(db.dao(), ids)
            val t = Track(Track.Id("abc"), "Song", listOf(Artist(Artist.Id("a1"), "Band")), ms = 1000)
            lib.like(t, true)
            repeat(3) { log.put(Event(Event.Kind.Full, Clock.Sys.now(), 0, Ctx(1, Ctx.Out.Speaker, Ctx.From.Search), t, 1000)) }
            val kv = Kv.Mem().apply { set("fade", "6") }
            val out = ByteArrayOutputStream()
            val meta = Backup(src, dir.resolve("a"), kv, Db.VERSION, "0.9.0", "PC", ::Raw).pack(out)
            db.close()
            assertEquals(Db.VERSION, meta.schema)
            assertEquals(3L, meta.events)
            assertEquals(1L, meta.likes)

            val dst = dir.resolve("dst.db")
            Db.open(dst).close()
            val other = Kv.Mem()
            val b = Backup(dst, dir.resolve("b"), other, Db.VERSION, "0.9.0", "PC", ::Raw)
            b.swap(b.stage(out.toByteArray().inputStream()))
            val back = Db.open(dst)
            assertEquals(3, Past(back.mind()).events(0).size)
            assertTrue(Store(back.dao(), Clock.Sys, ids).liked(t.id).first())
            assertEquals("6", other.get("fade"))

            b.guard()
            assertEquals(1, b.copies().size)
            back.close()
            dir.deleteRecursively()
            Unit
        }
}
