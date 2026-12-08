package gruvi.taste

import gruvi.taste.Fixture.NOW
import gruvi.taste.Fixture.artist
import gruvi.taste.Fixture.spin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TrendTest {
    private val events = spin("steady", 4, 6, 0..40) + spin("fresh", 3, 4, 0..3) + spin("old", 4, 5, 30..40)
    private val p = Profile.of(events, emptyList(), NOW)
    private val ids = listOf("steady", "fresh", "old").map { artist(it).id!! }

    @Test
    fun comparesTheWeekWithTheMedianPace() {
        val t = Trend.of(p, ids)
        assertEquals(Trend.Flat, t[artist("steady").id])
        assertEquals(Trend.Up, t[artist("fresh").id])
        assertEquals(Trend.Down, t[artist("old").id])
    }

    @Test
    fun staysQuietWithoutHistory() {
        assertTrue(Trend.of(Profile.of(emptyList(), emptyList(), NOW), ids).isEmpty())
    }
}
