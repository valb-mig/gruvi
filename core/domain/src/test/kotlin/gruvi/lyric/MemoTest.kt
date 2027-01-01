package gruvi.lyric

import gruvi.track.Track
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class MemoTest {
    private val asked = mutableListOf<String>()
    private val base =
        object : Lyrics {
            override suspend fun of(t: Track): Lyric {
                asked += t.id.v
                return if (t.id.v == "none") Lyric.None else Lyric.Plain(t.title)
            }
        }

    private fun track(id: String) = Track(Track.Id(id), id, emptyList())

    @Test
    fun asksOncePerSongAndForgetsTheOldest() = runBlocking {
        val m = Memo(base, 2)
        listOf("a", "a", "b", "c", "b", "a").forEach { m.of(track(it)) }
        assertEquals(listOf("a", "b", "c", "a"), asked)
    }

    @Test
    fun asksAgainWhenNothingCame() = runBlocking {
        val m = Memo(base)
        repeat(2) { assertEquals(Lyric.None, m.of(track("none"))) }
        assertEquals(listOf("none", "none"), asked)
    }
}
