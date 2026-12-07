package gruvi.catalog

import gruvi.track.Artist
import gruvi.track.Track
import gruvi.util.fold
import gruvi.util.soft
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

suspend fun Catalog.within(
    a: Artist,
    q: String,
): List<Track> =
    coroutineScope {
        val text = "${a.name} $q"
        val songs = async { soft { songs(text) }.orEmpty() }
        val videos = async { soft { videos(text) }.orEmpty() }
        val mine = (songs.await() + videos.await()).filter { t -> t.artists.any { it.id == a.id } }.distinctBy { it.id }
        val hit = matcher(q)
        mine.filter { hit(it.title) }.ifEmpty { mine }
    }

fun Artist.Page.only(q: String): Artist.Page {
    val hit = matcher(q)
    return copy(
        top = top.filter { hit(it.title) },
        albums = albums.filter { hit(it.title) },
        singles = singles.filter { hit(it.title) },
        videos = videos.filter { hit(it.title) },
        related = emptyList(),
    )
}

private fun matcher(q: String): (String) -> Boolean {
    val words = fold(q).split(Regex("\\s+")).filter { it.isNotBlank() }
    return { s -> fold(s).let { f -> words.all { it in f } } }
}
