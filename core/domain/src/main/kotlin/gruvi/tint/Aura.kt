package gruvi.tint

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow

class Aura private constructor(
    val w: Int,
    val h: Int,
    val px: IntArray,
) {
    companion object {
        const val TINY = 6
        const val SIDE = 48

        fun of(
            covers: List<IntArray>,
            wide: Boolean = false,
        ): Aura? {
            val tiny = covers.filter { it.size == TINY * TINY }
            if (tiny.isEmpty()) return null
            val w = if (wide) SIDE * 2 else SIDE
            val h = SIDE
            val px = IntArray(w * h)
            val shift = (w - h) / (2.0 * (h - 1))
            for (y in 0 until h) {
                val fy = y / (h - 1.0)
                val rise = ((fy - 0.30) / 0.70).coerceIn(0.0, 1.0).pow(1.6)
                val reach = 0.22 + 0.30 * rise
                for (x in 0 until w) {
                    val fx = x / (w - 1.0)
                    val c = vivid(mix(tiny, fx, fy))
                    val sx = x / (h - 1.0) - shift - 0.5
                    val m = rise * exp(-(sx * sx) / (2 * reach * reach)) * 1.15
                    val core = exp(-((sx / 0.18).pow(2) + ((fy - 1.02) / 0.16).pow(2))) * 255 * 0.55
                    px[y * w + x] = argb(c[0] * m + core, c[1] * m + core, c[2] * m + core)
                }
            }
            return Aura(w, h, px)
        }

        private fun mix(
            tiny: List<IntArray>,
            fx: Double,
            fy: Double,
        ): DoubleArray {
            val out = DoubleArray(3)
            val u = fx * (tiny.size - 1)
            tiny.forEachIndexed { i, t ->
                val k = if (tiny.size == 1) 1.0 else (1 - abs(u - i)).coerceAtLeast(0.0)
                if (k == 0.0) return@forEachIndexed
                val s = sample(t, fx, fy)
                for (j in 0..2) out[j] += s[j] * k
            }
            return out
        }

        private fun sample(
            t: IntArray,
            fx: Double,
            fy: Double,
        ): DoubleArray {
            val gx = fx * (TINY - 1)
            val gy = fy * (TINY - 1)
            val x0 = gx.toInt().coerceAtMost(TINY - 2)
            val y0 = gy.toInt().coerceAtMost(TINY - 2)
            val ax = gx - x0
            val ay = gy - y0
            return DoubleArray(3) { j ->
                val sh = 16 - 8 * j
                fun at(
                    x: Int,
                    y: Int,
                ) = (t[y * TINY + x] shr sh and 0xFF).toDouble()
                val top = at(x0, y0) * (1 - ax) + at(x0 + 1, y0) * ax
                val bottom = at(x0, y0 + 1) * (1 - ax) + at(x0 + 1, y0 + 1) * ax
                top * (1 - ay) + bottom * ay
            }
        }

        private fun vivid(c: DoubleArray): DoubleArray {
            val m = c.average()
            return DoubleArray(3) { ((m + (c[it] - m) * 1.35) * 1.25).coerceIn(0.0, 255.0) }
        }

        private fun argb(
            r: Double,
            g: Double,
            b: Double,
        ): Int {
            fun byte(v: Double) = v.coerceIn(0.0, 255.0).toInt()
            return (0xFF shl 24) or (byte(r) shl 16) or (byte(g) shl 8) or byte(b)
        }
    }
}
