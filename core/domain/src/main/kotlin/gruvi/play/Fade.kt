package gruvi.play

import gruvi.event.Ctx.From
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object Fade {
    val steps = listOf(0, 3, 6, 9, 12)
    const val LEAD = 10_000L
    private const val MIN = 1_000L

    fun span(
        secs: Int,
        len: Long?,
        from: From?,
        shuffle: Boolean,
        ready: Boolean,
    ): Long? {
        if (secs <= 0 || len == null || len <= 0 || !ready) return null
        if (from == From.Album && !shuffle) return null
        return minOf(secs * 1_000L, len / 3).takeIf { it >= MIN }
    }

    fun fall(t: Double): Double = cos(t.coerceIn(0.0, 1.0) * PI / 2)

    fun rise(t: Double): Double = sin(t.coerceIn(0.0, 1.0) * PI / 2)
}
