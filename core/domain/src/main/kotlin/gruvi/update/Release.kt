package gruvi.update

data class Release(
    val tag: String,
    val at: Long,
    val page: String,
    val assets: List<Asset>,
    val notes: Notes = Notes(),
) {
    fun asset(name: String) = assets.firstOrNull { it.name == name }
}

data class Asset(
    val name: String,
    val url: String,
    val size: Long,
    val digest: String? = null,
)

interface Releases {
    suspend fun all(): List<Release>
}
