package gruvi.tint

object Grade {
    fun haze(
        px: IntArray,
        sat: Float,
        cap: Float,
    ): FloatArray {
        val light = if (px.isEmpty()) 1.0 else px.sumOf(::luma) / px.size
        return matrix(sat, minOf(cap, (0.3 / light.coerceAtLeast(0.01)).toFloat()))
    }

    private fun matrix(
        sat: Float,
        gain: Float,
    ): FloatArray {
        val r = 0.2126f * (1 - sat)
        val g = 0.7152f * (1 - sat)
        val b = 0.0722f * (1 - sat)
        return floatArrayOf(
            (r + sat) * gain, g * gain, b * gain, 0f, 0f,
            r * gain, (g + sat) * gain, b * gain, 0f, 0f,
            r * gain, g * gain, (b + sat) * gain, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    private fun luma(c: Int): Double = (0.2126 * ((c shr 16) and 0xFF) + 0.7152 * ((c shr 8) and 0xFF) + 0.0722 * (c and 0xFF)) / 255
}
