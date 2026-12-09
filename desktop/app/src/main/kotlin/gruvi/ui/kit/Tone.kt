package gruvi.ui.kit

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.asComposeImageBitmap
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import gruvi.jvm.yt.Thumb
import gruvi.tint.Tint
import gruvi.track.Art
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Bitmap

val Ease = CubicBezierEasing(0.22f, 0.8f, 0.24f, 1f)

internal const val PX = 48

private val tints =
    object : LinkedHashMap<String, Tint>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Tint>?) = size > 96
    }

internal suspend fun shrink(
    ctx: PlatformContext,
    art: Art,
    side: Int,
): Bitmap? {
    val req =
        ImageRequest
            .Builder(ctx)
            .data(Thumb.at(art.url, side))
            .size(side)
            .build()
    val img = (SingletonImageLoader.get(ctx).execute(req) as? SuccessResult)?.image ?: return null
    return withContext(Dispatchers.Default) { img.toBitmap(side, side) }
}

private suspend fun extract(
    ctx: PlatformContext,
    art: Art,
): Tint? {
    synchronized(tints) { tints[art.url] }?.let { return it }
    val bmp = shrink(ctx, art, PX) ?: return null
    val t =
        withContext(Dispatchers.Default) {
            val px = IntArray(PX * PX)
            bmp.asComposeImageBitmap().readPixels(px)
            Tint.of(px)
        } ?: return null
    synchronized(tints) { tints[art.url] = t }
    return t
}

@Composable
fun tint(art: Art?): Tint? {
    val ctx = LocalPlatformContext.current
    val t by produceState(art?.let { synchronized(tints) { tints[it.url] } }, art) { value = art?.let { extract(ctx, it) } }
    return t
}
