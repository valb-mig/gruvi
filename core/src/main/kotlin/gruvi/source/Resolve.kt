package gruvi.source

import gruvi.catalog.Catalog
import gruvi.track.Track
import gruvi.util.soft

class Resolve(
    private val pins: Pins,
    private val catalog: Catalog,
) {
    suspend fun of(t: Track): Track {
        pins.get(t.id)?.let { return it.src }
        if (t.kind == Track.Kind.Topic) return t
        val alts = soft { catalog.alts(t) } ?: return t
        val best = Pick.best(t, alts)
        pins.set(t.id, Pin(best, Pin.By.Auto))
        return best
    }

    suspend fun options(t: Track): List<Track> = Pick.rank(t, soft { catalog.alts(t) }.orEmpty())

    suspend fun pin(t: Track, src: Track?) = pins.set(t.id, src?.let { Pin(it, Pin.By.User) })

    suspend fun swap(t: Track, src: Track) = pins.set(t.id, Pin(src, Pin.By.Auto))

    suspend fun pinned(t: Track): Pin? = pins.get(t.id)
}
