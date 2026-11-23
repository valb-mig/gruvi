package gruvi.lyric

import gruvi.track.Track

sealed interface Lyric {
    data class Synced(val lines: List<Line>) : Lyric {
        fun at(ms: Long): Int {
            var lo = 0
            var hi = lines.lastIndex
            var hit = -1
            while (lo <= hi) {
                val mid = (lo + hi) ushr 1
                if (lines[mid].at <= ms) {
                    hit = mid
                    lo = mid + 1
                } else {
                    hi = mid - 1
                }
            }
            return hit
        }
    }

    data class Plain(val text: String) : Lyric

    data object None : Lyric
}

data class Line(val at: Long, val text: String)

interface Lyrics {
    suspend fun of(t: Track): Lyric
}
