package gruvi.infra.job

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import gruvi.infra.Host
import gruvi.infra.media.Feed
import gruvi.infra.media.Items
import gruvi.mix.Mix
import gruvi.util.soft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@UnstableApi
class Warm(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val h = applicationContext as Host
        val p = h.parts
        val tracks =
            h.mixes
                .mixes()
                .first()
                .filter { it.kind == Mix.Kind.Daily }
                .flatMap { it.tracks }
                .distinctBy { it.id }
        val src = Feed.source(p.ok, p.line, p.cache).createDataSource() as CacheDataSource
        withContext(Dispatchers.IO) {
            for (t in tracks) {
                if (isStopped) break
                p.line.know(t)
                soft { CacheWriter(src, DataSpec(Items.uri(t.id.v)), null, null).cache() }
            }
        }
        return Result.success()
    }
}
