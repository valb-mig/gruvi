package gruvi.share

import gruvi.track.Track

sealed interface Pack {
    data class Songs(
        val name: String,
        val tracks: List<Track>,
    ) : Pack

    data class Taste(
        val guest: Guest,
    ) : Pack
}
