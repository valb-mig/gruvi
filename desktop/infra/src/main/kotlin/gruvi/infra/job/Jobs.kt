package gruvi.infra.job

import gruvi.infra.media.Feed
import gruvi.jvm.backup.Backup
import gruvi.jvm.kv.Kv
import gruvi.mix.Chef
import gruvi.mix.Mix
import gruvi.mix.Mixes
import gruvi.util.soft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

class Jobs(
    private val chef: Chef,
    private val mixes: Mixes,
    private val feed: Feed,
    private val kv: Kv,
    private val backup: Backup,
    private val scope: CoroutineScope,
) {
    private var cooked: String?
        get() = kv.get("cook.day")
        set(v) = kv.set("cook.day", v)

    fun start() {
        scope.launch {
            delay(5_000)
            while (isActive) {
                soft { round() }
                delay(5 * 60_000)
            }
        }
    }

    fun soon() {
        scope.launch { soft { cook() } }
    }

    private suspend fun round() {
        val today = LocalDate.now()
        if (LocalTime.now() >= SIX && backup.due()) soft { week() }
        val due = LocalTime.now() >= SIX && cooked != today.toString()
        when {
            chef.stale() || due -> cook()
            chef.late() -> chef.now()
        }
    }

    private suspend fun week() =
        withContext(Dispatchers.IO) {
            val dir = File(backup.folder() ?: return@withContext).apply { mkdirs() }
            backup.weekly({ File(dir, it).outputStream() }, { dir.list()?.toList().orEmpty() }, { File(dir, it).delete() })
        }

    private suspend fun cook() {
        repeat(3) { n ->
            if (soft { chef.cook() } != null) {
                cooked = LocalDate.now().toString()
                warm()
                return
            }
            delay((n + 1) * 60_000L)
        }
    }

    private suspend fun warm() {
        val tracks =
            mixes
                .mixes()
                .first()
                .filter { it.kind == Mix.Kind.Daily }
                .flatMap { it.tracks }
                .distinctBy { it.id }
        withContext(Dispatchers.IO) {
            for (t in tracks) {
                if (!isActive) break
                feed.line.know(t)
                if (feed.local(t.id.v) == null) soft { feed.save(t.id.v, feed.cache) }
            }
        }
    }

    private companion object {
        val SIX: LocalTime = LocalTime.of(6, 0)
    }
}
