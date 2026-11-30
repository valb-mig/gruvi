package gruvi.infra.media

import gruvi.db.Hold
import gruvi.lib.Saves
import gruvi.track.Track
import gruvi.util.soft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class Saver(
    private val hold: Hold,
    private val feed: Feed,
    private val scope: CoroutineScope,
) : Saves {
    private val busy = Mutex()

    override fun states() = hold.states()

    override fun done() = hold.done()

    override suspend fun want(tracks: List<Track>) {
        hold.want(tracks)
        pump()
    }

    override suspend fun drop(tracks: List<Track>) {
        hold.drop(tracks.map { it.id })
        tracks.forEach { feed.vault.drop(feed.line.last(it.id.v)) }
    }

    fun pump() {
        scope.launch {
            if (busy.isLocked) return@launch
            busy.withLock {
                while (true) {
                    val t = hold.next() ?: break
                    feed.line.know(t)
                    val n = soft { withContext(Dispatchers.IO) { feed.save(t.id.v, feed.vault) } }
                    if (n != null) hold.done(t.id, n) else hold.fail(t.id)
                }
            }
        }
    }
}
