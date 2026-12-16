package gruvi.mix

import gruvi.catalog.Rank
import gruvi.event.Event
import gruvi.taste.Fixture.NOW
import gruvi.taste.Fixture.artist
import gruvi.taste.Fixture.play
import gruvi.taste.Fixture.spin
import gruvi.taste.Fixture.track
import gruvi.taste.Profile
import gruvi.time.Week
import gruvi.track.Album
import java.time.DayOfWeek
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DiscoverTest {
    private val p = Profile.of(spin("Korn", 3, 4, 0..20), emptyList(), NOW)

    @Test
    fun rankLiftsArtistsYouHear() {
        val list = listOf(track("a", "Nobody"), track("b", "Other"), track("c", "Korn"))
        assertEquals(listOf("a", "c", "b"), Rank.songs(list, p.phase).map { it.title })
        assertEquals(list, Rank.songs(list, emptyMap()))
    }

    @Test
    fun weeklyIsOnlyUnheard() {
        val heard = track("hit", "Chevelle")
        val ev = spin("Korn", 3, 4, 0..20) + play(heard, 40.0, Event.Kind.Start)
        val prof = Profile.of(ev, emptyList(), NOW)
        val hint = Hint(artist("Chevelle"), listOf(artist("Korn")), 1.0)
        val tops = mapOf(artist("Chevelle").id!! to listOf(heard, track("a", "Chevelle"), track("b", "Chevelle"), track("c", "Chevelle")))
        val items = Discover.weekly(prof, listOf(hint), tops, seed = 3)
        assertEquals(2, items.size)
        assertTrue(items.none { it.track.id == heard.id })
        assertEquals("Korn", items.first().why?.name)
    }

    @Test
    fun aroundSkipsWhatIsAlreadyThere() {
        val base = listOf(track("x", "Korn"), track("y", "Deftones"))
        val pool = base + listOf(track("x (Official Video)", "Korn")) + (0 until 10).map { track("n$it", "New$it") }
        val items = Discover.around(base, pool, p, 5, seed = 1)
        assertEquals(5, items.size)
        assertTrue(items.none { it.track.artists.first().name == "Korn" && it.track.title.startsWith("x") })
    }

    @Test
    fun newcomersAreArtistsMissingFromThePlaylist() {
        val base = listOf(track("x", "Korn"), track("y", "Deftones"))
        val items = listOf("Korn", "Chevelle", "Chevelle", "Deftones", "Tool", "Mudvayne").mapIndexed { i, a -> Item(track("n$i", a)) }
        assertEquals(listOf("Chevelle", "Tool"), Discover.newcomers(base, items, 2).map { it.name })
    }

    @Test
    fun freshTakesFirstTracksPerRelease() {
        val drop = Album.Page(Album(Album.Id("MPRE1"), "New", listOf(artist("Korn"))), (0 until 6).map { track("t$it", "Korn") })
        val items = Discover.fresh(listOf(drop), p)
        assertEquals(3, items.size)
        assertEquals("Korn", items.first().why?.name)
    }

    @Test
    fun freshSkipsTheSameSongInTwoReleases() {
        val song = track("Caught In The Echo", "Foo Fighters")
        val foo = listOf(artist("Foo Fighters"))
        val single = Album.Page(Album(Album.Id("MPRE1"), "Caught In The Echo", foo), listOf(song))
        val album = Album.Page(Album(Album.Id("MPRE2"), "Album", foo), listOf(song, track("Other", "Foo Fighters")))
        val items = Discover.fresh(listOf(single, album), p)
        assertEquals(2, items.size)
        assertEquals(items.map { it.track.id }.distinct(), items.map { it.track.id })
    }

    @Test
    fun runsGroupNeighboursByWhy() {
        val korn = artist("Korn")
        val foo = artist("Foo Fighters")
        val items =
            listOf(
                Item(track("a", "Korn"), korn),
                Item(track("b", "Korn"), korn),
                Item(track("c", "Foo"), foo),
                Item(track("d", "Korn"), korn),
            )
        val runs = items.runs()
        assertEquals(listOf("Korn", "Foo Fighters", "Korn"), runs.map { it.first?.name })
        assertEquals(listOf(0, 1), runs.first().second.map { it.index })
        assertEquals(3, runs.last().second.single().index)
    }

    @Test
    fun weaveInsertsEveryThird() {
        assertEquals(listOf(1, 2, 3, 0, 4, 5, 6, 0, 7), Discover.weave(listOf(1, 2, 3, 4, 5, 6, 7), listOf(0, 0, 0), 3))
        assertEquals(listOf(1, 2), Discover.weave(listOf(1, 2), listOf(9), 3))
    }

    @Test
    fun weekStartsOnTheRightDay() {
        val wed = Instant.parse("2026-11-25T15:00:00Z").toEpochMilli()
        val mon = Week.since(wed, -180, DayOfWeek.MONDAY)
        assertEquals(Instant.parse("2026-11-23T03:00:00Z").toEpochMilli(), mon)
        val fri = Week.since(wed, -180, DayOfWeek.FRIDAY)
        assertEquals(Instant.parse("2026-11-20T03:00:00Z").toEpochMilli(), fri)
        assertEquals(2026 to 11, Week.year(wed, -180))
    }
}
