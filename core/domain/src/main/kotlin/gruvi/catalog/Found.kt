package gruvi.catalog

import gruvi.track.Album
import gruvi.track.Artist
import gruvi.track.Track

enum class Scope { All, Songs, Artists, Albums, Videos }

data class Found(
    val songs: List<Track> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val albums: List<Album> = emptyList(),
    val videos: List<Track> = emptyList(),
    val hints: List<String> = emptyList(),
) {
    fun lead(q: String): Artist? {
        val k = q.trim()
        return artists.firstOrNull()?.takeIf { k.isNotEmpty() && it.name.contains(k, ignoreCase = true) }
    }
}
