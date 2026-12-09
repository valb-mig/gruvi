package gruvi.show

import gruvi.catalog.Catalog
import gruvi.mix.Item
import gruvi.mix.Mix
import gruvi.moods.listen
import gruvi.taste.History
import gruvi.taste.Profile
import gruvi.time.Clock
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.util.soft

class Reel(
    private val history: History,
    private val scout: Scout,
    private val catalog: Catalog,
    private val clock: Clock,
) {
    private suspend fun taste(): Map<Artist, Double> {
        val plays =
            history
                .events(clock.now() - SPAN)
                .filter { it.kind in listen }
                .mapNotNull { it.track }
                .filter(Show::of)
        val score = mutableMapOf<Artist.Id, Pair<Artist, Double>>()
        plays
            .groupBy { it.id }
            .values
            .sortedByDescending { it.size }
            .take(WATCHED)
            .forEach { same ->
                scout.of(same.first())?.artists?.forEach { a ->
                    val id = a.id ?: return@forEach
                    score[id] = a to (score[id]?.second ?: 0.0) + same.size
                }
            }
        return score.values.associate { it }
    }

    suspend fun mix(p: Profile): Mix? {
        val seen = seen()
        val t = taste()
        val score = t.entries.mapNotNull { (a, v) -> a.id?.let { it to v } }.toMap().toMutableMap()
        val who = t.keys.mapNotNull { a -> a.id?.let { it to a } }.toMap().toMutableMap()
        p.top(TOP).forEachIndexed { i, id ->
            val a = p.who[id] ?: return@forEachIndexed
            who[id] = a
            score[id] = (score[id] ?: 0.0) + (TOP - i).toDouble() / TOP
        }
        val seeds = score.entries.sortedByDescending { it.value }.take(SEEDS).mapNotNull { who[it.key] }
        val lists =
            seeds.map { a ->
                soft { catalog.videos("${a.name} live") }
                    .orEmpty()
                    .filter(Show::of)
                    .filterNot { it.id in seen }
                    .take(PER)
                    .map { Item(it, a) }
            }
        val items = weave(lists).distinctBy { it.track.id }.take(MAX)
        return items.takeIf { it.size >= MIN }?.let { Mix("shows", Mix.Kind.Shows, seeds.take(3), it, clock.now()) }
    }

    private suspend fun seen(): Set<Track.Id> =
        history
            .events(clock.now() - SPAN)
            .mapNotNull { it.track }
            .filter(Show::of)
            .map { it.id }
            .toSet()

    private fun weave(lists: List<List<Item>>): List<Item> =
        (0 until (lists.maxOfOrNull { it.size } ?: 0)).flatMap { i -> lists.mapNotNull { it.getOrNull(i) } }

    private companion object {
        const val SPAN = 180 * 86_400_000L
        const val WATCHED = 12
        const val TOP = 6
        const val SEEDS = 6
        const val PER = 3
        const val MIN = 3
        const val MAX = 18
    }
}
