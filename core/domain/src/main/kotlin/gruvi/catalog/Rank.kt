package gruvi.catalog

import gruvi.track.Artist
import gruvi.track.Track

object Rank {
    private const val TASTE = 0.35
    private const val TOPIC = 0.05

    fun songs(list: List<Track>, taste: Map<Artist.Id, Double>): List<Track> {
        val top = taste.values.maxOrNull()?.takeIf { it > 0 } ?: return list
        return list
            .withIndex()
            .sortedByDescending { (i, t) ->
                val a = t.artists.firstOrNull()?.id?.let(taste::get)?.coerceAtLeast(0.0) ?: 0.0
                1.0 / (i + 1) + TASTE * a / top + if (t.kind == Track.Kind.Topic) TOPIC else 0.0
            }.map { it.value }
    }

    fun artists(list: List<Artist>, taste: Map<Artist.Id, Double>): List<Artist> =
        list.withIndex().sortedByDescending { (i, a) ->
            1.0 / (i + 1) + if ((a.id?.let(taste::get) ?: 0.0) >
                0
            ) {
                TASTE
            } else {
                0.0
            }
        }.map { it.value }
}
