package gruvi.infra.kv

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File
import java.nio.file.Files

class DiskTest {
    private val dir = Files.createTempDirectory("gruvi").toFile()
    private val file = File(dir, "kv.properties")

    @After
    fun close() {
        dir.deleteRecursively()
    }

    @Test
    fun savesOverTheLastSave() {
        val kv = Disk(file)
        kv.set("volume", "10")
        kv.save()
        kv.set("volume", "20")
        kv.save()
        assertEquals("20", Disk(file).get("volume"))
        assertFalse(File(dir, "kv.properties.tmp").exists())
    }
}
