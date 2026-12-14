package gruvi.jvm.kv

import gruvi.play.Fade
import gruvi.source.Tier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class Settings(private val kv: Kv) {
    private val t = MutableStateFlow(kv.get("tier")?.let { runCatching { Tier.valueOf(it) }.getOrNull() } ?: Tier.Auto)

    val tier: StateFlow<Tier> = t.asStateFlow()

    private val n = MutableStateFlow(kv.get("novelty")?.toDoubleOrNull() ?: 0.4)

    val novelty: StateFlow<Double> = n.asStateFlow()

    private val l = MutableStateFlow(kv.get("level") != "off")

    val level: StateFlow<Boolean> = l.asStateFlow()

    private val f = MutableStateFlow(kv.get("fade")?.toIntOrNull()?.takeIf { it in Fade.steps } ?: 0)

    val fade: StateFlow<Int> = f.asStateFlow()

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

    fun novelty(v: Double) {
        n.value = v.coerceIn(0.0, 1.0)
        kv.set("novelty", n.value.toString())
    }
}
