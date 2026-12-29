package gruvi.jvm.update

import gruvi.jvm.kv.Kv
import gruvi.update.Asset
import gruvi.update.Channel
import gruvi.update.Release
import gruvi.update.Releases
import gruvi.update.Version
import gruvi.util.soft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

class Updater(
    private val releases: Releases,
    private val channel: Channel,
    val now: Version,
    private val asset: String?,
    private val dir: File,
    private val ok: OkHttpClient,
    private val kv: Kv,
    private val scope: CoroutineScope,
) {
    sealed interface State {
        val release: Release?

        data object None : State {
            override val release: Release? = null
        }

        data class Fresh(
            override val release: Release,
        ) : State

        data class Pull(
            override val release: Release,
            val done: Long,
            val size: Long,
        ) : State

        data class Ready(
            override val release: Release,
            val file: File,
        ) : State

        data class Fail(
            override val release: Release,
        ) : State
    }

    private val flow = MutableStateFlow<State>(State.None)
    val state: StateFlow<State> = flow
    val direct = asset != null
    private var job: Job? = null
    val was: Version? = kv.get(RAN)?.let(Version::of)
    private var pending = was?.let { it < now } ?: (kv.get(NOTED)?.let(channel::version) == now)
    private val own = MutableStateFlow<Release?>(null)
    val mine: StateFlow<Release?> = own
    private val unread = MutableStateFlow<Release?>(null)
    val news: StateFlow<Release?> = unread

    init {
        if (!pending) kv.set(RAN, now.toString())
    }

    fun start() {
        scope.launch {
            while (isActive) {
                soft { check() }
                delay(EVERY)
            }
        }
    }

    suspend fun check() {
        val all = releases.all()
        if (own.value == null) channel.mine(all, now)?.let(::keep)
        val r = channel.newer(all, now) ?: return
        val s = flow.value
        if (s is State.None || (s is State.Fresh && s.release.tag != r.tag)) flow.value = State.Fresh(r)
    }

    private fun keep(r: Release) {
        if (r.notes.empty) return read()
        own.value = r
        if (pending) unread.value = r
    }

    fun read() {
        pending = false
        unread.value = null
        kv.set(RAN, now.toString())
    }

    fun version(r: Release) = channel.version(r)

    fun size(r: Release) = asset?.let(r::asset)?.size

    fun first(r: Release): Boolean {
        if (kv.get(NOTED) == r.tag) return false
        kv.set(NOTED, r.tag)
        return true
    }

    fun pull() {
        val r = flow.value.release ?: return
        val a = asset?.let(r::asset) ?: return
        job?.cancel()
        job =
            scope.launch(Dispatchers.IO) {
                flow.value = State.Pull(r, 0, a.size)
                val f = File(dir.apply { mkdirs() }, a.name)
                val got = soft { fetch(a, f) { flow.value = State.Pull(r, it, a.size) } } != null
                if (isActive) flow.value = if (got) State.Ready(r, f) else State.Fail(r)
            }
    }

    fun stop() {
        val r = flow.value.release ?: return
        job?.cancel()
        flow.value = State.Fresh(r)
    }

    private suspend fun fetch(
        a: Asset,
        f: File,
        on: (Long) -> Unit,
    ) {
        f.delete()
        val part = File(f.path + ".part")
        val sum = MessageDigest.getInstance("SHA-256")
        ok.newCall(Request.Builder().url(a.url).build()).execute().use { r ->
            check(r.isSuccessful)
            r.body.byteStream().use { input ->
                part.outputStream().use { out ->
                    val buf = ByteArray(CHUNK)
                    var done = 0L
                    var told = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        sum.update(buf, 0, n)
                        done += n
                        if (done - told >= STEP) {
                            told = done
                            on(done)
                        }
                    }
                }
            }
        }
        val same = a.digest.equals("sha256:" + sum.digest().joinToString("") { "%02x".format(it) }, ignoreCase = true)
        if (!same) part.delete()
        check(same && part.renameTo(f))
    }

    private companion object {
        const val NOTED = "update.noted"
        const val RAN = "update.ran"
        const val EVERY = 4 * 60 * 60 * 1000L
        const val CHUNK = 64 * 1024
        const val STEP = 256 * 1024L
    }
}
