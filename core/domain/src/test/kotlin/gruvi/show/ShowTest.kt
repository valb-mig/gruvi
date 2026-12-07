package gruvi.show

import gruvi.catalog.Catalog
import gruvi.catalog.Link
import gruvi.event.Ctx
import gruvi.event.Event
import gruvi.taste.History
import gruvi.track.Album
import gruvi.track.Artist
import gruvi.track.Track
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShowTest {
    private val pinkpop = Artist(Artist.Id("UCpink"), "Pinkpop Archive")

    private fun track(
        title: String,
        min: Long?,
        kind: Track.Kind = Track.Kind.Upload,
    ) = Track(Track.Id(title.take(11).padEnd(11, '_')), title, listOf(pinkpop), ms = min?.let { it * 60_000 }, kind = kind)

    @Test
    fun longUploadsAndSetsAreShows() {
        assertTrue(Show.of(track("Limp Bizkit - Full Concert [HD] | Live at Pinkpop 2001", 62)))
        assertTrue(Show.of(track("Erykah Badu & The Alchemist: Tiny Desk Concert", 14)))
        assertTrue(Show.of(track("Fred again.. | Boiler Room: London", 58, Track.Kind.Other)))
        assertFalse(Show.of(track("Deftones - Change (In the House of Flies)", 5, Track.Kind.Clip)))
        assertFalse(Show.of(track("Dream Theater - Octavarium", 24, Track.Kind.Topic)))
        assertFalse(Show.of(track("Artist - Song (Live at Wembley)", 4)))
    }

    @Test
    fun creditComesFromTitle() {
        assertEquals("Limp Bizkit", Credit.of("Limp Bizkit - Full Concert [HD] | Live at Pinkpop 2001"))
        assertEquals("Erykah Badu & The Alchemist", Credit.of("Erykah Badu & The Alchemist: Tiny Desk Concert"))
        assertEquals("Fred again..", Credit.of("Fred again.. | Boiler Room: London"))
        assertEquals("Deftones", Credit.of("Deftones Live at Download 2022"))
        assertNull(Credit.of("Sunday chill mix"))
        assertEquals(listOf("Erykah Badu", "The Alchemist"), Credit.split("Erykah Badu & The Alchemist"))
        assertEquals(listOf("Mc Menor", "Ludmilla"), Credit.split("Mc Menor x Ludmilla"))
    }

    @Test
    fun setlistTimedOrListed() {
        val timed = Setlist.of("Tracklist:\n00:00 Intro\n03:15 Full Nelson\n1:02:03 Break Stuff - Limp Bizkit")
        assertEquals(listOf(0L, 195_000L, 3_723_000L), timed.map { it.at })
        assertEquals("Break Stuff - Limp Bizkit", timed.last().title)
        val listed = Setlist.of("Some intro text.\n\nSET LIST\n\"On & On\"\n\"Bag Lady\"\n“Tyrone”\n\nMUSICIANS\nErykah Badu: vocals")
        assertEquals(listOf("On & On", "Bag Lady", "Tyrone"), listed.map { it.title })
        assertTrue(listed.all { it.at == null })
        assertTrue(Setlist.of("Get the tracklist here: https://blrrm.tv/x").isEmpty())
    }

    @Test
    fun linksGiveVideoIds() {
        assertEquals("cyRIdVoDYG4", Link.id("https://www.youtube.com/watch?v=cyRIdVoDYG4")?.v)
        assertEquals("cyRIdVoDYG4", Link.id("https://youtu.be/cyRIdVoDYG4?si=abc")?.v)
        assertEquals("cyRIdVoDYG4", Link.id("https://music.youtube.com/watch?v=cyRIdVoDYG4&list=RD")?.v)
        assertEquals("cyRIdVoDYG4", Link.id("https://www.youtube.com/watch?feature=share&v=cyRIdVoDYG4")?.v)
        assertEquals("cyRIdVoDYG4", Link.id("https://youtube.com/live/cyRIdVoDYG4")?.v)
        assertNull(Link.id("limp bizkit pinkpop"))
    }

    @Test
    fun tunesDropShows() =
        runTest {
            val ctx = Ctx(1, Ctx.Out.Other, Ctx.From.Search)
            val song = track("Deftones - Change", 5, Track.Kind.Clip)
            val show = track("Limp Bizkit - Full Concert", 62)
            val all =
                object : History {
                    override suspend fun events(since: Long) = listOf(song, show).map { Event(Event.Kind.Full, 0, 0, ctx, it) }

                    override suspend fun kept() = listOf(song, show)
                }
            val t = Tunes(all)
            assertEquals(listOf(song), t.events(0).mapNotNull { it.track })
            assertEquals(listOf(song), t.kept())
        }

    @Test
    fun scoutMatchesArtistsAndCaches() =
        runTest {
            val badu = Artist(Artist.Id("UCbadu"), "Erykah Badu")
            val alc = Artist(Artist.Id("UCalc"), "The Alchemist")
            var asks = 0
            val cat =
                object : Catalog by Nope {
                    override suspend fun artists(q: String): List<Artist> {
                        asks++
                        return listOf(badu, alc).filter { it.name.equals(q, true) }
                    }

                    override suspend fun notes(id: Track.Id) = "SET LIST\n\"On & On\"\n\"Bag Lady\"\n\"Tyrone\"\n"
                }
            val store =
                object : Casts {
                    val map = mutableMapOf<Track.Id, Cast>()

                    override suspend fun get(id: Track.Id) = map[id]

                    override suspend fun put(
                        id: Track.Id,
                        c: Cast,
                    ) {
                        map[id] = c
                    }
                }
            val s = Scout(cat, store)
            val t = track("Erykah Badu & The Alchemist: Tiny Desk Concert", 14)
            val c = s.of(t)!!
            assertEquals(listOf(badu, alc), c.artists)
            assertEquals(3, c.cues.size)
            val before = asks
            s.of(t)
            assertEquals(before, asks)
        }

    private object Nope : Catalog {
        override suspend fun songs(q: String) = emptyList<Track>()

        override suspend fun artists(q: String) = emptyList<Artist>()

        override suspend fun albums(q: String) = emptyList<Album>()

        override suspend fun hints(q: String) = emptyList<String>()

        override suspend fun artist(id: Artist.Id) = error("unused")

        override suspend fun album(id: Album.Id) = error("unused")

        override suspend fun track(id: Track.Id) = null

        override suspend fun radio(id: Track.Id) = emptyList<Track>()

        override suspend fun alts(t: Track) = emptyList<Track>()

        override suspend fun videos(q: String) = emptyList<Track>()

        override suspend fun notes(id: Track.Id) = null
    }
}
