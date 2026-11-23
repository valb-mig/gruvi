package gruvi.event

import gruvi.time.Clock

class Session(
    private val clock: Clock,
    private val gap: Long = 30 * 60_000L,
) {
    private var start = 0L
    private var last = 0L

    @Synchronized
    fun id(): Long {
        val t = clock.now()
        if (start == 0L || t - last > gap) start = t
        last = t
        return start
    }
}
