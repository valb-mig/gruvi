package gruvi.util

import java.text.Normalizer

private val marks = Regex("\\p{Mn}+")

fun fold(s: String): String = marks.replace(Normalizer.normalize(s, Normalizer.Form.NFD), "").lowercase()
