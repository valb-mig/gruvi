package gruvi.mix

import gruvi.tag.Genre
import gruvi.track.Artist
import gruvi.track.Track
import kotlinx.coroutines.flow.Flow

data class Mix(
    val id: String,
    val kind: Kind,
    val seeds: List<Artist>,
    val items: List<Item>,
    val made: Long,
    val ref: String? = null,
    val name: String? = null,
) {
    enum class Kind { Now, Daily, Weekly, Fresh, Based, Repeat, Again, Shows, Duo, Style, Part, Day }

    val tracks: List<Track> get() = items.map { it.track }
}

data class Item(val track: Track, val why: Artist? = null)

data class Hint(
    val artist: Artist,
    val because: List<Artist>,
    val score: Double,
)

interface Mixes {
    fun mixes(): Flow<List<Mix>>

    fun hints(): Flow<List<Hint>>

    fun genres(): Flow<List<Genre>>

    suspend fun save(mixes: List<Mix>, hints: List<Hint>, genres: List<Genre>)

    suspend fun hints(hints: List<Hint>)

    suspend fun put(m: Mix)

    suspend fun drop(id: String)

    suspend fun made(): Long?
}

interface Drops {
    suspend fun seen(ids: Collection<String>): Set<String>

    suspend fun mark(ids: Collection<String>, at: Long)
}
