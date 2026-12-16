package gruvi.infra.job

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheWriter
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import gruvi.infra.Host
import gruvi.infra.media.Feed
import gruvi.infra.media.Items
import gruvi.track.Track
import gruvi.util.soft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@UnstableApi
class Fetch(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    private val p by lazy { (applicationContext as Host).parts }
    private val src by lazy { Feed.saver(p.ok, p.line, p.cache, p.vault).createDataSource() }

    override suspend fun doWork(): Result {
        p.hold.drain(p.pull, { !isStopped }, ::save) { p.vault.removeResource(p.line.last(it.v)) }
        return Result.success()
    }

    private suspend fun save(t: Track): Long {
        p.line.know(t)
        soft { p.line.open(t.id.v, save = true) }
        var bytes = 0L
        lateinit var w: CacheWriter
        w =
            CacheWriter(src, DataSpec(Items.uri(t.id.v)), null) { size, got, _ ->
                bytes = got
                if (!p.pull.step(got, size.takeIf { it != C.LENGTH_UNSET.toLong() })) w.cancel()
            }
        withContext(Dispatchers.IO) { w.cache() }
        return bytes
    }
}
