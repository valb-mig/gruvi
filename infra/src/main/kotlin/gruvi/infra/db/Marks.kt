package gruvi.infra.db

import gruvi.tag.Labels
import gruvi.tag.Tag
import gruvi.track.Artist

class Marks(private val mind: Mind) : Labels {
    override suspend fun all(): Map<Artist.Id, List<Tag>> =
        mind.tags().groupBy({ Artist.Id(it.artist) }, { Tag(it.name, it.w) }).mapValues { (_, v) -> v.sortedByDescending { it.w } }

    override suspend fun put(a: Artist.Id, tags: List<Tag>, at: Long) = mind.tag(a.v, tags.map { TagRow(a.v, it.name, it.w) }, at)

    override suspend fun seen(a: Artist.Id): Long? = mind.tagged(a.v)
}
