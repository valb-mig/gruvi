package gruvi.track

data class Artist(
    val id: Id?,
    val name: String,
    val art: Art? = null,
) {
    @JvmInline
    value class Id(val v: String)

    data class Page(
        val artist: Artist,
        val top: List<Track>,
        val albums: List<Album>,
        val singles: List<Album>,
        val related: List<Artist>,
        val videos: List<Track> = emptyList(),
    )
}
