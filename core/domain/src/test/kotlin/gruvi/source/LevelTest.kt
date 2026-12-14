package gruvi.source

import kotlin.test.Test
import kotlin.test.assertEquals

class LevelTest {
    @Test
    fun louderTrackGoesDown() {
        assertEquals(-4.2, Level.gain(4.2))
    }

    @Test
    fun quieterTrackStaysAsIs() {
        assertEquals(0.0, Level.gain(-6.0))
    }

    @Test
    fun cutStopsAtFloor() {
        assertEquals(Level.FLOOR, Level.gain(20.0))
    }

    @Test
    fun missingLoudnessKeepsVolume() {
        assertEquals(0.0, Level.gain(null))
    }

    @Test
    fun ampMatchesDecibels() {
        assertEquals(1.0, Level.amp(0.0))
        assertEquals(0.5, Level.amp(-6.0206), 1e-4)
    }
}
