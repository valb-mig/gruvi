package gruvi.play

import gruvi.source.Fault
import gruvi.source.Fault.Kind

enum class Step {
    Refresh,
    Switch,
    Mint,
    Wait,
    Alt,
    Give,
    ;

    companion object {
        fun of(f: Fault): Step =
            when (f.kind) {
                Kind.Forbidden -> Switch
                Kind.Expired -> Refresh
                Kind.Token -> Mint
                Kind.Network -> Wait
                Kind.Unplayable -> Alt
                Kind.Decode -> Switch
                Kind.Stall -> Refresh
                Kind.Unknown -> Refresh
            }
    }
}

data class Budget(
    val max: Int = 3,
    val window: Long = 30_000,
)
