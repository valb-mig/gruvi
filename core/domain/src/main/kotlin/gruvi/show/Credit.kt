package gruvi.show

object Credit {
    private val cuts =
        listOf(
            " - ",
            " – ",
            " — ",
            ": ",
            " | ",
            " @ ",
            " live at ",
            " live from ",
            " ao vivo",
            " (live",
            " [live",
            " full concert",
            " tiny desk",
        )
    private val joins = Regex("\\s+(?:&|x|feat\\.?|ft\\.?|with|b2b)\\s+|,\\s*", RegexOption.IGNORE_CASE)

    fun of(title: String): String? {
        val low = title.lowercase()
        val end = cuts.mapNotNull { c -> low.indexOf(c).takeIf { it > 0 } }.minOrNull() ?: return null
        return title.substring(0, end).trim().trim('"', '\'', '“', '”').takeIf { it.length in 2..80 }
    }

    fun split(credit: String): List<String> =
        credit
            .split(joins)
            .map { it.trim().trim('"', '\'', '“', '”') }
            .filter { it.length in 2..60 }
            .distinct()
}
