package gruvi.taste

import gruvi.track.Artist

enum class Trend {
    Up,
    Flat,
    Down,
    ;

    companion object {
        private const val RISE = 1.25
        private const val FADE = 0.8

        fun of(
            p: Profile,
            ids: List<Artist.Id>,
        ): Map<Artist.Id, Trend> {
            val pace = ids.mapNotNull { a -> p.phase[a]?.takeIf { it > 0 }?.let { a to (p.now[a] ?: 0.0) / it } }.toMap()
            if (pace.isEmpty()) return emptyMap()
            val mid = pace.values.sorted()[pace.size / 2]
            if (mid <= 0) return emptyMap()
            return pace.mapValues { (_, v) ->
                when {
                    v > mid * RISE -> Up
                    v < mid * FADE -> Down
                    else -> Flat
                }
            }
        }
    }
}
