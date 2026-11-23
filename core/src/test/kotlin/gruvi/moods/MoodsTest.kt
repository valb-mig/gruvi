package gruvi.moods

import gruvi.event.Event
import gruvi.taste.Fixture.NOW
import gruvi.taste.Fixture.play
import gruvi.taste.Fixture.track
import gruvi.taste.Moment
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MoodsTest {
    private fun era(names: List<String>, from: Int, to: Int): List<Event> =
        (from..to step 2).flatMap { d -> names.map { n -> play(track("s${d % 4}", n), d.toDouble()) } }

    @Test
    fun twoErasBecomeTwoPhases() {
        val ev = era(listOf("Korn", "Deftones", "Slipknot"), 70, 160) + era(listOf("MCR", "Paramore"), 2, 60)
        val phases = Phases.of(ev)
        assertEquals(2, phases.size)
        assertEquals(setOf("MCR", "Paramore"), phases.first().artists.map { it.name }.toSet())
        assertEquals(setOf("Korn", "Deftones", "Slipknot"), phases.last().artists.map { it.name }.toSet())
        assertTrue(phases.last().to < phases.first().from)
    }

    @Test
    fun aStrayWeekIsNotAPhase() {
        val ev = era(listOf("Korn", "Deftones"), 20, 120) + play(track("x", "Coldplay"), 70.0)
        assertEquals(1, Phases.of(ev).size)
    }

    @Test
    fun monthRecap() {
        val day = Instant.ofEpochMilli(NOW).atOffset(ZoneOffset.UTC).toLocalDate()
        val ym = YearMonth.from(day)
        val start = ym.atDay(1)
        fun on(d: LocalDate, by: String, song: String, hour: Int) =
            play(track(song, by), (NOW - d.atTime(hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli()) / 86_400_000.0).copy(ms = 180_000)
        val now = (0 until 12).map { on(start.plusDays(it % 3L), "Korn", "Freak", 2) } +
            (0 until 6).map { on(start.plusDays(1), "Loathe", "Gored", 14) }
        val before = (0 until 12).map { on(start.minusDays(5), "Deftones", "Change", 20) } +
            (0 until 3).map { on(start.minusDays(4), "Korn", "Blind", 20) }
        val r = assertNotNull(Recaps.of(now + before, ym.year, ym.monthValue, day))
        assertEquals(18, r.plays)
        assertEquals(18 * 180_000L, r.ms)
        assertEquals("Korn", r.artists.first().first.name)
        assertEquals("Freak", r.songs.first().first.title)
        assertEquals(Moment.Part.Dawn, r.parts.maxBy { it.value }.key)
        assertEquals(listOf("Loathe"), r.fresh.map { it.name })
        assertEquals(1, r.news)
        assertEquals(0.5, r.same)
        assertEquals("Loathe", r.rise?.name)
        assertEquals(3, r.days)
        assertEquals(listOf(ym.year to ym.monthValue, ym.minusMonths(1).year to ym.minusMonths(1).monthValue), Recaps.months(now + before))
    }

    @Test
    fun tooQuietMonthHasNoRecap() {
        val day = Instant.ofEpochMilli(NOW).atOffset(ZoneOffset.UTC).toLocalDate()
        assertNull(Recaps.of(listOf(play(track("a", "Korn"), 0.0)), day.year, day.monthValue, day))
    }
}
