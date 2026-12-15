package gruvi.update

enum class Channel(
    private val prefix: String,
) {
    Phone("v"),
    Pc("desktop-v"),
    ;

    fun version(r: Release): Version? = r.tag.takeIf { it.startsWith(prefix) }?.removePrefix(prefix)?.let(Version::of)

    fun newer(
        all: List<Release>,
        now: Version,
    ): Release? =
        all
            .mapNotNull { r -> version(r)?.takeIf { it > now }?.let { it to r } }
            .maxByOrNull { it.first }
            ?.second
}
