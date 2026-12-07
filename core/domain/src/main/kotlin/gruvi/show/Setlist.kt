package gruvi.show

object Setlist {
    private val stamp = Regex("^[\\[(]?((?:\\d{1,2}:)?\\d{1,2}:\\d{2})[\\])]?\\s*[-–—:|.]?\\s*(.+)$")
    private val heads = setOf("SETLIST", "TRACKLIST", "SETLIST:", "TRACKLIST:")
    private const val MIN = 3
    private const val MAX = 60

    fun of(text: String): List<Cue> {
        val lines = text.lines().map { it.trim() }
        val timed = lines.mapNotNull { l ->
            stamp.find(l)?.let { Cue(clean(it.groupValues[2]), ms(it.groupValues[1])) }
        }.filter { it.title.isNotEmpty() }
        if (timed.size >= MIN && timed.zipWithNext().all { (a, b) -> (b.at ?: 0) > (a.at ?: 0) }) return timed.take(MAX)
        val start = lines.indexOfFirst { it.uppercase().replace(" ", "") in heads }
        if (start < 0) return emptyList()
        return lines
            .drop(start + 1)
            .takeWhile { it.isNotBlank() }
            .map { Cue(clean(it), null) }
            .filter { it.title.isNotEmpty() }
            .take(MAX)
    }

    private fun clean(s: String): String =
        s
            .replace(Regex("^\\d{1,2}[.)]\\s+"), "")
            .trim()
            .trim('"', '\'', '“', '”', '-', '•', '·')
            .trim()

    private fun ms(s: String): Long = s.split(":").fold(0L) { acc, p -> acc * 60 + p.toLong() } * 1000
}
