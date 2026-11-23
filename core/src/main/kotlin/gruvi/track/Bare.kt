package gruvi.track

private val brackets = Regex("\\s*[(\\[][^)\\]]*[)\\]]")
private val feat = Regex("(?i)\\s+(feat\\.?|ft\\.?|featuring|part\\.)\\s.*$")

fun bare(title: String): String = title.replace(brackets, "").replace(feat, "").trim()
