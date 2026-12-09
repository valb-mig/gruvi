package gruvi.tint

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DitherTest {
    private val red = 0xFFC02040.toInt()
    private val black = 0xFF000000.toInt()

    @Test
    fun flat() {
        val d = Dither.of(IntArray(16 * 16) { red }, 16, 32)!!
        assertEquals(32 * 32, d.px.size)
        assertTrue(d.px.all { it == black || (it shr 16 and 0xFF) > 150 })
        assertTrue(d.px.count { it != black } > d.px.size / 2)
    }

    @Test
    fun split() {
        val src = IntArray(16 * 16) { if (it % 16 < 8) red else black }
        val d = Dither.of(src, 16, 32)!!
        val left = (0 until 32).count { d.px[it * 32 + 2] != black }
        val right = (0 until 32).count { d.px[it * 32 + 29] != black }
        assertTrue(left > right)
    }

    @Test
    fun bad() {
        assertNull(Dither.of(IntArray(10), 16, 32))
        assertNull(Dither.of(IntArray(16 * 16), 16, 0))
    }
}
