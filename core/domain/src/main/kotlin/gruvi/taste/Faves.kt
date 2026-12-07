package gruvi.taste

import gruvi.event.Event
import gruvi.time.Clock
import gruvi.track.Artist
import gruvi.track.Track

class Faves(
    private val history: History,
    private val clock: Clock,
) {
    suspend fun of(a: Artist.Id): List<Track> = rank(history.events(clock.now() - SPAN), a)

    companion object {
        private const val TOP = 5
        private const val MIN = 1.0
        private const val SPAN = 2 * 365 * 86_400_000L

        fun rank(
            events: List<Event>,
            a: Artist.Id,
            n: Int = TOP,
        ): List<Track> {
            val score = mutableMapOf<Track.Id, Double>()
            val tracks = mutableMapOf<Track.Id, Track>()
            val hidden = mutableSetOf<Track.Id>()
            events.forEach { e ->
                val t = e.track ?: return@forEach
                if (t.artists.none { it.id == a }) return@forEach
                if (e.kind == Event.Kind.Less) hidden += t.id
                tracks.merge(t.id, t) { old, new -> if (new.ms != null) new else old }
                score.merge(t.id, Profile.weight(e.kind), Double::plus)
            }
            return score
                .filter { it.value >= MIN && it.key !in hidden }
                .entries
                .sortedByDescending { it.value }
                .take(n)
                .mapNotNull { tracks[it.key] }
        }
    }
}
