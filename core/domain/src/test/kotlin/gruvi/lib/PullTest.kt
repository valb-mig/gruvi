package gruvi.lib

import gruvi.track.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class PullTest {
    private val a = Track.Id("a")
    private val b = Track.Id("b")

    @Test
    fun stepsEmitOnlyWhenThePercentMoves() {
        val p = Pull()
        p.start(a)
        p.step(10, 1000)
        val first = p.run.value
        p.step(19, 1000)
        assertSame(first, p.run.value)
        p.step(20, 1000)
        assertEquals(Saves.Run(a, 20, 1000), p.run.value)
    }

    @Test
    fun unknownSizeMovesByMegabyte() {
        val p = Pull()
        p.start(a)
        p.step(1 shl 20, null)
        val first = p.run.value
        p.step((1 shl 20) + 500_000, null)
        assertSame(first, p.run.value)
        p.step(2L shl 20, null)
        assertEquals(2L shl 20, p.run.value?.got)
    }

    @Test
    fun abortStopsOnlyTheRunningTrack() {
        val p = Pull()
        p.start(a)
        p.abort(listOf(b))
        assertTrue(p.step(1, 10))
        p.abort(listOf(a, b))
        assertFalse(p.step(2, 10))
    }

    @Test
    fun staleAbortDoesNotStopTheNextTrack() {
        val p = Pull()
        p.start(a)
        p.abort(listOf(a))
        p.end()
        assertNull(p.run.value)
        p.start(b)
        assertTrue(p.step(1, 10))
    }
}
