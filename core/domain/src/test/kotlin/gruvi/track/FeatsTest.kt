package gruvi.track

import kotlin.test.Test
import kotlin.test.assertEquals

class FeatsTest {
    private val alee = Artist(Artist.Id("UCalee"), "ALEE")
    private val nadamal = Artist(Artist.Id("UCnadamal"), "NADAMAL")
    private val dallass = Artist(Artist.Id("UCdallass"), "Dallass")

    @Test
    fun keepsOnlyWhoJoinsTheAlbumArtists() {
        val t = Track(Track.Id("panther"), "PANTHER", listOf(alee, nadamal, dallass))
        assertEquals(listOf(dallass), t.feats(listOf(alee, nadamal)))
    }

    @Test
    fun matchesByNameWhenTheAlbumHasNoIds() {
        val t = Track(Track.Id("king"), "KING", listOf(alee, nadamal))
        assertEquals(emptyList(), t.feats(listOf(Artist(null, "alee"), Artist(null, "Nadamal"))))
    }
}
