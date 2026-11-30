package gruvi.mix

import gruvi.event.Event
import gruvi.graph.Graph
import gruvi.taste.Profile
import gruvi.track.Artist

object Picks {
    private const val MONTH = 30 * Profile.DAY
    private const val GONE = 60 * Profile.DAY
    private const val LOVED = 5
    private const val SIZE = 30
    private const val BASE = 30

    fun repeat(events: List<Event>, p: Profile): Mix? {
        val ok = setOf(Event.Kind.Full, Event.Kind.Repeat)
        val items =
            events
                .filter { it.kind in ok && p.at - it.at <= MONTH }
                .mapNotNull { it.track }
                .groupingBy { it.id }
                .eachCount()
                .filter { it.value >= 2 }
                .entries
                .sortedByDescending { it.value }
                .mapNotNull { p.tracks[it.key] }
                .filter { it.id !in p.hidden }
                .take(SIZE)
                .map(::Item)
        return items.takeIf { it.size >= 5 }?.let { Mix("repeat", Mix.Kind.Repeat, emptyList(), it, p.at) }
    }

    fun again(p: Profile): Mix? {
        val items =
            p.fulls
                .filter { (id, n) -> n >= LOVED && (p.last[id]?.let { p.at - it > GONE } ?: false) && id !in p.hidden }
                .entries
                .sortedByDescending { it.value }
                .mapNotNull { p.tracks[it.key] }
                .take(SIZE)
                .map(::Item)
        return items.takeIf { it.size >= 5 }?.let { Mix("again", Mix.Kind.Again, emptyList(), it, p.at) }
    }

    fun hints(
        p: Profile,
        g: Graph,
        who: Map<Artist.Id, Artist>,
        n: Int = 12,
    ): List<Hint> {
        val score = mutableMapOf<Artist.Id, Double>()
        val parts = mutableMapOf<Artist.Id, MutableMap<Artist.Id, Double>>()
        p.top(BASE).forEach { a ->
            val m = p.mass(a)
            g.near(a).forEach { (c, w) ->
                if (p.known(c) || c in p.banned) return@forEach
                score.merge(c, m * w, Double::plus)
                parts.getOrPut(c) { mutableMapOf() }.merge(a, m * w, Double::plus)
            }
        }
        return score.entries
            .sortedByDescending { it.value }
            .mapNotNull { (c, s) ->
                val artist = who[c] ?: return@mapNotNull null
                val because =
                    parts[c].orEmpty().entries.sortedByDescending { it.value }.take(2).mapNotNull { p.who[it.key] }
                Hint(artist, because, s)
            }.take(n)
    }
}
