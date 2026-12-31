package gruvi.tv.ui.kit

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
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

private const val PX = 16

suspend fun deep(
    ctx: Context,
    art: Art,
): Color? {
    val req =
        ImageRequest
            .Builder(ctx)
            .data(Thumb.at(art.url, PX))
            .size(PX)
            .allowHardware(false)
            .build()
    val img = (SingletonImageLoader.get(ctx).execute(req) as? SuccessResult)?.image ?: return null
    return withContext(Dispatchers.Default) {
        val px = IntArray(PX * PX)
        Bitmap.createScaledBitmap(img.toBitmap(), PX, PX, true).getPixels(px, 0, PX, 0, 0, PX, PX)
        Tint.of(px)?.let { Color(it.deep) }
    }
}
