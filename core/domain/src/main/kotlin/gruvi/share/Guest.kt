package gruvi.share

import gruvi.track.Artist
import gruvi.track.Track

data class Guest(
    val name: String,
    val artists: List<Pair<Artist, Double>>,
    val songs: List<Track>,
    val at: Long,
)
