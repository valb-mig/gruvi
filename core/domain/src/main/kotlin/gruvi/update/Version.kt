package gruvi.update

data class Version(
    val major: Int,
    val minor: Int,
    val patch: Int,
) : Comparable<Version> {
    override fun compareTo(other: Version) = compareValuesBy(this, other, Version::major, Version::minor, Version::patch)

    override fun toString() = "$major.$minor.$patch"

    companion object {
        fun of(s: String): Version? {
            val p = s.trim().split('.').map { it.toIntOrNull() ?: return null }
            if (p.size != 3) return null
            return Version(p[0], p[1], p[2])
        }
    }
}
