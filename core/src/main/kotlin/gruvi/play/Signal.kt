package gruvi.play

import gruvi.source.Fault
import gruvi.track.Track

sealed interface Signal {
    data class Next(val id: Track.Id) : Signal

    data object Resolve : Signal

    data object Load : Signal

    data object Play : Signal

    data object Pause : Signal

    data object Stop : Signal

    data object Tick : Signal

    data class Fail(val fault: Fault) : Signal
}
