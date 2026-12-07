package gruvi.share

import gruvi.taste.Profile
import gruvi.track.Artist

private const val SHARE = 0.3

fun Profile.with(guests: List<Guest>): Profile {
    if (guests.isEmpty()) return this
    val top = phase.values.maxOrNull()?.takeIf { it > 0 } ?: 1.0
    val mixed = phase.toMutableMap()
    val known = who.toMutableMap<Artist.Id, Artist>()
    guests.forEach { g ->
        g.artists.forEach { (a, w) ->
            val id = a.id ?: return@forEach
            if (id in banned) return@forEach
            mixed.merge(id, w * top * SHARE, Double::plus)
            known.putIfAbsent(id, a)
        }
    }
    return copy(phase = mixed, who = known)
}
