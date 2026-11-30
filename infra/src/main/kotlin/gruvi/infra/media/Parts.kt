package gruvi.infra.media

import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.SimpleCache
import gruvi.catalog.Catalog
import gruvi.event.Tracker
import gruvi.infra.db.Hold
import gruvi.jvm.kv.Settings
import gruvi.jvm.media.Line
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
    val hold: Hold,
    cache: () -> SimpleCache,
    vault: () -> SimpleCache,
) {
    val cache by lazy(cache)
    val vault by lazy(vault)
}
