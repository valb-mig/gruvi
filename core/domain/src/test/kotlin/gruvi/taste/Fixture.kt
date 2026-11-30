package gruvi.taste

import gruvi.event.Ctx
import gruvi.event.Event
import gruvi.track.Artist
import gruvi.track.Track

object Fixture {
    const val NOW = 400L * Profile.DAY

    fun artist(name: String) = Artist(Artist.Id("UC$name"), name)

    fun track(
        name: String,
        by: String,
        kind: Track.Kind = Track.Kind.Topic,
    ) = Track(Track.Id("$by-$name"), name, listOf(artist(by)), ms = 200_000, kind = kind)

    fun play(
        t: Track,
        daysAgo: Double,
        kind: Event.Kind = Event.Kind.Full,
        session: Long = 1,
    ) = Event(kind, NOW - (daysAgo * Profile.DAY).toLong(), 0, Ctx(session, Ctx.Out.Wired, Ctx.From.Search), t)

    fun spin(
        by: String,
        songs: Int,
        times: Int,
        days: IntRange,
        session: Long = 1,
    ): List<Event> =
        (0 until songs).flatMap { s ->
            val t = track("song$s", by)
            (0 until times).map { i -> play(t, days.first + (days.last - days.first) * (i.toDouble() / times), session = session) }
        }
}
