package gruvi.lyric

object Lrc {
    private val stamp = Regex("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")
    private val shift = Regex("\\[offset:\\s*([+-]?\\d+)\\s*]", RegexOption.IGNORE_CASE)

    fun parse(s: String): List<Line> {
        val off =
            shift
                .find(s)
                ?.groupValues
                ?.get(1)
                ?.toLongOrNull() ?: 0L
        return s
            .lineSequence()
            .flatMap { raw ->
                val hits = stamp.findAll(raw).toList()
                if (hits.isEmpty() || hits.first().range.first != 0) return@flatMap emptySequence()
                val text = raw.substring(hits.last().range.last + 1).trim()
                hits.asSequence().map { Line(maxOf(0L, ms(it) - off), text) }
            }.sortedBy { it.at }
            .toList()
    }

    private fun ms(m: MatchResult): Long {
        val (mm, ss, frac) = m.destructured
        val f =
            when (frac.length) {
                0 -> 0L
                1 -> frac.toLong() * 100
                2 -> frac.toLong() * 10
                else -> frac.take(3).toLong()
            }
        return mm.toLong() * 60_000 + ss.toLong() * 1_000 + f
    }
}
