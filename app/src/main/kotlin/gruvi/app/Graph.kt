package gruvi.app

import android.content.Context
import androidx.media3.common.util.UnstableApi
import gruvi.event.Session
import gruvi.event.Tracker
import gruvi.infra.Infra
import gruvi.infra.media.Feed
import gruvi.infra.media.Line
import gruvi.infra.media.Parts
import gruvi.play.Health
import gruvi.source.Resolve
import gruvi.time.Clock
import gruvi.util.soft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@UnstableApi
class Graph(ctx: Context) {
    private val clock: Clock = Clock.Sys
    private val infra = Infra(ctx, clock)
    val ok = infra.ok
    val lib = infra.lib
    val catalog = infra.catalog
    val lyrics = infra.lyrics
    val settings = infra.settings
    val net = infra.net
    val resolve = Resolve(infra.pins, catalog)
    val line = Line(resolve, infra.streams, catalog, infra.kv) { settings.tier.value.on(net.metered()) }
    val health = Health(clock)
    val tracker = Tracker(infra.log, clock, Session(clock), net)
    val bg = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val parts = Parts(catalog, resolve, line, health, tracker, lib, net, settings, ok, clock, bg) { Feed.cache(ctx) }
    val deck = Deck(ctx)

    init {
        bg.launch { soft { infra.warm() } }
    }
}
