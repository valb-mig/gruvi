package gruvi.ui.kit

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import gruvi.jvm.yt.Thumb
import gruvi.tint.Tint
import gruvi.track.Art
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal const val PX = 16

private val tints =
    object : LinkedHashMap<String, Tint>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Tint>?) = size > 96
    }

internal suspend fun shrink(
    ctx: Context,
    art: Art,
    side: Int,
): Bitmap? {
    val req =
        ImageRequest
            .Builder(ctx)
            .data(Thumb.at(art.url, side))
            .size(side)
            .allowHardware(false)
            .build()
    val img = (SingletonImageLoader.get(ctx).execute(req) as? SuccessResult)?.image ?: return null
    return withContext(Dispatchers.Default) { img.toBitmap() }
}

private suspend fun extract(
    ctx: Context,
    art: Art,
): Tint? {
    synchronized(tints) { tints[art.url] }?.let { return it }
    val bmp = shrink(ctx, art, PX) ?: return null
    val t =
        withContext(Dispatchers.Default) {
            val px = IntArray(PX * PX)
            Bitmap.createScaledBitmap(bmp, PX, PX, true).getPixels(px, 0, PX, 0, 0, PX, PX)
            Tint.of(px)
        } ?: return null
    synchronized(tints) { tints[art.url] = t }
    return t
}

@Composable
fun tint(art: Art?): Tint? {
    val ctx = LocalContext.current
    val t by produceState(art?.let { synchronized(tints) { tints[it.url] } }, art) { value = art?.let { extract(ctx, it) } }
    return t
}
