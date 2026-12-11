package gruvi.catalog

import gruvi.lib.Lib
import gruvi.mix.Mixes
import gruvi.track.Art
import gruvi.track.Artist
import gruvi.util.soft
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import java.util.concurrent.ConcurrentHashMap

class Photos(
    private val catalog: Catalog,
    private val lib: Lib,
    private val mixes: Mixes,
) {
    private val known = ConcurrentHashMap<Artist.Id, Art>()

    fun learn(list: Collection<Artist>) = list.forEach { a -> a.id?.let { id -> a.art?.let { known[id] = it } } }

    suspend fun fill(list: List<Artist>): List<Artist> {
        if (miss(list).isNotEmpty()) {
            learn(soft { lib.artists().first() }.orEmpty())
            learn(soft { mixes.mixes().first().flatMap { it.seeds } + mixes.hints().first().map { it.artist } }.orEmpty())
        }
        coroutineScope {
            miss(list).map { id -> async { soft { catalog.artist(id) }?.let { learn(listOf(it.artist)) } } }.awaitAll()
        }
        return list.map { a -> if (a.art != null) a else a.copy(art = a.id?.let(known::get)) }
    }

    private fun miss(list: List<Artist>) = list.filter { it.art == null }.mapNotNull { it.id }.filterNot(known::containsKey).distinct()
}
