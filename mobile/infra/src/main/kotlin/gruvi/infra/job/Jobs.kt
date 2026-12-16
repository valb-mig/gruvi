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
    private const val TICK = "tick"
    private const val TICK_NOW = "tick.now"
    private val HOUR = LocalTime.of(6, 0)

    private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun plan(ctx: Context) {
        val req =
            PeriodicWorkRequestBuilder<Cook>(24, TimeUnit.HOURS)
                .setInitialDelay(wait(), TimeUnit.MILLISECONDS)
                .setConstraints(online)
                .build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(DAILY, ExistingPeriodicWorkPolicy.KEEP, req)
        val tick = PeriodicWorkRequestBuilder<Tick>(4, TimeUnit.HOURS).setConstraints(online).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(TICK, ExistingPeriodicWorkPolicy.KEEP, tick)
    }

    fun tick(ctx: Context) {
        val req = OneTimeWorkRequestBuilder<Tick>().setConstraints(online).build()
        WorkManager.getInstance(ctx).enqueueUniqueWork(TICK_NOW, ExistingWorkPolicy.KEEP, req)
    }

    fun soon(ctx: Context) {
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

    fun fetch(
        ctx: Context,
        cell: Boolean,
        fresh: Boolean = false,
    ) {
        val rules = Constraints.Builder().setRequiredNetworkType(if (cell) NetworkType.CONNECTED else NetworkType.UNMETERED).build()
        val req = OneTimeWorkRequestBuilder<Fetch>().setConstraints(rules).build()
        val how = if (fresh) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.APPEND_OR_REPLACE
        WorkManager.getInstance(ctx).enqueueUniqueWork(FETCH, how, req)
    }

    private fun wait(): Long {
        val now = LocalDateTime.now()
        val next = now.toLocalDate().atTime(HOUR).let { if (it.isAfter(now)) it else it.plusDays(1) }
        return Duration.between(now, next).toMillis()
    }
}
