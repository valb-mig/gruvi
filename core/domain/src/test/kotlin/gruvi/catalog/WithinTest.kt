package gruvi.catalog

import gruvi.track.Album
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.util.fold
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class WithinTest {
    private val bgs = Artist(Artist.Id("UCbgs"), "Brasil Grime Show")
    private val other = Artist(Artist.Id("UCfan"), "Fan Uploads")

    private fun t(
        id: String,
        title: String,
        by: Artist = bgs,
    ) = Track(Track.Id(id), title, listOf(by))

    @Test
    fun foldIgnoresCaseAndAccents() {
        assertEquals("juliao forro", fold("Julião FORRÓ"))
    }

    @Test
    fun pageKeepsOnlyMatches() {
        val p =
            Artist.Page(
                bgs,
                listOf(t("a", "Cypher Jullião")),
                emptyList(),
                emptyList(),
                listOf(bgs),
                listOf(t("b", "Brasil Grime Show: diniBoy, Jullião & Marral"), t("c", "Brasil Grime Show Apresenta: Yung Peachie")),
            )
        assertEquals(listOf("b"), p.only("marral julliao").videos.map { it.id.v })
        val only = p.only("julliao")
        assertEquals(listOf("a"), only.top.map { it.id.v })
        assertEquals(listOf("b"), only.videos.map { it.id.v })
        assertEquals(emptyList(), only.related)
    }

    @Test
    fun withinKeepsOnlyTheArtist() =
        runTest {
            val asked = mutableListOf<String>()
            val cat =
                object : Catalog {
                    override suspend fun songs(q: String): List<Track> {
                        asked += q
                        return listOf(t("s1", "Song"), t("s2", "Cover", other))
                    }

                    override suspend fun videos(q: String) = listOf(t("v1", "Set"), t("s1", "Song"))

                    override suspend fun artists(q: String) = emptyList<Artist>()

                    override suspend fun albums(q: String) = emptyList<Album>()

                    override suspend fun hints(q: String) = emptyList<String>()

                    override suspend fun artist(id: Artist.Id) = error("unused")

                    override suspend fun album(id: Album.Id) = error("unused")

                    override suspend fun track(id: Track.Id) = null

                    override suspend fun radio(id: Track.Id) = emptyList<Track>()

                    override suspend fun alts(t: Track) = emptyList<Track>()

                    override suspend fun notes(id: Track.Id) = null
                }
            assertEquals(listOf("s1", "v1"), cat.within(bgs, "diniboy").map { it.id.v })
            assertEquals(listOf("Brasil Grime Show diniboy"), asked)
            assertEquals(listOf("v1"), cat.within(bgs, "set").map { it.id.v })
        }
}
