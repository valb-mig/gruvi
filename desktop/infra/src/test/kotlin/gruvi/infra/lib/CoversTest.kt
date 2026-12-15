package gruvi.infra.lib

import gruvi.lib.Playlist
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URI
import java.nio.file.Files
import javax.imageio.ImageIO

class CoversTest {
    private val dir = Files.createTempDirectory("gruvi").toFile()
    private val covers = Covers(dir)
    private val id = Playlist.Id(7)

    private fun png(
        w: Int,
        h: Int,
    ): ByteArray = ByteArrayOutputStream().also { ImageIO.write(BufferedImage(w, h, BufferedImage.TYPE_INT_RGB), "png", it) }.toByteArray()

    @After
    fun close() {
        dir.deleteRecursively()
    }

    @Test
    fun keepsOneSquarePhotoPerList() =
        runBlocking {
            assertNull(covers.of(id))
            covers.set(id, png(1200, 800))
            val first = File(URI(covers.of(id)!!.url))
            val img = ImageIO.read(first)
            assertEquals(640, img.width)
            assertEquals(640, img.height)
            covers.set(id, png(300, 900))
            val second = File(URI(covers.of(id)!!.url))
            assertNotEquals(first, second)
            assertEquals(1, dir.listFiles()!!.size)
            assertNull(covers.of(Playlist.Id(8)))
        }

    @Test
    fun removesAndIgnoresGarbage() =
        runBlocking {
            covers.set(id, png(500, 500))
            covers.set(id, "não é imagem".toByteArray())
            assertNotNull(covers.of(id))
            covers.set(id, null)
            assertNull(covers.of(id))
            assertEquals(0, dir.listFiles()!!.size)
        }
}
