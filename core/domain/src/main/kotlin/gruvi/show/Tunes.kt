package gruvi.show

import gruvi.event.Event
import gruvi.taste.History
import gruvi.track.Track

class Tunes(
    private val all: History,
) : History {
    override suspend fun events(since: Long): List<Event> = all.events(since).filterNot { it.track?.let(Show::of) == true }

    override suspend fun kept(): List<Track> = all.kept().filterNot(Show::of)
}
