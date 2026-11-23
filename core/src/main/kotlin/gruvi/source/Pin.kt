package gruvi.source

import gruvi.track.Track

data class Pin(val src: Track, val by: By) {
    enum class By { User, Auto }
}

interface Pins {
    suspend fun get(id: Track.Id): Pin?

    suspend fun set(id: Track.Id, pin: Pin?)
}
