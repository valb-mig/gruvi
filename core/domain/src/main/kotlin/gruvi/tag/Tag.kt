package gruvi.tag

import gruvi.track.Artist

data class Tag(val name: String, val w: Double)

data class Genre(
    val name: String,
    val gate: Artist,
    val near: Artist?,
    val score: Double,
)

interface Tags {
    suspend fun of(a: Artist): List<Tag>
}

interface Labels {
    suspend fun all(): Map<Artist.Id, List<Tag>>

    suspend fun put(a: Artist.Id, tags: List<Tag>, at: Long)

    suspend fun seen(a: Artist.Id): Long?
}
