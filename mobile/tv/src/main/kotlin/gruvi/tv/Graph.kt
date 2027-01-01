package gruvi.tv

import android.content.Context
import android.os.Build
import androidx.media3.common.util.UnstableApi
import gruvi.catalog.Photos
import gruvi.event.Session
import gruvi.event.Tracker
import gruvi.infra.Infra
import gruvi.infra.media.Deck
import gruvi.infra.media.Feed
import gruvi.infra.media.Parts
import gruvi.jvm.media.Line
import gruvi.lyric.Lyrics
import gruvi.lyric.Memo
import gruvi.mix.Chef
import gruvi.play.Health
import gruvi.source.Resolve
import gruvi.taste.Profile
import gruvi.time.Clock
import gruvi.track.Track
import gruvi.util.soft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

@UnstableApi
class Graph(ctx: Context) {
    private val clock: Clock = Clock.Sys
    private val infra = Infra(ctx, clock, BuildConfig.LASTFM, BuildConfig.VERSION_NAME, Build.MODEL)
    val ok = infra.ok
    val lib = infra.lib
    val catalog = infra.catalog
    val mixes = infra.mixes
    val backup = infra.backup
    val history = infra.history
    val lyrics: Lyrics = Memo(infra.lyrics)
    private val settings = infra.settings
    private val net = infra.net
    private val resolve = Resolve(infra.pins, catalog)
    val line = Line(resolve, infra.streams, catalog, infra.kv) { settings.tier.value.on(net.metered()) }
    val health = Health(clock)
    val tracker = Tracker(infra.log, clock, Session(clock), net)
    val bg = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val parts =
        Parts(catalog, resolve, line, health, tracker, lib, net, settings, ok, clock, bg, infra.hold, infra.kv, {
            Feed.cache(ctx, AUDIO)
        }, { Feed.vault(ctx) })
    val img = File(ctx.cacheDir, "img")
    val deck = Deck(ctx)
    val chef =
        Chef(
            infra.history,
            infra.links,
            catalog,
            Photos(catalog, lib, mixes),
            mixes,
            lib,
            infra.drops,
            infra.labels,
            infra.tags,
            clock,
            null,
            null,
        ) { settings.novelty.value }

    init {
        bg.launch { soft { infra.warm() } }
        bg.launch {
            delay(COOK)
            while (isActive) {
                soft {
                    val made = mixes.made()
                    if (made == null || clock.now() - made > Profile.DAY) {
                        chef.cook()
                    } else if (chef.late()) {
                        chef.now()
                    }
                }
                delay(AGAIN)
            }
        }
        bg.launch {
            deck.now
                .mapNotNull { it.track?.artists?.firstOrNull { a -> a.id != null } }
                .distinctUntilChanged()
                .collect { soft { chef.touch(it) } }
        }
    }

    fun love(t: Track, on: Boolean) =
        bg.launch {
            lib.like(t, on)
            tracker.like(t, on)
        }

    private companion object {
        const val AUDIO = 128L * 1024 * 1024
        const val COOK = 15_000L
        const val AGAIN = 30 * 60_000L
    }
}
