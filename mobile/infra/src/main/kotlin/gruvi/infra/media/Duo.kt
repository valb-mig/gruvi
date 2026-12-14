package gruvi.infra.media

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingSimpleBasePlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters.AudioOffloadPreferences
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import gruvi.play.Fade
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@UnstableApi
class Duo(
    private val a: ExoPlayer,
    private val b: ExoPlayer,
    private val attrs: AudioAttributes,
    private val secs: StateFlow<Int>,
    fx: Flow<Boolean>,
    private val scope: CoroutineScope,
) : ForwardingSimpleBasePlayer(a) {
    private var lead = a
    private var tail: ExoPlayer? = null
    private var primed: String? = null
    private var span = 0L
    private var norm = 1f
    private var gone = 1f
    private var auto = false
    private var job: Job? = null

    private val spare get() = if (lead === a) b else a

    init {
        addListener(
            object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) = arm()
            },
        )
        scope.launch {
            secs.collect {
                if (it == 0) {
                    settle()
                    spare.stop()
                    primed = null
                }
                arm()
            }
        }
        scope.launch {
            combine(secs, fx) { s, on -> s == 0 && !on }
                .distinctUntilChanged()
                .collect(::offload)
        }
    }

    override fun getState(): State {
        val s = super.getState().buildUpon().setVolume(norm)
        if (auto) {
            auto = false
            s.setPositionDiscontinuity(Player.DISCONTINUITY_REASON_AUTO_TRANSITION, 0)
        }
        return s.build()
    }

    override fun handleSetVolume(
        volume: Float,
        type: Int,
    ): ListenableFuture<*> {
        norm = volume
        if (span == 0L) lead.volume = norm
        return Futures.immediateVoidFuture()
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        tail?.playWhenReady = playWhenReady
        return super.handleSetPlayWhenReady(playWhenReady)
    }

    override fun handleSeek(
        mediaItemIndex: Int,
        positionMs: Long,
        seekCommand: Int,
    ): ListenableFuture<*> {
        settle()
        return super.handleSeek(mediaItemIndex, positionMs, seekCommand)
    }

    override fun handleSetMediaItems(
        mediaItems: MutableList<MediaItem>,
        startIndex: Int,
        startPositionMs: Long,
    ): ListenableFuture<*> {
        settle()
        return super.handleSetMediaItems(mediaItems, startIndex, startPositionMs)
    }

    override fun handleStop(): ListenableFuture<*> {
        settle()
        spare.stop()
        primed = null
        return super.handleStop()
    }

    override fun handleRelease(): ListenableFuture<*> {
        job?.cancel()
        val other = spare
        val f = super.handleRelease()
        other.release()
        return f
    }

    private fun arm() {
        job?.cancel()
        if (secs.value <= 0 || !lead.isPlaying) return
        job =
            scope.launch {
                while (isActive) {
                    step()
                    delay(if (span > 0) FRAME else WAIT)
                }
            }
    }

    private fun step() {
        if (span > 0) return blend()
        if (lead.repeatMode == Player.REPEAT_MODE_ONE) return
        val len = lead.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: return
        val n = lead.nextMediaItemIndex.takeIf { it != C.INDEX_UNSET } ?: return
        val next = lead.getMediaItemAt(n)
        val left = len - lead.currentPosition
        if (left <= Fade.LEAD && primed != next.mediaId) prime(next)
        val ready = primed == next.mediaId && spare.playbackState == Player.STATE_READY
        val d = Fade.span(secs.value, len, Items.from(lead.currentMediaItem), lead.shuffleModeEnabled, ready) ?: return
        if (left <= d) cross(n, d)
    }

    private fun prime(item: MediaItem) {
        val s = spare
        primed = item.mediaId
        s.volume = 0f
        s.playWhenReady = false
        s.setMediaItem(item)
        s.prepare()
    }

    private fun cross(
        n: Int,
        d: Long,
    ) {
        val out = lead
        val inn = spare
        val list = (0 until out.mediaItemCount).map(out::getMediaItemAt)
        inn.addMediaItems(0, list.subList(0, n))
        inn.addMediaItems(list.subList(n + 1, list.size))
        inn.setShuffleOrder(DefaultShuffleOrder(order(out), System.nanoTime()))
        inn.shuffleModeEnabled = out.shuffleModeEnabled
        inn.repeatMode = out.repeatMode
        val at = out.currentMediaItemIndex
        if (at + 1 < out.mediaItemCount) out.removeMediaItems(at + 1, out.mediaItemCount)
        if (at > 0) out.removeMediaItems(0, at)
        out.repeatMode = Player.REPEAT_MODE_OFF
        out.setAudioAttributes(attrs, false)
        inn.setAudioAttributes(attrs, true)
        inn.play()
        tail = out
        gone = norm
        span = d
        lead = inn
        primed = null
        auto = true
        setPlayer(inn)
        blend()
    }

    private fun blend() {
        val k = lead.currentPosition.toDouble() / span
        lead.volume = norm * Fade.rise(k).toFloat()
        tail?.volume = gone * Fade.fall(k).toFloat()
        if (k >= 1.0) settle()
    }

    private fun settle() {
        if (span == 0L) return
        span = 0
        tail?.let {
            it.stop()
            it.clearMediaItems()
        }
        tail = null
        lead.volume = norm
    }

    private fun offload(on: Boolean) {
        val mode = if (on) AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED else AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
        listOf(a, b).forEach {
            it.trackSelectionParameters =
                it.trackSelectionParameters
                    .buildUpon()
                    .setAudioOffloadPreferences(
                        AudioOffloadPreferences
                            .Builder()
                            .setAudioOffloadMode(mode)
                            .setIsGaplessSupportRequired(false)
                            .build(),
                    ).build()
        }
    }

    private fun order(p: Player): IntArray {
        val t = p.currentTimeline
        val out = ArrayList<Int>(t.windowCount)
        var i = t.getFirstWindowIndex(true)
        while (i != C.INDEX_UNSET && out.size < t.windowCount) {
            out += i
            i = t.getNextWindowIndex(i, Player.REPEAT_MODE_OFF, true)
        }
        return out.toIntArray()
    }

    private companion object {
        const val FRAME = 33L
        const val WAIT = 500L
    }
}
