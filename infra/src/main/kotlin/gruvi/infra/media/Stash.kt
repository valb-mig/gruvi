package gruvi.infra.media

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.SimpleCache
import gruvi.infra.db.Hold
import gruvi.infra.job.Jobs
import gruvi.jvm.media.Line
import gruvi.lib.Saves
import gruvi.track.Track

@UnstableApi
class Stash(
    private val ctx: Context,
    private val hold: Hold,
    private val line: Line,
    private val vault: () -> SimpleCache,
) : Saves {
    override fun states() = hold.states()

    override fun done() = hold.done()

    override suspend fun want(tracks: List<Track>) {
        hold.want(tracks)
        Jobs.fetch(ctx)
    }

    override suspend fun drop(tracks: List<Track>) {
        hold.drop(tracks.map { it.id })
        tracks.forEach { vault().removeResource(line.last(it.id.v)) }
    }
}
