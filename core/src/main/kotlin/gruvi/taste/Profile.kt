package gruvi.taste

import gruvi.event.Event
import gruvi.event.Event.Kind
import gruvi.track.Artist
import gruvi.track.Track
import kotlin.math.pow

data class Profile(
    val at: Long,
    val now: Map<Artist.Id, Double>,
    val phase: Map<Artist.Id, Double>,
    val anchor: Map<Artist.Id, Int>,
    val plays: Map<Artist.Id, Int>,
    val songs: Map<Track.Id, Double>,
    val who: Map<Artist.Id, Artist>,
    val tracks: Map<Track.Id, Track>,
    val heard: Map<Track.Id, Long>,
    val skips: Map<Track.Id, Int>,
    val fulls: Map<Track.Id, Int>,
    val last: Map<Track.Id, Long>,
    val banned: Set<Artist.Id>,
    val hidden: Set<Track.Id>,
) {
    fun mass(a: Artist.Id): Double = (phase[a] ?: 0.0).coerceAtLeast(0.0) + minOf(ANCHOR * (anchor[a] ?: 0), CAP)

    fun known(a: Artist.Id): Boolean = (phase[a] ?: 0.0) > 0.0 || a in anchor || (plays[a] ?: 0) > 0

    fun top(n: Int): List<Artist.Id> =
        (phase.keys + anchor.keys).distinct().filter { it !in banned && mass(it) > 0 }.sortedByDescending(::mass).take(n)

    companion object {
        const val DAY = 86_400_000L
        const val NOW = 7 * DAY
        const val PHASE = 45 * DAY
        private const val ANCHOR = 0.3
        private const val CAP = 3.0

        fun weight(k: Kind): Double =
            when (k) {
                Kind.Full -> 1.0
                Kind.Part -> 0.4
                Kind.Repeat -> 2.0
                Kind.Like -> 3.0
                Kind.Unlike -> -3.0
                Kind.Pick -> 1.0
                Kind.Skip -> -1.0
                Kind.Less -> -1.0
                Kind.Start, Kind.Search, Kind.Pin -> 0.0
            }

        fun decay(age: Long, half: Long): Double = 0.5.pow(age.coerceAtLeast(0).toDouble() / half)

        fun of(events: List<Event>, kept: List<Track>, at: Long): Profile {
            val now = mutableMapOf<Artist.Id, Double>()
            val phase = mutableMapOf<Artist.Id, Double>()
            val plays = mutableMapOf<Artist.Id, Int>()
            val songs = mutableMapOf<Track.Id, Double>()
            val who = mutableMapOf<Artist.Id, Artist>()
            val tracks = mutableMapOf<Track.Id, Track>()
            val heard = mutableMapOf<Track.Id, Long>()
            val skips = mutableMapOf<Track.Id, Int>()
            val fulls = mutableMapOf<Track.Id, Int>()
            val last = mutableMapOf<Track.Id, Long>()
            val banned = mutableSetOf<Artist.Id>()
            val hidden = mutableSetOf<Track.Id>()
            events.forEach { e ->
                if (e.kind == Kind.Less && e.artist != null) banned += e.artist
                val t = e.track ?: return@forEach
                tracks[t.id] = t
                when (e.kind) {
                    Kind.Start -> heard[t.id] = maxOf(heard[t.id] ?: 0L, e.at)
                    Kind.Skip -> skips.merge(t.id, 1, Int::plus)
                    Kind.Full, Kind.Repeat -> {
                        fulls.merge(t.id, 1, Int::plus)
                        last[t.id] = maxOf(last[t.id] ?: 0L, e.at)
                    }
                    Kind.Less -> hidden += t.id
                    else -> {}
                }
                val w = weight(e.kind)
                if (w == 0.0) return@forEach
                val age = at - e.at
                songs.merge(t.id, w * decay(age, PHASE), Double::plus)
                credit(t).forEach { (a, share) ->
                    who[a.id!!] = a
                    now.merge(a.id, w * share * decay(age, NOW), Double::plus)
                    phase.merge(a.id, w * share * decay(age, PHASE), Double::plus)
                    if (e.kind == Kind.Full || e.kind == Kind.Repeat) plays.merge(a.id, 1, Int::plus)
                }
            }
            val anchor = mutableMapOf<Artist.Id, Int>()
            kept.forEach { t ->
                tracks.putIfAbsent(t.id, t)
                credit(t).forEach { (a, _) ->
                    who.putIfAbsent(a.id!!, a)
                    anchor.merge(a.id, 1, Int::plus)
                }
            }
            return Profile(at, now, phase, anchor, plays, songs, who, tracks, heard, skips, fulls, last, banned, hidden)
        }

        private fun credit(t: Track): List<Pair<Artist, Double>> =
            t.artists.filter { it.id != null }.mapIndexed { i, a -> a to if (i == 0) 1.0 else 0.5 }
    }
}

interface History {
    suspend fun events(since: Long): List<Event>

    suspend fun kept(): List<Track>
}
