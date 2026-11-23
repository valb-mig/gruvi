package gruvi.event

import gruvi.track.Artist
import gruvi.track.Track

data class Event(
    val kind: Kind,
    val at: Long,
    val off: Int,
    val ctx: Ctx,
    val track: Track? = null,
    val ms: Long = 0,
    val query: String? = null,
    val artist: Artist.Id? = null,
) {
    enum class Kind { Start, Full, Part, Skip, Repeat, Like, Unlike, Search, Pick, Pin, Less }
}

data class Ctx(
    val session: Long,
    val out: Out,
    val from: From,
) {
    enum class Out { Speaker, Wired, Bluetooth, Other }

    enum class From { Search, Artist, Album, Playlist, Likes, Radio, Recent, Home, Auto, Mix, Smart, Saved, Other }
}

interface Log {
    suspend fun put(e: Event)
}

fun interface Route {
    fun out(): Ctx.Out
}
