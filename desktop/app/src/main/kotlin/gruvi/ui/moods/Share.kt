package gruvi.ui.moods

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.IntSize
import gruvi.ui.Shell
import gruvi.ui.res.R
import gruvi.ui.res.kept
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import java.util.concurrent.TimeUnit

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
        val file = pictures().resolve("gruvi").apply { mkdirs() }.resolve("gruvi-$name.png")
        file.writeBytes(png)
        runCatching {
            val p = ProcessBuilder("wl-copy", "--type", "image/png").redirectInput(file).start()
            p.waitFor(3, TimeUnit.SECONDS)
        }
        file
    }
}

suspend fun kept(
    shell: Shell,
    f: File,
) {
    shell.note = getString(R.string.kept, f.parent.replace(System.getProperty("user.home"), "~"))
}

private fun pictures(): File {
    val dir =
        runCatching {
            val p = ProcessBuilder("xdg-user-dir", "PICTURES").start()
            p.waitFor(2, TimeUnit.SECONDS)
            p.inputStream
                .bufferedReader()
                .readText()
                .trim()
        }.getOrNull()
    return dir?.takeIf { it.isNotBlank() }?.let(::File) ?: File(System.getProperty("user.home"), "Pictures")
}
