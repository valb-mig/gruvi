package gruvi.infra.yt

import com.metrolist.innertubex.InnerTube
import com.metrolist.innertubex.cipher.RemotePlayerConfigStore
import com.metrolist.innertubex.cipher.YouTubeCipherService
import com.metrolist.innertubex.extraction.InnerTubeExtractor
import com.metrolist.innertubex.extraction.TokenProvider
import com.metrolist.innertubex.extraction.YtConfigParserImpl
import com.metrolist.innertubex.models.YouTubeLocale
import gruvi.infra.kv.Kv
import io.ktor.client.HttpClient

class Tube(
    http: HttpClient,
    private val kv: Kv,
    token: TokenProvider? = null,
) {
    val inner = InnerTube(http).apply { locale = YouTubeLocale(gl = "BR", hl = "en") }
    private val store = RemotePlayerConfigStore(http, Config(kv))
    val cipher = YouTubeCipherService(http, store)
    private val parser = YtConfigParserImpl(http, inner, store, cipherService = cipher)
    val extractor = InnerTubeExtractor(configParser = parser, cipherService = cipher, innerTube = inner)
    private val strong = token?.let {
        InnerTubeExtractor(configParser = parser, cipherService = cipher, innerTube = inner, tokenProvider = it)
    }
    val music = Music(inner)
    val audio = Audio(extractor, strong)

    suspend fun warm() {
        val v = kv.get(VISITOR) ?: inner.fetchFreshVisitorData()?.also { kv.set(VISITOR, it) }
        if (v != null && inner.visitorData != v) inner.visitorData = v
        extractor.prewarm()
    }

    private companion object {
        const val VISITOR = "yt.visitor"
    }
}
