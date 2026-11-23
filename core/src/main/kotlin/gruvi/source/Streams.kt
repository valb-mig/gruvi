package gruvi.source

import gruvi.track.Track

interface Streams {
    suspend fun open(
        id: Track.Id,
        tier: Tier,
        avoid: Set<String> = emptySet(),
        hard: Boolean = false,
    ): Stream
}
