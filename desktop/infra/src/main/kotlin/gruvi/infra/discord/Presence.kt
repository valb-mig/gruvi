package gruvi.infra.discord

import gruvi.infra.media.Deck
import gruvi.jvm.kv.Kv
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible

class Presence(
    private val deck: Deck,
    private val kv: Kv,
    private val id: String,
    private val label: suspend () -> String,
    private val scope: CoroutineScope,
) : Deck.Ear {
    private val o = MutableStateFlow(kv.get(KEY) == ON)
    private val seeks = MutableStateFlow(0)
    private val pid = ProcessHandle.current().pid()

    val on: StateFlow<Boolean> = o.asStateFlow()
    val ready: Boolean get() = id.isNotBlank()

    fun on(v: Boolean) {
        o.value = v
        kv.set(KEY, if (v) ON else null)
    }

    override fun seeked() = seeks.update { it + 1 }

    fun start() {
        if (!ready) return
        deck.listen(this)
        scope.launch {
            o.collectLatest { on ->
                if (!on) return@collectLatest
                while (true) {
                    runInterruptible(Dispatchers.IO) { Ipc.open(id) }?.use { show(it) }
                    delay(RETRY)
                }
            }
        }
    }

    private suspend fun show(ipc: Ipc) =
        coroutineScope {
            val push =
                launch {
                    now().collect { a ->
                        val json = a?.json(label(), pid) ?: Activity.clear(pid)
                        runInterruptible(Dispatchers.IO) { runCatching { ipc.send(json) }.onFailure { ipc.close() } }
                    }
                }
            runInterruptible(Dispatchers.IO) { ipc.listen() }
            push.cancel()
        }

    @OptIn(FlowPreview::class)
    private fun now(): Flow<Activity?> =
        combine(deck.now, seeks) { n, _ -> n }
            .debounce(GAP)
            .map { n -> n.track?.takeIf { n.playing || n.loading }?.let { Activity(it, System.currentTimeMillis() - deck.pos(), n.len) } }
            .distinctUntilChanged { a, b -> if (a == null || b == null) a == b else a.near(b) }

    private companion object {
        const val KEY = "discord"
        const val ON = "on"
        const val RETRY = 30_000L
        const val GAP = 1_000L
    }
}
