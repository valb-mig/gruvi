package gruvi.share

import gruvi.taste.Profile

object Portrait {
    private const val ARTISTS = 30
    private const val SONGS = 25

    fun of(
        p: Profile,
        name: String,
    ): Guest {
        val top = p.top(ARTISTS)
        val max = top.maxOfOrNull { p.mass(it) }?.takeIf { it > 0 } ?: 1.0
        val artists = top.mapNotNull { id -> p.who[id]?.let { it to p.mass(id) / max } }
        val songs =
            p.songs.entries
                .filter { it.value > 0 && it.key !in p.hidden }
                .sortedByDescending { it.value }
                .mapNotNull { p.tracks[it.key] }
                .take(SONGS)
        return Guest(name, artists, songs, p.at)
    }
}
