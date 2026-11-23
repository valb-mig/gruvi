package gruvi.app

import android.content.Context
import androidx.media3.common.util.UnstableApi
import gruvi.event.Session
import gruvi.event.Tracker
import gruvi.infra.Infra
import gruvi.infra.job.Jobs
import gruvi.infra.media.Feed
import gruvi.infra.media.Line
import gruvi.infra.media.Parts
import gruvi.infra.media.Stash
import gruvi.mix.Chef
import gruvi.moods.Moods
import gruvi.play.Health
import gruvi.source.Resolve
import gruvi.time.Clock
import gruvi.util.soft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch

@UnstableApi
class Graph(ctx: Context) {
    private val clock: Clock = Clock.Sys
    private val infra = Infra(ctx, clock, BuildConfig.LASTFM)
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
    val parts =
        Parts(catalog, resolve, line, health, tracker, lib, net, settings, ok, clock, bg, infra.hold, {
            Feed.cache(ctx)
        }, { Feed.vault(ctx) })
    val saves = Stash(ctx, infra.hold, line) { parts.vault }
    val deck = Deck(ctx)
    val mixes = infra.mixes
    val moods = Moods(infra.history, infra.labels, clock)
    val chef =
        Chef(infra.history, infra.links, catalog, mixes, lib, infra.drops, infra.labels, infra.tags, clock) { settings.novelty.value }

    init {
        bg.launch { soft { infra.warm() } }
        Jobs.plan(ctx)
        bg.launch {
            if (chef.stale()) {
                Jobs.soon(ctx)
            } else if (chef.late()) {
                Jobs.tick(ctx)
            }
        }
        bg.launch {
            deck.now
                .mapNotNull { it.track?.artists?.firstOrNull { a -> a.id != null } }
                .distinctUntilChanged()
                .collect { soft { chef.touch(it) } }
        }
    }
}
