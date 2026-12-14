package gruvi.infra.media

import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import gruvi.eq.Curve
import gruvi.source.Level
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@UnstableApi
class Gain(
    private val player: Player,
    private val p: Parts,
    private val curve: Flow<Curve>,
    private val scope: CoroutineScope,
) {
    fun attach() {
        scope.launch {
            combine(p.line.loud, p.settings.level, curve) { loud, on, c ->
                Level.amp((if (on) Level.gain(loud) else 0.0) + c.pre).toFloat()
            }
                .collect { player.volume = it }
        }
    }
}
