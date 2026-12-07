package gruvi.share

import gruvi.taste.Fixture.NOW
import gruvi.taste.Fixture.artist
import gruvi.taste.Fixture.spin
import gruvi.taste.Profile
import gruvi.track.Artist
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ShareTest {
    private val mine = Profile.of(spin("Mine", 4, 6, 1..20) + spin("Other", 2, 3, 1..20), emptyList(), NOW)

    @Test
    fun portrait() {
        val g = Portrait.of(mine, "Ana")
        assertEquals("Ana", g.name)
        assertEquals(artist("Mine"), g.artists.first().first)
        assertEquals(1.0, g.artists.first().second)
        assertTrue(g.artists.all { it.second in 0.0..1.0 })
        assertTrue(g.songs.isNotEmpty())
    }

    @Test
    fun merge() {
        assertSame(mine, mine.with(emptyList()))
        val g = Guest("Bia", listOf(artist("Guest") to 1.0, artist("Mine") to 0.5), emptyList(), NOW)
        val mixed = mine.with(listOf(g))
        val id = Artist.Id("UCGuest")
        assertTrue(mixed.phase.getValue(id) > 0)
        assertTrue(mixed.phase.getValue(id) < mine.phase.values.max())
        assertEquals(artist("Guest"), mixed.who[id])
        assertEquals(Artist.Id("UCMine"), mixed.top(1).single())
    }

    @Test
    fun banned() {
        val ban = mine.copy(banned = setOf(Artist.Id("UCGuest")))
        val mixed = ban.with(listOf(Guest("Bia", listOf(artist("Guest") to 1.0), emptyList(), NOW)))
        assertFalse(Artist.Id("UCGuest") in mixed.phase)
    }
}
