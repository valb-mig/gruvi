package gruvi.event

import gruvi.event.Ctx.From
import gruvi.event.Event.Kind
import gruvi.time.Clock
import gruvi.track.Artist
import gruvi.track.Track

class Tracker(
    private val log: Log,
    private val clock: Clock,
    private val session: Session,
    private val route: Route,
) {
    suspend fun start(t: Track, from: From) = put(Kind.Start, from, t)

    suspend fun stop(
        t: Track,
        from: From,
        played: Long,
        ended: Boolean,
        len: Long? = null,
    ) {
        val known = if (t.ms == null && len != null && len > 0) t.copy(ms = len) else t
        put(Judge.of(played, known.ms, ended), from, known, played)
    }

    suspend fun repeat(t: Track, from: From) = put(Kind.Repeat, from, t)

    suspend fun like(t: Track, on: Boolean) = put(if (on) Kind.Like else Kind.Unlike, From.Other, t)

    suspend fun search(q: String) = put(Kind.Search, From.Search, query = q)

    suspend fun pick(t: Track, q: String) = put(Kind.Pick, From.Search, t, query = q)

    suspend fun pin(t: Track) = put(Kind.Pin, From.Other, t)

    suspend fun less(t: Track) = put(Kind.Less, From.Other, t)

    suspend fun less(a: Artist) = a.id?.let { put(Kind.Less, From.Other, artist = it) }

    private suspend fun put(
        kind: Kind,
        from: From,
        t: Track? = null,
        ms: Long = 0,
        query: String? = null,
        artist: Artist.Id? = null,
    ) {
        val at = clock.now()
        log.put(Event(kind, at, clock.off(at), Ctx(session.id(), route.out(), from), t, ms, query, artist))
    }
}
