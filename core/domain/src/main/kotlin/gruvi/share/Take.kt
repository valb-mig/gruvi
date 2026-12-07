package gruvi.share

import gruvi.catalog.Catalog
import gruvi.lib.Lib
import gruvi.track.Track
import gruvi.util.soft
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class Take(
    private val catalog: Catalog,
    private val lib: Lib,
    private val guests: Guests,
) {
    suspend fun keep(p: Pack) {
        when (p) {
            is Pack.Songs -> {
                val id = lib.make(p.name)
                fill(p.tracks).forEach { lib.add(id, it) }
            }
            is Pack.Taste -> guests.put(p.guest.copy(songs = fill(p.guest.songs)))
        }
    }

    suspend fun fill(tracks: List<Track>): List<Track> =
        coroutineScope {
            val gate = Semaphore(PARALLEL)
            tracks
                .map { t -> async { if (t.title.isNotEmpty()) t else gate.withPermit { soft { catalog.track(t.id) } } } }
                .awaitAll()
                .filterNotNull()
        }

    private companion object {
        const val PARALLEL = 6
    }
}
