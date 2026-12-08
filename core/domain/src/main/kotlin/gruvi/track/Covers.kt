package gruvi.track

fun List<Track>.covers(n: Int = 4): List<Art> {
    val all = mapNotNull { t -> t.art?.let { (t.artists.firstOrNull()?.name ?: t.id.v) to it } }
    val varied = all.distinctBy { it.first }.map { it.second }
    return (varied + all.map { it.second }).distinct().take(n)
}
