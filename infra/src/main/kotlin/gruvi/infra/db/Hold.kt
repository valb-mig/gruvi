package gruvi.infra.db

import gruvi.lib.Saves
import gruvi.time.Clock
import gruvi.track.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class Hold(
    private val dao: Dao,
    private val clock: Clock,
) {
    fun states(): Flow<Map<Track.Id, Saves.State>> =
        dao.saves().map { rows ->
            rows.associate { Track.Id(it.track) to (runCatching { Saves.State.valueOf(it.state) }.getOrDefault(Saves.State.Fail)) }
        }

    fun done(): Flow<List<Track>> = dao.offline().map { r -> r.map { it.track() } }

    suspend fun want(tracks: List<Track>) = dao.want(tracks.map { it.row() }, clock.now())

    suspend fun next(): Track? = dao.next()?.let { dao.track(it.track)?.track() }

    suspend fun done(id: Track.Id, bytes: Long) = dao.mark(id.v, Saves.State.Done.name, bytes)

    suspend fun fail(id: Track.Id) = dao.mark(id.v, Saves.State.Fail.name, 0)

    suspend fun drop(ids: List<Track.Id>) = dao.unsave(ids.map { it.v })
}
