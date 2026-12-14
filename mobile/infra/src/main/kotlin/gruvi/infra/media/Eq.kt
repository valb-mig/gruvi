package gruvi.infra.media

import android.content.Context
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.media.audiofx.Equalizer
import gruvi.eq.Curve
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class Eq(
    private val ctx: Context,
    private val session: Int,
    private val curve: Flow<Curve>,
    private val scope: CoroutineScope,
) {
    private var fx: Equalizer? = null

    fun attach() {
        announce(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
        scope.launch { curve.collect(::apply) }
    }

    fun close() {
        off()
        announce(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION)
    }

    private fun apply(c: Curve) {
        if (c.flat) return off()
        runCatching {
            val e = fx ?: Equalizer(0, session).also { fx = it }
            val (lo, hi) = e.bandLevelRange.let { it[0] to it[1] }
            for (b in 0 until e.numberOfBands) {
                val band = b.toShort()
                e.setBandLevel(band, (c.at(e.getCenterFreq(band) / 1_000) * 100).coerceIn(lo.toInt(), hi.toInt()).toShort())
            }
            e.enabled = true
        }
    }

    private fun off() {
        fx?.let { runCatching { it.release() } }
        fx = null
    }

    private fun announce(action: String) {
        ctx.sendBroadcast(
            Intent(action)
                .putExtra(AudioEffect.EXTRA_AUDIO_SESSION, session)
                .putExtra(AudioEffect.EXTRA_PACKAGE_NAME, ctx.packageName)
                .putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC),
        )
    }
}
