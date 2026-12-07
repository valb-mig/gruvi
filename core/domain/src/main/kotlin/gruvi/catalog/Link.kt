package gruvi.catalog

import gruvi.track.Track

object Link {
    private val video = Regex("(?:youtube\\.com/(?:watch\\?(?:[^ ]*&)?v=|shorts/|live/|embed/)|youtu\\.be/)([A-Za-z0-9_-]{11})")

    fun id(text: String): Track.Id? = video.find(text.trim())?.groupValues?.get(1)?.let(Track::Id)
}
