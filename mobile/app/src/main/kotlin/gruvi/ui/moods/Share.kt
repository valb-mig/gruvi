package gruvi.ui.moods

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.IntSize
import gruvi.ui.common.send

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
    send(ctx, "gruvi-$name.png", "image/png") { img.compress(Bitmap.CompressFormat.PNG, 100, it) }
}
