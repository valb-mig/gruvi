package gruvi.mix

import gruvi.graph.Graph
import gruvi.graph.Group
import gruvi.taste.Profile
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.track.bare
import kotlin.math.roundToInt
import kotlin.random.Random

object Blend {
    const val SIZE = 40
    const val QUIET = 14 * Profile.DAY
    private const val SKIPS = 2
    private const val OWN = 6
    private const val NEAR = 4
    private const val FAR = 2
    private val playable = setOf(Track.Kind.Topic, Track.Kind.Clip, Track.Kind.Other)

    fun quotas(n: Int, novelty: Double): Triple<Int, Int, Int> {
        val v = novelty.coerceIn(0.0, 1.0)
        val fam = (n * (0.75 - 0.375 * v)).roundToInt()
        val near = (n * (0.2 + 0.25 * v)).roundToInt()
        return Triple(fam, near, (n - fam - near).coerceAtLeast(0))
    }

    fun ok(
        t: Track,
        p: Profile,
        quiet: Long = QUIET,
    ): Boolean {
        val main = t.artists.firstOrNull()?.id
        return t.kind in playable &&
            t.id !in p.hidden &&
            (main == null || main !in p.banned) &&
            (p.skips[t.id] ?: 0) < SKIPS &&
            (p.heard[t.id]?.let { p.at - it > quiet } ?: true)
    }

    fun daily(
        group: Group,
        p: Profile,
        g: Graph,
        pool: List<Track>,
        novelty: Double,
        seed: Long,
        n: Int = SIZE,
    ): List<Item> {
        val rnd = Random(seed)
        val own = group.members.toSet()
        val near = group.members.flatMap { g.near(it).keys }.filter { it !in own }.toSet()
        val fresh = pool.filter { ok(it, p) }.distinctBy(::key)
        val fam = fresh.filter { main(it) in own }.sortedByDescending { (p.songs[it.id] ?: 0.0) + rnd.nextDouble() }
        val nb = fresh.filter { main(it) in near }.sortedByDescending { pull(it, group, g) + rnd.nextDouble() * 0.3 }
        val far = fresh.filter { main(it) !in own && main(it) !in near }.shuffled(rnd)
        val (qf, qn, qd) = quotas(n, novelty)
        val picked = merge(listOf(cap(fam, OWN), cap(nb, NEAR), cap(far, FAR)), listOf(qf, qn, qd), n)
        return picked.map { t -> Item(t, if (main(t) in own) null else why(t, group, g, p)) }
    }

    private fun merge(lists: List<List<Track>>, quotas: List<Int>, n: Int): List<Track> {
        val want = lists.indices.map { minOf(quotas[it], lists[it].size) }.toMutableList()
        var spare = n - want.sum()
        lists.indices.forEach { i ->
            val more = minOf(spare, lists[i].size - want[i])
            want[i] += more
            spare -= more
        }
        val taken = IntArray(lists.size)
        val total = want.sum()
        val out = mutableListOf<Track>()
        repeat(total) { k ->
            val i = lists.indices.filter { taken[it] < want[it] }.maxBy { want[it] * (k + 1.0) / total - taken[it] }
            out += lists[i][taken[i]++]
        }
        return out
    }

    private fun cap(list: List<Track>, per: Int): List<Track> {
        val count = mutableMapOf<String, Int>()
        return list.filter { t -> count.merge(t.artists.firstOrNull()?.name.orEmpty(), 1, Int::plus)!! <= per }
    }

    private fun pull(t: Track, group: Group, g: Graph): Double = main(t)?.let { m -> group.members.sumOf { g.w(it, m) } } ?: 0.0

    private fun why(t: Track, group: Group, g: Graph, p: Profile): Artist? {
        val m = main(t) ?: return null
        return group.members.maxByOrNull { g.w(it, m) }?.takeIf { g.w(it, m) > 0 }?.let(p.who::get)
            ?: group.members.firstOrNull()?.let(p.who::get)
    }

    private fun main(t: Track) = t.artists.firstOrNull()?.id

    fun key(t: Track) = bare(t.title).lowercase() + "|" + t.artists.firstOrNull()?.name?.lowercase()
}
