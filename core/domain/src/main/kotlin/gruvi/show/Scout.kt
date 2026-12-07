package gruvi.show

import gruvi.catalog.Catalog
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.util.fold
import gruvi.util.soft

class Scout(
    private val catalog: Catalog,
    private val casts: Casts,
) {
    suspend fun of(t: Track): Cast? {
        casts.get(t.id)?.let { return it }
        val c = soft { Cast(who(t.title), catalog.notes(t.id)?.let(Setlist::of).orEmpty()) } ?: return null
        casts.put(t.id, c)
        return c
    }

    private suspend fun who(title: String): List<Artist> {
        val credit = Credit.of(title) ?: return emptyList()
        match(credit)?.let { return listOf(it) }
        return Credit
            .split(credit)
            .filter { it != credit }
            .mapNotNull { match(it) }
            .distinctBy { it.id }
    }

    private suspend fun match(name: String): Artist? {
        val key = norm(name)
        return catalog.artists(name).take(3).firstOrNull { norm(it.name) == key }
    }

    private fun norm(s: String) = fold(s).filter { it.isLetterOrDigit() }
}
