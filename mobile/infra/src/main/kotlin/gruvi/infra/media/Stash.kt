package gruvi.infra.media

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.SimpleCache
import gruvi.db.Hold
import gruvi.infra.job.Jobs
import gruvi.jvm.media.Line
import gruvi.lib.Pull
import gruvi.lib.Saves
import gruvi.track.Track

@UnstableApi
class Stash(
    private val ctx: Context,
    private val hold: Hold,
    private val line: Line,
    private val pull: Pull,
    private val cell: () -> Boolean,
    private val vault: () -> SimpleCache,
) : Saves {
    override fun states() = hold.states()

    override fun done() = hold.done()

    override fun queue() = hold.queue()

    override fun run() = pull.run

    override suspend fun want(tracks: List<Track>) {
        hold.want(tracks)
        Jobs.fetch(ctx, cell())
    }

    override suspend fun drop(tracks: List<Track>) {
        val ids = tracks.map { it.id }
        hold.drop(ids)
        pull.abort(ids)
        tracks.forEach { vault().removeResource(line.last(it.id.v)) }
    }

    override suspend fun pause(ids: List<Track.Id>) {
        hold.pause(ids)
        pull.abort(ids)
    }

    override suspend fun resume(ids: List<Track.Id>) {
        hold.resume(ids)
        Jobs.fetch(ctx, cell())
    }

    override suspend fun move(
        id: Track.Id,
        to: Int,
    ) = hold.move(id, to)
}
