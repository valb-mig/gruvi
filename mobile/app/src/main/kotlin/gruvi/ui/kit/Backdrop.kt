package gruvi.ui.kit

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import gruvi.tint.Dither
import gruvi.track.Art
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

private const val SRC = 64
private const val SIDE = 120

private val dithers =
    object : LinkedHashMap<String, ImageBitmap>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?) = size > 8
    }

private suspend fun dither(
    ctx: Context,
    art: Art,
): ImageBitmap? {
    synchronized(dithers) { dithers[art.url] }?.let { return it }
    val bmp = shrink(ctx, art, SRC) ?: return null
    val img =
        withContext(Dispatchers.Default) {
            val px = IntArray(SRC * SRC)
            Bitmap.createScaledBitmap(bmp, SRC, SRC, true).getPixels(px, 0, SRC, 0, 0, SRC, SRC)
            Dither.of(px, SRC, SIDE)?.let { Bitmap.createBitmap(it.px, it.side, it.side, Bitmap.Config.ARGB_8888).asImageBitmap() }
        } ?: return null
    synchronized(dithers) { dithers[art.url] = img }
    return img
}

@Composable
fun Backdrop(
    art: Art?,
    base: Color,
    modifier: Modifier = Modifier,
    alpha: Float = 0.26f,
    zoom: Float = 0.6f,
    from: Float = 0f,
) {
    val ctx = LocalContext.current
    val img by produceState(art?.let { synchronized(dithers) { dithers[it.url] } }, art) { value = art?.let { dither(ctx, it) } }
    Crossfade(img, modifier, tween(600, easing = Ease), label = "backdrop") { b ->
        if (b != null) {
            Spacer(
                Modifier.fillMaxSize().drawWithCache {
                    val k = max(size.height / b.height, size.width * zoom / b.width)
                    val w = b.width * k
                    val h = b.height * k
                    val x = (size.width - w) / 2
                    val edge = w / 4
                    val at = IntOffset(x.roundToInt(), ((size.height - h) / 2).roundToInt())
                    val out = IntSize(w.roundToInt(), h.roundToInt())
                    val left = Brush.horizontalGradient(listOf(base, Color.Transparent), x, x + edge)
                    val right = Brush.horizontalGradient(listOf(Color.Transparent, base), x + w - edge, x + w)
                    val fade = Brush.verticalGradient(0f to Color.Transparent, from to Color.Transparent, 1f to base)
                    onDrawBehind {
                        clipRect {
                            drawImage(b, dstOffset = at, dstSize = out, alpha = alpha, filterQuality = FilterQuality.None)
                        }
                        if (x > 0) {
                            drawRect(left, Offset(x, 0f), Size(edge, size.height))
                            drawRect(right, Offset(x + w - edge, 0f), Size(edge, size.height))
                        }
                        drawRect(fade)
                    }
                },
            )
        }
    }
}
