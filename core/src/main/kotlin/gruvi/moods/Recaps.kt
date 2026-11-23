package gruvi.moods

import gruvi.event.Event
import gruvi.taste.Moment
import gruvi.track.Artist
import java.time.LocalDate
import java.time.YearMonth

object Recaps {
    const val MIN = 10
    private const val TOP = 5
    private const val SAME = 10

    fun months(events: List<Event>): List<Pair<Int, Int>> =
        events
            .filter { it.kind in listen }
            .groupingBy { YearMonth.from(it.day()) }
            .eachCount()
            .filter { it.value >= MIN }
            .keys
            .sortedDescending()
            .map { it.year to it.monthValue }

    fun of(
        events: List<Event>,
        year: Int,
        month: Int,
        today: LocalDate,
    ): Recap? {
        val ym = YearMonth.of(year, month)
        val inMonth = events.filter { YearMonth.from(it.day()) == ym }
        val heard = inMonth.filter { it.kind in listen && it.track != null }
        if (heard.size < MIN) return null
        val prev = events.filter { YearMonth.from(it.day()) == ym.minusMonths(1) }
        val prevHeard = prev.filter { it.kind in listen }
        val who = heard.mapNotNull { it.main() }.associateBy { it.id!! }
        val byArtist = heard.mapNotNull { it.main()?.id }.groupingBy { it }.eachCount()
        val byPrev = prevHeard.mapNotNull { it.main()?.id }.groupingBy { it }.eachCount()
        val tracks = heard.mapNotNull { it.track }.associateBy { it.id }
        val bySong = heard.mapNotNull { it.track?.id }.groupingBy { it }.eachCount()
        val first = mutableMapOf<Artist.Id, LocalDate>()
        events.sortedBy { it.at }.forEach { e -> e.main()?.id?.let { first.putIfAbsent(it, e.day()) } }
        val fresh = byArtist.keys.filter { first[it]?.let(YearMonth::from) == ym }
        val top = byArtist.entries.sortedByDescending { it.value }
        val prevTop = byPrev.entries.sortedByDescending { it.value }.take(SAME).map { it.key }.toSet()
        val parts = heard.groupingBy { Moment.of(it.at, it.off).part }.eachCount()
        return Recap(
            year = year,
            month = month,
            ms = inMonth.filter { it.kind in stop }.sumOf { it.ms },
            prev = prev.filter { it.kind in stop }.sumOf { it.ms }.takeIf { prevHeard.size >= MIN },
            days = heard.map { it.day() }.distinct().size,
            plays = heard.size,
            artists = top.take(TOP).mapNotNull { (k, v) -> who[k]?.let { it to v } },
            songs = bySong.entries.sortedByDescending { it.value }.take(TOP).mapNotNull { (k, v) -> tracks[k]?.let { it to v } },
            parts = Moment.Part.entries.associateWith { (parts[it] ?: 0).toDouble() / heard.size },
            fresh = fresh.sortedByDescending { byArtist[it] }.take(3).mapNotNull(who::get),
            news = fresh.size,
            same =
            prevTop.takeIf { prevHeard.size >= MIN }?.let { p ->
                top.take(SAME).count { it.key in p }.toDouble() / minOf(SAME, top.size)
            },
            rise =
            top
                .take(SAME)
                .drop(1)
                .maxByOrNull { (k, v) -> v - (byPrev[k] ?: 0) }
                ?.takeIf { (k, v) -> prevHeard.size >= MIN && v - (byPrev[k] ?: 0) > 0 }
                ?.key
                ?.let(who::get),
            live = ym == YearMonth.from(today),
        )
    }
}
