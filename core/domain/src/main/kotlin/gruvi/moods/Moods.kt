package gruvi.moods

import gruvi.event.Event
import gruvi.tag.Labels
import gruvi.taste.History
import gruvi.taste.Moment
import gruvi.time.Clock
import gruvi.track.Artist
import gruvi.track.Track
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

data class Phase(
    val from: LocalDate,
    val to: LocalDate,
    val artists: List<Artist>,
    val songs: List<Track>,
    val ms: Long,
    val part: Moment.Part?,
    val genre: String?,
)

data class Recap(
    val year: Int,
    val month: Int,
    val ms: Long,
    val prev: Long?,
    val days: Int,
    val plays: Int,
    val artists: List<Pair<Artist, Int>>,
    val songs: List<Pair<Track, Int>>,
    val parts: Map<Moment.Part, Double>,
    val fresh: List<Artist>,
    val news: Int,
    val same: Double?,
    val rise: Artist?,
    val live: Boolean,
)

internal val listen = setOf(Event.Kind.Full, Event.Kind.Part, Event.Kind.Repeat)

internal val stop = setOf(Event.Kind.Full, Event.Kind.Part, Event.Kind.Skip)

internal fun Event.day(): LocalDate = Instant.ofEpochMilli(at).atOffset(ZoneOffset.ofTotalSeconds(off * 60)).toLocalDate()

internal fun Event.main(): Artist? = track?.artists?.firstOrNull { it.id != null }

class Moods(
    private val history: History,
    private val labels: Labels,
    private val clock: Clock,
) {
    suspend fun phases(): List<Phase> = Phases.of(events(), labels.all())

    suspend fun months(): List<Pair<Int, Int>> = Recaps.months(events())

    suspend fun recap(year: Int, month: Int): Recap? = Recaps.of(events(), year, month, today())

    suspend fun recaps(max: Int): List<Recap> {
        val all = events()
        val today = today()
        return Recaps.months(all).take(max).mapNotNull { (y, m) -> Recaps.of(all, y, m, today) }
    }

    private fun today(): LocalDate {
        val now = clock.now()
        return Instant.ofEpochMilli(now).atOffset(ZoneOffset.ofTotalSeconds(clock.off(now) * 60)).toLocalDate()
    }

    private suspend fun events() = history.events(clock.now() - SPAN)

    private companion object {
        const val SPAN = 2 * 365 * 86_400_000L
    }
}
