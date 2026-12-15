package gruvi.infra.media

import gruvi.play.Health
import gruvi.play.Signal
import gruvi.play.State
import gruvi.play.Step
import gruvi.source.Fault
import gruvi.time.Clock
import gruvi.track.Track
import gruvi.util.soft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class Watch(
    private val deck: Deck,
    private val feed: Feed,
    private val health: Health,
    private val net: Net,
    private val clock: Clock,
    private val scope: CoroutineScope,
) : Deck.Ear {
    private var fired = 0L
    private var gave = 0
    private var ticker: Job? = null
    private val line get() = feed.line

    override fun moved(
        c: Deck.Cue?,
        why: Deck.Why,
    ) {
        val id = c?.track?.id?.v
        line.focus(id)
        if (c == null) {
            health.on(Signal.Stop)
            return
        }
        line.know(c.track)
        health.on(Signal.Next(Track.Id(id!!)))
        if (feed.local(id) != null) scope.launch { soft { line.open(id) } }
    }

    override fun phase(p: Deck.Phase) {
        when (p) {
            Deck.Phase.Buffering -> {
                health.on(Signal.Load)
                watch()
            }
            Deck.Phase.Ready -> {
                gave = 0
                ticker?.cancel()
                health.on(if (deck.live()) Signal.Play else Signal.Pause)
            }
            Deck.Phase.Ended -> {
                ticker?.cancel()
                health.on(Signal.Stop)
            }
            Deck.Phase.Idle -> ticker?.cancel()
        }
    }

    override fun playing(on: Boolean) {
        if (!deck.loading() && deck.cur() != null) health.on(if (on) Signal.Play else Signal.Pause)
    }

    override fun near(next: Deck.Cue) {
        val id = next.track.id.v
        line.know(next.track)
        if (feed.local(id) != null) return
        scope.launch { soft { feed.save(id, feed.cache) } }
    }

    override fun failed(
        id: String,
        error: String?,
    ) {
        val f = feed.fault(id) ?: Fault(Fault.Kind.Decode, client = client(id))
        health.on(Signal.Fail(f))?.let { act(id, it, f) }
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

    private fun tick() {
        if (deck.now.value.loading) health.on(Signal.Tick)
        val s = health.state.value
        if (s !is State.Stalled || clock.now() - s.since < GIVE || fired == s.since) return
        fired = s.since
        val id =
            deck.now.value.track
                ?.id
                ?.v ?: return
        val f = Fault(Fault.Kind.Stall, client = client(id))
        health.on(Signal.Fail(f))?.let { act(id, it, f) }
    }

    private fun act(
        id: String,
        step: Step,
        f: Fault,
    ) {
        when (step) {
            Step.Refresh -> {
                line.drop(id)
                deck.retry()
            }
            Step.Mint -> {
                line.drop(id)
                deck.retry()
            }
            Step.Switch -> {
                f.client?.let { line.avoid(id, it) }
                line.drop(id)
                deck.retry()
            }
            Step.Wait ->
                scope.launch {
                    net.await(30_000)
                    line.drop(id)
                    deck.retry()
                }
            Step.Alt ->
                scope.launch {
                    if (soft { line.alt(id) } == true) deck.retry() else give()
                }
            Step.Give -> give()
        }
    }

    private fun give() {
        if (++gave < TRIES) return deck.skip()
        gave = 0
        deck.pause()
    }

    private fun client(id: String) =
        line.playing.value
            ?.takeIf { it.track.id.v == id }
            ?.stream
            ?.fmt
            ?.client

    private companion object {
        const val GIVE = 20_000L
        const val TRIES = 3
    }
}
