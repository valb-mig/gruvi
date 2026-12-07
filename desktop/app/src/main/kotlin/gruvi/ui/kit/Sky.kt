package gruvi.ui.kit

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import gruvi.taste.Moment
import kotlin.math.cos
import kotlin.math.sin

private const val W = 160f
private const val H = 120f

private val rise = Color(0xFFFFC46B) to Color(0xFFEE7426)
private val noon = Color(0xFFFFE59A) to Color(0xFFF2A31F)
private val blue = Color(0xFF6CBBFF) to Color(0xFF1C6BE3)
private val rim = Color(0x52FFFCF5)
private val shine = Color(0x1AFFFCF5)

private sealed interface Body {
    data class Sun(
        val c: Offset,
        val r: Float,
        val tone: Pair<Color, Color>,
    ) : Body

    data class Moon(
        val c: Offset,
        val r: Float,
    ) : Body
}

private data class Star(
    val c: Offset,
    val r: Float,
    val turn: Float,
)

private data class Glow(
    val c: Offset,
    val color: Color,
    val alpha: Float,
)

private data class Scene(
    val back: List<Body>,
    val stars: List<Star>,
    val glows: List<Glow>,
)

private fun scene(part: Moment.Part?): Scene =
    when (part) {
        Moment.Part.Morning ->
            Scene(listOf(Body.Sun(Offset(112f, 52f), 26f, rise)), emptyList(), listOf(Glow(Offset(110f, 60f), Color(0xFFF08A3A), 0.75f)))
        Moment.Part.Afternoon ->
            Scene(listOf(Body.Sun(Offset(76f, 40f), 31f, noon)), emptyList(), listOf(Glow(Offset(76f, 54f), Color(0xFFF5B238), 0.70f)))
        Moment.Part.Night, Moment.Part.Dawn ->
            Scene(
                listOf(Body.Moon(Offset(112f, 42f), 23f)),
                listOf(Star(Offset(30f, 96f), 10f, -80f), Star(Offset(140f, 74f), 8f, -100f)),
                listOf(Glow(Offset(108f, 62f), Color(0xFF2F86F2), 0.75f)),
            )
        null ->
            Scene(
                listOf(Body.Sun(Offset(40f, 50f), 22f, rise), Body.Moon(Offset(124f, 44f), 19f)),
                listOf(Star(Offset(142f, 86f), 7f, -95f)),
                listOf(Glow(Offset(44f, 66f), Color(0xFFF08A3A), 0.70f), Glow(Offset(118f, 64f), Color(0xFF2F86F2), 0.70f)),
            )
    }

private fun circle(
    c: Offset,
    r: Float,
) = Path().apply { addOval(Rect(c, r)) }

private val cloud: Path =
    Path.combine(
        PathOperation.Union,
        Path.combine(
            PathOperation.Union,
            Path().apply {
                addRoundRect(RoundRect(22f, 62f, 134f, 102f, CornerRadius(20f)))
            },
            circle(Offset(62f, 62f), 30f),
        ),
        circle(Offset(100f, 66f), 22f),
    )

private fun Star.path() =
    Path().apply {
        for (i in 0 until 10) {
            val k = if (i % 2 == 0) r else r * 0.48f
            val a = Math.toRadians((turn + i * 36).toDouble())
            val p = Offset(c.x + k * cos(a).toFloat(), c.y + k * sin(a).toFloat())
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        close()
    }

private fun span(
    c: Offset,
    r: Float,
) = Brush.linearGradient(listOf(blue.first, blue.second), Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r))

private fun DrawScope.body(b: Body) {
    when (b) {
        is Body.Sun ->
            drawCircle(
                Brush.radialGradient(listOf(b.tone.first, b.tone.second), Offset(b.c.x - 0.24f * b.r, b.c.y - 0.36f * b.r), 1.5f * b.r),
                b.r,
                b.c,
            )
        is Body.Moon -> {
            val cut = circle(Offset(b.c.x - 0.5f * b.r, b.c.y - 0.38f * b.r), 0.92f * b.r)
            drawPath(Path.combine(PathOperation.Difference, circle(b.c, b.r), cut), span(b.c, b.r))
        }
    }
}

@Composable
fun Sky(
    part: Moment.Part?,
    modifier: Modifier = Modifier,
) {
    Spacer(
        modifier.aspectRatio(W / H).drawWithCache {
            val s = scene(part)
            val stars = s.stars.map { it.path() to span(it.c, it.r) }
            val fill = Brush.verticalGradient(listOf(Color(0xFF2C2C2B), Color(0xFF121211)), 32f, 102f)
            val top = Brush.verticalGradient(listOf(shine, Color.Transparent), 32f, 67f)
            val glows = s.glows.map { Brush.radialGradient(listOf(it.color.copy(alpha = it.alpha), it.color.copy(alpha = 0f)), it.c, 58f) }
            onDrawBehind {
                scale(size.width / W, size.height / H, Offset.Zero) {
                    s.back.forEach { body(it) }
                    drawPath(cloud, rim, style = Stroke(2.4f))
                    drawPath(cloud, fill)
                    clipPath(cloud) {
                        glows.forEach { drawRect(it, Offset.Zero, Size(W, H)) }
                        drawRect(top, Offset.Zero, Size(W, H))
                    }
                    stars.forEach { (p, b) ->
                        drawPath(p, b)
                        drawPath(p, b, style = Stroke(2.2f, join = StrokeJoin.Round))
                    }
                }
            }
        },
    )
}
