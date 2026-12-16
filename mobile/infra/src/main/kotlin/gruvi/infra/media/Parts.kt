package gruvi.infra.media

import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.SimpleCache
import gruvi.catalog.Catalog
import gruvi.db.Hold
import gruvi.eq.Curve
import gruvi.event.Ctx
import gruvi.event.Tracker
import gruvi.jvm.kv.Kv
import gruvi.jvm.kv.Settings
import gruvi.jvm.media.Line
import gruvi.lib.Lib
import gruvi.lib.Pull
import gruvi.play.Health
import gruvi.source.Resolve
import gruvi.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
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
    val kv: Kv,
    cache: () -> SimpleCache,
    vault: () -> SimpleCache,
) {
    val cache by lazy(cache)
    val vault by lazy(vault)
    val pull = Pull()
    val out: StateFlow<Ctx.Out> = net.outs().stateIn(bg, SharingStarted.Eagerly, net.out())
    val curve: StateFlow<Curve> = settings.curve(out).stateIn(bg, SharingStarted.Eagerly, settings.eq.value.of(out.value))
}
