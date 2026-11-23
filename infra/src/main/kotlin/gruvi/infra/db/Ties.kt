package gruvi.infra.db

import gruvi.graph.Edge
import gruvi.graph.Graph
import gruvi.graph.Links
import gruvi.track.Art
import gruvi.track.Artist

class Ties(private val mind: Mind) : Links {
    override suspend fun edges(): List<Edge> = mind.edges().map { Edge(Artist.Id(it.a), Artist.Id(it.b), it.w) }

    override suspend fun put(a: Artist.Id, related: List<Artist>, at: Long) {
        val names = related.associateBy { it.id }
        val rows =
            Graph.related(a, related).map { e ->
                val who = names[e.b]
                EdgeRow(e.a.v, e.b.v, e.w, who?.name.orEmpty(), who?.art?.url)
            }
        mind.relate(a.v, rows, at)
    }

    override suspend fun seen(a: Artist.Id): Long? = mind.seen(a.v)

    override suspend fun who(ids: Collection<Artist.Id>): Map<Artist.Id, Artist> =
        ids
            .map { it.v }
            .chunked(900)
            .flatMap { mind.named(it) }
            .filter { it.name.isNotEmpty() }
            .associate { Artist.Id(it.b) to Artist(Artist.Id(it.b), it.name, it.art?.let(::Art)) }
}
