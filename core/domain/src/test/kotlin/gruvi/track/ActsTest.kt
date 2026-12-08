package gruvi.track

import kotlin.test.Test
import kotlin.test.assertEquals

class ActsTest {
    private fun song(
        id: String,
        by: String,
    ) = Track(Track.Id(id), id, listOf(Artist(Artist.Id(by), by)))

    @Test
    fun mostFirst() {
        val list = listOf(song("a", "Korn"), song("b", "Drowning Pool"), song("c", "Drowning Pool"), song("d", "Foo Fighters"))
        val acts = list.acts(2)
        assertEquals(listOf("Drowning Pool", "Korn"), acts.map { it.first.name })
        assertEquals(listOf("b", "c"), acts.first().second.map { it.id.v })
    }
}
