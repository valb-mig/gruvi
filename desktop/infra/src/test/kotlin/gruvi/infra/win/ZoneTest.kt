package gruvi.infra.win

import org.junit.Assert.assertEquals
import org.junit.Test

class ZoneTest {
    private val zone =
        Zone().apply {
            height = 60f
            button = 46f
            solid("search", Area(120f, 10f, 160f, 50f))
        }

    private fun at(
        x: Int,
        y: Int,
    ) = zone.at(x.toFloat(), y.toFloat(), 1000f)

    @Test
    fun buttonsFillTheCorner() {
        assertEquals(Part.Close, at(999, 0))
        assertEquals(Part.Close, at(954, 59))
        assertEquals(Part.Max, at(953, 30))
        assertEquals(Part.Min, at(862, 30))
        assertEquals(Part.Grip, at(861, 30))
    }

    @Test
    fun emptySpaceMovesAndControlsDoNot() {
        assertEquals(Part.Grip, at(400, 30))
        assertEquals(Part.Body, at(140, 30))
        assertEquals(Part.Grip, at(140, 5))
        assertEquals(Part.Body, at(400, 60))
        assertEquals(Part.Body, at(-1, 30))
    }

    @Test
    fun somethingOpenLeavesAStripAndTheButtons() {
        zone.strip = 24f
        assertEquals(Part.Grip, at(140, 20))
        assertEquals(Part.Body, at(400, 30))
        assertEquals(Part.Close, at(980, 30))
    }

    @Test
    fun aZoneWithoutSizeIsAllBody() {
        assertEquals(Part.Body, Zone().at(10f, 0f, 1000f))
    }
}
