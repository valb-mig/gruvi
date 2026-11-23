package gruvi.time

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.TemporalAdjusters

object Week {
    fun since(at: Long, off: Int, day: DayOfWeek): Long {
        val zone = ZoneOffset.ofTotalSeconds(off * 60)
        val date = Instant.ofEpochMilli(at).atOffset(zone).toLocalDate().with(TemporalAdjusters.previousOrSame(day))
        return date.atStartOfDay().toInstant(zone).toEpochMilli()
    }

    fun year(at: Long, off: Int): Pair<Int, Int> {
        val d = Instant.ofEpochMilli(at).atOffset(ZoneOffset.ofTotalSeconds(off * 60)).toLocalDate()
        return d.year to d.monthValue
    }
}
