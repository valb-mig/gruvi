package gruvi.show

import gruvi.track.Artist

data class Cast(
    val artists: List<Artist>,
    val cues: List<Cue>,
)
