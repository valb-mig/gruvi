package gruvi.eq

import gruvi.source.Level
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CurveTest {
    @Test
    fun flatHasNoGain() {
        assertTrue(Curve.Flat.flat)
        assertEquals(0, Curve.Flat.pre)
        assertNull(Curve.Flat.text())
    }

    @Test
    fun preCancelsHighestBoost() {
        assertEquals(-6, Preset.Bass.curve.pre)
        assertEquals(-4, Preset.Voice.curve.pre)
    }

    @Test
    fun cutsNeedNoPre() {
        assertEquals(0, Curve.of(-3, -6, 0, 0, 0).pre)
    }

    @Test
    fun boostPlusLevelNeverClips() {
        Preset.entries.forEach { p ->
            listOf(null, -8.0, 0.0, 5.0, 30.0).forEach { loud ->
                val peak = Level.gain(loud) + p.curve.pre + p.curve.gains.max()
                assertTrue(peak <= 0.0, "${p.name} $loud")
            }
        }
    }

    @Test
    fun setClampsToRange() {
        assertEquals(Curve.of(12, 0, 0, 0, 0), Curve.Flat.set(0, 20))
        assertEquals(Curve.of(0, 0, 0, 0, -12), Curve.Flat.set(4, -30))
    }

    @Test
    fun textRoundTrips() {
        val c = Curve.of(6, -2, 0, 3, -12)
        assertEquals(c, Curve.parse(c.text()))
    }

    @Test
    fun brokenTextIsFlat() {
        assertEquals(Curve.Flat, Curve.parse(null))
        assertEquals(Curve.Flat, Curve.parse("1,2"))
        assertEquals(Curve.Flat, Curve.parse("a,b,c,d,e"))
        assertEquals(Curve.of(12, 0, 0, 0, 0), Curve.parse("99,0,0,0,0"))
    }

    @Test
    fun presetFollowsGains() {
        Preset.entries.forEach { assertEquals(it, it.curve.preset) }
        assertNull(Preset.Bass.curve.set(4, 1).preset)
    }

    @Test
    fun nearestBandAnswers() {
        val c = Curve.of(1, 2, 3, 4, 5)
        assertEquals(1, c.at(60))
        assertEquals(1, c.at(31))
        assertEquals(2, c.at(250))
        assertEquals(4, c.at(4_000))
        assertEquals(5, c.at(16_000))
    }
}
