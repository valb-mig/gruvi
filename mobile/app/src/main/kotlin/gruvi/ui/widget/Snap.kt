package gruvi.ui.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import androidx.media3.common.util.UnstableApi
import gruvi.app.App
import gruvi.infra.media.Keep
import gruvi.tint.Grade
import gruvi.track.Track
import gruvi.ui.kit.shrink
import gruvi.util.soft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class Snap(
    val track: Track? = null,
    val playing: Boolean = false,
    val liked: Boolean = false,
    val cover: Bitmap? = null,
    val tone: Bitmap? = null,
)

@UnstableApi
suspend fun snap(ctx: Context): Snap {
    val g = (ctx.applicationContext as App).graph
    val s = Keep.now(g.kv) ?: return Snap()
    val t = s.track
    val liked = soft { g.lib.liked(t.id).first() } ?: false
    val cover = t.art?.let { soft { shrink(ctx, it, COVER) } }
    val tone = cover?.let { withContext(Dispatchers.Default) { tone(it) } }
    return Snap(t, s.playing, liked, cover, tone)
}

private fun tone(src: Bitmap): Bitmap {
    val px = IntArray(SIDE * SIDE).also { Bitmap.createScaledBitmap(src, SIDE, SIDE, true).getPixels(it, 0, SIDE, 0, 0, SIDE, SIDE) }
    val soft = Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(src, SOFT, SOFT, true), W, H, true)
    val out = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
    val c = Canvas(out)
    c.drawBitmap(soft, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(Grade.haze(px, 0.85f, 0.42f)) })
    val fade = LinearGradient(0f, 0f, W * 0.7f, 0f, LIT, 0, Shader.TileMode.CLAMP)
    c.drawRect(
        0f, 0f, W.toFloat(), H.toFloat(),
        Paint().apply {
            shader = fade
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        },
    )
    return out
}

private const val COVER = 192
private const val SIDE = 16
private const val SOFT = 6
private const val W = 96
private const val H = 24
private const val LIT = 0x73000000
