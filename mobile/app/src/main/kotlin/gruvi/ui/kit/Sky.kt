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
import androidx.compose.ui.graphics.drawscope.withTransform
import gruvi.taste.Moment
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val VW = 160f
private const val VH = 120f

private val dawn = Color(0xFFFFC46B) to Color(0xFFEE7426)
private val noon = Color(0xFFFFE59A) to Color(0xFFF2A31F)
private val moon = Color(0xFF6CBBFF) to Color(0xFF1C6BE3)
private val warm = Color(0xFFF08A3A)
private val gold = Color(0xFFF5B238)
private val blue = Color(0xFF2F86F2)

private sealed interface Light {
    data class Sun(
        val x: Float,
        val y: Float,
        val r: Float,
        val c: Pair<Color, Color>,
    ) : Light

    data class Moon(
        val x: Float,
        val y: Float,
        val r: Float,
    ) : Light
}

private data class Glow(
    val x: Float,
    val y: Float,
    val c: Color,
    val a: Float,
)

private data class Star(
    val x: Float,
    val y: Float,
    val r: Float,
    val rot: Float,
)

private data class Scene(
    val back: List<Light>,
    val stars: List<Star>,
    val glows: List<Glow>,
)

private val scenes =
    mapOf(
        Moment.Part.Morning to Scene(listOf(Light.Sun(112f, 52f, 26f, dawn)), emptyList(), listOf(Glow(110f, 60f, warm, 0.75f))),
        Moment.Part.Afternoon to Scene(listOf(Light.Sun(76f, 40f, 31f, noon)), emptyList(), listOf(Glow(76f, 54f, gold, 0.70f))),
        Moment.Part.Night to
            Scene(
                listOf(Light.Moon(112f, 42f, 23f)),
                listOf(Star(30f, 96f, 10f, -80f), Star(140f, 74f, 8f, -100f)),
                listOf(Glow(108f, 62f, blue, 0.75f)),
            ),
    )

private val day =
    Scene(
        listOf(Light.Sun(40f, 50f, 22f, dawn), Light.Moon(124f, 44f, 19f)),
        listOf(Star(142f, 86f, 7f, -95f)),
        listOf(Glow(44f, 66f, warm, 0.70f), Glow(118f, 64f, blue, 0.70f)),
    )

fun light(part: Moment.Part?): Color =
    when (part) {
        Moment.Part.Morning -> warm.copy(alpha = 0.42f)
        Moment.Part.Afternoon -> gold.copy(alpha = 0.36f)
        else -> blue.copy(alpha = 0.42f)
    }

private fun circle(
    x: Float,
    y: Float,
    r: Float,
) = Path().apply { addOval(Rect(Offset(x, y), r)) }

private fun star(s: Star) =
    Path().apply {
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) s.r else s.r * 0.48f
            val a = Math.toRadians((s.rot + i * 36).toDouble())
            val p = Offset(s.x + r * cos(a).toFloat(), s.y + r * sin(a).toFloat())
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        close()
    }

private fun blue(
    x: Float,
    y: Float,
    r: Float,
) = Brush.linearGradient(listOf(moon.first, moon.second), Offset(x - r, y - r), Offset(x + r, y + r))

@Composable
fun Sky(
    part: Moment.Part?,
    modifier: Modifier = Modifier,
) {
    val scene = scenes[if (part == Moment.Part.Dawn) Moment.Part.Night else part] ?: day
    Spacer(
        modifier
            .aspectRatio(VW / VH)
            .drawWithCache {
                val cloud =
                    Path.combine(
                        PathOperation.Union,
                        Path.combine(
                            PathOperation.Union,
                            Path().apply { addRoundRect(RoundRect(22f, 62f, 134f, 102f, CornerRadius(20f))) },
                            circle(62f, 62f, 30f),
                        ),
                        circle(100f, 66f, 22f),
                    )
                val fill = Brush.verticalGradient(listOf(Color(0xFF2C2C2B), Color(0xFF121211)), 32f, 102f)
                val top = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent), 32f, 67f)
                val rim = Color(0xFFFFFCF5).copy(alpha = 0.32f)
                val glows = scene.glows.map {
                    Brush.radialGradient(listOf(it.c.copy(alpha = it.a), it.c.copy(alpha = 0f)), Offset(it.x, it.y), 58f)
                }
                val stars = scene.stars.map { star(it) to blue(it.x, it.y, it.r) }
                val k = min(size.width / VW, size.height / VH)
                val dx = (size.width - VW * k) / 2
                val dy = (size.height - VH * k) / 2
                onDrawBehind {
                    withTransform({
                        translate(dx, dy)
                        scale(k, k, Offset.Zero)
                    }) {
                        scene.back.forEach { back(it) }
                        drawPath(cloud, rim, style = Stroke(2.4f))
                        drawPath(cloud, fill)
                        clipPath(cloud) {
                            glows.forEach { drawRect(it, Offset.Zero, Size(VW, VH)) }
                            drawRect(top, Offset.Zero, Size(VW, VH))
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

private fun DrawScope.back(l: Light) {
    when (l) {
        is Light.Sun ->
            drawCircle(
                Brush.radialGradient(listOf(l.c.first, l.c.second), Offset(l.x - 0.24f * l.r, l.y - 0.36f * l.r), 1.5f * l.r),
                l.r,
                Offset(l.x, l.y),
            )
        is Light.Moon -> {
            val p = Path.combine(PathOperation.Difference, circle(l.x, l.y, l.r), circle(l.x - 0.5f * l.r, l.y - 0.38f * l.r, 0.92f * l.r))
            drawPath(p, blue(l.x, l.y, l.r))
        }
    }
}
