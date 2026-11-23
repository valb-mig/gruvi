package gruvi.event

import gruvi.event.Event.Kind
import gruvi.time.Fake
import gruvi.track.Track
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class EventTest {
    @Test
    fun judge() {
        assertEquals(Kind.Full, Judge.of(10_000, 200_000, ended = true))
        assertEquals(Kind.Full, Judge.of(160_000, 200_000, ended = false))
        assertEquals(Kind.Skip, Judge.of(29_999, 200_000, ended = false))
        assertEquals(Kind.Part, Judge.of(60_000, 200_000, ended = false))
        assertEquals(Kind.Full, Judge.of(20_000, 24_000, ended = false))
        assertEquals(Kind.Part, Judge.of(60_000, null, ended = false))
    }

    @Test
    fun sessionSplitsOnGap() {
        val c = Fake()
        val s = Session(c)
        val a = s.id()
        c.t += 29 * 60_000
        assertEquals(a, s.id())
        c.t += 30 * 60_000 + 1
        val b = s.id()
        assertEquals(c.t, b)
    }

    @Test
    fun trackerStampsContext() =
        runTest {
            val c = Fake()
            val got = mutableListOf<Event>()
            val t = Track(Track.Id("x"), "x", emptyList(), ms = 100_000)
            val tr =
                Tracker(
                    object : Log {
                        override suspend fun put(
                            e: Event,
                        ) {
                            got += e
                        }
                    },
                    c,
                    Session(c),
                ) { Ctx.Out.Wired }
            tr.stop(t, Ctx.From.Radio, played = 5_000, ended = false)
            val e = got.single()
            assertEquals(Kind.Skip, e.kind)
            assertEquals(Ctx.Out.Wired, e.ctx.out)
            assertEquals(Ctx.From.Radio, e.ctx.from)
            assertEquals(-180, e.off)
            assertEquals(5_000, e.ms)
        }
}
