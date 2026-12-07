package gruvi.show

import gruvi.track.Track

object Show {
    private const val LONG = 20 * 60_000L
    private const val SET = 8 * 60_000L
    private val words =
        listOf(
            "full concert",
            "full show",
            "full set",
            "live at",
            "live from",
            "in concert",
            "tiny desk",
            "boiler room",
            "dj set",
            "live set",
            "show completo",
            "set completo",
            "ao vivo em",
            "festival",
            "unplugged",
        )

    fun of(t: Track): Boolean {
        if (t.kind == Track.Kind.Topic) return false
        val ms = t.ms ?: 0
        if (ms >= LONG) return true
        val title = t.title.lowercase()
        return ms >= SET && words.any { it in title }
    }
}
