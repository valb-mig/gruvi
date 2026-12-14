package gruvi.infra.job

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import gruvi.infra.Host
import gruvi.infra.db.Week
import gruvi.util.soft
import kotlin.coroutines.cancellation.CancellationException

@UnstableApi
class Cook(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result =
        try {
            soft { Week.run(applicationContext, (applicationContext as Host).backup) }
            (applicationContext as Host).chef.cook()
            Jobs.warm(applicationContext)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
}
