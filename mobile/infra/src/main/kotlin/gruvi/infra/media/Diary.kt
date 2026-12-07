package gruvi.infra.media

import android.os.SystemClock
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import gruvi.event.Ctx.From
import gruvi.track.Track
import kotlinx.coroutines.launch

@UnstableApi
class Diary(
    private val player: Player,
    private val p: Parts,
) : Player.Listener {
    private var cur: Track? = null
    private var from = From.Other
    private var played = 0L
    private var since = 0L
    private var known = 0L

    fun attach() = player.addListener(this)

    override fun onPlaybackStateChanged(state: Int) {
        if (state == Player.STATE_READY && cur != null) player.duration.takeIf { it > 0 }?.let { known = it }
    }

    override fun onIsPlayingChanged(playing: Boolean) {
        if (playing) since = SystemClock.elapsedRealtime() else bank()
    }

    private fun bank() {
        if (since == 0L) return
        played += SystemClock.elapsedRealtime() - since
        since = 0L
    }

    override fun onMediaItemTransition(item: MediaItem?, reason: Int) {
        bank()
        val ended =
            reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
        close(ended)
        val t = Items.track(item) ?: return
        val f = Items.from(item)
        val again = reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
        cur = t
        from = f
        known = t.ms ?: 0
        if (player.isPlaying) since = SystemClock.elapsedRealtime()
        p.bg.launch {
            if (again) p.tracker.repeat(t, f)
            p.tracker.start(t, f)
        }
    }

    fun close(ended: Boolean = false) {
        bank()
        val t = cur ?: return
        val f = from
        val ms = played
        val n = known.takeIf { it > 0 }
        cur = null
        played = 0
        known = 0
        p.bg.launch { p.tracker.stop(t, f, ms, ended, n) }
    }
}
