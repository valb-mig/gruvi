package gruvi.infra.lib

import gruvi.lib.Playlist
import gruvi.track.Art
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.File
import javax.imageio.ImageIO
import gruvi.lib.Covers as Port

class Covers(
    private val dir: File,
) : Port {
    override fun of(id: Playlist.Id): Art? = files(id).maxByOrNull { it.name }?.let { Art(it.toURI().toString()) }

    override suspend fun set(
        id: Playlist.Id,
        image: ByteArray?,
    ) = withContext(Dispatchers.IO) {
        val img = image?.let { ImageIO.read(ByteArrayInputStream(it)) }
        if (image != null && img == null) return@withContext
        files(id).forEach { it.delete() }
        img ?: return@withContext
        dir.mkdirs()
        ImageIO.write(square(img), "jpg", File(dir, "list-${id.v}-${System.currentTimeMillis()}.jpg"))
        Unit
    }

    private fun files(id: Playlist.Id): List<File> = dir.listFiles { f -> f.name.startsWith("list-${id.v}-") }?.toList().orEmpty()

    private fun square(img: BufferedImage): BufferedImage {
        val side = minOf(img.width, img.height)
        val out = BufferedImage(SIDE, SIDE, BufferedImage.TYPE_INT_RGB)
        out.createGraphics().apply {
            setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            val x = (img.width - side) / 2
            val y = (img.height - side) / 2
            drawImage(img, 0, 0, SIDE, SIDE, x, y, x + side, y + side, null)
            dispose()
        }
        return out
    }

    private companion object {
        const val SIDE = 640
    }
}
