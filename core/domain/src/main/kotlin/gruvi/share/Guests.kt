package gruvi.share

import kotlinx.coroutines.flow.Flow

interface Guests {
    fun all(): Flow<List<Guest>>

    suspend fun put(g: Guest)

    suspend fun drop(name: String)
}
