package gruvi.infra.media

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import gruvi.event.Ctx.From
import gruvi.track.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@UnstableApi
class Diary(
    private val player: Player,
    private val p: Parts,
    private val scope: CoroutineScope,
) : Player.Listener {
    private var cur: Track? = null
    private var from = From.Other
    private var played = 0L

    fun attach() {
        player.addListener(this)
        scope.launch {
            while (isActive) {
                delay(1_000)
                if (player.isPlaying) played += 1_000
            }
        }
    }

    override fun onMediaItemTransition(item: MediaItem?, reason: Int) {
        val ended =
            reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
        close(ended)
        val t = Items.track(item) ?: return
        val f = Items.from(item)
        val again = reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
        cur = t
        from = f
        p.bg.launch {
            if (again) p.tracker.repeat(t, f)
            p.tracker.start(t, f)
        }
    }

    fun close(ended: Boolean = false) {
        val t = cur ?: return
        val f = from
        val ms = played
        cur = null
        played = 0
        p.bg.launch { p.tracker.stop(t, f, ms, ended) }
    }
}
