package gruvi.app

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.media3.common.util.UnstableApi
import gruvi.catalog.Photos
import gruvi.event.Session
import gruvi.event.Tracker
import gruvi.infra.Infra
import gruvi.infra.job.Jobs
import gruvi.infra.media.Deck
import gruvi.infra.media.Feed
import gruvi.infra.media.Parts
import gruvi.infra.media.Stash
import gruvi.infra.update.Apk
import gruvi.jvm.backup.Crate
import gruvi.jvm.disk.Usage
import gruvi.jvm.kv.Book
import gruvi.jvm.kv.Shows
import gruvi.jvm.media.Line
import gruvi.jvm.update.Updater
import gruvi.mix.Chef
import gruvi.moods.Moods
import gruvi.play.Health
import gruvi.share.Take
import gruvi.show.Reel
import gruvi.show.Scout
import gruvi.show.Show
import gruvi.show.Tunes
import gruvi.source.Resolve
import gruvi.taste.Faves
import gruvi.time.Clock
import gruvi.ui.widget.Wall
import gruvi.update.Channel
import gruvi.update.Version
import gruvi.util.soft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.system.exitProcess

@UnstableApi
class Graph(private val ctx: Context) {
    private val clock: Clock = Clock.Sys
    private val infra = Infra(ctx, clock, BuildConfig.LASTFM, BuildConfig.VERSION_NAME, Build.MODEL)
    val backup = infra.backup
    val ok = infra.ok
    val lib = infra.lib
    val catalog = infra.catalog
    val lyrics = infra.lyrics
    val settings = infra.settings
    val net = infra.net
    val resolve = Resolve(infra.pins, catalog)
    val line = Line(resolve, infra.streams, catalog, infra.kv) { save -> settings.tier.value.on(net.metered() && !save) }
    val health = Health(clock)
    val tracker = Tracker(infra.log, clock, Session(clock), net)
    val bg = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val parts =
        Parts(catalog, resolve, line, health, tracker, lib, net, settings, ok, clock, bg, infra.hold, infra.kv, {
            Feed.cache(ctx)
        }, { Feed.vault(ctx) })
    val saves = Stash(ctx, infra.hold, line, parts.pull, { settings.cell.value }) { parts.vault }
    val img = File(ctx.cacheDir, "img")
    val deck = Deck(ctx)
    val mixes = infra.mixes
    val photos = Photos(catalog, lib, mixes)
    val scout = Scout(catalog, Shows(infra.kv))
    private val tunes = Tunes(infra.history)
    val moods = Moods(tunes, infra.labels, clock)
    val faves = Faves(infra.history, clock)
    private val reel = Reel(infra.history, scout, catalog, clock)
    val kv = infra.kv
    val full = MutableStateFlow(false)
    val rev = MutableStateFlow(0)
    val wall = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val book = Book(kv)
    val take = Take(catalog, lib, book)
    val chef =
        Chef(tunes, infra.links, catalog, photos, mixes, lib, infra.drops, infra.labels, infra.tags, clock, reel, book) {
            settings.novelty.value
        }

    val updater =
        Updater(
            infra.releases,
            Channel.Phone,
            Version.of(BuildConfig.VERSION_NAME) ?: Version(0, 0, 0),
            "gruvi.apk",
            File(ctx.cacheDir, "update"),
            ok,
            kv,
            bg,
        )
    private val apk = Apk(ctx)

    fun waits() = net.metered() && !settings.cell.value

    fun install() {
        val s = updater.state.value as? Updater.State.Ready ?: return
        soft { apk.install(s.file) }
    }

    init {
        bg.launch { soft { infra.warm() } }
        updater.start()
        bg.launch { updater.state.collect { if (it is Updater.State.Ready) withContext(Dispatchers.Main) { install() } } }
        bg.launch {
            wall.conflate().collect {
                delay(150)
                rev.update { it + 1 }
                soft { Wall.paint(ctx) }
            }
        }
        bg.launch { lib.likes().drop(1).collect { wall.tryEmit(Unit) } }
        bg.launch { settings.cell.drop(1).collect { Jobs.fetch(ctx, it, fresh = true) } }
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
                .mapNotNull { it.track?.takeUnless(Show::of)?.artists?.firstOrNull { a -> a.id != null } }
                .distinctUntilChanged()
                .collect { soft { chef.touch(it) } }
        }
    }

    fun usage() = Usage(parts.cache.cacheSpace, Usage.size(img), parts.vault.cacheSpace, Feed.CACHE)

    fun restore(r: Crate.Read) {
        backup.keep()
        infra.restore(r)
        val home = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.component
        if (home != null) ctx.startActivity(Intent.makeRestartActivityTask(home))
        exitProcess(0)
    }
}
