package gruvi.infra.yt

import com.metrolist.innertubex.InnerTube
import com.metrolist.innertubex.models.YouTubeClient
import gruvi.catalog.Catalog
import gruvi.track.Album
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.util.soft
import io.ktor.client.call.body
import kotlinx.serialization.json.JsonObject

class Music(private val tube: InnerTube) : Catalog {
    private val web = YouTubeClient.WEB_REMIX

    private suspend fun find(q: String, f: String): JsonObject = tube.search(web, query = q, params = f).body()

    private suspend fun next(id: String, list: String? = null): JsonObject =
        tube.next(web, videoId = id, playlistId = list).body()

    override suspend fun songs(q: String) =
        find(q, SONGS).all("musicResponsiveListItemRenderer").mapNotNull {
            Parse.row(it)
        }

    override suspend fun artists(q: String) =
        find(q, ARTISTS).all("musicResponsiveListItemRenderer").mapNotNull(Parse::artistRow)

    override suspend fun albums(q: String) =
        find(q, ALBUMS).all("musicResponsiveListItemRenderer").mapNotNull(Parse::albumRow)

    override suspend fun hints(q: String): List<String> =
        tube
            .getSearchSuggestions(web, q)
            .body<JsonObject>()
            .all("searchSuggestionRenderer")
            .mapNotNull { it["suggestion"].text() }

    override suspend fun artist(id: Artist.Id): Artist.Page {
        val r: JsonObject = tube.browse(web, browseId = id.v).body()
        val head =
            r["header"].let {
                it["musicImmersiveHeaderRenderer"] ?: it["musicVisualHeaderRenderer"]
                    ?: it.find("musicResponsiveHeaderRenderer")
            }
        val who =
            Artist(id, head["title"].text().orEmpty(), Parse.art(head["thumbnail"] ?: head["foregroundThumbnail"]))
        val top =
            r
                .all("musicShelfRenderer")
                .firstOrNull()["contents"]
                .arr
                .orEmpty()
                .mapNotNull { Parse.row(it["musicResponsiveListItemRenderer"]) }
                .map { it.copy(artists = it.artists.ifEmpty { listOf(who) }) }
        val albums = mutableListOf<Album>()
        val singles = mutableListOf<Album>()
        val related = mutableListOf<Artist>()
        r.all("musicCarouselShelfRenderer").forEach { s ->
            val title = s.find("musicCarouselShelfBasicHeaderRenderer")["title"].text().orEmpty()
            val items = s["contents"].arr.orEmpty().mapNotNull { it["musicTwoRowItemRenderer"] }
            val own = { a: Album -> a.copy(artists = a.artists.ifEmpty { listOf(who) }) }
            when {
                title.contains("single", true) -> singles += items.mapNotNull(Parse::album).map(own)
                title.contains("album", true) -> albums += items.mapNotNull(Parse::album).map(own)
                else -> related += items.mapNotNull(Parse::artist)
            }
        }
        return Artist.Page(who, top, albums, singles, related.distinctBy { it.id })
    }

    override suspend fun album(id: Album.Id): Album.Page {
        val r: JsonObject = tube.browse(web, browseId = id.v).body()
        val head = r.find("musicResponsiveHeaderRenderer") ?: r["header"].find("musicDetailHeaderRenderer")
        val m = Parse.meta(head["straplineTextOne"].runs() + head["subtitle"].runs())
        val disc = Album(id, head["title"].text().orEmpty(), m.artists, m.year, Parse.art(head["thumbnail"]))
        val tracks =
            r.all("musicResponsiveListItemRenderer").mapNotNull { Parse.row(it) }.map {
                it.copy(
                    artists = it.artists.ifEmpty { disc.artists },
                    album = it.album ?: disc,
                    art = it.art ?: disc.art,
                )
            }
        return Album.Page(disc, tracks)
    }

    override suspend fun track(id: Track.Id): Track? = Parse.queue(next(id.v)).firstOrNull()?.let(Parse::entry)

    override suspend fun radio(id: Track.Id): List<Track> =
        Parse.queue(next(id.v, "RDAMVM${id.v}")).mapNotNull(Parse::entry).distinctBy { it.id }

    override suspend fun alts(t: Track): List<Track> {
        val twins =
            soft {
                Parse
                    .queue(next(t.id.v))
                    .firstOrNull { Parse.entry(it)?.id == t.id }
                    ?.let(Parse::counterparts)
            }.orEmpty()
        val q = listOfNotNull(t.title, t.artists.firstOrNull()?.name).joinToString(" ")
        return (twins + soft { songs(q).take(6) }.orEmpty()).distinctBy { it.id }
    }

    private companion object {
        const val SONGS = "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D"
        const val ALBUMS = "EgWKAQIYAWoKEAkQChAFEAMQBA%3D%3D"
        const val ARTISTS = "EgWKAQIgAWoKEAkQChAFEAMQBA%3D%3D"
    }
}
