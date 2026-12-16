package gruvi.lib

import gruvi.track.Track
import kotlinx.coroutines.flow.Flow

interface Saves {
    enum class State { Want, Pause, Done, Fail }

    data class Item(
        val track: Track,
        val state: State,
    )

    data class Run(
        val id: Track.Id,
        val got: Long,
        val size: Long?,
    ) {
        val part: Float? get() = size?.takeIf { it > 0 }?.let { got.toFloat() / it }
    }

    fun states(): Flow<Map<Track.Id, State>>

    fun done(): Flow<List<Track>>

    fun queue(): Flow<List<Item>>

    fun run(): Flow<Run?>

    suspend fun want(tracks: List<Track>)

    suspend fun drop(tracks: List<Track>)

    suspend fun pause(ids: List<Track.Id>)

    suspend fun resume(ids: List<Track.Id>)

    suspend fun move(
        id: Track.Id,
        to: Int,
    )
}
