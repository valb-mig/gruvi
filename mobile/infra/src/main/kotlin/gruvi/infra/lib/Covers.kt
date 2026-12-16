package gruvi.infra.lib

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import gruvi.lib.Playlist
import gruvi.track.Art
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import gruvi.lib.Covers as Port

class Covers(
    private val dir: File,
) : Port {
    override fun of(id: Playlist.Id): Art? = files(id).maxByOrNull { it.name }?.let { Art(Uri.fromFile(it).toString()) }

    override suspend fun set(
        id: Playlist.Id,
        image: ByteArray?,
    ) = withContext(Dispatchers.IO) {
        val img = image?.let(::decode)
        if (image != null && img == null) return@withContext
        files(id).forEach { it.delete() }
        img ?: return@withContext
        dir.mkdirs()
        val side = minOf(img.width, img.height)
        val crop = Bitmap.createBitmap(img, (img.width - side) / 2, (img.height - side) / 2, side, side)
        val out = Bitmap.createScaledBitmap(crop, SIDE, SIDE, true)
        File(dir, "list-${id.v}-${System.currentTimeMillis()}.jpg").outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        Unit
    }

    private fun decode(b: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(b, 0, b.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var scale = 1
        while (minOf(bounds.outWidth, bounds.outHeight) / (scale * 2) >= SIDE) scale *= 2
        return BitmapFactory.decodeByteArray(b, 0, b.size, BitmapFactory.Options().apply { inSampleSize = scale })
    }

    private fun files(id: Playlist.Id): List<File> = dir.listFiles { f -> f.name.startsWith("list-${id.v}-") }?.toList().orEmpty()

    private companion object {
        const val SIDE = 640
    }
}
