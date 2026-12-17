package gruvi.ui.kit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import gruvi.tint.Grade
import gruvi.track.Art
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SIDE = 64
private const val SOFT = 8

private val hazes =
    object : LinkedHashMap<String, ImageBitmap>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?) = size > 8
    }

private suspend fun blur(
    ctx: Context,
    art: Art,
): ImageBitmap? {
    synchronized(hazes) { hazes[art.url] }?.let { return it }
    val bmp = shrink(ctx, art, SIDE) ?: return null
    val img =
        withContext(Dispatchers.Default) {
            val src = Bitmap.createScaledBitmap(bmp, SIDE, SIDE, true)
            val px = IntArray(SIDE * SIDE).also { src.getPixels(it, 0, SIDE, 0, 0, SIDE, SIDE) }
            val soft = Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(src, SOFT, SOFT, true), SIDE, SIDE, true)
            val out = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(Grade.haze(px, 0.85f, 0.42f)) }
            Canvas(out).drawBitmap(soft, 0f, 0f, paint)
            out.asImageBitmap()
        }
    synchronized(hazes) { hazes[art.url] = img }
    return img
}

@Composable
fun Haze(
    art: Art?,
    modifier: Modifier = Modifier,
    veil: Boolean = true,
) {
    val ctx = LocalContext.current
    val img by produceState(art?.let { synchronized(hazes) { hazes[it.url] } }, art) { value = art?.let { blur(ctx, it) } }
    val bg = Kit.c.bg
    Box(modifier.fillMaxSize().background(bg)) {
        Crossfade(img, Modifier.fillMaxSize(), tween(900, easing = Ease), label = "haze") { b ->
            if (b != null) {
                Image(
                    b,
                    null,
                    Modifier.fillMaxSize().graphicsLayer {
                        scaleX = 1.3f
                        scaleY = 1.3f
                    },
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.High,
                )
            }
        }
        if (veil) {
            Box(
                Modifier.fillMaxSize().drawWithCache {
                    val fade = Brush.verticalGradient(
                        0f to bg.copy(alpha = 0.45f), 0.3f to Color.Transparent, 0.6f to bg.copy(alpha = 0.55f),
                        1f to bg,
                    )
                    onDrawBehind {
                        drawRect(bg, alpha = 0.28f)
                        drawRect(fade)
                    }
                },
            )
        }
    }
}
