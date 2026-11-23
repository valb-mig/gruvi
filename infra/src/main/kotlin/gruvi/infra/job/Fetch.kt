package gruvi.infra.job

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheWriter
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import gruvi.infra.Host
import gruvi.infra.media.Feed
import gruvi.infra.media.Items
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

@UnstableApi
class Fetch(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val p = (applicationContext as Host).parts
        val src = Feed.saver(p.ok, p.line, p.cache, p.vault).createDataSource()
        while (!isStopped) {
            val t = p.hold.next() ?: break
            p.line.know(t)
            var bytes = 0L
            try {
                withContext(Dispatchers.IO) {
                    CacheWriter(src, DataSpec(Items.uri(t.id.v)), null) { _, done, _ -> bytes = done }.cache()
                }
                p.hold.done(t.id, bytes)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                p.hold.fail(t.id)
            }
        }
        return Result.success()
    }
}
