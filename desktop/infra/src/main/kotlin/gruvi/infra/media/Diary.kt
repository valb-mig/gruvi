package gruvi.infra.media

import gruvi.event.Ctx.From
import gruvi.event.Tracker
import gruvi.track.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class Diary(
    private val tracker: Tracker,
    private val bg: CoroutineScope,
    private val len: () -> Long,
) : Deck.Ear {
    private var cur: Track? = null
    private var from = From.Other
    private var played = 0L
    private var since = 0L
    private var on = false
    private var known = 0L

    override fun changed() {
        if (cur != null) len().takeIf { it > 0 }?.let { known = it }
    }

    override fun playing(on: Boolean) {
        this.on = on
        if (on) since = System.nanoTime() / 1_000_000 else bank()
    }

    private fun bank() {
        if (since == 0L) return
        played += System.nanoTime() / 1_000_000 - since
        since = 0L
    }

    override fun moved(
        c: Deck.Cue?,
        why: Deck.Why,
    ) {
        if (why == Deck.Why.Seek && c?.track?.id == cur?.id) return
        bank()
        close(why == Deck.Why.Auto || why == Deck.Why.Repeat)
        val t = c?.track ?: return
        val f = c.from
        cur = t
        from = f
        known = t.ms ?: 0
        if (on) since = System.nanoTime() / 1_000_000
        bg.launch {
            if (why == Deck.Why.Repeat) tracker.repeat(t, f)
            tracker.start(t, f)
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
        bg.launch { tracker.stop(t, f, ms, ended, n) }
    }
}
