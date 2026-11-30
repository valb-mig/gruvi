package gruvi.mix

import gruvi.graph.Graph
import gruvi.taste.Profile
import gruvi.track.Artist
import gruvi.track.Track
import kotlin.random.Random

object Now {
    const val SIZE = 30
    const val QUIET = 3 * Profile.DAY
    private const val PER = 4
    private const val TOP = 8

    fun build(
        p: Profile,
        fit: Map<Artist.Id, Double>,
        g: Graph,
        pool: List<Track>,
        seed: Long,
        n: Int = SIZE,
    ): List<Item> {
        val top = fit.entries.sortedByDescending { it.value }.take(TOP).map { it.key }
        val max = fit.values.maxOrNull()?.takeIf { it > 0 } ?: 1.0
        val rnd = Random(seed)
        val count = mutableMapOf<String, Int>()
        return pool
            .filter { Blend.ok(it, p, QUIET) }
            .distinctBy(Blend::key)
            .sortedByDescending { t ->
                val a = t.artists.firstOrNull()?.id
                val own = a?.let { (fit[it] ?: 0.0) / max } ?: 0.0
                val near = a?.let { x -> top.maxOfOrNull { g.w(it, x) } } ?: 0.0
                own + 0.5 * near + 0.3 * rnd.nextDouble()
            }.filter { t -> count.merge(t.artists.firstOrNull()?.name.orEmpty(), 1, Int::plus)!! <= PER }
            .take(n)
            .map(::Item)
    }
}
