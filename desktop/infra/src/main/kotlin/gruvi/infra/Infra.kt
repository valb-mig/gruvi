package gruvi.infra

import gruvi.catalog.Catalog
import gruvi.db.Hold
import gruvi.db.Ids
import gruvi.db.Journal
import gruvi.db.Marks
import gruvi.db.Past
import gruvi.db.Pinned
import gruvi.db.Released
import gruvi.db.Shelf
import gruvi.db.Store
import gruvi.db.Ties
import gruvi.event.Log
import gruvi.graph.Links
import gruvi.infra.db.Db
import gruvi.infra.db.Raw
import gruvi.infra.kv.Disk
import gruvi.infra.lib.Covers
import gruvi.infra.media.Bin
import gruvi.infra.media.Net
import gruvi.infra.mpv.Mpv
import gruvi.infra.os.Dirs
import gruvi.jvm.backup.Backup
import gruvi.jvm.backup.Crate
import gruvi.jvm.disk.Usage
import gruvi.jvm.kv.Settings
import gruvi.jvm.lyric.Lrclib
import gruvi.jvm.net.Http
import gruvi.jvm.tag.Lastfm
import gruvi.jvm.update.Github
import gruvi.jvm.yt.Tube
import gruvi.lib.Lib
import gruvi.lyric.Lyrics
import gruvi.mix.Drops
import gruvi.mix.Mixes
import gruvi.source.Pins
import gruvi.source.Streams
import gruvi.tag.Labels
import gruvi.tag.Tags
import gruvi.taste.History
import gruvi.time.Clock
import gruvi.update.Releases
import gruvi.util.soft
import java.io.File

private const val CAP = 2L * 1024 * 1024 * 1024

class Infra(
    clock: Clock,
    lastfm: String,
    version: String,
) {
    val kv = Disk(File(Dirs.config, "kv.properties"))
    val ok = Http.ok()
    private val http = Http.ktor(ok)
    private val tube = Tube(http, kv)
    private val ids = Ids(kv.get("dev") ?: Ids.fresh().also { kv.set("dev", it) })
    private val file = File(Dirs.data, "gruvi.db")
    val backup = Backup(file, Dirs.sub(Dirs.data, "backup"), kv, Db.VERSION, version, "PC", ::Raw)
    private val db =
        run {
            soft { backup.guard() }
            Db.open(file)
        }
    private val dao = db.dao()
    val lib: Lib = Store(dao, clock, ids, Covers(Dirs.sub(Dirs.data, "art")))
    val catalog: Catalog = tube.music
    val streams: Streams = tube.audio
    val pins: Pins = Pinned(dao)
    val log: Log = Journal(dao, ids)
    val lyrics: Lyrics = Lrclib(http)
    val releases: Releases = Github(http)
    val history: History = Past(db.mind())
    val links: Links = Ties(db.mind())
    val mixes: Mixes = Shelf(db.mind())
    val drops: Drops = Released(db.mind())
    val hold = Hold(dao, clock)
    val labels: Labels = Marks(db.mind())
    val tags: Tags? = lastfm.takeIf { it.isNotBlank() }?.let { Lastfm(http, it) }
    val settings = Settings(kv)
    val net = Net()
    val cache = Bin(Dirs.sub(Dirs.cache, "audio"), CAP)
    val vault = Bin(Dirs.sub(Dirs.data, "vault"))
    val art = Dirs.sub(Dirs.cache, "art")

    fun usage(): Usage = Usage(cache.size(), Usage.size(art) + Usage.size(Dirs.sub(Dirs.cache, "img")), vault.size(), CAP)

    fun mpv(volume: Int): Mpv =
        Mpv(
            mapOf(
                "config" to "no",
                "load-scripts" to "no",
                "ytdl" to "no",
                "vid" to "no",
                "audio-display" to "no",
                "terminal" to "no",
                "input-default-bindings" to "no",
                "idle" to "yes",
                "cache" to "yes",
                "demuxer-max-bytes" to "64MiB",
                "demuxer-max-back-bytes" to "16MiB",
                "demuxer-donate-buffer" to "no",
                "audio-client-name" to "gruvi",
                "audio-fallback-to-null" to "yes",
                "volume" to volume.toString(),
            ),
        )

    suspend fun warm() = tube.warm()

    fun restore(r: Crate.Read) {
        db.close()
        backup.swap(r)
        kv.save()
    }

    fun close() {
        kv.save()
        db.close()
    }
}
