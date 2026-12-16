package gruvi.mix

import gruvi.taste.Profile
import gruvi.track.Album
import gruvi.track.Artist
import gruvi.track.Track
import gruvi.track.acts
import kotlin.random.Random

object Discover {
    const val WEEKLY = 30
    const val BASED = 25
    private const val EACH = 2
    private const val DROP = 3
    private const val FRESH = 30

    fun weekly(
        p: Profile,
        hints: List<Hint>,
        tops: Map<Artist.Id, List<Track>>,
        seed: Long,
    ): List<Item> {
        val rnd = Random(seed)
        return hints
            .flatMap { h ->
                tops[h.artist.id]
                    .orEmpty()
                    .filter { Blend.ok(it, p) && it.id !in p.heard }
                    .shuffled(rnd)
                    .take(EACH)
                    .map { Item(it, h.because.firstOrNull()) }
            }.distinctBy { Blend.key(it.track) }
            .take(WEEKLY)
    }

    fun around(
        base: List<Track>,
        pool: List<Track>,
        p: Profile,
        n: Int,
        seed: Long,
    ): List<Item> {
        val ids = base.map { it.id }.toSet()
        val keys = base.map(Blend::key).toSet()
        val count = mutableMapOf<String, Int>()
        return pool
            .filter { it.id !in ids && Blend.key(it) !in keys && Blend.ok(it, p) }
            .distinctBy(Blend::key)
            .shuffled(Random(seed))
            .filter { t -> count.merge(t.artists.firstOrNull()?.name.orEmpty(), 1, Int::plus)!! <= EACH }
            .take(n)
            .map(::Item)
    }

    fun newcomers(
        base: List<Track>,
        items: List<Item>,
        n: Int,
    ): List<Artist> {
        val own = base.flatMap { it.artists }.map(::key).toSet()
        return items.map { it.track }.acts(items.size).map { it.first }.filter { key(it) !in own }.take(n)
    }

    private fun key(a: Artist) = a.id?.v ?: a.name

    fun <T> weave(base: List<T>, extra: List<T>, every: Int): List<T> {
        val out = mutableListOf<T>()
        val more = extra.iterator()
        base.forEachIndexed { i, t ->
            out += t
            if ((i + 1) % every == 0 && more.hasNext()) out += more.next()
        }
        return out
    }

    fun fresh(drops: List<Album.Page>, p: Profile): List<Item> =
        drops
            .flatMap { d -> d.tracks.filter { it.id !in p.hidden }.take(DROP).map { Item(it, d.album.artists.firstOrNull()) } }
            .distinctBy { it.track.id }
            .take(FRESH)
}
