package gruvi.db

import gruvi.lib.Pull
import gruvi.lib.Saves
import gruvi.time.Clock
import gruvi.track.Track
import gruvi.util.soft
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class Hold(
    private val dao: Dao,
    private val clock: Clock,
) {
    fun states(): Flow<Map<Track.Id, Saves.State>> = dao.saves().map { rows -> rows.associate { Track.Id(it.track) to of(it.state) } }

    fun done(): Flow<List<Track>> = dao.offline().map { r -> r.map { it.track() } }

    fun queue(): Flow<List<Saves.Item>> = dao.queue().map { r -> r.map { Saves.Item(it.track.track(), of(it.state)) } }

    suspend fun state(id: Track.Id): Saves.State? = dao.state(id.v)?.let(::of)

    suspend fun want(tracks: List<Track>) = dao.want(tracks.map { it.row() }, clock.now())

    suspend fun pause(ids: List<Track.Id>) = dao.pause(ids.map { it.v })

    suspend fun resume(ids: List<Track.Id>) = dao.resume(ids.map { it.v })

    suspend fun move(
        id: Track.Id,
        to: Int,
    ) = dao.move(id.v, to)

    suspend fun next(): Track? = dao.next()?.let { dao.track(it.track)?.track() }

    suspend fun done(
        id: Track.Id,
        bytes: Long,
    ) = dao.done(id.v, bytes)

    suspend fun fail(id: Track.Id) = dao.fail(id.v)

    suspend fun drop(ids: List<Track.Id>) = dao.unsave(ids.map { it.v })

    suspend fun drain(
        pull: Pull,
        live: () -> Boolean,
        save: suspend (Track) -> Long,
        clear: (Track.Id) -> Unit,
    ) {
        while (live()) {
            val t = next() ?: break
            pull.start(t.id)
            try {
                if (state(t.id) != Saves.State.Want) continue
                val n = soft { save(t) }
                when {
                    state(t.id) == null -> clear(t.id)
                    n != null -> done(t.id, n)
                    else -> fail(t.id)
                }
            } finally {
                pull.end()
            }
        }
    }

    private fun of(s: String) = runCatching { Saves.State.valueOf(s) }.getOrDefault(Saves.State.Fail)
}
