package gruvi.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import gruvi.jvm.qr.Qr
import kotlin.math.floor

private const val QUIET = 4

@Composable
fun Code(
    qr: Qr,
    modifier: Modifier = Modifier,
) {
    Spacer(
        modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(Radius.l))
            .background(Color.White)
            .drawWithCache {
                val n = qr.size + QUIET * 2
                val cell = floor(size.minDimension / n).coerceAtLeast(1f)
                val o = Offset((size.width - cell * qr.size) / 2, (size.height - cell * qr.size) / 2)
                val path = Path()
                for (y in 0 until qr.size) {
                    var x = 0
                    while (x < qr.size) {
                        if (!qr[x, y]) {
                            x++
                            continue
                        }
                        val start = x
                        while (x < qr.size && qr[x, y]) x++
                        path.addRect(Rect(o + Offset(start * cell, y * cell), Size((x - start) * cell, cell)))
                    }
                }
                onDrawBehind { drawPath(path, Color.Black) }
            },
    )
}
