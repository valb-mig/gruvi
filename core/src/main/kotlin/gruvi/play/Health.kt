package gruvi.play

import gruvi.time.Clock
import gruvi.track.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class Health(
    private val clock: Clock,
    private val budget: Budget = Budget(),
    private val stall: Long = 8_000,
    private val cap: Int = 300,
) {
    data class Entry(val at: Long, val id: Track.Id?, val state: State)

    private val now = MutableStateFlow<State>(State.Idle)
    private val trail = MutableStateFlow<List<Entry>>(emptyList())
    private val tries = mutableListOf<Long>()
    private var id: Track.Id? = null

    val state: StateFlow<State> = now.asStateFlow()
    val log: StateFlow<List<Entry>> = trail.asStateFlow()

    @Synchronized
    fun on(s: Signal): Step? {
        val t = clock.now()
        val cur = now.value
        var step: Step? = null
        val next =
            when (s) {
                is Signal.Next -> {
                    id = s.id
                    tries.clear()
                    State.Resolving(t)
                }
                Signal.Resolve -> if (cur is State.Recovering) cur else State.Resolving(t)
                Signal.Load ->
                    if (cur is State.Loading ||
                        cur is State.Stalled ||
                        cur is State.Recovering
                    ) {
                        cur
                    } else {
                        State.Loading(t)
                    }
                Signal.Play -> State.Playing
                Signal.Pause -> if (cur is State.Dead) cur else State.Paused
                Signal.Stop -> State.Idle
                Signal.Tick -> if (cur is State.Loading && t - cur.since >= stall) State.Stalled(cur.since) else cur
                is Signal.Fail -> {
                    tries.removeAll { t - it >= budget.window }
                    if (tries.size < budget.max) {
                        tries += t
                        step = Step.of(s.fault)
                        State.Recovering(s.fault, step, tries.size, budget.max)
                    } else {
                        step = Step.Give
                        State.Dead(s.fault)
                    }
                }
            }
        if (next != cur) {
            now.value = next
            trail.value = (trail.value + Entry(t, id, next)).takeLast(cap)
        }
        return step
    }
}
