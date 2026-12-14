package gruvi.eq

import gruvi.event.Ctx.Out

data class Outs(
    private val by: Map<Out, Curve> = emptyMap(),
) {
    fun of(out: Out): Curve = by[slot(out)] ?: Curve.Flat

    fun put(
        out: Out,
        c: Curve,
    ): Outs = Outs(by + (slot(out) to c))

    companion object {
        val slots = listOf(Out.Speaker, Out.Wired, Out.Bluetooth)

        fun slot(out: Out): Out = if (out in slots) out else Out.Speaker
    }
}
