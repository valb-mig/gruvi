package gruvi.ui.kit

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import gruvi.taste.Moment
import kotlin.math.cos
import kotlin.math.sin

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

private data class Star(
    val x: Float,
    val y: Float,
    val r: Float,
    val rot: Float,
)

private val cloud: Path =
    Path.combine(
        PathOperation.Union,
        Path.combine(PathOperation.Union, slab(22f, 62f, 134f, 102f, 20f), orb(62f, 62f, 30f)),
        orb(100f, 66f, 22f),
    )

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

private fun DrawScope.back(l: Light) {
    when (l) {
        is Light.Sun ->
            drawCircle(
                Brush.radialGradient(listOf(l.c.first, l.c.second), Offset(l.x - 0.24f * l.r, l.y - 0.36f * l.r), 1.5f * l.r),
                l.r,
                Offset(l.x, l.y),
            )
        is Light.Moon -> {
            val p = Path.combine(PathOperation.Difference, orb(l.x, l.y, l.r), orb(l.x - 0.5f * l.r, l.y - 0.38f * l.r, 0.92f * l.r))
            drawPath(p, blue(l.x, l.y, l.r))
        }
    }
}

private fun scene(
    lights: List<Light>,
    stars: List<Star>,
    glows: List<Glow>,
): Scene {
    val lit = stars.map { star(it) to blue(it.x, it.y, it.r) }
    return Scene(
        listOf(cloud),
        glows,
        back = { lights.forEach { back(it) } },
        front = {
            lit.forEach { (p, b) ->
                drawPath(p, b)
                drawPath(p, b, style = Stroke(2.2f, join = StrokeJoin.Round))
            }
        },
    )
}

private val scenes =
    mapOf(
        Moment.Part.Morning to scene(listOf(Light.Sun(112f, 52f, 26f, dawn)), emptyList(), listOf(Glow(Offset(110f, 60f), warm, 0.75f))),
        Moment.Part.Afternoon to scene(listOf(Light.Sun(76f, 40f, 31f, noon)), emptyList(), listOf(Glow(Offset(76f, 54f), gold, 0.70f))),
        Moment.Part.Night to
            scene(
                listOf(Light.Moon(112f, 42f, 23f)),
                listOf(Star(30f, 96f, 10f, -80f), Star(140f, 74f, 8f, -100f)),
                listOf(Glow(Offset(108f, 62f), blue, 0.75f)),
            ),
    )

private val day =
    scene(
        listOf(Light.Sun(40f, 50f, 22f, dawn), Light.Moon(124f, 44f, 19f)),
        listOf(Star(142f, 86f, 7f, -95f)),
        listOf(Glow(Offset(44f, 66f), warm, 0.70f), Glow(Offset(118f, 64f), blue, 0.70f)),
    )

fun light(part: Moment.Part?): Color =
    when (part) {
        Moment.Part.Morning -> warm.copy(alpha = 0.42f)
        Moment.Part.Afternoon -> gold.copy(alpha = 0.36f)
        else -> blue.copy(alpha = 0.42f)
    }

@Composable
fun Sky(
    part: Moment.Part?,
    modifier: Modifier = Modifier,
) = Frost(scenes[if (part == Moment.Part.Dawn) Moment.Part.Night else part] ?: day, modifier)
