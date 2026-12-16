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
import kotlin.math.hypot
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

fun union(vararg p: Path) = p.reduce { a, b -> Path.combine(PathOperation.Union, a, b) }

fun sparkle(
    x: Float,
    y: Float,
    r: Float,
) = Path().apply {
    val k = r * 0.22f
    val n = k * 0.4f
    moveTo(x, y - r)
    cubicTo(x + n, y - k, x + k, y - n, x + r, y)
    cubicTo(x + k, y + n, x + n, y + k, x, y + r)
    cubicTo(x - n, y + k, x - k, y + n, x - r, y)
    cubicTo(x - k, y - n, x - n, y - k, x, y - r)
    close()
}

fun heart(
    x: Float,
    y: Float,
    s: Float,
) = Path().apply {
    fun px(v: Float) = x + v * s

    fun py(v: Float) = y + v * s
    moveTo(px(0f), py(-0.55f))
    cubicTo(px(0f), py(-0.9f), px(-0.35f), py(-1.05f), px(-0.6f), py(-1f))
    cubicTo(px(-0.95f), py(-0.92f), px(-1.1f), py(-0.55f), px(-1f), py(-0.2f))
    cubicTo(px(-0.85f), py(0.3f), px(-0.2f), py(0.7f), px(0f), py(0.95f))
    cubicTo(px(0.2f), py(0.7f), px(0.85f), py(0.3f), px(1f), py(-0.2f))
    cubicTo(px(1.1f), py(-0.55f), px(0.95f), py(-0.92f), px(0.6f), py(-1f))
    cubicTo(px(0.35f), py(-1.05f), px(0f), py(-0.9f), px(0f), py(-0.55f))
    close()
}

fun stadium(
    a: Offset,
    b: Offset,
    r: Float,
): Path {
    val d = b - a
    val len = hypot(d.x, d.y)
    val n = Offset(-d.y / len * r, d.x / len * r)
    val body =
        Path().apply {
            moveTo((a + n).x, (a + n).y)
            lineTo((b + n).x, (b + n).y)
            lineTo((b - n).x, (b - n).y)
            lineTo((a - n).x, (a - n).y)
            close()
        }
    return union(orb(a.x, a.y, r), orb(b.x, b.y, r), body)
}
