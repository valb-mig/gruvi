package gruvi.ui.moods

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.IntSize
import gruvi.infra.os.Clip
import gruvi.infra.os.Dirs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File

private const val W = 1080
private const val H = 1920

fun Modifier.shot(layer: GraphicsLayer): Modifier =
    drawWithContent {
        val k = W / size.width
        layer.record(this, layoutDirection, IntSize(W, H)) {
            scale(k, k, Offset.Zero) { this@drawWithContent.drawContent() }
        }
        scale(1 / k, 1 / k, Offset.Zero) { drawLayer(layer) }
    }

suspend fun send(
    layer: GraphicsLayer,
    name: String,
): File {
    val png =
        Image
            .makeFromBitmap(layer.toImageBitmap().asSkiaBitmap())
            .encodeToData(EncodedImageFormat.PNG)!!
            .bytes
    return withContext(Dispatchers.IO) {
        val file = Dirs.user("PICTURES", "Pictures").resolve("gruvi").apply { mkdirs() }.resolve("gruvi-$name.png")
        file.writeBytes(png)
        Clip.put(png, "image/png")
        file
    }
}
