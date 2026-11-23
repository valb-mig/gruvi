package gruvi.track

data class Track(
    val id: Id,
    val title: String,
    val artists: List<Artist>,
    val album: Album? = null,
    val ms: Long? = null,
    val art: Art? = null,
    val kind: Kind = Kind.Topic,
    val explicit: Boolean = false,
) {
    @JvmInline
    value class Id(val v: String)

    enum class Kind { Topic, Clip, Upload, Live, Other }

    val by: String get() = artists.joinToString(", ") { it.name }
}
