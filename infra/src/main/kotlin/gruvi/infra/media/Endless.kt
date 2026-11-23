package gruvi.infra.media

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import gruvi.event.Ctx.From
import gruvi.track.Track
import gruvi.util.soft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@UnstableApi
class Endless(
    private val player: Player,
    private val p: Parts,
    private val scope: CoroutineScope,
) : Player.Listener {
    private var seed: String? = null

    fun attach() = player.addListener(this)

    override fun onMediaItemTransition(item: MediaItem?, reason: Int) = check()

    override fun onTimelineChanged(timeline: Timeline, reason: Int) = check()

    private fun check() {
        val n = player.mediaItemCount
        if (n == 0 || n - player.currentMediaItemIndex > LEFT) return
        val id = player.currentMediaItem?.mediaId ?: return
        if (id == seed) return
        seed = id
        scope.launch {
            val have = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).mediaId }.toSet()
            val more =
                soft { p.catalog.radio(Track.Id(id)) }
                    .orEmpty()
                    .filter { it.id.v !in have }
                    .take(MORE)
            more.forEach(p.line::know)
            if (more.isNotEmpty()) player.addMediaItems(more.map { Items.of(it, From.Radio) })
        }
    }

    private companion object {
        const val LEFT = 2
        const val MORE = 25
    }
}
