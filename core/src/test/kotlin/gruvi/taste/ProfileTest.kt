package gruvi.taste

import gruvi.event.Ctx
import gruvi.event.Event
import gruvi.taste.Fixture.NOW
import gruvi.taste.Fixture.artist
import gruvi.taste.Fixture.play
import gruvi.taste.Fixture.track
import gruvi.track.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProfileTest {
    private val korn = artist("Korn")

    @Test
    fun decayHalvesEachHalfLife() {
        assertEquals(0.5, Profile.decay(Profile.PHASE, Profile.PHASE), 1e-9)
        assertEquals(0.25, Profile.decay(2 * Profile.NOW, Profile.NOW), 1e-9)
    }

    @Test
    fun fullCountsSkipSubtracts() {
        val t = track("Freak", "Korn")
        val p = Profile.of(listOf(play(t, 0.0), play(t, 0.0), play(t, 0.0, Event.Kind.Skip)), emptyList(), NOW)
        assertEquals(1.0, p.phase.getValue(korn.id!!), 1e-9)
        assertEquals(2, p.plays.getValue(korn.id!!))
        assertEquals(1, p.skips.getValue(t.id))
    }

    @Test
    fun nowFadesFasterThanPhase() {
        val p = Profile.of(listOf(play(track("Freak", "Korn"), 14.0)), emptyList(), NOW)
        assertEquals(0.25, p.now.getValue(korn.id!!), 1e-9)
        assertTrue(p.phase.getValue(korn.id!!) > 0.75)
    }

    @Test
    fun featuredGetsHalf() {
        val t = Track(Track.Id("x"), "x", listOf(artist("Korn"), artist("Skrillex")))
        val p = Profile.of(listOf(play(t, 0.0)), emptyList(), NOW)
        assertEquals(0.5, p.phase.getValue(artist("Skrillex").id!!), 1e-9)
    }

    @Test
    fun playlistsAnchorWithoutPlays() {
        val p = Profile.of(emptyList(), listOf(track("a", "Deftones"), track("b", "Deftones")), NOW)
        assertEquals(2, p.anchor.getValue(artist("Deftones").id!!))
        assertTrue(p.mass(artist("Deftones").id!!) > 0)
    }

    @Test
    fun lessBansArtistAndHidesTrack() {
        val t = track("Freak", "Korn")
        val ban = Event(Event.Kind.Less, NOW, 0, Ctx(1, Ctx.Out.Wired, Ctx.From.Other), artist = artist("Limp").id)
        val p = Profile.of(listOf(play(t, 1.0, Event.Kind.Less), ban), emptyList(), NOW)
        assertTrue(t.id in p.hidden)
        assertTrue(artist("Limp").id in p.banned)
        assertTrue(artist("Limp").id!! !in p.top(10))
    }
}
