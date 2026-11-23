package gruvi.infra.token

import android.content.Context
import android.os.SystemClock
import com.metrolist.innertubex.extraction.PoTokenResult
import com.metrolist.innertubex.extraction.TokenProvider
import com.metrolist.innertubex.extraction.TokenProviderCapabilities
import com.metrolist.innertubex.extraction.strategy.PoTokenProviderKind
import gruvi.util.soft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

class Token(ctx: Context) : TokenProvider {
    override val capabilities =
        TokenProviderCapabilities(
            providers = setOf(PoTokenProviderKind.WEB_BOTGUARD, PoTokenProviderKind.WEBPAGE_ATTESTATION),
            usesWebView = true,
        )

    private val lock = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val jobs = mutableMapOf<Pair<String, String>, Deferred<PoTokenResult?>>()
    private val cache = mutableMapOf<String, Kept>()
    private val call by lazy { Call(ctx) }
    private var owner: String? = null
    private var cool: Pair<String, Long>? = null

    override suspend fun prewarm(cookie: String?) =
        withContext(Dispatchers.Main.immediate) {
            soft { call.warm() } ?: call.close()
        }

    override suspend fun getPoToken(
        videoId: String,
        visitorData: String,
        cookie: String?,
    ): PoTokenResult? = withContext(Dispatchers.Main.immediate) { await(videoId, visitorData) }

    override suspend fun invalidateAttestation() = close()

    override suspend fun close() =
        withContext(NonCancellable + Dispatchers.Main.immediate) {
            jobs.values.toList().forEach { it.cancel() }
            jobs.clear()
            lock.withLock {
                reset()
                cool = null
            }
        }

    private suspend fun await(video: String, visitor: String): PoTokenResult? {
        val key = video to visitor
        while (true) {
            hit(video, visitor)?.let { return it }
            val job = jobs[key] ?: start(key)
            try {
                return job.await()
            } catch (_: CancellationException) {
                currentCoroutineContext().ensureActive()
            }
        }
    }

    private fun start(key: Pair<String, String>): Deferred<PoTokenResult?> =
        scope.async(start = CoroutineStart.LAZY) { mint(key.first, key.second) }.also { job ->
            jobs[key] = job
            job.invokeOnCompletion { if (jobs[key] === job) jobs.remove(key) }
        }

    private suspend fun mint(video: String, visitor: String): PoTokenResult? =
        lock.withLock {
            val now = System.currentTimeMillis()
            cache.entries.removeAll { now >= it.value.until }
            hit(video, visitor)?.let { return@withLock it }
            if (cooling(visitor)) return@withLock null
            try {
                fresh(video, visitor, now)
            } catch (e: CancellationException) {
                reset()
                throw e
            } catch (_: Exception) {
                reset()
                cool = visitor to SystemClock.elapsedRealtime() + COOLDOWN
                null
            }
        }

    private suspend fun fresh(video: String, visitor: String, now: Long): PoTokenResult {
        if (owner != null && owner != visitor) reset()
        val m = call.mint(video, visitor)
        owner = visitor
        cool = null
        cache[video] = Kept(visitor, m.res, minOf(now + TTL, m.until))
        return m.res
    }

    private fun cooling(visitor: String): Boolean = cool?.let { (v, t) -> v == visitor && SystemClock.elapsedRealtime() < t } == true

    private fun hit(video: String, visitor: String): PoTokenResult? =
        cache[video]?.takeIf { it.visitor == visitor && System.currentTimeMillis() < it.until }?.res

    private fun reset() {
        call.close()
        owner = null
        cache.clear()
    }

    private class Kept(val visitor: String, val res: PoTokenResult, val until: Long)

    private companion object {
        const val TTL = 10L * 60_000L
        const val COOLDOWN = 30_000L
    }
}
