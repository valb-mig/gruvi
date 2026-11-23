package gruvi.lyric

import kotlin.test.Test
import kotlin.test.assertEquals

class LrcTest {
    @Test
    fun parsesStampsAndFractions() {
        val l = Lrc.parse("[ar:Korn]\n[00:12.5]one\n[01:02.34]two\n[02:03.456]three\nnoise")
        assertEquals(listOf(12_500L, 62_340L, 123_456L), l.map { it.at })
        assertEquals(listOf("one", "two", "three"), l.map { it.text })
    }

    @Test
    fun repeatedStampsExpand() {
        val l = Lrc.parse("[00:10.00][00:30.00]chorus\n[00:20.00]verse")
        assertEquals(listOf("chorus", "verse", "chorus"), l.map { it.text })
    }

    @Test
    fun offsetShifts() {
        val l = Lrc.parse("[offset:+500]\n[00:10.00]a")
        assertEquals(9_500L, l.single().at)
    }

    @Test
    fun currentLine() {
        val s = Lyric.Synced(Lrc.parse("[00:10.00]a\n[00:20.00]b\n[00:30.00]c"))
        assertEquals(-1, s.at(9_999))
        assertEquals(0, s.at(10_000))
        assertEquals(1, s.at(29_999))
        assertEquals(2, s.at(90_000))
    }
}
