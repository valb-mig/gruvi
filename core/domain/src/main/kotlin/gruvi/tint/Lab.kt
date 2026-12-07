package gruvi.tint

import kotlin.math.cbrt
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt

internal data class Lab(
    val l: Double,
    val a: Double,
    val b: Double,
) {
    val c: Double get() = hypot(a, b)

    fun fit(
        lo: Double,
        hi: Double,
        cap: Double,
    ): Lab {
        val k = if (c > cap) cap / c else 1.0
        return Lab(l.coerceIn(lo, hi), a * k, b * k)
    }

    fun argb(): Int {
        val l1 = (l + 0.3963377774 * a + 0.2158037573 * b).pow(3)
        val m1 = (l - 0.1055613458 * a - 0.0638541728 * b).pow(3)
        val s1 = (l - 0.0894841775 * a - 1.2914855480 * b).pow(3)
        val r = 4.0767416621 * l1 - 3.3077115913 * m1 + 0.2309699292 * s1
        val g = -1.2684380046 * l1 + 2.6097574011 * m1 - 0.3413193965 * s1
        val bl = -0.0041960863 * l1 - 0.7034186147 * m1 + 1.7076147010 * s1
        return (0xFF shl 24) or (byte(r) shl 16) or (byte(g) shl 8) or byte(bl)
    }

    companion object {
        fun of(argb: Int): Lab {
            val r = lin((argb shr 16) and 0xFF)
            val g = lin((argb shr 8) and 0xFF)
            val b = lin(argb and 0xFF)
            val l1 = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
            val m1 = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
            val s1 = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
            return Lab(
                0.2104542553 * l1 + 0.7936177850 * m1 - 0.0040720468 * s1,
                1.9779984951 * l1 - 2.4285922050 * m1 + 0.4505937099 * s1,
                0.0259040371 * l1 + 0.7827717662 * m1 - 0.8086757660 * s1,
            )
        }

        private fun lin(v: Int): Double {
            val c = v / 255.0
            return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }

        private fun byte(v: Double): Int {
            val c = v.coerceIn(0.0, 1.0)
            val s = if (c <= 0.0031308) 12.92 * c else 1.055 * c.pow(1 / 2.4) - 0.055
            return (s * 255).roundToInt().coerceIn(0, 255)
        }
    }
}
