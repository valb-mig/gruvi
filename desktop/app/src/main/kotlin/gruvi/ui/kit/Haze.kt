package gruvi.ui.kit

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import coil3.PlatformContext
import coil3.compose.LocalPlatformContext
import gruvi.track.Art
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.ColorFilter
import org.jetbrains.skia.ColorMatrix
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Surface

private const val SIDE = 64

private val hazes =
    object : LinkedHashMap<String, ImageBitmap>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?) = size > 16
    }

private fun grade(
    sat: Float,
    gain: Float,
): ColorFilter {
    val r = 0.2126f * (1 - sat)
    val g = 0.7152f * (1 - sat)
    val b = 0.0722f * (1 - sat)
    return ColorFilter.makeMatrix(
        ColorMatrix(
            (r + sat) * gain, g * gain, b * gain, 0f, 0f,
            r * gain, (g + sat) * gain, b * gain, 0f, 0f,
            r * gain, g * gain, (b + sat) * gain, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
}

private fun luma(c: Int): Double = (0.2126 * ((c shr 16) and 0xFF) + 0.7152 * ((c shr 8) and 0xFF) + 0.0722 * (c and 0xFF)) / 255

private suspend fun blur(
    ctx: PlatformContext,
    art: Art,
): ImageBitmap? {
    synchronized(hazes) { hazes[art.url] }?.let { return it }
    val bmp = shrink(ctx, art, SIDE) ?: return null
    val img =
        withContext(Dispatchers.Default) {
            val px = IntArray(SIDE * SIDE)
            bmp.asComposeImageBitmap().readPixels(px)
            val light = px.sumOf { luma(it) } / px.size
            val surface = Surface.makeRasterN32Premul(SIDE, SIDE)
            val paint =
                Paint().apply {
                    imageFilter = ImageFilter.makeBlur(5f, 5f, FilterTileMode.CLAMP)
                    colorFilter = grade(1.6f, minOf(0.62f, (0.3 / light.coerceAtLeast(0.01)).toFloat()))
                }
            surface.canvas.drawImage(Image.makeFromBitmap(bmp), 0f, 0f, paint)
            surface.makeImageSnapshot().toComposeImageBitmap()
        }
    synchronized(hazes) { hazes[art.url] = img }
    return img
}

@Composable
fun Haze(
    art: Art?,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalPlatformContext.current
    val img by produceState(art?.let { synchronized(hazes) { hazes[it.url] } }, art) { value = art?.let { blur(ctx, it) } }
    val bg = Kit.c.bg
    val scrim = Kit.c.scrim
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
        Box(
            Modifier.fillMaxSize().drawWithCache {
                val center = Offset(size.width / 2, size.height * 0.4f)
                val ry = size.height * 0.99f
                val brush = Brush.radialGradient(0.27f to Color.Transparent, 0.68f to scrim, 1f to bg, center = center, radius = ry)
                onDrawBehind {
                    scale(size.width * 1.32f / ry, 1f, center) {
                        drawRect(brush, Offset(-size.width, -size.height), Size(size.width * 3, size.height * 3))
                    }
                }
            },
        )
    }
}
