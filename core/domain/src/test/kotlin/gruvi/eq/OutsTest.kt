package gruvi.eq

import gruvi.event.Ctx.Out
import kotlin.test.Test
import kotlin.test.assertEquals

class OutsTest {
    private val outs =
        Outs()
            .put(Out.Wired, Preset.Bass.curve)
            .put(Out.Speaker, Preset.Treble.curve)

    @Test
    fun eachOutputKeepsItsOwn() {
        assertEquals(Preset.Bass.curve, outs.of(Out.Wired))
        assertEquals(Preset.Treble.curve, outs.of(Out.Speaker))
    }

    @Test
    fun unsetOutputIsFlat() {
        assertEquals(Curve.Flat, outs.of(Out.Bluetooth))
    }

    @Test
    fun otherFollowsSpeaker() {
        assertEquals(Preset.Treble.curve, outs.of(Out.Other))
        assertEquals(Preset.Voice.curve, outs.put(Out.Other, Preset.Voice.curve).of(Out.Speaker))
    }
}
