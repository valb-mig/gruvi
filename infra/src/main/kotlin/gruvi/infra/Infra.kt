package gruvi.infra

import android.content.Context
import gruvi.catalog.Catalog
import gruvi.event.Log
import gruvi.graph.Links
import gruvi.infra.db.Db
import gruvi.infra.db.Hold
import gruvi.infra.db.Ids
import gruvi.infra.db.Journal
import gruvi.infra.db.Marks
import gruvi.infra.db.Past
import gruvi.infra.db.Pinned
import gruvi.infra.db.Released
import gruvi.infra.db.Shelf
import gruvi.infra.db.Store
import gruvi.infra.db.Ties
import gruvi.infra.kv.Prefs
import gruvi.infra.media.Net
import gruvi.infra.token.Token
import gruvi.jvm.kv.Kv
import gruvi.jvm.kv.Settings
import gruvi.jvm.lyric.Lrclib
import gruvi.jvm.net.Http
import gruvi.jvm.tag.Lastfm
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

class Infra(
    ctx: Context,
    clock: Clock,
    lastfm: String,
) {
    val kv: Kv = Prefs(ctx)
    val ok = Http.ok()
    private val http = Http.ktor(ok)
    private val tube = Tube(http, kv, Token(ctx))
    private val ids = Ids(kv.get("dev") ?: Ids.fresh().also { kv.set("dev", it) })
    private val db = Db.open(ctx, ids.dev)
    private val dao = db.dao()
    val lib: Lib = Store(dao, clock, ids)
    val catalog: Catalog = tube.music
    val streams: Streams = tube.audio
    val pins: Pins = Pinned(dao)
    val log: Log = Journal(dao, ids)
    val lyrics: Lyrics = Lrclib(http)
    val history: History = Past(db.mind())
    val links: Links = Ties(db.mind())
    val mixes: Mixes = Shelf(db.mind())
    val drops: Drops = Released(db.mind())
    val hold = Hold(dao, clock)
    val labels: Labels = Marks(db.mind())
    val tags: Tags? = lastfm.takeIf { it.isNotBlank() }?.let { Lastfm(http, it) }
    val settings = Settings(kv)
    val net = Net(ctx)

    suspend fun warm() = tube.warm()
}
