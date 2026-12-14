package gruvi.eq

import kotlin.math.abs
import kotlin.math.ln

data class Curve(
    val gains: List<Int>,
) {
    val flat: Boolean get() = gains.all { it == 0 }

    val pre: Int get() = -maxOf(0, gains.maxOrNull() ?: 0)

    val preset: Preset? get() = Preset.entries.firstOrNull { it.curve == this }

    fun set(
        band: Int,
        db: Int,
    ): Curve = Curve(gains.mapIndexed { i, g -> if (i == band) db.coerceIn(MIN, MAX) else g })

    fun at(freq: Int): Int = gains[hz.indices.minBy { abs(ln(hz[it].toDouble() / freq)) }]

    fun text(): String? = gains.takeUnless { flat }?.joinToString(",")

    companion object {
        val hz = listOf(60, 230, 910, 3_600, 14_000)
        const val MIN = -12
        const val MAX = 12
        val Flat = of(0, 0, 0, 0, 0)

        fun of(vararg db: Int): Curve = Curve(hz.indices.map { (db.getOrNull(it) ?: 0).coerceIn(MIN, MAX) })

        fun parse(s: String?): Curve =
            s
                ?.split(',')
                ?.mapNotNull { it.trim().toIntOrNull() }
                ?.takeIf { it.size == hz.size }
                ?.let { of(*it.toIntArray()) }
                ?: Flat
    }
}
