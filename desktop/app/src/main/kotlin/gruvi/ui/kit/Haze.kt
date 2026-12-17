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
import androidx.compose.ui.draw.clipToBounds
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
import gruvi.tint.Grade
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

private class Mood(
    val sat: Float,
    val cap: Float,
    val dim: Float,
)

private val loud = Mood(1.6f, 0.62f, 0f)
private val calm = Mood(0.85f, 0.42f, 0.28f)

private fun key(
    art: Art,
    m: Mood,
) = "${art.url}|${m.sat}"

private suspend fun blur(
    ctx: PlatformContext,
    art: Art,
    m: Mood,
): ImageBitmap? {
    synchronized(hazes) { hazes[key(art, m)] }?.let { return it }
    val bmp = shrink(ctx, art, SIDE) ?: return null
    val img =
        withContext(Dispatchers.Default) {
            val px = IntArray(SIDE * SIDE)
            bmp.asComposeImageBitmap().readPixels(px)
            val surface = Surface.makeRasterN32Premul(SIDE, SIDE)
            val paint =
                Paint().apply {
                    imageFilter = ImageFilter.makeBlur(5f, 5f, FilterTileMode.CLAMP)
                    colorFilter = ColorFilter.makeMatrix(ColorMatrix(Grade.haze(px, m.sat, m.cap)))
                }
            surface.canvas.drawImage(Image.makeFromBitmap(bmp), 0f, 0f, paint)
            surface.makeImageSnapshot().toComposeImageBitmap()
        }
    synchronized(hazes) { hazes[key(art, m)] = img }
    return img
}

@Composable
fun Haze(
    art: Art?,
    modifier: Modifier = Modifier,
    quiet: Boolean = false,
    veil: Boolean = true,
) {
    val ctx = LocalPlatformContext.current
    val m = if (quiet) calm else loud
    val img by produceState(art?.let { synchronized(hazes) { hazes[key(it, m)] } }, art, m) { value = art?.let { blur(ctx, it, m) } }
    val bg = Kit.c.bg
    val scrim = Kit.c.scrim
    Box(modifier.fillMaxSize().clipToBounds().background(bg)) {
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
                    val center = Offset(size.width / 2, size.height * 0.4f)
                    val ry = size.height * 0.99f
                    val brush = Brush.radialGradient(0.27f to Color.Transparent, 0.68f to scrim, 1f to bg, center = center, radius = ry)
                    onDrawBehind {
                        if (m.dim > 0f) drawRect(bg, alpha = m.dim)
                        scale(size.width * 1.32f / ry, 1f, center) {
                            drawRect(brush, Offset(-size.width, -size.height), Size(size.width * 3, size.height * 3))
                        }
                    }
                },
            )
        }
    }
}
