package gruvi.infra.db

import gruvi.event.Ctx
import gruvi.event.Event
import gruvi.taste.History
import gruvi.track.Artist
import gruvi.track.Track

class Past(private val mind: Mind) : History {
    override suspend fun events(since: Long): List<Event> {
        val rows = mind.events(since)
        val ids = rows.mapNotNull { it.track }.distinct()
        val tracks = ids.chunked(CHUNK).flatMap { mind.tracks(it) }.associate { it.id to it.track() }
        return rows.mapNotNull { r ->
            val kind = enum<Event.Kind>(r.kind) ?: return@mapNotNull null
            val ctx = Ctx(r.session, enum<Ctx.Out>(r.out) ?: Ctx.Out.Other, enum<Ctx.From>(r.origin) ?: Ctx.From.Other)
            Event(kind, r.at, r.off, ctx, r.track?.let(tracks::get), r.ms, r.query, r.artist?.let(Artist::Id))
        }
    }

    override suspend fun kept(): List<Track> = mind.kept().map { it.track() }

    private inline fun <reified E : Enum<E>> enum(s: String): E? = runCatching { enumValueOf<E>(s) }.getOrNull()

    private companion object {
        const val CHUNK = 900
    }
}
