package gruvi.show

import gruvi.track.Track

interface Casts {
    suspend fun get(id: Track.Id): Cast?

    suspend fun put(
        id: Track.Id,
        c: Cast,
    )
}
