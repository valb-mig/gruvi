package gruvi.tint

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuraTest {
    private fun flat(argb: Int) = IntArray(Aura.TINY * Aura.TINY) { argb }

    private fun Aura.at(
        x: Int,
        y: Int,
    ) = px[y * w + x]

    private fun Int.red() = this shr 16 and 0xFF

    private fun Int.blue() = this and 0xFF

    @Test
    fun glow() {
        val a = Aura.of(listOf(flat(0xFFC02040.toInt())))!!
        assertEquals(Aura.SIDE * Aura.SIDE, a.px.size)
        assertTrue(a.at(0, 0).red() < 8)
        assertTrue(a.at(Aura.SIDE / 2, Aura.SIDE - 1).red() > 200)
        assertTrue(a.at(Aura.SIDE / 2, Aura.SIDE * 3 / 4).red() > a.at(2, Aura.SIDE * 3 / 4).red())
    }

    @Test
    fun wide() {
        val a = Aura.of(listOf(flat(0xFFFF0000.toInt()), flat(0xFF0000FF.toInt())), wide = true)!!
        assertEquals(Aura.SIDE * 2, a.w)
        assertEquals(Aura.SIDE, a.h)
        val y = Aura.SIDE * 7 / 8
        val left = a.at(Aura.SIDE / 2 + 8, y)
        val right = a.at(Aura.SIDE * 3 / 2 - 8, y)
        assertTrue(left.red() > left.blue())
        assertTrue(right.blue() > right.red())
    }

    @Test
    fun empty() {
        assertNull(Aura.of(emptyList()))
        assertNull(Aura.of(listOf(IntArray(3))))
    }
}
