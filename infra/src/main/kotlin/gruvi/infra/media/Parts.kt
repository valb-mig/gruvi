package gruvi.infra.media

import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.SimpleCache
import gruvi.catalog.Catalog
import gruvi.event.Tracker
import gruvi.infra.kv.Settings
import gruvi.lib.Lib
import gruvi.play.Health
import gruvi.source.Resolve
import gruvi.time.Clock
import kotlinx.coroutines.CoroutineScope
import okhttp3.OkHttpClient

@UnstableApi
class Parts(
    val catalog: Catalog,
    val resolve: Resolve,
    val line: Line,
    val health: Health,
    val tracker: Tracker,
    val lib: Lib,
    val net: Net,
    val settings: Settings,
    val ok: OkHttpClient,
    val clock: Clock,
    val bg: CoroutineScope,
    cache: () -> SimpleCache,
) {
    val cache by lazy(cache)
}

@UnstableApi
interface Host {
    val parts: Parts
}
