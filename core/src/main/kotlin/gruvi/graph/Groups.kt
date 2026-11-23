package gruvi.graph

import gruvi.taste.Profile
import gruvi.track.Artist

data class Group(
    val members: List<Artist.Id>,
    val mass: Double,
    val share: Double,
    val plays: Int,
    val anchored: Boolean,
)

object Groups {
    private const val TOP = 50
    private const val KEEP = 5
    private const val ROUNDS = 15
    private const val SHARE = 0.15
    private const val PLAYS = 5
    private const val MAX = 4

    fun of(p: Profile, g: Graph): List<Group> {
        val nodes = p.top(TOP)
        if (nodes.isEmpty()) return emptyList()
        val set = nodes.toSet()
        val links =
            nodes.associateWith { n ->
                g.near(n).filterKeys { it in set }.entries.sortedByDescending { it.value }.take(KEEP).associate { it.key to it.value }
            }
        val sym = mutableMapOf<Artist.Id, MutableMap<Artist.Id, Double>>()
        links.forEach { (a, m) ->
            m.forEach { (b, w) ->
                sym.getOrPut(a) { mutableMapOf() }[b] = maxOf(w, sym[a]?.get(b) ?: 0.0)
                sym.getOrPut(b) { mutableMapOf() }[a] = maxOf(w, sym[b]?.get(a) ?: 0.0)
            }
        }
        val label = nodes.associateWith { it }.toMutableMap()
        var round = 0
        var moved = true
        while (moved && round++ < ROUNDS) {
            moved = false
            nodes.forEach { n ->
                val votes = mutableMapOf<Artist.Id, Double>()
                sym[n].orEmpty().forEach { (m, w) -> votes.merge(label.getValue(m), w * (1.0 + p.mass(m)), Double::plus) }
                if (votes.isEmpty()) return@forEach
                val best = votes.maxWith(compareBy<Map.Entry<Artist.Id, Double>> { it.value }.thenBy { p.mass(it.key) }).key
                if (best != label[n] && (votes[label[n]] ?: 0.0) < votes.getValue(best)) {
                    label[n] = best
                    moved = true
                }
            }
        }
        val total = nodes.sumOf(p::mass).takeIf { it > 0 } ?: 1.0
        return label.entries
            .groupBy({ it.value }, { it.key })
            .values
            .map { m ->
                val sorted = m.sortedByDescending(p::mass)
                val mass = m.sumOf(p::mass)
                Group(sorted, mass, mass / total, m.sumOf { p.plays[it] ?: 0 }, m.any { it in p.anchor })
            }.sortedByDescending { it.mass }
    }

    fun daily(groups: List<Group>): List<Group> = groups.filter { it.plays >= PLAYS && (it.share >= SHARE || it.anchored) }.take(MAX)
}
