package gruvi.lib

import gruvi.track.Track
import kotlinx.coroutines.flow.Flow

interface Saves {
    enum class State { Want, Done, Fail }

    fun states(): Flow<Map<Track.Id, State>>

    fun done(): Flow<List<Track>>

    suspend fun want(tracks: List<Track>)

    suspend fun drop(tracks: List<Track>)
}
