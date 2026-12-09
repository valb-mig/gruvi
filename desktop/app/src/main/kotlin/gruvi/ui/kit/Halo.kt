package gruvi.ui.kit

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.PlatformContext
import coil3.compose.LocalPlatformContext
import gruvi.tint.Aura
import gruvi.track.Art
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.ceil

private val halos =
    object : LinkedHashMap<String, ImageBitmap>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?) = size > 48
    }

private val dot = Color(0x17FFFCF5)
private val edge = Color(0x14FFFCF5)

private suspend fun tiny(
    ctx: PlatformContext,
    art: Art,
): IntArray? {
    val bmp = shrink(ctx, art, PX) ?: return null
    return withContext(Dispatchers.Default) {
        val px = IntArray(PX * PX)
        bmp.asComposeImageBitmap().readPixels(px)
        val n = Aura.TINY
        val k = PX / n
        IntArray(n * n) { i ->
            var r = 0
            var g = 0
            var b = 0
            for (y in 0 until k) {
                for (x in 0 until k) {
                    val c = px[((i / n) * k + y) * PX + (i % n) * k + x]
                    r += c shr 16 and 0xFF
                    g += c shr 8 and 0xFF
                    b += c and 0xFF
                }
            }
            val m = k * k
            (0xFF shl 24) or (r / m shl 16) or (g / m shl 8) or (b / m)
        }
    }
}

internal fun raster(
    px: IntArray,
    w: Int,
    h: Int,
): ImageBitmap {
    val bytes = ByteBuffer.allocate(px.size * 4).order(ByteOrder.LITTLE_ENDIAN).apply { asIntBuffer().put(px) }.array()
    return Image.makeRaster(ImageInfo(w, h, ColorType.BGRA_8888, ColorAlphaType.OPAQUE), bytes, w * 4).toComposeImageBitmap()
}

private suspend fun glow(
    ctx: PlatformContext,
    arts: List<Art>,
    wide: Boolean,
    key: String,
): ImageBitmap? {
    synchronized(halos) { halos[key] }?.let { return it }
    val covers = arts.mapNotNull { tiny(ctx, it) }
    val img = withContext(Dispatchers.Default) { Aura.of(covers, wide)?.let { raster(it.px, it.w, it.h) } } ?: return null
    synchronized(halos) { halos[key] = img }
    return img
}

@Composable
fun Halo(
    arts: List<Art>,
    wide: Boolean,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalPlatformContext.current
    val key = arts.joinToString("|") { it.url } + if (wide) "|w" else ""
    val img by produceState(synchronized(halos) { halos[key] }, key) { value = glow(ctx, arts, wide, key) }
    val shape = RoundedCornerShape(Radius.xl)
    Box(
        modifier
            .clip(shape)
            .background(Kit.c.bg)
            .grain(Radius.xl),
    ) {
        Crossfade(img, Modifier.fillMaxSize(), tween(400, easing = Ease), label = "halo") { b ->
            if (b != null) {
                Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.Low)
            }
        }
    }
}

fun Modifier.grain(
    corner: Dp,
    over: Boolean = true,
): Modifier =
    drawWithCache {
        val pitch = 5.dp.toPx()
        val side = ceil(pitch).toInt().coerceAtLeast(2)
        val tile = ImageBitmap(side, side)
        Canvas(tile).drawCircle(Offset(side / 2f, side / 2f), 0.6.dp.toPx(), Paint().apply { color = dot })
        val dots = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
        val line = 1.dp.toPx()
        val round = CornerRadius(corner.toPx() - line / 2)
        onDrawWithContent {
            if (!over) drawRect(dots)
            drawContent()
            if (over) drawRect(dots)
            drawRoundRect(edge, Offset(line / 2, line / 2), Size(size.width - line, size.height - line), round, Stroke(line))
        }
    }
