package gruvi.lib

import gruvi.track.Art

data class Playlist(
    val id: Id,
    val name: String,
    val size: Int = 0,
    val ms: Long = 0,
    val art: Art? = null,
    val own: Boolean = false,
) {
    @JvmInline
    value class Id(val v: Long)
}
