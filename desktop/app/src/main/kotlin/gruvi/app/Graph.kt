package gruvi.app

import gruvi.catalog.Photos
import gruvi.event.Ctx
import gruvi.event.Session
import gruvi.event.Tracker
import gruvi.infra.Infra
import gruvi.infra.dbus.Bus
import gruvi.infra.discord.Presence
import gruvi.infra.job.Jobs
import gruvi.infra.media.Deck
import gruvi.infra.media.Diary
import gruvi.infra.media.Endless
import gruvi.infra.media.Feed
import gruvi.infra.media.Proxy
import gruvi.infra.media.Saver
import gruvi.infra.media.Watch
import gruvi.infra.os.Dirs
import gruvi.infra.os.Install
import gruvi.jvm.backup.Crate
import gruvi.jvm.codec.pack
import gruvi.jvm.kv.Book
import gruvi.jvm.kv.Shows
import gruvi.jvm.media.Line
import gruvi.jvm.update.Updater
import gruvi.mix.Chef
import gruvi.moods.Moods
import gruvi.play.Health
import gruvi.share.Pack
import gruvi.share.Take
import gruvi.show.Reel
import gruvi.show.Scout
import gruvi.show.Show
import gruvi.show.Tunes
import gruvi.source.Level
import gruvi.source.Resolve
import gruvi.taste.Faves
import gruvi.time.Clock
import gruvi.track.Track
import gruvi.ui.res.R
import gruvi.ui.res.listen_yt
import gruvi.update.Channel
import gruvi.update.Version
import gruvi.util.soft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import kotlin.system.exitProcess

class Graph {
    private val clock: Clock = Clock.Sys
    private val infra = Infra(clock, Build.LASTFM, Build.VERSION)
    val kv = infra.kv
    val ok = infra.ok
    val lib = infra.lib
    val catalog = infra.catalog
    val lyrics = infra.lyrics
    val settings = infra.settings
    val net = infra.net
    val art = infra.art

    fun usage() = infra.usage()
    val resolve = Resolve(infra.pins, catalog)
    val line = Line(resolve, infra.streams, catalog, infra.kv) { save -> settings.tier.value.on(net.metered() && !save) }
    val health = Health(clock)
    val tracker = Tracker(infra.log, clock, Session(clock), net)
    val bg = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val out: StateFlow<Ctx.Out?> = net.outs().stateIn(bg, SharingStarted.Eagerly, null)
    val feed = Feed(ok, line, infra.cache, infra.vault)
    private val proxy = Proxy(feed)
    private val vol = kv.get("volume")?.toIntOrNull() ?: 80
    val deck = Deck(infra.mpv(vol), infra.mpv(vol), proxy) { settings.fade.value }
    val saves = Saver(infra.hold, feed, bg)
    val mixes = infra.mixes
    val photos = Photos(catalog, lib, mixes)
    val scout = Scout(catalog, Shows(infra.kv))
    private val tunes = Tunes(infra.history)
    val moods = Moods(tunes, infra.labels, clock)
    val faves = Faves(infra.history, clock)
    private val reel = Reel(infra.history, scout, catalog, clock)
    val book = Book(kv)
    private val take = Take(catalog, lib, book)
    val chef =
        Chef(tunes, infra.links, catalog, photos, mixes, lib, infra.drops, infra.labels, infra.tags, clock, reel, book) {
            settings.novelty.value
        }
    val backup = infra.backup
    val jobs = Jobs(chef, mixes, feed, kv, backup, bg)
    private val diary = Diary(tracker, bg) { deck.now.value.len }
    private val keep = Keep(deck, kv, bg)
    val presence = Presence(deck, kv, Build.DISCORD, { getString(R.string.listen_yt) }, bg)
    val updater =
        Updater(
            infra.releases,
            Channel.Pc,
            Version.of(Build.VERSION) ?: Version(0, 0, 0),
            Install.asset(),
            Dirs.sub(Dirs.cache, "update"),
            ok,
            kv,
            bg,
        )

    init {
        deck.listen(Watch(deck, feed, health, net, clock, bg))
        deck.listen(diary)
        deck.listen(Endless(deck, catalog, line, bg))
        deck.volume(vol)
        keep.load()
        bg.launch { soft { infra.warm() } }
        jobs.start()
        presence.start()
        updater.start()
        bg.launch {
            updater.state.collect { s -> if (s is Updater.State.Ready && Install.run(s.file)) again() }
        }
        saves.pump()
        bg.launch {
            deck.now
                .mapNotNull { it.track?.takeUnless(Show::of)?.artists?.firstOrNull { a -> a.id != null } }
                .distinctUntilChanged()
                .collect { soft { chef.touch(it) } }
        }
        bg.launch {
            combine(line.loud, settings.level) { loud, on -> if (on) Level.gain(loud) else 0.0 }
                .collect(deck::gain)
        }
        bg.launch { settings.curve(out.filterNotNull()).collect(deck::eq) }
        bg.launch {
            deck.now
                .map { it.volume }
                .distinctUntilChanged()
                .collect { kv.set("volume", it.toString()) }
        }
    }

    fun like() {
        val t = deck.now.value.track ?: return
        bg.launch {
            val on = !lib.liked(t.id).first()
            lib.like(t, on)
            tracker.like(t, on)
        }
    }

    var me: String
        get() = kv.get("share.name").orEmpty()
        set(v) = kv.set("share.name", v.trim().ifEmpty { null })

    suspend fun open(text: String): Pack? =
        pack(text)?.also {
            take.keep(it)
            if (it is Pack.Taste) jobs.soon()
        }

    suspend fun list(
        name: String,
        tracks: List<Track>,
    ) = take.keep(Pack.Songs(name, tracks))

    fun forget(name: String) {
        bg.launch {
            book.drop(name)
            jobs.soon()
        }
    }

    private fun again() {
        close()
        Again.spawn()
        Bus.close()
        exitProcess(0)
    }

    fun restore(r: Crate.Read) {
        diary.close()
        keep.save()
        backup.keep()
        deck.close()
        infra.restore(r)
        Again.spawn()
        Bus.close()
        exitProcess(0)
    }

    fun close() {
        keep.save()
        diary.close()
        Thread.sleep(300)
        deck.close()
        proxy.close()
        infra.close()
    }
}
