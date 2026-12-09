package gruvi.track

import kotlin.test.Test
import kotlin.test.assertEquals

class CoversTest {
    private fun song(
        id: String,
        by: String,
        art: String?,
    ) = Track(Track.Id(id), id, listOf(Artist(null, by)), art = art?.let(::Art))

    @Test
    fun oneArtistEachFirst() {
        val list =
            listOf(
                song("a", "Drowning Pool", "dp1"),
                song("b", "Drowning Pool", "dp2"),
                song("c", "Drowning Pool", "dp3"),
                song("d", "Korn", "korn"),
                song("e", "Foo Fighters", "foo"),
            )
        assertEquals(listOf("dp1", "korn", "foo", "dp2"), list.covers().map { it.url })
    }

    @Test
    fun noRepeatsAndSkipsMissing() {
        val list = listOf(song("a", "X", "same"), song("b", "Y", "same"), song("c", "Z", null))
        assertEquals(listOf("same"), list.covers().map { it.url })
    }
}
