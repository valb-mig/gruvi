package gruvi.jvm.qr

import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder

class Qr private constructor(
    val size: Int,
    private val bits: BooleanArray,
) {
    operator fun get(
        x: Int,
        y: Int,
    ): Boolean = bits[y * size + x]

    companion object {
        fun of(text: String): Qr? =
            runCatching {
                val m = Encoder.encode(text, ErrorCorrectionLevel.L).matrix
                Qr(m.width, BooleanArray(m.width * m.height) { m.get(it % m.width, it / m.width).toInt() == 1 })
            }.getOrNull()
    }
}
