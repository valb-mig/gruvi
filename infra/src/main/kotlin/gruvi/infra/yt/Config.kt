package gruvi.infra.yt

import com.metrolist.innertubex.cipher.PlayerConfigRepository
import gruvi.infra.kv.Kv

class Config(private val kv: Kv) : PlayerConfigRepository {
    override val enabled = true
    override val sourceUrl = URL
    override val defaultSourceUrl = URL

    override var cachedJson: String
        get() = kv.get("cfg.json").orEmpty()
        set(v) = kv.set("cfg.json", v)

    override var cachedAtMs: Long
        get() = kv.get("cfg.at")?.toLongOrNull() ?: 0L
        set(v) = kv.set("cfg.at", v.toString())

    override var cachedSourceUrl: String
        get() = kv.get("cfg.src").orEmpty()
        set(v) = kv.set("cfg.src", v)

    override var cachedEtag: String
        get() = kv.get("cfg.etag").orEmpty()
        set(v) = kv.set("cfg.etag", v)

    private companion object {
        const val URL = "https://raw.githubusercontent.com/MetrolistGroup/faraday/master/registry/player_configs.json"
    }
}
