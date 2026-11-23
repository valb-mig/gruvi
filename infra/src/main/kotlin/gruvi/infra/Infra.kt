package gruvi.infra

import android.content.Context
import gruvi.catalog.Catalog
import gruvi.event.Log
import gruvi.infra.db.Db
import gruvi.infra.db.Journal
import gruvi.infra.db.Pinned
import gruvi.infra.db.Store
import gruvi.infra.kv.Kv
import gruvi.infra.kv.Settings
import gruvi.infra.lyric.Lrclib
import gruvi.infra.media.Net
import gruvi.infra.net.Http
import gruvi.infra.yt.Tube
import gruvi.lib.Lib
import gruvi.lyric.Lyrics
import gruvi.source.Pins
import gruvi.source.Streams
import gruvi.time.Clock

class Infra(ctx: Context, clock: Clock) {
    val kv: Kv = Kv.Prefs(ctx)
    val ok = Http.ok()
    private val http = Http.ktor(ok)
    private val tube = Tube(http, kv)
    private val dao = Db.open(ctx).dao()
    val lib: Lib = Store(dao, clock)
    val catalog: Catalog = tube.music
    val streams: Streams = tube.audio
    val pins: Pins = Pinned(dao)
    val log: Log = Journal(dao)
    val lyrics: Lyrics = Lrclib(http)
    val settings = Settings(kv)
    val net = Net(ctx)

    suspend fun warm() = tube.warm()
}
