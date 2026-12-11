package gruvi.ui.kit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import gruvi.track.Art

private val corner = 3.dp
private val case = RoundedCornerShape(corner)
private val lit = Color(0x38FFFCF5)
private val dim = Color(0x8C000000)
private val soft = Color(0x1AFFFCF5)
private val haze = Color(0x0DFFFCF5)
private val edge = Color(0x29FFFCF5)
private val tilt = floatArrayOf(-4f, 2f, -1.5f, 3f)
private val lift = floatArrayOf(0f, -3f, -1f, -4f)

@Composable
fun Discs(
    arts: List<Art?>,
    size: Dp,
    modifier: Modifier = Modifier,
    stack: Boolean = false,
) {
    val step = if (stack) size * 0.74f else size + 3.dp
    Box(modifier) {
        arts.forEachIndexed { i, a ->
            Disc(a, size, Modifier.padding(start = step * i).zIndex((arts.size - i).toFloat()), i.takeIf { stack })
        }
    }
}

@Composable
private fun Disc(
    art: Art?,
    size: Dp,
    modifier: Modifier,
    turn: Int?,
) {
    Box(
        modifier
            .size(size)
            .graphicsLayer {
                shape = case
                clip = true
                shadowElevation = (if (turn == null) 6.dp else 10.dp).toPx()
                turn?.let {
                    rotationZ = tilt[it % tilt.size]
                    translationY = lift[it % lift.size].dp.toPx()
                }
            }.drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val hinge = Brush.horizontalGradient(0f to lit, 0.55f to dim, 1f to soft, endX = w * 0.07f)
                val shine = Brush.linearGradient(0f to lit, 0.3f to haze, 0.44f to Color.Transparent, end = Offset(w, h))
                val line = 1.dp.toPx()
                val round = CornerRadius(corner.toPx())
                onDrawWithContent {
                    drawContent()
                    drawRect(hinge, size = Size(w * 0.07f, h))
                    drawRect(shine)
                    drawRoundRect(edge, Offset(line / 2, line / 2), Size(w - line, h - line), round, Stroke(line))
                }
            },
    ) {
        Cover(art, size, round = 0.dp)
    }
}
