package gruvi.tag

import gruvi.mix.Hint
import gruvi.taste.Profile
import gruvi.track.Artist

object Genres {
    private const val MIN = 10.0
    private const val KEEP = 6
    private const val RARE = 0.05
    private const val MAX = 6
    private val decade = Regex("^(\\d0s|\\d{4}s|\\d{4})$")
    private val junk =
        setOf(
            "seen live", "favorites", "favourites", "favorite", "favourite", "my favorite", "awesome", "love", "beautiful",
            "female vocalists", "male vocalists", "female vocalist", "male vocalist", "under 2000 listeners", "albums i own",
            "spotify", "good", "cool", "amazing", "best", "catchy", "sexy", "fun", "american", "british", "brazilian", "brasil",
            "brazil", "uk", "usa", "canadian", "australian", "german", "swedish", "japanese", "korean", "french", "english",
            "irish", "scottish", "all", "music", "rock n roll", "classic", "legend",
        )

    fun clean(tags: List<Tag>): List<Tag> =
        tags
            .map { it.copy(name = it.name.lowercase().trim()) }
            .filter { it.w >= MIN && it.name.length in 2..32 && it.name !in junk && !decade.matches(it.name) }
            .distinctBy { it.name }
            .take(KEEP)

    fun mine(p: Profile, labels: Map<Artist.Id, List<Tag>>): Map<String, Double> {
        val out = mutableMapOf<String, Double>()
        p.top(60).forEach { a -> labels[a].orEmpty().forEach { t -> out.merge(t.name, p.mass(a) * t.w / 100, Double::plus) } }
        return out
    }

    fun name(members: List<Artist.Id>, p: Profile, labels: Map<Artist.Id, List<Tag>>): String? =
        top(members.associateWith(p::mass), labels)

    fun top(weights: Map<Artist.Id, Double>, labels: Map<Artist.Id, List<Tag>>): String? {
        val score = mutableMapOf<String, Double>()
        val hits = mutableMapOf<String, Int>()
        weights.forEach { (a, w) ->
            labels[a].orEmpty().forEach { t ->
                score.merge(t.name, w * t.w / 100, Double::plus)
                hits.merge(t.name, 1, Int::plus)
            }
        }
        val need = if (weights.size == 1) 1 else 2
        return score.entries.filter { (hits[it.key] ?: 0) >= need }.maxByOrNull { it.value }?.key
    }

    fun suggest(p: Profile, hints: List<Hint>, labels: Map<Artist.Id, List<Tag>>): List<Genre> {
        val mine = mine(p, labels)
        val total = mine.values.sum().takeIf { it > 0 } ?: return emptyList()
        val score = mutableMapOf<String, Double>()
        val gate = mutableMapOf<String, Pair<Hint, Double>>()
        hints.forEach { h ->
            labels[h.artist.id].orEmpty().forEach { t ->
                if ((mine[t.name] ?: 0.0) / total >= RARE) return@forEach
                val s = h.score * t.w / 100
                score.merge(t.name, s, Double::plus)
                if (s > (gate[t.name]?.second ?: 0.0)) gate[t.name] = h to s
            }
        }
        return score.entries
            .sortedByDescending { it.value }
            .mapNotNull { (name, s) -> gate[name]?.first?.let { Genre(name, it.artist, it.because.firstOrNull(), s) } }
            .distinctBy { it.gate.id }
            .take(MAX)
    }
}
