package gruvi.play

import gruvi.source.Fault

sealed interface State {
    data object Idle : State

    data class Resolving(val since: Long) : State

    data class Loading(val since: Long) : State

    data object Playing : State

    data object Paused : State

    data class Stalled(val since: Long) : State

    data class Recovering(val fault: Fault, val step: Step, val n: Int, val max: Int) : State

    data class Dead(val fault: Fault) : State
}
