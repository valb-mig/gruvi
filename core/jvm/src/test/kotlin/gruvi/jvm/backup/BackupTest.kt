package gruvi.jvm.backup

import gruvi.jvm.kv.Kv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files

class BackupTest {
    private val root = Files.createTempDirectory("gruvi").toFile()
    private val db = File(root, "gruvi.db").apply { writeText("v5 data") }
    private val dir = File(root, "backup")
    private val kv = Kv.Mem()
    private var now = 1_000L

    private class Fake(
        private val file: File,
        private val schema: Long,
    ) : Sql {
        override fun exec(q: String) {
            val path = q.substringAfter("VACUUM INTO '").substringBeforeLast("'").replace("''", "'")
            File(path).writeText(file.readText())
        }

        override fun long(q: String): Long? =
            when {
                "user_version" in q -> schema
                "FROM event" in q && "MAX" in q -> 77
                "FROM event" in q -> 120
                "FROM liked" in q -> 8
                "FROM playlist" in q -> 3
                else -> null
            }

        override fun close() {}
    }

    private fun backup(
        app: String = "0.9.0",
        schema: Long = 5,
    ) = Backup(db, dir, kv, 5, app, "PC", { Fake(it, schema) }) { now }

    @Test
    fun packCarriesCountsAndUserPrefsOnly() {
        kv.set("tier", "Max")
        kv.set("dev", "abc")
        kv.set("key.x", "y")
        val out = ByteArrayOutputStream()
        val m = backup().pack(out)
        assertEquals(120L, m.events)
        assertEquals(8L, m.likes)
        assertEquals(3L, m.lists)
        assertEquals(77L, m.last)
        assertEquals("abc", m.dev)
        val r = Crate.read(out.toByteArray().inputStream(), File(root, "read.db"))
        assertEquals(mapOf("tier" to "Max"), r.prefs)
        assertEquals("v5 data", r.db.readText())
        assertEquals(120L, backup().last()?.events)
    }

    @Test
    fun newerSchemaIsRefused() {
        val out = ByteArrayOutputStream()
        backup(schema = 6).pack(out)
        val e = assertThrows(Backup.Newer::class.java) { backup().stage(out.toByteArray().inputStream()) }
        assertEquals(6, e.meta.schema)
        assertFalse(File(dir, ".incoming.db").exists())
    }

    @Test
    fun swapReplacesDbAndSideFiles() {
        val other = File(root, "other.db").apply { writeText("other history") }
        kv.set("fade", "6")
        val out = ByteArrayOutputStream()
        Backup(other, dir, kv, 5, "0.9.0", "Moto G24", { Fake(it, 5) }) { now }.pack(out)
        kv.set("fade", "0")
        File(db.path + "-wal").writeText("stale")
        val b = backup()
        b.swap(b.stage(out.toByteArray().inputStream()))
        assertEquals("other history", db.readText())
        assertFalse(File(db.path + "-wal").exists())
        assertEquals("6", kv.get("fade"))
    }

    @Test
    fun guardCopiesOncePerVersionAndKeepsThree() {
        backup("0.8.0").guard()
        assertEquals(1, backup().copies().size)
        backup("0.8.0").guard()
        assertEquals(1, backup().copies().size)
        for (v in listOf("0.9.0", "0.10.0", "0.11.0")) {
            now += 1_000
            backup(v).guard()
        }
        val c = backup().copies()
        assertEquals(Backup.KEEP, c.size)
        assertEquals("0.10.0", c.first().second.app)
        assertTrue(c.all { it.first.name.startsWith("auto-") })
    }

    @Test
    fun weeklyRunsOncePerWeekAndKeepsFour() {
        val folder = File(root, "semana").apply { mkdirs() }
        val b = backup()
        assertFalse(b.due())
        b.folder(folder.path)
        assertTrue(b.due())
        repeat(6) { i ->
            now = 1_000L + i * 8L * 24 * 60 * 60 * 1000
            assertTrue(b.due())
            b.weekly({ File(folder, it).outputStream() }, { folder.list()!!.toList() }, { File(folder, it).delete() })
            assertFalse(b.due())
        }
        assertEquals(Backup.WEEKS, folder.list()!!.size)
    }
}
