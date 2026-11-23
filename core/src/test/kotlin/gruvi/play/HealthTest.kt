package gruvi.play

import gruvi.source.Fault
import gruvi.source.Fault.Kind
import gruvi.time.Fake
import gruvi.track.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class HealthTest {
    private val clock = Fake()
    private val h = Health(clock)
    private val f403 = Fault(Kind.Forbidden, 403, "TVHTML5")

    @Test
    fun happyPath() {
        h.on(Signal.Next(Track.Id("a")))
        assertIs<State.Resolving>(h.state.value)
        h.on(Signal.Load)
        h.on(Signal.Play)
        assertEquals(State.Playing, h.state.value)
        assertEquals(3, h.log.value.size)
    }

    @Test
    fun stallAfterEightSeconds() {
        h.on(Signal.Load)
        clock.t += 7_999
        h.on(Signal.Tick)
        assertIs<State.Loading>(h.state.value)
        clock.t += 1
        h.on(Signal.Tick)
        assertIs<State.Stalled>(h.state.value)
        h.on(Signal.Load)
        assertIs<State.Stalled>(h.state.value)
        h.on(Signal.Play)
        assertEquals(State.Playing, h.state.value)
    }

    @Test
    fun forbiddenSwitchesClient() {
        val step = h.on(Signal.Fail(f403))
        assertEquals(Step.Switch, step)
        val s = h.state.value
        assertIs<State.Recovering>(s)
        assertEquals(1, s.n)
    }

    @Test
    fun budgetRunsOut() {
        repeat(3) { assertEquals(Step.Switch, h.on(Signal.Fail(f403))) }
        assertEquals(Step.Give, h.on(Signal.Fail(f403)))
        assertIs<State.Dead>(h.state.value)
        h.on(Signal.Pause)
        assertIs<State.Dead>(h.state.value)
    }

    @Test
    fun budgetRefillsAfterWindow() {
        repeat(3) { h.on(Signal.Fail(f403)) }
        clock.t += 30_000
        assertEquals(Step.Switch, h.on(Signal.Fail(f403)))
    }

    @Test
    fun nextTrackResetsBudget() {
        repeat(3) { h.on(Signal.Fail(f403)) }
        h.on(Signal.Next(Track.Id("b")))
        assertEquals(Step.Switch, h.on(Signal.Fail(f403)))
    }

    @Test
    fun recoveringSurvivesResolveAndLoad() {
        h.on(Signal.Fail(Fault(Kind.Expired)))
        h.on(Signal.Resolve)
        h.on(Signal.Load)
        assertIs<State.Recovering>(h.state.value)
        assertNull(h.on(Signal.Play))
        assertEquals(State.Playing, h.state.value)
    }

    @Test
    fun stepsPerFault() {
        assertEquals(Step.Refresh, Step.of(Fault(Kind.Expired)))
        assertEquals(Step.Mint, Step.of(Fault(Kind.Token)))
        assertEquals(Step.Wait, Step.of(Fault(Kind.Network)))
        assertEquals(Step.Alt, Step.of(Fault(Kind.Unplayable)))
        assertEquals(Step.Refresh, Step.of(Fault(Kind.Stall)))
    }
}
