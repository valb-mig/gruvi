package gruvi.track

import java.time.LocalDate

data class Sleeve(
    val label: String? = null,
    val out: LocalDate? = null,
    val year: Int? = null,
    val writers: List<String> = emptyList(),
    val producers: List<String> = emptyList(),
) {
    companion object {
        private const val HEAD = "Provided to YouTube by "
        private const val OUT = "Released on:"
        private const val MAX = 8
        private val rights = Regex("^[℗©]\\s*(?:(\\d{4})\\s+)?(.+)$")
        private val role = Regex("^([^:]{3,80}):\\s+(.+)$")
        private val write = Regex("composer|lyricist|writer|author", RegexOption.IGNORE_CASE)
        private val produce = Regex("\\bproducer", RegexOption.IGNORE_CASE)

        fun of(text: String): Sleeve? {
            val lines = text.lines().map { it.trim() }
            val from = lines.firstOrNull()?.takeIf { it.startsWith(HEAD) } ?: return null
            val roles =
                lines
                    .filterNot { it.startsWith(OUT) }
                    .mapNotNull { role.find(it)?.groupValues }
                    .map { (_, k, v) -> k to v.trim() }
            val (year, owner) = lines.firstNotNullOfOrNull { rights.find(it) }?.groupValues?.drop(1) ?: listOf("", "")
            val out = lines.firstOrNull { it.startsWith(OUT) }?.let { date(it.removePrefix(OUT).trim()) }
            return Sleeve(
                label = owner.ifEmpty { from.removePrefix(HEAD) },
                out = out,
                year = out?.year ?: year.toIntOrNull(),
                writers = roles.who(write),
                producers = roles.who(produce),
            )
        }

        private fun List<Pair<String, String>>.who(r: Regex) = filter { r.containsMatchIn(it.first) }.map { it.second }.distinct().take(MAX)

        private fun date(s: String): LocalDate? = runCatching { LocalDate.parse(s) }.getOrNull()
    }
}
