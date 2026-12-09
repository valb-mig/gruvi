package gruvi.track

fun Track.feats(main: List<Artist>): List<Artist> {
    val ids = main.mapNotNull { it.id }
    val names = main.map { it.name.lowercase() }
    return artists.filter { a -> (a.id == null || a.id !in ids) && a.name.lowercase() !in names }
}
