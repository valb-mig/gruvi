package gruvi.infra.db

import gruvi.infra.codec.artists
import gruvi.infra.codec.items
import gruvi.infra.codec.json
import gruvi.mix.Hint
import gruvi.mix.Mix
import gruvi.mix.Mixes
import gruvi.track.Art
import gruvi.track.Artist
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class Shelf(private val mind: Mind) : Mixes {
    override fun mixes(): Flow<List<Mix>> =
        mind.mixes().map { rows ->
            rows.mapNotNull { r ->
                val kind = runCatching { Mix.Kind.valueOf(r.kind) }.getOrNull() ?: return@mapNotNull null
                Mix(r.id, kind, artists(r.seeds), items(r.items), r.made, r.ref, r.name)
            }
        }

    override fun hints(): Flow<List<Hint>> =
        mind.hints().map { rows ->
            rows.map { Hint(Artist(Artist.Id(it.artist), it.name, it.art?.let(::Art)), artists(it.because), it.score) }
        }

    override suspend fun save(mixes: List<Mix>, hints: List<Hint>) =
        mind.save(
            mixes.mapIndexed { i, m ->
                MixRow(m.id, m.kind.name, m.seeds.json(), m.items.items(), m.made, i, m.ref, m.name)
            },
            rows(hints),
        )

    override suspend fun hints(hints: List<Hint>) = mind.swap(rows(hints))

    override suspend fun made(): Long? = mind.made()

    private fun rows(hints: List<Hint>) =
        hints.mapIndexedNotNull { i, h ->
            h.artist.id?.let { HintRow(it.v, h.artist.name, h.artist.art?.url, h.because.json(), h.score, i) }
        }
}
