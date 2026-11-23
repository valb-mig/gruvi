package gruvi.infra.media

import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import gruvi.play.Signal
import gruvi.play.State
import gruvi.play.Step
import gruvi.source.Fault
import gruvi.track.Track
import gruvi.util.soft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@UnstableApi
class Watch(
    private val player: Player,
    private val p: Parts,
    private val scope: CoroutineScope,
) : Player.Listener {
    private var fired = 0L
    private var ticker: Job? = null

    fun attach() = player.addListener(this)

    override fun onMediaItemTransition(item: MediaItem?, reason: Int) {
        val id = item?.mediaId
        p.line.focus(id)
        if (id == null) {
            p.health.on(Signal.Stop)
            return
        }
        Items.track(item)?.let(p.line::know)
        p.health.on(Signal.Next(Track.Id(id)))
    }

    override fun onPlaybackStateChanged(state: Int) {
        sync()
        if (state == Player.STATE_BUFFERING) watch() else ticker?.cancel()
    }

    private fun watch() {
        if (ticker?.isActive == true) return
        ticker =
            scope.launch {
                while (isActive) {
                    delay(1_000)
                    tick()
                }
            }
    }

    override fun onIsPlayingChanged(playing: Boolean) = sync()

    private fun sync() {
        when (player.playbackState) {
            Player.STATE_BUFFERING -> p.health.on(Signal.Load)
            Player.STATE_READY -> p.health.on(if (player.isPlaying) Signal.Play else Signal.Pause)
            Player.STATE_ENDED -> p.health.on(Signal.Stop)
            else -> {}
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        val id = player.currentMediaItem?.mediaId ?: return
        val f = Faults.of(error, client(id))
        p.health.on(Signal.Fail(f))?.let { act(id, it, f) }
    }

    private fun tick() {
        if (player.playbackState == Player.STATE_BUFFERING) p.health.on(Signal.Tick)
        val s = p.health.state.value
        if (s !is State.Stalled || p.clock.now() - s.since < GIVE || fired == s.since) return
        fired = s.since
        val id = player.currentMediaItem?.mediaId ?: return
        val f = Fault(Fault.Kind.Stall, client = client(id))
        p.health.on(Signal.Fail(f))?.let {
            player.stop()
            act(id, it, f)
        }
    }

    private fun act(id: String, step: Step, f: Fault) {
        when (step) {
            Step.Refresh -> {
                p.line.drop(id)
                retry()
            }
            Step.Mint -> {
                p.line.mint(id)
                p.line.drop(id)
                retry()
            }
            Step.Switch -> {
                f.client?.let { p.line.avoid(id, it) }
                p.line.drop(id)
                retry()
            }
            Step.Wait ->
                scope.launch {
                    p.net.await(30_000)
                    p.line.drop(id)
                    retry()
                }
            Step.Alt ->
                scope.launch {
                    if (soft { p.line.alt(id) } == true) retry() else give()
                }
            Step.Give -> give()
        }
    }

    private fun retry() {
        player.prepare()
        player.playWhenReady = true
    }

    private fun give() {
        if (!player.hasNextMediaItem()) return
        player.seekToNextMediaItem()
        retry()
    }

    private fun client(id: String) = p.line.playing.value?.takeIf { it.track.id.v == id }?.stream?.fmt?.client

    private companion object {
        const val GIVE = 20_000L
    }
}
