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
                val cell = size.width / (qr.size + QUIET * 2)
                val path =
                    Path().apply {
                        for (y in 0 until qr.size) {
                            for (x in 0 until qr.size) {
                                if (qr[x, y]) addRect(Rect(Offset((x + QUIET) * cell, (y + QUIET) * cell), Size(cell, cell)))
                            }
                        }
                    }
                onDrawBehind { drawPath(path, Color.Black) }
            },
    )
}
