package gruvi.catalog

import gruvi.track.Artist
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FoundTest {
    private val kendrick = Artist(Artist.Id("k"), "Kendrick Lamar")
    private val found = Found(artists = listOf(kendrick, Artist(Artist.Id("d"), "Don Toliver")))

    @Test
    fun leadIsTheFirstArtistWhenTheNameHasTheQuery() = assertEquals(kendrick, found.lead("  KENDR "))

    @Test
    fun noLeadWhenTheFirstArtistDoesNotMatch() = assertNull(found.lead("not like us"))

    @Test
    fun noLeadForABlankQuery() = assertNull(found.lead(" "))
}
