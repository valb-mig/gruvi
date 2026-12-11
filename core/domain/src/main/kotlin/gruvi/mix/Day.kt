package gruvi.mix

import gruvi.taste.Moment

object Day {
    val parts = listOf(Moment.Part.Morning, Moment.Part.Afternoon, Moment.Part.Night)

    private const val EACH = 15

    fun now(
        at: Long,
        off: Int,
    ): Moment {
        val m = Moment.of(at, off)
        return if (m.part == Moment.Part.Dawn) Moment(Moment.Part.Night, (m.day + 5) % 7 + 1) else m
    }

    fun span(p: Moment.Part): Pair<Int, Int> = p.from to parts[(parts.indexOf(p) + 1) % parts.size].from

    fun today(
        at: Long,
        off: Int,
    ): List<Moment> = now(at, off).let { n -> parts.map { Moment(it, n.day) } }

    fun main(
        parts: List<Mix>,
        at: Long,
    ): Mix? =
        parts
            .flatMap { it.items.take(EACH) }
            .distinctBy { it.track.id }
            .takeIf { it.isNotEmpty() }
            ?.let { Mix("day", Mix.Kind.Day, parts.mapNotNull { p -> p.seeds.firstOrNull() }.distinct(), it, at) }
}
