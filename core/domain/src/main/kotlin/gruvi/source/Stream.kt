package gruvi.source

data class Stream(
    val url: String,
    val fmt: Fmt,
    val until: Long? = null,
    val len: Long? = null,
    val headers: Map<String, String> = emptyMap(),
    val chunk: Long? = null,
    val hls: Boolean = false,
    val loud: Double? = null,
)

data class Fmt(
    val itag: Int,
    val codec: Codec,
    val kbps: Int,
    val client: String,
) {
    enum class Codec { Opus, Aac, Other }
}
