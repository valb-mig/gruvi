package gruvi.taste

import gruvi.event.Ctx
import gruvi.event.Event
import gruvi.taste.Fixture.artist
import gruvi.taste.Fixture.track
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MomentTest {
    private fun at(iso: String) = Instant.parse(iso).toEpochMilli()

    private fun play(
        by: String,
        iso: String,
    ) = Event(Event.Kind.Full, at(iso), -180, Ctx(1, Ctx.Out.Wired, Ctx.From.Search), track("s", by))

    @Test
    fun localPartAndDay() {
        val m = Moment.of(at("2026-11-24T02:30:00Z"), -180)
        assertEquals(Moment.Part.Night, m.part)
        assertEquals(1, m.day)
        assertEquals(Moment.Part.Dawn, Moment.of(at("2026-11-24T05:00:00Z"), -180).part)
        assertTrue(Moment.of(at("2026-11-28T15:00:00Z"), -180).rest)
    }

    @Test
    fun keyRoundTrips() {
        val m = Moment(Moment.Part.Afternoon, 3)
        assertEquals(m, Moment.parse(m.key()))
    }

    @Test
    fun nightListeningWinsAtNight() {
        val ev =
            listOf("2026-11-17", "2026-11-18", "2026-11-19").flatMap { d ->
                listOf(play("Deftones", "${d}T01:00:00Z"), play("Deftones", "${d}T01:30:00Z"), play("Coldplay", "${d}T11:00:00Z"))
            }
        val night = Moment.of(at("2026-11-23T01:00:00Z"), -180)
        val fit = Moment.affinity(ev, night, at("2026-11-23T01:00:00Z"))
        assertTrue((fit[artist("Deftones").id] ?: 0.0) > (fit[artist("Coldplay").id] ?: 0.0))
        val morning = Moment.of(at("2026-11-23T11:00:00Z"), -180)
        val day = Moment.affinity(ev, morning, at("2026-11-23T11:00:00Z"))
        assertTrue((day[artist("Coldplay").id] ?: 0.0) > (day[artist("Deftones").id] ?: 0.0))
    }
}
