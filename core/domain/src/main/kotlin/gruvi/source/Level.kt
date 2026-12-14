package gruvi.source

import kotlin.math.pow

object Level {
    const val FLOOR = -12.0

    fun gain(loud: Double?): Double = (0.0 - (loud ?: 0.0)).coerceIn(FLOOR, 0.0)

    fun amp(db: Double): Double = 10.0.pow(db / 20)
}
