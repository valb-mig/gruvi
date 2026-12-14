package gruvi.infra.media

import gruvi.eq.Curve
import gruvi.event.Ctx.From
import gruvi.infra.mpv.Mpv
import gruvi.play.Fade
import gruvi.track.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.log10
import kotlin.math.roundToLong

class Deck(
    first: Mpv,
    second: Mpv,
    private val proxy: Proxy,
    private val secs: () -> Int,
) {
    data class Cue(
        val track: Track,
        val from: From,
        val ref: String? = null,
    )

    data class Now(
        val track: Track? = null,
        val from: From = From.Other,
        val ref: String? = null,
        val playing: Boolean = false,
        val len: Long = 0,
        val shuffle: Boolean = false,
        val repeat: Int = OFF,
        val at: Int = -1,
        val loading: Boolean = false,
        val volume: Int = 100,
    )

    enum class Why { Auto, Repeat, Seek, Pick }

    enum class Phase { Idle, Buffering, Ready, Ended }

    interface Ear {
        fun moved(
            c: Cue?,
            why: Why,
        ) {}

        fun playing(on: Boolean) {}

        fun phase(p: Phase) {}

        fun failed(
            id: String,
            error: String?,
        ) {}

        fun changed() {}

        fun near(next: Cue) {}
    }

    private class Voice(
        val mpv: Mpv,
    ) {
        var id: String? = null
        var ready = false
        var norm = 0.0
        var dip = 0.0
        var pre = 0.0

        fun apply() {
            mpv.set("volume-gain", "%.2f".format(Locale.ROOT, norm + dip + pre))
        }

        fun clear() {
            id = null
            ready = false
            dip = 0.0
            apply()
        }
    }

    private val one = Executors.newSingleThreadExecutor { r -> Thread(r, "deck").apply { isDaemon = true } }.asCoroutineDispatcher()
    val scope = CoroutineScope(SupervisorJob() + one)
    private val ears = mutableListOf<Ear>()
    private val items = mutableListOf<Cue>()
    private var order = listOf<Int>()
    private var at = -1
    private var phase = Phase.Idle
    private var paused = true
    private var cache = false
    private var shuffle = false
    private var repeat = OFF
    private var volume = 100
    private var len = 0L
    private var warned = -1
    private var rev = 0
    private val ms = AtomicLong(0)
    private val voices = listOf(Voice(first), Voice(second))
    private var lead = 0
    private var tail: Voice? = null
    private var span = 0L
    private var curve = Curve.Flat
    private val mpv get() = voices[lead].mpv
    private val spare get() = voices[1 - lead]
    private val s = MutableStateFlow(Now())
    private val q = MutableStateFlow<List<Track>>(emptyList())

    val now: StateFlow<Now> = s.asStateFlow()
    val queue: StateFlow<List<Track>> = q.asStateFlow()

    init {
        voices.forEach { v ->
            v.mpv.set("af", chain(curve))
            v.mpv.observe(listOf("pause", "paused-for-cache"), listOf("time-pos", "duration"))
            v.mpv.start { e -> scope.launch { on(v, e) } }
        }
    }

    fun listen(e: Ear) {
        scope.launch { ears += e }
    }

    fun cues(): List<Cue> = items.toList()

    fun cur(): Cue? = items.getOrNull(at)

    fun pos(): Long = ms.get()

    fun index(): Int = at

    fun live(): Boolean = playing()

    fun loading(): Boolean = phase == Phase.Buffering

    fun rms(): Double? = level("RMS_level")

    fun peak(): Double? = level("Peak_level")

    private fun level(k: String): Double? = mpv.text("af-metadata/lvl/by-key/lavfi.astats.Overall.$k")?.toDoubleOrNull()?.takeIf {
        it.isFinite()
    }

    private fun on(
        v: Voice,
        e: Mpv.Event,
    ) {
        if (v !== voices[lead]) return aside(v, e)
        when (e) {
            is Mpv.Event.Flag ->
                when (e.name) {
                    "pause" -> {
                        paused = e.on
                        ears.forEach { it.playing(playing()) }
                    }
                    "paused-for-cache" -> {
                        cache = e.on
                        if (!stopped()) set(if (e.on) Phase.Buffering else Phase.Ready)
                    }
                }
            is Mpv.Event.Num ->
                when (e.name) {
                    "time-pos" -> {
                        ms.set(((e.v ?: 0.0) * 1000).roundToLong())
                        near()
                        blend()
                        edge()
                    }
                    "duration" -> e.v?.let { len = (it * 1000).roundToLong() }
                }
            Mpv.Event.Restart -> set(if (cache) Phase.Buffering else Phase.Ready)
            is Mpv.Event.Ended ->
                when (e.reason) {
                    Mpv.Reason.Eof -> done()
                    Mpv.Reason.Error -> {
                        set(Phase.Idle)
                        cur()?.let { c -> ears.forEach { it.failed(c.track.id.v, e.error) } }
                    }
                    else -> {}
                }
            else -> {}
        }
        sync()
    }

    private fun aside(
        v: Voice,
        e: Mpv.Event,
    ) {
        when {
            v === tail && e is Mpv.Event.Ended -> {
                tail = null
                v.clear()
            }
            v === tail -> {}
            e === Mpv.Event.Restart -> v.ready = v.id != null
            e is Mpv.Event.Ended && e.reason == Mpv.Reason.Error -> v.clear()
        }
    }

    private fun edge() {
        if (span > 0 || len <= 0 || repeat == ONE) return
        val s = secs()
        if (s <= 0) return
        val n = next(true) ?: return
        val c = items.getOrNull(n) ?: return
        val left = len - ms.get()
        if (left <= Fade.LEAD && spare.id != c.track.id.v) prime(c)
        val from = cur() ?: return
        val d = Fade.span(s, len, from.from, shuffle, spare.id == c.track.id.v && spare.ready) ?: return
        if (left <= d) cross(n, d)
    }

    private fun prime(c: Cue) {
        val v = spare
        v.id = c.track.id.v
        v.ready = false
        v.norm = 0.0
        v.dip = SILENT
        v.apply()
        v.mpv.set("pause", "yes")
        v.mpv.async("loadfile", proxy.url(c.track.id.v, rev), "replace")
    }

    private fun cross(
        n: Int,
        d: Long,
    ) {
        val c = items[n]
        tail = voices[lead]
        span = d
        lead = 1 - lead
        at = n
        len = mpv.num("duration")?.let { (it * 1000).roundToLong() } ?: c.track.ms ?: 0
        ms.set(0)
        cache = false
        ears.forEach { it.moved(c, Why.Auto) }
        mpv.set("pause", "no")
        blend()
    }

    private fun blend() {
        if (span <= 0) return
        val k = ms.get().toDouble() / span
        val v = voices[lead]
        v.dip = db(Fade.rise(k))
        v.apply()
        tail?.let {
            it.dip = db(Fade.fall(k))
            it.apply()
        }
        if (k >= 1.0) settle()
    }

    private fun settle() {
        span = 0
        tail?.let {
            it.mpv.async("stop")
            it.clear()
        }
        tail = null
        voices[lead].dip = 0.0
        voices[lead].apply()
    }

    private fun db(x: Double): Double = if (x <= 0.001) SILENT else 20 * log10(x)

    private fun playing() = !paused && phase == Phase.Ready

    private fun stopped() = phase == Phase.Idle || phase == Phase.Ended

    private fun set(p: Phase) {
        if (phase == p) return
        val was = playing()
        phase = p
        ears.forEach { it.phase(p) }
        if (was != playing()) ears.forEach { it.playing(playing()) }
    }

    private fun near() {
        if (len <= 0 || len - ms.get() > 30_000 || warned == at) return
        warned = at
        next(false)?.let { i -> items.getOrNull(i)?.let { c -> ears.forEach { it.near(c) } } }
    }

    private fun done() {
        if (repeat == ONE) return load(at, Why.Repeat)
        val n = next(true)
        if (n == null) {
            set(Phase.Ended)
            ears.forEach { it.moved(null, Why.Auto) }
            return
        }
        load(n, Why.Auto)
    }

    private fun next(wrap: Boolean): Int? {
        if (items.isEmpty()) return null
        val i = order.indexOf(at)
        val n = i + 1
        return when {
            n < order.size -> order[n]
            wrap && repeat == ALL -> order.firstOrNull()
            !wrap && repeat == ALL -> order.firstOrNull()
            else -> null
        }
    }

    private fun prior(): Int? {
        val i = order.indexOf(at)
        return if (i > 0) order[i - 1] else null
    }

    private fun load(
        i: Int,
        why: Why,
        start: Long = 0,
    ) {
        val c = items.getOrNull(i) ?: return
        settle()
        at = i
        len = c.track.ms ?: 0
        ms.set(start)
        set(Phase.Buffering)
        ears.forEach { it.moved(c, why) }
        val url = proxy.url(c.track.id.v, rev)
        if (start > 0) mpv.async("loadfile", url, "replace", "0", "start=${start / 1000.0}") else mpv.async("loadfile", url, "replace")
        if (paused) mpv.set("pause", "no")
        sync()
    }

    private fun reorder(keep: Int) {
        order =
            if (shuffle) {
                listOf(keep).filter { it in items.indices } + items.indices.filter { it != keep }.shuffled()
            } else {
                items.indices.toList()
            }
    }

    private fun sync() {
        val c = cur()
        s.value =
            Now(
                track = c?.track,
                from = c?.from ?: From.Other,
                ref = c?.ref,
                playing = playing(),
                len = len.takeIf { it > 0 } ?: c?.track?.ms ?: 0,
                shuffle = shuffle,
                repeat = repeat,
                at = at,
                loading = phase == Phase.Buffering,
                volume = volume,
            )
    }

    private fun lists() {
        q.value = items.map { it.track }
        ears.forEach { it.changed() }
        sync()
    }

    private fun run(block: () -> Unit) {
        scope.launch { block() }
    }

    fun play(
        list: List<Track>,
        at: Int,
        from: From,
        shuffle: Boolean = false,
    ) {
        if (list.isEmpty()) return
        cue(list.map { Cue(it, from) }, if (shuffle) list.indices.random() else at, shuffle)
    }

    fun cue(
        list: List<Cue>,
        at: Int = 0,
        shuffle: Boolean = false,
    ) = run {
        if (list.isEmpty()) return@run
        items.clear()
        items += list
        this.shuffle = shuffle
        reorder(at)
        lists()
        load(at.coerceIn(list.indices), Why.Pick)
    }

    fun restore(
        list: List<Cue>,
        at: Int,
        ms: Long,
    ) = run {
        items.clear()
        items += list
        this.at = at
        this.ms.set(ms)
        reorder(at)
        phase = Phase.Idle
        lists()
    }

    fun toggle() =
        run {
            if (stopped()) {
                if (at in items.indices) load(at, Why.Pick, if (phase == Phase.Idle) ms.get() else 0)
                return@run
            }
            val v = if (paused) "no" else "yes"
            mpv.set("pause", v)
            tail?.mpv?.set("pause", v)
        }

    fun pause() =
        run {
            mpv.set("pause", "yes")
            tail?.mpv?.set("pause", "yes")
        }

    fun resume() =
        run {
            if (paused || stopped()) toggle()
        }

    fun next() = run { next(false)?.let { load(it, Why.Pick) } }

    fun prev() =
        run {
            if (ms.get() > 3_000) {
                mpv.async("seek", "0", "absolute")
            } else {
                prior()?.let { load(it, Why.Pick) } ?: mpv.async("seek", "0", "absolute")
            }
        }

    fun seek(ms: Long) =
        run {
            settle()
            this.ms.set(ms)
            if (phase == Phase.Idle && at in items.indices) {
                load(at, Why.Seek, ms)
            } else {
                mpv.async("seek", (ms / 1000.0).toString(), "absolute")
            }
            sync()
        }

    fun jump(i: Int) = run { if (i in items.indices) load(i, Why.Pick) }

    fun shuffle() =
        run {
            shuffle = !shuffle
            reorder(at)
            sync()
        }

    fun repeat() =
        run {
            repeat = (repeat + 1) % 3
            sync()
        }

    fun volume(v: Int) =
        run {
            volume = v.coerceIn(0, 100)
            voices.forEach { it.mpv.set("volume", volume.toString()) }
            sync()
        }

    fun gain(db: Double) =
        run {
            voices[lead].norm = db
            voices[lead].apply()
        }

    fun eq(c: Curve) =
        run {
            val was = curve
            curve = c
            voices.forEach { v ->
                if (c.flat != was.flat) {
                    v.mpv.set("af", chain(c))
                } else if (!c.flat) {
                    c.gains.forEachIndexed { i, g -> if (g != was.gains[i]) v.mpv.cmd("af-command", "eq", "g", "$g", "equalizer@b$i") }
                }
                v.pre = c.pre.toDouble()
                v.apply()
            }
        }

    private fun chain(c: Curve): String {
        val bands = c.gains.mapIndexed { i, g -> "equalizer@b$i=f=${Curve.hz[i]}:t=o:w=2:g=$g" }
        val eq = if (c.flat) null else "@eq:lavfi=[${bands.joinToString(",")}]"
        return listOfNotNull(eq, "@lvl:lavfi=[astats=metadata=1:reset=1]").joinToString(",")
    }

    fun after(
        t: Track,
        from: From,
    ) = run {
        if (items.isEmpty()) return@run play(listOf(t), 0, from)
        val i = at + 1
        items.add(i, Cue(t, from))
        if (at >= i) at++
        val pos = order.indexOf(at)
        order = order.map { if (it >= i) it + 1 else it }.toMutableList().apply { add(pos + 1, i) }
        lists()
    }

    fun last(
        t: Track,
        from: From,
    ) = add(listOf(Cue(t, from)))

    fun add(more: List<Cue>) =
        run {
            if (more.isEmpty()) return@run
            if (items.isEmpty()) return@run cue(more)
            val base = items.size
            items += more
            order = order + more.indices.map { base + it }.let { if (shuffle) it.shuffled() else it }
            lists()
        }

    fun drop(i: Int) =
        run {
            if (i !in items.indices) return@run
            val cur = i == at
            items.removeAt(i)
            order = order.filter { it != i }.map { if (it > i) it - 1 else it }
            if (at > i) at--
            if (cur) {
                if (items.isEmpty()) {
                    at = -1
                    mpv.async("stop")
                    set(Phase.Idle)
                    ears.forEach { it.moved(null, Why.Pick) }
                } else {
                    load(at.coerceAtMost(items.lastIndex), Why.Pick)
                }
            }
            lists()
        }

    fun move(
        from: Int,
        to: Int,
    ) = run {
        if (from !in items.indices || to !in items.indices || from == to) return@run
        items.add(to, items.removeAt(from))

        fun shift(j: Int) =
            when {
                j == from -> to
                from < to && j in (from + 1)..to -> j - 1
                from > to && j in to until from -> j + 1
                else -> j
            }
        order = order.map(::shift)
        at = shift(at)
        lists()
    }

    fun retry() = run { if (at in items.indices) load(at, Why.Seek, ms.get()) }

    fun reload() =
        run {
            rev++
            retry()
        }

    fun skip() = run { next(false)?.let { load(it, Why.Pick) } }

    fun close() {
        voices.forEach { it.mpv.close() }
    }

    companion object {
        const val OFF = 0
        const val ONE = 1
        const val ALL = 2
        private const val SILENT = -60.0
    }
}
