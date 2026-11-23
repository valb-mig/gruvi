package gruvi.ui.moods

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.IntSize
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

suspend fun send(ctx: Context, layer: GraphicsLayer, name: String) {
    val img = layer.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
    val file =
        withContext(Dispatchers.IO) {
            File(ctx.cacheDir, "share").apply { mkdirs() }.resolve("gruvi-$name.png").apply {
                outputStream().use { img.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.share", file)
    val out =
        Intent(Intent.ACTION_SEND)
            .setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    ctx.startActivity(Intent.createChooser(out, null))
}
