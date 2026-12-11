package gruvi.app

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import gruvi.event.Ctx.From
import gruvi.infra.media.Items
import gruvi.infra.media.Service
import gruvi.infra.media.Tree
import gruvi.track.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@UnstableApi
class Deck(private val ctx: Context) : Player.Listener {
    data class Cue(val track: Track, val from: From, val ref: String? = null)

    data class Now(
        val track: Track? = null,
        val from: From = From.Other,
        val ref: String? = null,
        val playing: Boolean = false,
        val len: Long = 0,
        val shuffle: Boolean = false,
        val repeat: Int = Player.REPEAT_MODE_OFF,
        val at: Int = -1,
        val loading: Boolean = false,
    )

    private var ctl: MediaController? = null
    private var linking = false
    private val waiting = mutableListOf<(MediaController) -> Unit>()
    private val s = MutableStateFlow(Now())
    private val q = MutableStateFlow<List<Track>>(emptyList())

    val now: StateFlow<Now> = s.asStateFlow()
    val queue: StateFlow<List<Track>> = q.asStateFlow()

    fun connect() {
        if (ctl != null || linking) return
        linking = true
        val f = MediaController.Builder(ctx, SessionToken(ctx, ComponentName(ctx, Service::class.java))).buildAsync()
        f.addListener({
            linking = false
            val c = runCatching { f.get() }.getOrNull() ?: return@addListener
            ctl = c
            c.addListener(this)
            sync(c, true)
            waiting.forEach { it(c) }
            waiting.clear()
        }, ContextCompat.getMainExecutor(ctx))
    }

    private fun on(block: (MediaController) -> Unit) {
        ctl?.let(block) ?: run {
            waiting += block
            connect()
        }
    }

    override fun onEvents(player: Player, events: Player.Events) =
        sync(
            player,
            events.contains(Player.EVENT_TIMELINE_CHANGED),
        )

    private fun sync(p: Player, list: Boolean) {
        val t = Items.track(p.currentMediaItem)
        s.value =
            Now(
                track = t,
                from = Items.from(p.currentMediaItem),
                ref = Items.ref(p.currentMediaItem),
                playing = p.isPlaying,
                len = p.duration.takeIf { it > 0 } ?: t?.ms ?: 0,
                shuffle = p.shuffleModeEnabled,
                repeat = p.repeatMode,
                at = p.currentMediaItemIndex,
                loading = p.playbackState == Player.STATE_BUFFERING,
            )
        if (list) q.value = (0 until p.mediaItemCount).mapNotNull { Items.track(p.getMediaItemAt(it)) }
    }

    fun pos(): Long = ctl?.currentPosition ?: 0

    fun play(list: List<Track>, at: Int, from: From, shuffle: Boolean = false) {
        if (list.isEmpty()) return
        on {
            it.shuffleModeEnabled = shuffle
            it.setMediaItems(list.map { t -> Items.of(t, from) }, if (shuffle) list.indices.random() else at, 0)
            it.prepare()
            it.play()
        }
    }

    fun cue(list: List<Cue>, at: Int = 0) {
        if (list.isEmpty()) return
        on {
            it.shuffleModeEnabled = false
            it.setMediaItems(list.map { c -> Items.of(c.track, c.from, ref = c.ref) }, at, 0)
            it.prepare()
            it.play()
        }
    }

    fun toggle() =
        on {
            if (it.isPlaying) {
                it.pause()
            } else {
                if (it.playbackState == Player.STATE_IDLE) it.prepare()
                it.play()
            }
        }

    fun next() = on { it.seekToNextMediaItem() }

    fun prev() = on { if (it.currentPosition > 3_000) it.seekTo(0) else it.seekToPreviousMediaItem() }

    fun seek(ms: Long) = on { it.seekTo(ms) }

    fun jump(i: Int) =
        on {
            it.seekTo(i, 0)
            it.play()
        }

    fun shuffle() = on { it.shuffleModeEnabled = !it.shuffleModeEnabled }

    fun repeat() = on { it.repeatMode = (it.repeatMode + 1) % 3 }

    fun after(t: Track, from: From) =
        on {
            if (it.mediaItemCount == 0) {
                play(listOf(t), 0, from)
            } else {
                it.addMediaItem(it.currentMediaItemIndex + 1, Items.of(t, from))
            }
        }

    fun last(t: Track, from: From) =
        on {
            if (it.mediaItemCount == 0) play(listOf(t), 0, from) else it.addMediaItem(Items.of(t, from))
        }

    fun drop(i: Int) = on { it.removeMediaItem(i) }

    fun move(
        from: Int,
        to: Int,
    ) = on { it.moveMediaItem(from, to) }

    fun reload() = on { it.sendCustomCommand(Tree.RELOAD, Bundle.EMPTY) }
}
