package gruvi.infra.media

import gruvi.db.Hold
import gruvi.lib.Pull
import gruvi.lib.Saves
import gruvi.track.Track
import gruvi.util.soft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class Saver(
    private val hold: Hold,
    private val feed: Feed,
    scope: CoroutineScope,
) : Saves {
    private val pull = Pull()
    private val kick = Channel<Unit>(Channel.CONFLATED)

    init {
        scope.launch {
            kick.consumeEach { soft { hold.drain(pull, { true }, ::save) { feed.vault.drop(feed.line.last(it.v)) } } }
        }
    }

    override fun states() = hold.states()

    override fun done() = hold.done()

    override fun queue() = hold.queue()

    override fun run() = pull.run

    override suspend fun want(tracks: List<Track>) {
        hold.want(tracks)
        pump()
    }

    override suspend fun drop(tracks: List<Track>) {
        val ids = tracks.map { it.id }
        hold.drop(ids)
        pull.abort(ids)
        tracks.forEach { feed.vault.drop(feed.line.last(it.id.v)) }
    }

    override suspend fun pause(ids: List<Track.Id>) {
        hold.pause(ids)
        pull.abort(ids)
    }

    override suspend fun resume(ids: List<Track.Id>) {
        hold.resume(ids)
        pump()
    }

    override suspend fun move(
        id: Track.Id,
        to: Int,
    ) = hold.move(id, to)

    fun pump() {
        kick.trySend(Unit)
    }

    private suspend fun save(t: Track): Long {
        feed.line.know(t)
        return withContext(Dispatchers.IO) { feed.save(t.id.v, feed.vault, pull::step) }
    }
}
