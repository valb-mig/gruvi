package gruvi.moods

import gruvi.event.Event
import gruvi.tag.Genres
import gruvi.tag.Tag
import gruvi.taste.Moment
import gruvi.track.Artist
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.sqrt

object Phases {
    private const val SAME = 0.3
    private const val WEEK = 3
    private const val SMALL = 8
    private const val SONGS = 50

    private class Span(val weeks: MutableList<LocalDate>, val vec: MutableMap<Artist.Id, Double>, val events: MutableList<Event>)

    fun of(events: List<Event>, labels: Map<Artist.Id, List<Tag>> = emptyMap()): List<Phase> {
        val heard = events.filter { it.kind in listen && it.main() != null }
        val weeks = heard.groupBy { it.day().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }.toSortedMap()
        val spans = mutableListOf<Span>()
        weeks.forEach { (week, ev) ->
            val vec = weigh(ev)
            val cur = spans.lastOrNull()
            if (cur != null && (ev.size < WEEK || cos(cur.vec, vec) >= SAME)) {
                cur.weeks += week
                vec.forEach { (k, v) -> cur.vec.merge(k, v, Double::plus) }
                cur.events += ev
            } else {
                spans += Span(mutableListOf(week), vec.toMutableMap(), ev.toMutableList())
            }
        }
        val kept = mutableListOf<Span>()
        spans.forEach { s ->
            val last = kept.lastOrNull()
            if (last != null && s.events.size < SMALL) {
                last.weeks += s.weeks
                s.vec.forEach { (k, v) -> last.vec.merge(k, v, Double::plus) }
                last.events += s.events
            } else {
                kept += s
            }
        }
        val all = events.filter { it.kind in stop }
        return kept.map { s -> phase(s, all, labels) }.reversed()
    }

    private fun phase(s: Span, stops: List<Event>, labels: Map<Artist.Id, List<Tag>>): Phase {
        val from = s.weeks.first()
        val to = s.weeks.last().plusDays(6)
        val who = s.events.mapNotNull { it.main() }.associateBy { it.id!! }
        val top = s.vec.entries.sortedByDescending { it.value }
        val songs = s.events.mapNotNull { it.track }.groupingBy { it.id }.eachCount().entries.sortedByDescending { it.value }
        val tracks = s.events.mapNotNull { it.track }.associateBy { it.id }
        val ms = stops.filter { it.day() in from..to }.sumOf { it.ms }
        val part = s.events.groupingBy { Moment.of(it.at, it.off).part }.eachCount().maxByOrNull { it.value }?.key
        return Phase(
            from = from,
            to = to,
            artists = top.take(3).mapNotNull { who[it.key] },
            songs = songs.take(SONGS).mapNotNull { tracks[it.key] },
            ms = ms,
            part = part,
            genre = Genres.top(top.take(5).associate { it.key to it.value }, labels),
        )
    }

    private fun weigh(ev: List<Event>): Map<Artist.Id, Double> {
        val out = mutableMapOf<Artist.Id, Double>()
        ev.forEach { e -> e.main()?.id?.let { out.merge(it, if (e.kind == Event.Kind.Part) 0.5 else 1.0, Double::plus) } }
        return out
    }

    private fun cos(a: Map<Artist.Id, Double>, b: Map<Artist.Id, Double>): Double {
        val dot = a.entries.sumOf { (k, v) -> v * (b[k] ?: 0.0) }
        val na = sqrt(a.values.sumOf { it * it })
        val nb = sqrt(b.values.sumOf { it * it })
        return if (na == 0.0 || nb == 0.0) 0.0 else dot / (na * nb)
    }
}
