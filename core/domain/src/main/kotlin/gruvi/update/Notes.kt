package gruvi.update

data class Notes(
    val new: List<String> = emptyList(),
    val fixed: List<String> = emptyList(),
) {
    val empty get() = new.isEmpty() && fixed.isEmpty()

    companion object {
        private const val HEAD = "## O que mudou"
        private const val NEW = "### Novo"
        private const val FIXED = "### Corrigido"

        fun of(body: String): Notes {
            val lines = body.lines().map { it.trim() }
            val from = lines.indexOf(HEAD).takeIf { it >= 0 } ?: return Notes()
            val new = mutableListOf<String>()
            val fixed = mutableListOf<String>()
            var into: MutableList<String>? = null
            for (l in lines.drop(from + 1)) {
                when {
                    l.startsWith("## ") -> break
                    l == NEW -> into = new
                    l == FIXED -> into = fixed
                    l.startsWith("### ") -> into = null
                    l.startsWith("- ") -> l.removePrefix("- ").trim().takeIf { it.isNotEmpty() }?.let { into?.add(it) }
                    l.isNotEmpty() -> break
                }
            }
            return Notes(new, fixed)
        }
    }
}
