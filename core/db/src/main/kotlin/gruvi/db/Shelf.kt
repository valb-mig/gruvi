package gruvi.db

import gruvi.jvm.codec.artists
import gruvi.jvm.codec.items
import gruvi.jvm.codec.json
import gruvi.mix.Hint
import gruvi.mix.Mix
import gruvi.mix.Mixes
import gruvi.tag.Genre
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

    override fun genres(): Flow<List<Genre>> =
        mind.genres().map { rows ->
            rows.mapNotNull { r ->
                artists(r.gate).firstOrNull()?.let { Genre(r.name, it, r.near?.let(::artists)?.firstOrNull(), r.score) }
            }
        }

    override suspend fun save(mixes: List<Mix>, hints: List<Hint>, genres: List<Genre>) =
        mind.save(
            mixes.mapIndexed { i, m -> MixRow(m.id, m.kind.name, m.seeds.json(), m.items.items(), m.made, i, m.ref, m.name) },
            rows(hints),
            genres.mapIndexed { i, g -> GenreRow(g.name, listOf(g.gate).json(), g.near?.let { listOf(it).json() }, g.score, i) },
        )

    override suspend fun hints(hints: List<Hint>) = mind.swap(rows(hints))

    override suspend fun put(m: Mix) = mind.putMix(MixRow(m.id, m.kind.name, m.seeds.json(), m.items.items(), m.made, -1, m.ref, m.name))

    override suspend fun drop(id: String) = mind.dropMix(id)

    override suspend fun made(): Long? = mind.made()

    private fun rows(hints: List<Hint>) =
        hints.mapIndexedNotNull { i, h ->
            h.artist.id?.let { HintRow(it.v, h.artist.name, h.artist.art?.url, h.because.json(), h.score, i) }
        }
}
