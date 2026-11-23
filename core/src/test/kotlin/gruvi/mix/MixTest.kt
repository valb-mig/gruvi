package gruvi.mix

import gruvi.event.Event
import gruvi.graph.Graph
import gruvi.graph.Group
import gruvi.taste.Fixture.NOW
import gruvi.taste.Fixture.artist
import gruvi.taste.Fixture.play
import gruvi.taste.Fixture.spin
import gruvi.taste.Fixture.track
import gruvi.taste.Profile
import gruvi.track.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MixTest {
    private val graph =
        Graph(
            Graph.related(artist("Korn").id!!, listOf("Deftones", "Chevelle", "Tool", "Mudvayne", "Staind").map(::artist)),
        )
    private val group = Group(listOf(artist("Korn").id!!, artist("Deftones").id!!), 10.0, 1.0, 20, false)

    private fun pool(by: String, n: Int) = (0 until n).map { track("t$it", by) }

    @Test
    fun quotasFollowNovelty() {
        assertEquals(Triple(24, 12, 4), Blend.quotas(40, 0.4))
        val (f, _, d) = Blend.quotas(40, 1.0)
        assertTrue(f < 24 && d > 4)
    }

    @Test
    fun dailyMixesFamiliarNearAndFar() {
        val p = Profile.of(spin("Korn", 3, 4, 0..20), emptyList(), NOW)
        val near = listOf("Chevelle", "Tool", "Mudvayne", "Staind").flatMap { pool(it, 4) }
        val far = (1..10).flatMap { pool("Far$it", 2) }
        val pool = pool("Korn", 20) + pool("Deftones", 20) + near + far
        val items = Blend.daily(group, p, graph, pool, novelty = 0.4, seed = 1)
        assertEquals(40, items.size)
        assertEquals(12, items.count { it.track.by in setOf("Korn", "Deftones") })
        assertTrue(items.any { it.track.by == "Chevelle" && it.why?.name == "Korn" })
        assertTrue(items.groupingBy { it.track.by }.eachCount().values.all { it <= 6 })
    }

    @Test
    fun filtersRecentSkippedAndUploads() {
        val recent = track("recent", "Korn")
        val old = track("old", "Korn")
        val skipped = track("skipped", "Korn")
        val upload = track("upload", "Korn", Track.Kind.Upload)
        val ev =
            listOf(
                play(recent, 10.0, Event.Kind.Start),
                play(old, 20.0, Event.Kind.Start),
                play(skipped, 30.0, Event.Kind.Skip),
                play(skipped, 31.0, Event.Kind.Skip),
            )
        val p = Profile.of(ev, emptyList(), NOW)
        assertFalse(Blend.ok(recent, p))
        assertTrue(Blend.ok(old, p))
        assertFalse(Blend.ok(skipped, p))
        assertFalse(Blend.ok(upload, p))
    }

    @Test
    fun repeatNeedsTwoPlaysThisMonth() {
        val ev = (0 until 6).flatMap { i -> List(2) { play(track("s$i", "Korn"), 3.0) } } + play(track("once", "Korn"), 3.0)
        val m = assertNotNull(Picks.repeat(ev, Profile.of(ev, emptyList(), NOW)))
        assertEquals(6, m.items.size)
    }

    @Test
    fun againFindsForgottenFavorites() {
        val ev = (0 until 5).flatMap { i -> List(5) { play(track("s$i", "Korn"), 90.0) } }
        assertNotNull(Picks.again(Profile.of(ev, emptyList(), NOW)))
        val fresh = (0 until 5).flatMap { i -> List(5) { play(track("s$i", "Korn"), 5.0) } }
        assertNull(Picks.again(Profile.of(fresh, emptyList(), NOW)))
    }

    @Test
    fun hintsSkipKnownAndExplain() {
        val p = Profile.of(spin("Korn", 3, 4, 0..20) + spin("Deftones", 1, 1, 0..1), emptyList(), NOW)
        val who = listOf("Deftones", "Chevelle").associate { artist(it).id!! to artist(it) }
        val hints = Picks.hints(p, graph, who)
        assertEquals(listOf("Chevelle"), hints.map { it.artist.name })
        assertEquals("Korn", hints.single().because.first().name)
    }
}
