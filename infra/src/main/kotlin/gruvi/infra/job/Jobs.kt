package gruvi.infra.job

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object Jobs {
    private const val DAILY = "cook"
    private const val NOW = "cook.now"
    private const val WARM = "warm"
    private const val FETCH = "fetch"
    private val HOUR = LocalTime.of(6, 0)

    private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun plan(ctx: Context) {
        val req =
            PeriodicWorkRequestBuilder<Cook>(24, TimeUnit.HOURS)
                .setInitialDelay(wait(), TimeUnit.MILLISECONDS)
                .setConstraints(online)
                .build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(DAILY, ExistingPeriodicWorkPolicy.KEEP, req)
    }

    fun now(ctx: Context) {
        val req = OneTimeWorkRequestBuilder<Cook>().setConstraints(online).build()
        WorkManager.getInstance(ctx).enqueueUniqueWork(NOW, ExistingWorkPolicy.KEEP, req)
    }

    fun warm(ctx: Context) {
        val rules =
            Constraints
                .Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED)
                .setRequiresCharging(true)
                .build()
        val req = OneTimeWorkRequestBuilder<Warm>().setConstraints(rules).build()
        WorkManager.getInstance(ctx).enqueueUniqueWork(WARM, ExistingWorkPolicy.REPLACE, req)
    }

    fun fetch(ctx: Context) {
        val rules = Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build()
        val req = OneTimeWorkRequestBuilder<Fetch>().setConstraints(rules).build()
        WorkManager.getInstance(ctx).enqueueUniqueWork(FETCH, ExistingWorkPolicy.APPEND_OR_REPLACE, req)
    }

    private fun wait(): Long {
        val now = LocalDateTime.now()
        val next = now.toLocalDate().atTime(HOUR).let { if (it.isAfter(now)) it else it.plusDays(1) }
        return Duration.between(now, next).toMillis()
    }
}
