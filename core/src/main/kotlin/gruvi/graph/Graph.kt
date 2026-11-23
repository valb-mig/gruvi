package gruvi.graph

import gruvi.event.Event
import gruvi.track.Artist

data class Edge(val a: Artist.Id, val b: Artist.Id, val w: Double)

class Graph(edges: List<Edge>) {
    private val adj: Map<Artist.Id, Map<Artist.Id, Double>>

    init {
        val m = mutableMapOf<Artist.Id, MutableMap<Artist.Id, Double>>()
        edges.filter { it.a != it.b && it.w > 0 }.forEach { e ->
            m.getOrPut(e.a) { mutableMapOf() }.merge(e.b, e.w, Double::plus)
            m.getOrPut(e.b) { mutableMapOf() }.merge(e.a, e.w, Double::plus)
        }
        adj = m
    }

    fun near(a: Artist.Id): Map<Artist.Id, Double> = adj[a].orEmpty()

    fun w(a: Artist.Id, b: Artist.Id): Double = adj[a]?.get(b) ?: 0.0

    companion object {
        private const val PAIR = 0.5
        private const val WIDE = 30

        fun related(a: Artist.Id, list: List<Artist>): List<Edge> =
            list.mapIndexedNotNull { i, r -> r.id?.let { Edge(a, it, (1.0 - i * 0.04).coerceAtLeast(0.4)) } }

        fun pairs(events: List<Event>): List<Edge> {
            val good = setOf(Event.Kind.Full, Event.Kind.Repeat, Event.Kind.Part, Event.Kind.Like)
            return events
                .filter { it.kind in good }
                .groupBy { it.ctx.session }
                .values
                .flatMap { s ->
                    val ids = s.mapNotNull { it.track?.artists?.firstOrNull()?.id }.distinct().take(WIDE)
                    ids.flatMapIndexed { i, a -> ids.drop(i + 1).map { b -> Edge(a, b, PAIR / maxOf(1, ids.size - 1)) } }
                }
        }
    }
}

interface Links {
    suspend fun edges(): List<Edge>

    suspend fun put(a: Artist.Id, related: List<Artist>, at: Long)

    suspend fun seen(a: Artist.Id): Long?

    suspend fun who(ids: Collection<Artist.Id>): Map<Artist.Id, Artist>
}
