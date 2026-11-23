package gruvi.track

data class Album(
    val id: Id?,
    val title: String,
    val artists: List<Artist> = emptyList(),
    val year: Int? = null,
    val art: Art? = null,
) {
    @JvmInline
    value class Id(val v: String)

    data class Page(
        val album: Album,
        val tracks: List<Track>,
    )
}
