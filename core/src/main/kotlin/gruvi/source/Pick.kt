package gruvi.source

import gruvi.track.Track
import gruvi.track.Track.Kind
import gruvi.track.bare
import kotlin.math.abs
import kotlin.math.max

object Pick {
    private val order = listOf(Kind.Topic, Kind.Clip, Kind.Other, Kind.Upload, Kind.Live)
    private const val WORD = "[\\p{L}\\p{M}\\p{N}_]"
    private val marks =
        listOf(
            "sped up",
            "speed up",
            "slowed",
            "reverb",
            "nightcore",
            "8d",
            "karaoke",
            "instrumental",
            "cover",
            "remix",
            "live",
            "ao vivo",
            "acoustic",
            "acústico",
            "bass boosted",
            "extended",
            "1 hour",
            "loop",
        ).map { it to Regex("(?<!$WORD)${Regex.escape(it)}(?!$WORD)", RegexOption.IGNORE_CASE) }
    private val junk = Regex("[^\\p{L}\\p{N} ]")
    private val space = Regex("\\s+")

    fun best(t: Track, alts: List<Track>): Track =
        if (t.kind == Kind.Topic) t else rank(t, alts).firstOrNull { it.kind == Kind.Topic } ?: t

    fun rank(t: Track, alts: List<Track>): List<Track> =
        (listOf(t) + alts)
            .distinctBy { it.id }
            .filter { same(t, it) }
            .sortedBy { order.indexOf(it.kind) }

    fun same(a: Track, b: Track): Boolean {
        if (a.id == b.id) return true
        val names = (a.artists + b.artists).map { it.name }.distinct()
        return core(a, names) == core(b, names) && shared(a, b) && marks(a) == marks(b) && close(a.ms, b.ms)
    }

    private fun core(t: Track, names: List<String>): String {
        var s = bare(t.title)
        names.forEach { n -> s = s.replace(Regex("(?i)^\\s*${Regex.escape(n)}\\s*[-–—:]\\s*"), "") }
        return flat(s)
    }

    private fun flat(s: String) =
        s
            .lowercase()
            .replace(junk, " ")
            .replace(space, " ")
            .trim()

    private fun shared(a: Track, b: Track): Boolean {
        val x = a.artists.map { flat(it.name) }.toSet()
        val y = b.artists.map { flat(it.name) }.toSet()
        if (x.intersect(y).isNotEmpty()) return true
        val ta = flat(a.title)
        val tb = flat(b.title)
        return x.any { it.isNotEmpty() && tb.contains(it) } || y.any { it.isNotEmpty() && ta.contains(it) }
    }

    private fun marks(t: Track) = marks.filter { (_, r) -> r.containsMatchIn(t.title) }.map { it.first }.toSet()

    private fun close(a: Long?, b: Long?): Boolean {
        if (a == null || b == null) return true
        return abs(a - b) <= max(15_000L, (max(a, b) * 0.2).toLong())
    }
}
