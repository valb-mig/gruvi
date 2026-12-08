package gruvi.tint

class Dither private constructor(
    val side: Int,
    val px: IntArray,
) {
    companion object {
        private const val SPREAD = 64.0
        private const val BLACK = 0xFF000000.toInt()

        private val bayer =
            intArrayOf(
                0, 32, 8, 40, 2, 34, 10, 42,
                48, 16, 56, 24, 50, 18, 58, 26,
                12, 44, 4, 36, 14, 46, 6, 38,
                60, 28, 52, 20, 62, 30, 54, 22,
                3, 35, 11, 43, 1, 33, 9, 41,
                51, 19, 59, 27, 49, 17, 57, 25,
                15, 47, 7, 39, 13, 45, 5, 37,
                63, 31, 55, 23, 61, 29, 53, 21,
            )

        fun of(
            src: IntArray,
            n: Int,
            side: Int,
        ): Dither? {
            if (n < 2 || side < 1 || src.size != n * n) return null
            val pal = Tint.groups(src.map(Lab::of)).map { it.first.argb() } + BLACK
            val rgb = DoubleArray(3)
            val px =
                IntArray(side * side) { i ->
                    val x = i % side
                    val y = i / side
                    sample(src, n, (x + 0.5) / side, (y + 0.5) / side, rgb)
                    val t = ((bayer[(y % 8) * 8 + x % 8] + 0.5) / 64 - 0.5) * SPREAD
                    nearest(pal, rgb[0] + t, rgb[1] + t, rgb[2] + t)
                }
            return Dither(side, px)
        }

        private fun sample(
            src: IntArray,
            n: Int,
            fx: Double,
            fy: Double,
            out: DoubleArray,
        ) {
            val gx = (fx * n - 0.5).coerceIn(0.0, n - 1.0)
            val gy = (fy * n - 0.5).coerceIn(0.0, n - 1.0)
            val x0 = gx.toInt().coerceAtMost(n - 2)
            val y0 = gy.toInt().coerceAtMost(n - 2)
            val ax = gx - x0
            val ay = gy - y0
            out.fill(0.0)
            add(src[y0 * n + x0], (1 - ax) * (1 - ay), out)
            add(src[y0 * n + x0 + 1], ax * (1 - ay), out)
            add(src[(y0 + 1) * n + x0], (1 - ax) * ay, out)
            add(src[(y0 + 1) * n + x0 + 1], ax * ay, out)
        }

        private fun add(
            c: Int,
            w: Double,
            out: DoubleArray,
        ) {
            out[0] += (c shr 16 and 0xFF) * w
            out[1] += (c shr 8 and 0xFF) * w
            out[2] += (c and 0xFF) * w
        }

        private fun nearest(
            pal: List<Int>,
            r: Double,
            g: Double,
            b: Double,
        ): Int =
            pal.minBy { c ->
                val dr = r - (c shr 16 and 0xFF)
                val dg = g - (c shr 8 and 0xFF)
                val db = b - (c and 0xFF)
                dr * dr + dg * dg + db * db
            }
    }
}
