package gruvi.infra.kv

import gruvi.source.Tier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class Settings(private val kv: Kv) {
    private val t = MutableStateFlow(kv.get("tier")?.let { runCatching { Tier.valueOf(it) }.getOrNull() } ?: Tier.Auto)

    val tier: StateFlow<Tier> = t.asStateFlow()

    fun tier(v: Tier) {
        t.value = v
        kv.set("tier", v.name)
    }
}
