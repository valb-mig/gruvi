package gruvi.track

fun List<Artist>.faces(seen: List<Track>): List<Art> =
    mapNotNull { a -> a.art ?: seen.firstOrNull { t -> t.artists.any { it.id == a.id } }?.art }.distinct()
