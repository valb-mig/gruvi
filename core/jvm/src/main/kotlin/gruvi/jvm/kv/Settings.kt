package gruvi.jvm.kv

import gruvi.eq.Curve
import gruvi.eq.Outs
import gruvi.event.Ctx.Out
import gruvi.play.Fade
import gruvi.source.Tier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

class Settings(private val kv: Kv) {
    private val t = MutableStateFlow(kv.get("tier")?.let { runCatching { Tier.valueOf(it) }.getOrNull() } ?: Tier.Auto)

    val tier: StateFlow<Tier> = t.asStateFlow()

    private val n = MutableStateFlow(kv.get("novelty")?.toDoubleOrNull() ?: 0.4)

    val novelty: StateFlow<Double> = n.asStateFlow()

    private val l = MutableStateFlow(kv.get("level") != "off")

    val level: StateFlow<Boolean> = l.asStateFlow()

    private val c = MutableStateFlow(kv.get("cell") == "on")

    val cell: StateFlow<Boolean> = c.asStateFlow()

    private val f = MutableStateFlow(kv.get("fade")?.toIntOrNull()?.takeIf { it in Fade.steps } ?: 0)

    val fade: StateFlow<Int> = f.asStateFlow()

    private val e = MutableStateFlow(Outs.slots.fold(Outs()) { o, s -> o.put(s, Curve.parse(kv.get(key(s)))) })

    val eq: StateFlow<Outs> = e.asStateFlow()

    fun eq(
        out: Out,
        c: Curve,
    ) {
        e.value = e.value.put(out, c)
        kv.set(key(Outs.slot(out)), c.text())
    }

    fun curve(outs: Flow<Out>): Flow<Curve> = combine(eq, outs) { e, o -> e.of(o) }.distinctUntilChanged()

    private fun key(o: Out) = "eq." + o.name.lowercase()

    fun tier(v: Tier) {
        t.value = v
        kv.set("tier", v.name)
    }

    fun fade(secs: Int) {
        f.value = secs.takeIf { it in Fade.steps } ?: 0
        kv.set("fade", f.value.takeIf { it > 0 }?.toString())
    }

    fun level(on: Boolean) {
        l.value = on
        kv.set("level", if (on) null else "off")
    }

    fun cell(on: Boolean) {
        c.value = on
        kv.set("cell", if (on) "on" else null)
    }

    fun novelty(v: Double) {
        n.value = v.coerceIn(0.0, 1.0)
        kv.set("novelty", n.value.toString())
    }
}
