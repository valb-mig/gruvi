package gruvi.play

import gruvi.event.Ctx.From
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FadeTest {
    private val song = 200_000L

    @Test
    fun offCuts() {
        assertNull(Fade.span(0, song, From.Mix, false, true))
    }

    @Test
    fun mixFades() {
        assertEquals(6_000L, Fade.span(6, song, From.Mix, false, true))
    }

    @Test
    fun albumInOrderCuts() {
        assertNull(Fade.span(6, song, From.Album, false, true))
    }

    @Test
    fun shuffledAlbumFades() {
        assertEquals(6_000L, Fade.span(6, song, From.Album, true, true))
    }

    @Test
    fun nextNotBufferedCuts() {
        assertNull(Fade.span(6, song, From.Radio, false, false))
    }

    @Test
    fun shortTrackGetsShorterFade() {
        assertEquals(6_000L, Fade.span(12, 18_000L, From.Mix, false, true))
    }

    @Test
    fun tinyTrackCuts() {
        assertNull(Fade.span(12, 2_000L, From.Mix, false, true))
    }

    @Test
    fun unknownLengthCuts() {
        assertNull(Fade.span(6, null, From.Mix, false, true))
    }

    @Test
    fun powerStaysConstant() {
        for (i in 0..10) {
            val t = i / 10.0
            val sum = Fade.fall(t) * Fade.fall(t) + Fade.rise(t) * Fade.rise(t)
            assertEquals(1.0, sum, 1e-9)
        }
        assertEquals(1.0, Fade.fall(0.0))
        assertEquals(0.0, Fade.rise(0.0))
    }
}
