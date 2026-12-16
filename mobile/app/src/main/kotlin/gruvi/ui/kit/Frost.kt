package gruvi.ui.kit

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.min

private const val W = 160f
private const val H = 120f

internal val rim = Color(0x52FFFCF5)
private val fill = Brush.verticalGradient(listOf(Color(0xFF2C2C2B), Color(0xFF121211)), 32f, 102f)
private val top = Brush.verticalGradient(listOf(Color(0x1AFFFCF5), Color.Transparent), 32f, 67f)

class Glow(
    at: Offset,
    color: Color,
    alpha: Float,
) {
    internal val brush = Brush.radialGradient(listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)), at, 58f)
}

class Scene(
    val glass: List<Path>,
    val glows: List<Glow>,
    val back: DrawScope.() -> Unit = {},
    val front: DrawScope.() -> Unit = {},
) {
    internal val shape: Path = glass.reduce { a, b -> Path.combine(PathOperation.Union, a, b) }
}

fun orb(
    x: Float,
    y: Float,
    r: Float,
) = Path().apply { addOval(Rect(Offset(x, y), r)) }

fun slab(
    l: Float,
    t: Float,
    r: Float,
    b: Float,
    round: Float,
) = Path().apply { addRoundRect(RoundRect(l, t, r, b, CornerRadius(round))) }

@Composable
fun Frost(
    scene: Scene,
    modifier: Modifier = Modifier,
) {
    Spacer(
        modifier.aspectRatio(W / H).drawBehind {
            val k = min(size.width / W, size.height / H)
            withTransform({
                translate((size.width - W * k) / 2, (size.height - H * k) / 2)
                scale(k, k, Offset.Zero)
            }) {
                scene.back(this)
                scene.glass.forEach {
                    drawPath(it, rim, style = Stroke(2.4f))
                    drawPath(it, fill)
                }
                clipPath(scene.shape) {
                    scene.glows.forEach { drawRect(it.brush, Offset.Zero, Size(W, H)) }
                    drawRect(top, Offset.Zero, Size(W, H))
                }
                scene.front(this)
            }
        },
    )
}
