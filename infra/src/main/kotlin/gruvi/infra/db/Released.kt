package gruvi.infra.db

import gruvi.mix.Drops

class Released(private val mind: Mind) : Drops {
    override suspend fun seen(ids: Collection<String>): Set<String> = ids.toList().chunked(900).flatMap { mind.released(it) }.toSet()

    override suspend fun mark(ids: Collection<String>, at: Long) = mind.release(ids.map { ReleaseRow(it, at) })
}
