package gruvi.track

fun List<Track>.acts(n: Int = 4): List<Pair<Artist, List<Track>>> =
    mapNotNull { t -> t.artists.firstOrNull()?.let { it to t } }
        .groupBy({ it.first.id?.v ?: it.first.name }, { it })
        .values
        .map { pairs -> pairs.first().first to pairs.map { it.second } }
        .sortedByDescending { it.second.size }
        .take(n)
