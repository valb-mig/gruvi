package gruvi.jvm.media

import gruvi.catalog.Catalog
import gruvi.jvm.kv.Kv
import gruvi.source.Broke
import gruvi.source.Fault
import gruvi.source.Resolve
import gruvi.source.Stream
import gruvi.source.Streams
import gruvi.source.Tier
import gruvi.track.Track
import gruvi.util.soft
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

class Line(
    private val resolve: Resolve,
    private val streams: Streams,
    private val catalog: Catalog,
    private val kv: Kv,
    private val tier: (Boolean) -> Tier,
) {
    data class Live(val track: Track, val src: Track, val stream: Stream, val tier: Tier) {
        val key get() = "${src.id.v}/${stream.fmt.itag}"
    }

    private val tracks = ConcurrentHashMap<String, Track>()
    private val live = ConcurrentHashMap<String, Live>()
    private val avoid = ConcurrentHashMap<String, MutableSet<String>>()
    private val tried = ConcurrentHashMap<String, MutableSet<String>>()
    private val hard = ConcurrentHashMap.newKeySet<String>()
    private val cur = MutableStateFlow<String?>(null)
    private val now = MutableStateFlow<Live?>(null)
    private val level = MutableStateFlow<Double?>(null)

    val playing: StateFlow<Live?> = now.asStateFlow()
    val loud: StateFlow<Double?> = level.asStateFlow()

    fun know(t: Track) {
        tracks[t.id.v] = t
    }

    fun focus(id: String?) {
        cur.value = id
        now.value = id?.let(live::get)
        level.value = id?.let(::stored)
    }

    suspend fun track(id: String): Track =
        tracks[id] ?: soft { catalog.track(Track.Id(id)) }?.also(::know) ?: throw Broke(Fault(Fault.Kind.Unplayable))

    suspend fun open(id: String, save: Boolean = false): Live {
        val want = tier(save)
        val old = live[id]?.takeIf { it.tier == want }
        if (old != null && fresh(old)) return old
        val t = track(id)
        val src = resolve.of(t)
        tried.getOrPut(id) { ConcurrentHashMap.newKeySet() }.add(src.id.v)
        val s = real(streams.open(src.id, want, avoid[id].orEmpty(), id in hard), src.ms ?: t.ms)
        val l = Live(t, src, s, want)
        live[id] = l
        kv.set("key.$id", l.key)
        kv.set("loud.$id", s.loud?.toString())
        if (cur.value == id) {
            now.value = l
            level.value = s.loud
        }
        if (old != null && old.key != l.key) throw Broke(Fault(Fault.Kind.Expired))
        return l
    }

    fun known(id: String): String? = live[id]?.key

    fun last(id: String): String = kv.get("key.$id") ?: id

    private fun stored(id: String): Double? = live[id]?.stream?.loud ?: kv.get("loud.$id")?.toDoubleOrNull()

    fun drop(id: String) {
        live.remove(id)
    }

    fun avoid(id: String, client: String) {
        avoid.getOrPut(id) { ConcurrentHashMap.newKeySet() }.add(client)
    }

    suspend fun alt(id: String): Boolean {
        val t = track(id)
        val done = tried[id].orEmpty()
        val next = resolve.options(t).firstOrNull { it.id.v !in done } ?: return false
        resolve.swap(t, next)
        drop(id)
        return true
    }

    fun mint(id: String) {
        hard += id
    }

    fun reset(id: String) {
        drop(id)
        avoid.remove(id)
        tried.remove(id)
        hard.remove(id)
    }

    private fun real(s: Stream, ms: Long?): Stream {
        val len = s.len ?: return s
        val span = ms?.takeIf { it > 0 } ?: return s
        return s.copy(fmt = s.fmt.copy(kbps = (len * 8 / span).toInt()))
    }

    private fun fresh(l: Live): Boolean = l.stream.until?.let { it - System.currentTimeMillis() > 60_000 } ?: true
}
