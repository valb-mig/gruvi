package gruvi.graph

import gruvi.taste.Fixture.NOW
import gruvi.taste.Fixture.artist
import gruvi.taste.Fixture.spin
import gruvi.taste.Fixture.track
import gruvi.taste.Profile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GroupsTest {
    private val metal = listOf("Korn", "Deftones", "Slipknot")
    private val emo = listOf("MCR", "Paramore", "Fall")

    private val graph =
        Graph(
            Graph.related(artist("Korn").id!!, listOf(artist("Deftones"), artist("Slipknot"))) +
                Graph.related(artist("Deftones").id!!, listOf(artist("Slipknot"))) +
                Graph.related(artist("MCR").id!!, listOf(artist("Paramore"), artist("Fall"))) +
                Graph.related(artist("Paramore").id!!, listOf(artist("Fall"))),
        )

    private fun listen(names: List<String>, days: IntRange) = names.flatMap { spin(it, songs = 3, times = 4, days = days) }

    @Test
    fun separatesGenres() {
        val p = Profile.of(listen(metal, 0..20) + listen(emo, 0..20), emptyList(), NOW)
        val groups = Groups.of(p, graph)
        assertEquals(2, groups.size)
        assertEquals(metal.map { artist(it).id }.toSet(), groups.first { artist("Korn").id in it.members }.members.toSet())
        assertEquals(2, Groups.daily(groups).size)
    }

    @Test
    fun oldPhaseFadesWithoutPlaylist() {
        val p = Profile.of(listen(metal, 120..240) + listen(emo, 0..20), emptyList(), NOW)
        val daily = Groups.daily(Groups.of(p, graph))
        assertTrue(daily.none { artist("Korn").id in it.members })
        assertTrue(daily.any { artist("MCR").id in it.members })
    }

    @Test
    fun oldPhaseStaysWithPlaylist() {
        val kept = metal.map { track("fav", it) }
        val p = Profile.of(listen(metal, 120..240) + listen(emo, 0..20), kept, NOW)
        val daily = Groups.daily(Groups.of(p, graph))
        assertTrue(daily.any { artist("Korn").id in it.members })
    }

    @Test
    fun tooLittleHistoryMakesNoDaily() {
        val p = Profile.of(spin("Korn", songs = 1, times = 2, days = 0..1), emptyList(), NOW)
        assertTrue(Groups.daily(Groups.of(p, graph)).isEmpty())
    }

    @Test
    fun sessionsLinkArtists() {
        val ev = spin("A", 1, 1, 0..0, session = 7) + spin("B", 1, 1, 0..0, session = 7) + spin("C", 1, 1, 0..0, session = 8)
        val g = Graph(Graph.pairs(ev))
        assertTrue(g.w(artist("A").id!!, artist("B").id!!) > 0)
        assertEquals(0.0, g.w(artist("A").id!!, artist("C").id!!))
    }
}
