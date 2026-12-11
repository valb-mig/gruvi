package gruvi.mix

import gruvi.taste.Fixture.artist
import gruvi.taste.Fixture.track
import gruvi.taste.Moment
import gruvi.taste.Moment.Part
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DayTest {
    private fun at(
        day: Int,
        hour: Int,
    ) = LocalDateTime.of(2026, 12, day, hour, 0).toEpochSecond(ZoneOffset.UTC) * 1000

    @Test
    fun today() {
        assertEquals(listOf(Moment(Part.Morning, 1), Moment(Part.Afternoon, 1), Moment(Part.Night, 1)), Day.today(at(7, 15), 0))
        assertEquals(Moment(Part.Night, 1), Day.now(at(8, 2), 0))
        assertEquals(Moment(Part.Night, 7), Day.now(at(7, 2), 0))
        assertEquals(Moment(Part.Morning, 2), Day.now(at(8, 7), 0))
        assertEquals(Moment(Part.Night, 1), Day.now(at(8, 1), -180))
    }

    @Test
    fun span() {
        assertEquals(6 to 12, Day.span(Part.Morning))
        assertEquals(12 to 18, Day.span(Part.Afternoon))
        assertEquals(18 to 6, Day.span(Part.Night))
        assertEquals(Part.Dawn, Moment.of(at(8, 5), 0).part)
        assertEquals(Part.Morning, Moment.of(at(8, 6), 0).part)
        assertEquals(Part.Afternoon, Moment.of(at(8, 17), 0).part)
        assertEquals(Part.Night, Moment.of(at(8, 18), 0).part)
    }

    @Test
    fun main() {
        fun mix(
            p: Part,
            by: String,
        ) = Mix("part:$p", Mix.Kind.Part, listOf(artist(by)), (1..20).map { Item(track("s$it", by)) }, 0, name = "$p|1")
        val day = Day.main(listOf(mix(Part.Morning, "A"), mix(Part.Afternoon, "B"), mix(Part.Night, "C")), 9)!!
        assertEquals(45, day.items.size)
        assertEquals(listOf("A", "B", "C"), day.items.map { it.track.by }.distinct())
        assertEquals(listOf(artist("A"), artist("B"), artist("C")), day.seeds)
        assertEquals(Mix.Kind.Day, day.kind)
        assertNull(Day.main(emptyList(), 9))
    }
}
