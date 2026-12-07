package gruvi.ui.kit

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import gruvi.jvm.yt.Thumb
import gruvi.tint.Aura
import gruvi.track.Art
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SRC = 16
private const val WIDE = 2.08f

private val glows =
    object : LinkedHashMap<String, ImageBitmap>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?) = size > 64
    }

private suspend fun tiny(
    ctx: Context,
    art: Art,
): IntArray? {
    val req =
        ImageRequest
            .Builder(ctx)
            .data(Thumb.at(art.url, SRC))
            .size(SRC)
            .allowHardware(false)
            .build()
    val img = (SingletonImageLoader.get(ctx).execute(req) as? SuccessResult)?.image ?: return null
    return withContext(Dispatchers.Default) {
        val bmp = Bitmap.createScaledBitmap(img.toBitmap(), Aura.TINY, Aura.TINY, true)
        IntArray(Aura.TINY * Aura.TINY).also { bmp.getPixels(it, 0, Aura.TINY, 0, 0, Aura.TINY, Aura.TINY) }
    }
}

private suspend fun glow(
    ctx: Context,
    arts: List<Art>,
    wide: Boolean,
    key: String,
): ImageBitmap? {
    synchronized(glows) { glows[key] }?.let { return it }
    val covers = arts.mapNotNull { tiny(ctx, it) }
    val img =
        withContext(Dispatchers.Default) {
            Aura.of(covers, wide)?.let { Bitmap.createBitmap(it.px, it.w, it.h, Bitmap.Config.ARGB_8888).asImageBitmap() }
        } ?: return null
    synchronized(glows) { glows[key] = img }
    return img
}

private fun dots(side: Int): ImageBitmap {
    val img = ImageBitmap(side, side)
    Canvas(img).drawCircle(Offset(side / 2f, side / 2f), side * 0.18f, Paint().apply { color = Color.White.copy(alpha = 0.09f) })
    return img
}

fun Modifier.grain(): Modifier =
    drawWithCache {
        val brush = ShaderBrush(ImageShader(dots(5.dp.roundToPx()), TileMode.Repeated, TileMode.Repeated))
        val edge = 1.dp.toPx()
        val r = Radius.xl.toPx() - edge / 2
        onDrawWithContent {
            drawContent()
            drawRect(brush)
            drawRoundRect(
                Color.White.copy(alpha = 0.08f),
                Offset(edge / 2, edge / 2),
                Size(size.width - edge, size.height - edge),
                CornerRadius(r, r),
                Stroke(edge),
            )
        }
    }

@Composable
fun Halo(
    arts: List<Art?>,
    modifier: Modifier = Modifier,
    wide: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val ctx = LocalContext.current
    val three = arts.filterNotNull().distinct().take(3)
    val key = three.joinToString("|") { it.url } + if (wide) "|w" else ""
    val img by produceState(synchronized(glows) { glows[key] }, key) {
        if (value == null && three.isNotEmpty()) value = glow(ctx, three, wide, key)
    }
    val shape = RoundedCornerShape(Radius.xl)
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(if (wide) WIDE else 1f)
            .clip(shape)
            .background(Kit.c.bg)
            .grain(),
    ) {
        img?.let { Image(it, null, Modifier.matchParentSize(), contentScale = ContentScale.FillBounds) }
        content()
    }
}
