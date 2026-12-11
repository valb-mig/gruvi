package gruvi.taste

import gruvi.event.Event
import gruvi.track.Artist
import java.time.Instant
import java.time.ZoneOffset

data class Moment(val part: Part, val day: Int) {
    enum class Part(val from: Int) { Dawn(0), Morning(6), Afternoon(12), Night(18) }

    val rest: Boolean get() = day >= 6

    fun near(o: Moment): Double =
        when {
            part == o.part && rest == o.rest -> 1.0
            part == o.part -> 0.5
            rest == o.rest && kotlin.math.abs(part.ordinal - o.part.ordinal) % 2 == 1 -> 0.3
            else -> 0.0
        }

    fun key(): String = "${part.name}|$day"

    companion object {
        fun of(at: Long, off: Int): Moment {
            val t = Instant.ofEpochMilli(at).atOffset(ZoneOffset.ofTotalSeconds(off * 60))
            return Moment(Part.entries.last { t.hour >= it.from }, t.dayOfWeek.value)
        }

        fun parse(key: String?): Moment? {
            val (p, d) = key?.split("|")?.takeIf { it.size == 2 } ?: return null
            return runCatching { Moment(Part.valueOf(p), d.toInt()) }.getOrNull()
        }

        fun affinity(events: List<Event>, m: Moment, at: Long): Map<Artist.Id, Double> {
            val out = mutableMapOf<Artist.Id, Double>()
            events.forEach { e ->
                val w = Profile.weight(e.kind)
                if (w <= 0.0) return@forEach
                val k = m.near(of(e.at, e.off))
                if (k == 0.0) return@forEach
                val id = e.track?.artists?.firstOrNull()?.id ?: return@forEach
                out.merge(id, w * k * Profile.decay(at - e.at, Profile.PHASE), Double::plus)
            }
            return out
        }
    }
}
