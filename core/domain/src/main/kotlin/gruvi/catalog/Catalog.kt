package gruvi.catalog

import gruvi.track.Album
import gruvi.track.Artist
import gruvi.track.Track

interface Catalog {
    suspend fun songs(q: String): List<Track>

    suspend fun artists(q: String): List<Artist>

    suspend fun albums(q: String): List<Album>

    suspend fun hints(q: String): List<String>

    suspend fun artist(id: Artist.Id): Artist.Page

    suspend fun album(id: Album.Id): Album.Page

    suspend fun track(id: Track.Id): Track?

    suspend fun radio(id: Track.Id): List<Track>

    suspend fun alts(t: Track): List<Track>

    suspend fun videos(q: String): List<Track>

    suspend fun notes(id: Track.Id): String?
}
