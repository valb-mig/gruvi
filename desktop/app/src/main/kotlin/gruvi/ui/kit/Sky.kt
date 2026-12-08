package gruvi.ui.kit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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

private val rise = Color(0xFFFFC46B) to Color(0xFFEE7426)
private val noon = Color(0xFFFFE59A) to Color(0xFFF2A31F)
private val blue = Color(0xFF6CBBFF) to Color(0xFF1C6BE3)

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

private val cloud: Path =
    Path.combine(
        PathOperation.Union,
        Path.combine(PathOperation.Union, slab(22f, 62f, 134f, 102f, 20f), orb(62f, 62f, 30f)),
        orb(100f, 66f, 22f),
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
            val cut = orb(b.c.x - 0.5f * b.r, b.c.y - 0.38f * b.r, 0.92f * b.r)
            drawPath(Path.combine(PathOperation.Difference, orb(b.c.x, b.c.y, b.r), cut), span(b.c, b.r))
        }
    }
}

private fun scene(
    back: List<Body>,
    stars: List<Star>,
    glows: List<Glow>,
): Scene {
    val lit = stars.map { it.path() to span(it.c, it.r) }
    return Scene(
        listOf(cloud),
        glows,
        back = { back.forEach { body(it) } },
        front = {
            lit.forEach { (p, b) ->
                drawPath(p, b)
                drawPath(p, b, style = Stroke(2.2f, join = StrokeJoin.Round))
            }
        },
    )
}

private fun scene(part: Moment.Part?): Scene =
    when (part) {
        Moment.Part.Morning ->
            scene(listOf(Body.Sun(Offset(112f, 52f), 26f, rise)), emptyList(), listOf(Glow(Offset(110f, 60f), Color(0xFFF08A3A), 0.75f)))
        Moment.Part.Afternoon ->
            scene(listOf(Body.Sun(Offset(76f, 40f), 31f, noon)), emptyList(), listOf(Glow(Offset(76f, 54f), Color(0xFFF5B238), 0.70f)))
        Moment.Part.Night, Moment.Part.Dawn ->
            scene(
                listOf(Body.Moon(Offset(112f, 42f), 23f)),
                listOf(Star(Offset(30f, 96f), 10f, -80f), Star(Offset(140f, 74f), 8f, -100f)),
                listOf(Glow(Offset(108f, 62f), Color(0xFF2F86F2), 0.75f)),
            )
        null ->
            scene(
                listOf(Body.Sun(Offset(40f, 50f), 22f, rise), Body.Moon(Offset(124f, 44f), 19f)),
                listOf(Star(Offset(142f, 86f), 7f, -95f)),
                listOf(Glow(Offset(44f, 66f), Color(0xFFF08A3A), 0.70f), Glow(Offset(118f, 64f), Color(0xFF2F86F2), 0.70f)),
            )
    }

@Composable
fun Sky(
    part: Moment.Part?,
    modifier: Modifier = Modifier,
) = Frost(remember(part) { scene(part) }, modifier)
