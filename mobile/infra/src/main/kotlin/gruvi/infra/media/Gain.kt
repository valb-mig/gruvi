package gruvi.infra.media

import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import gruvi.source.Level
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@UnstableApi
class Gain(
    private val player: Player,
    private val p: Parts,
    private val scope: CoroutineScope,
) {
    fun attach() {
        scope.launch {
            combine(p.line.loud, p.settings.level) { loud, on -> if (on) Level.amp(Level.gain(loud)).toFloat() else 1f }
                .collect { player.volume = it }
        }
    }
}
