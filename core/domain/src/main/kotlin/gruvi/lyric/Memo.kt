package gruvi.lyric

import gruvi.track.Track

class Memo(private val base: Lyrics, private val max: Int = 12) : Lyrics {
    private val seen = LinkedHashMap<Track.Id, Lyric>()

    override suspend fun of(t: Track): Lyric {
        synchronized(seen) { seen[t.id] }?.let { return it }
        val l = base.of(t)
        if (l != Lyric.None) {
            synchronized(seen) {
                seen[t.id] = l
                if (seen.size > max) seen.remove(seen.keys.first())
            }
        }
        return l
    }
}
