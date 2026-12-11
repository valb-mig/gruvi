package gruvi.tint

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TintTest {
    private fun r(c: Int) = (c shr 16) and 0xFF

    private fun g(c: Int) = (c shr 8) and 0xFF

    private fun b(c: Int) = c and 0xFF

    @Test
    fun redCoverGivesRedTone() {
        val px = IntArray(48 * 48) { if (it % 5 == 0) 0xFF101010.toInt() else 0xFFD8243C.toInt() }
        val t = assertNotNull(Tint.of(px))
        assertTrue(r(t.tone) > g(t.tone) && r(t.tone) > b(t.tone))
        assertTrue(Lab.of(t.tone).l in 0.39..0.56)
        assertTrue(Lab.of(t.deep).l in 0.13..0.21)
        assertTrue(Lab.of(t.deep).c <= 0.061)
        assertTrue(r(t.light) > g(t.light) && r(t.light) > b(t.light))
        assertTrue(Lab.of(t.light).l in 0.79..0.89)
    }

    @Test
    fun vividMinorityWinsTone() {
        val px = IntArray(48 * 48) { if (it % 4 == 0) 0xFF3D66AD.toInt() else 0xFF26242E.toInt() }
        val t = assertNotNull(Tint.of(px))
        assertTrue(b(t.tone) > r(t.tone))
    }

    @Test
    fun grayCoverStaysNeutral() {
        val px = IntArray(48 * 48) { if (it % 2 == 0) 0xFF808080.toInt() else 0xFF404040.toInt() }
        val t = assertNotNull(Tint.of(px))
        assertTrue(Lab.of(t.tone).c < 0.02)
    }

    @Test
    fun blankCoverHasNoTint() {
        assertNull(Tint.of(IntArray(48 * 48)))
        assertNull(Tint.of(IntArray(48 * 48) { 0xFF000000.toInt() }))
    }
}
