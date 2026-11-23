package gruvi.tag

import gruvi.mix.Hint
import gruvi.taste.Fixture.NOW
import gruvi.taste.Fixture.artist
import gruvi.taste.Fixture.spin
import gruvi.taste.Profile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GenresTest {
    private val p = Profile.of(spin("Korn", 3, 4, 0..20) + spin("Deftones", 3, 4, 0..20), emptyList(), NOW)
    private val labels =
        mapOf(
            artist("Korn").id!! to listOf(Tag("nu metal", 100.0), Tag("alternative metal", 60.0)),
            artist("Deftones").id!! to listOf(Tag("alternative metal", 100.0), Tag("nu metal", 50.0)),
            artist("Chevelle").id!! to listOf(Tag("alternative metal", 100.0), Tag("post-grunge", 70.0)),
            artist("Loathe").id!! to listOf(Tag("metalcore", 100.0), Tag("shoegaze", 40.0)),
        )

    @Test
    fun cleanDropsNoise() {
        val raw = listOf(Tag("Nu Metal", 100.0), Tag("seen live", 90.0), Tag("90s", 80.0), Tag("american", 70.0), Tag("rare", 5.0))
        val t = Genres.clean(raw)
        assertEquals(listOf("nu metal"), t.map { it.name })
    }

    @Test
    fun groupNamedBySharedGenre() {
        assertEquals("alternative metal", Genres.name(listOf(artist("Korn").id!!, artist("Deftones").id!!), p, labels))
        assertNull(Genres.name(listOf(artist("Nobody").id!!, artist("Else").id!!), p, labels))
    }

    @Test
    fun suggestsOnlyNewGenresWithGate() {
        val hints =
            listOf(
                Hint(artist("Chevelle"), listOf(artist("Deftones")), 3.0),
                Hint(artist("Loathe"), listOf(artist("Deftones")), 2.0),
            )
        val g = Genres.suggest(p, hints, labels)
        assertEquals(listOf("post-grunge", "metalcore"), g.map { it.name })
        assertEquals("Loathe", g.last().gate.name)
        assertEquals("Deftones", g.last().near?.name)
    }
}
